# Architecture

```
Compose UI (ui/*)  ──>  GameViewModel  ──>  MatchController (core, pure Kotlin)
                                              │      │
                                              │      └── AnalysisEngine interface
                                              ▼             │
                          Repository (Room, data/*)      EngineService (engine/*): PureTdEngine
                                                            │ JNI (libbgjni)
                                                            ▼
                                                      engine/puretd
```

## Engine

- One engine, PureTD: the checker search (`SearchEngine.kt`) over its evaluation. GNU Backgammon
  and Open Sage were removed in 0.10.0; their names stay in `EngineKind` (stored settings, matches
  and analyses still name them), and a choice of either plays and analyzes with PureTD.
- `engine/puretd/bg_engine.c` and `bg_engine.h` are PureTD's move generator and board
  encoding, copied unchanged (MIT licence, version in `PURETD_VERSION`).
- `engine/puretd/ptd.c` is ours: the network evaluation (PureTD's wide networks at full
  precision, `assets/puretd/*.ptw`), the bear-off database, and the cube-aware money and match
  cube searches. The full list of what we added is in `engine/puretd/README.md`.
  Its search builds the trees level by level (`engine/puretd/ptd_levels.inc.c`): the plays of many rolls
  go through the network in one batch, repeated positions are expanded once, and a cache of network outputs
  (32 MB, allocated empty) is shared by all threads. The forward pass is tiled with vector types (8 floats
  with AVX, 4 on the phones) and adds in the same order as the plain code, so the speed-ups change no result;
  `engine/puretd/ptd_check.c` (run by `scripts/host-tests.sh`) compares them with the plain code bit for bit.
  Searches add products with a fused multiply-add where the processor has one (`ptd_engine.fused`, set by the JNI bridge; values
  move by about 1e-6, and fused and plain outputs never share cache entries); the played-out games stay plain
  (`nativeSetExact`) so that the CPU and the GPU play the same games, except while the option below is on (then they use it too,
  on the processor, and the GPU games are not used). An option, off by default, adds a small network
  (`assets/puretd/prob5_small.ptw`, 59 thousand weights, trained by Bold Blot to rank plays like PureTD's compact 4L network;
  PureTD's MIT licence notice still applies to what it was distilled from) that picks 8 plays of each roll inside the search
  for the full network (`ptd_engine.pre`, `nativeSetSmallNet`; Settings → Advanced engine settings → Fast search).
- Match play for PureTD uses the Kazaross XG2 match equity table (`core/KazarossMet.kt`, carried on
  by a model of our own past 25-away) and our own match cube formulas (`core/CubeMath.kt`); the
  match cube search is
  `engine/MatchCubeSearch.kt` over a tree from `ptd_cube_tree`.
- Match play with PureTD also has searches that end in short played-out games
  (`core/AnalysisEngine.kt` `GameSearch`, `engine/GamesSearch.kt`): a funnel in
  `SearchEngine.rank` for checker plays, and No double against Double/take on the same dice for
  cube decisions. Money games fall back to the plies before the games.
- A search someone waits for is watched (`EngineService.run` with a `Waiting`): it reports to a
  `SearchMonitor`, shows in `ui/components/SearchOverlay.kt`, and can be stopped; it then
  returns what it has, with 100 added to its depth code (`Depth.incomplete`).
- The JNI bridge is `app/src/main/cpp/ptd_jni.c`. `libbgjni.so` exports only `JNI_OnLoad` and the
  `Java_*` functions: hidden visibility, the version script `engine/bgjni.map` and
  `--exclude-libs,ALL`; `scripts/release.sh` checks the bundle's libraries for it.
- Every engine call runs on one dedicated thread (`EngineService`), since the engine keeps
  state between calls. The background analysis has a second slot: a second PureTD on the same
  (read-only) networks, on its own low-priority thread, so the game never waits for it. Thread
  counts and that priority are the Advanced engine settings.
- The same CMake project builds for Android (via the app's `externalNativeBuild`) and for the
  host, where a host `libbgjni.so` lets the JVM unit tests use the real engine
  (`scripts/host-tests.sh`).

## Core (pure Kotlin, JVM-testable)

- `Board`: both sides in their own orientation.
- `MoveGenerator` / `MoveOptions`: legal moves with the max-dice and larger-die
  rules; `MoveOptions` supports step-by-step entry (tap/drag) by matching prefixes
  of all legal step sequences. Cross-checked against PureTD's generator on
  >10,000 random positions in `EngineCrossCheckTest`.
- `GameState` / `MatchState`: immutable state machine (opening roll, cube actions,
  moves, scoring with Jacoby and Crawford). Serialized with kotlinx.serialization
  for resume and for the game records used by Review.
- `MatchController`: drives a turn, asks the engine for the computer's actions and
  analyses **every** decision (yours and the computer's) into `DecisionRecord`s.
- `Analysis.kt`: XG error categories and PR (see `PERFORMANCE_RATING.md`).
- `Stats.kt`: per-game summaries, dice totals, FIBS Elo.
- `Resign.kt`: resignation rules (when the computer accepts, when it offers, which
  wins count at the current score and cube). `MatchController` evaluates the
  position at the analysis depth (1-ply pre-check for the computer's own offers).
  A computer offer is stored in `GameState.resignOffer` so it survives a restart;
  rejected offers are remembered per game so they are not repeated.
- `MatExport.kt`: Jellyfish `.mat` export, laid out like gnubg's own export
  (computer = left column / gnubg player 0, human = right column).
- `MatImport.kt`: reads `.mat` files (XG, gnubg, PlyGround; an entry is in the right
  column when it starts past the 20th character) and replays them through `GameState`,
  matching each written move to a legal move by the position it leads to. Every
  decision is marked `pending` for the background analysis.
- `XgImport.kt`: reads eXtreme Gammon `.xg` files by the format XG publishes
  (extremegammon.com/xgformat.aspx): the zlib archive, then `temp.xg` as 2560-byte records.
  The moves become a `MatImport.ParsedMatch` and are replayed the same way; `withAnalysis`
  then puts XG's candidates and cube values on each decision (`engine` = "eXtreme Gammon",
  `level` = XG's name for the level), matched turn by turn and by the positions the plays
  lead to. Decisions XG did not analyze stay `pending`.
- `Labels.kt`: the automatic labels of a decision or saved position (`AutoLabel`,
  stored by name), the player's own labels (`my:` keys) and label filters (any within
  a group, all across groups).

## Data

Room tables: `matches` (one row per match / money session, with final
performance and rating before/after), `games` (summary JSON for statistics and the
full `GameState` JSON for review), `current_match` (the match in progress) and
`blunders` (the human's saved blunders: a `DecisionRecord` JSON per row, unique per
match/game/decision index, inserted as each blunder is made). `matches.inStats` marks matches
left out of statistics and rating (ratings are recomputed along the matches that count) and
`matches.recordsCleared` matches whose game records were deleted (summaries kept for
statistics).
Schema 3 adds `matches.imported` / `blundersBoth` (imported matches: the opponent is a
name, `Opponent.imported`), `blunders.opponent` (the opponent's mistakes, stored turned so
that their player is at the bottom), `positions.labels` (label keys; empty = worked out
from the position) and `categories.filter` / `autoAdd` (My positions folders linked to a
blunder list filter: autofilters when `autoAdd`; the Checker and Cube folders that new
errors are sorted into are made when first needed).
Schema 8 adds `positions.quizNeutral` / `lastNeutral` (neutral quiz answers: counted, but
outside the balance), `positions.lastTrend` (the quiz trend label, added to the position's
labels when read, never stored with them) and `games.originalRecord` / `originalSummary`
(a game from an .xg file as it came, so that its analysis can be restored).
Settings live in DataStore.

## UI

Jetpack Compose with Material 3. `BoardView` draws the board on a Canvas
(`BoardGeometry` maps between screen and point indices) and handles taps and
drags; it can draw move arrows, pip counts on the bar and the computer's last move.
`GameScreen` switches between a portrait layout and a full-screen landscape layout
with a side rail; analysis panels replace the rail in landscape so the board keeps
its size. Debug builds have an "Auto-play" menu item where the engine plays your
side (with random mistakes) for testing.

## Tests

`scripts/host-tests.sh` runs:

- JVM unit tests: move generation rules, notation, scoring, Crawford/Jacoby, XG PR
  rules (including the manual's worked example), the Kotlin vs PureTD move
  generator cross-check, and full simulated matches through `MatchController`
  (engine-best play gives PR ≈ 0, random play PR > 30).
- Resignations: the thresholds and the "wins that count" rules (`ResignationTest`),
  the computer's offers and answers on fixed won/lost positions with the real engine,
  and simulated matches with resignations by both sides (`ResignExportSimulationTest`).

The simulated matches are also written as `.mat` files (every game and every match)
to `app/build/mat-export`. `scripts/check-mat.py` imports each of them into the GNU
Backgammon command-line program and compares gnubg's re-export with ours line by line
(moves, cube actions, drops, resignations and points).
