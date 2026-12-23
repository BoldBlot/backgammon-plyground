# Changelog

## Known issues

- A .mat file cannot record an automatic double: a game that had one exports with the cube starting at 1.
- An answer judged again by "Analyze again" keeps the grade it had. A desktop that is not updated ignores the
  grades you change and the answer times.
- Fast T-Roller (Settings → Advanced engine settings, off by default) is checked on cube decisions only, and only on the PC and the
  Galaxy S25 so far. On other phones it may be slower or faster than the figures here.
- Large font sizes: the app follows the phone's font size only up to 115%, as larger text broke the board screens. At 115% some screens may still
  be tight.
- Fast search (Settings → Advanced engine settings, off by default) was timed on the Galaxy S25 only, with the compact 4L network.

## 0.11.22 — 2026-12-23 (build 167, internal test)

- **The day an imported match was played can be set:** Played on… in the match's ⋮ menu in the Match Library, or Not known to clear it. The
  library's dates and order follow it, and so do the players' pages. It is synced on its own, without counting as a newer analysis.
- **Luck icons** (Settings → Display) are shown as icons alone, with the horseshoe that was missing, and there are more of them: star, party
  popper and thumb up for luck; skull, broken heart and thumb down for bad luck. The sad face is red.
- **Fixed: a large font size on the phone broke the board screens.** The app now follows the phone's font size up to 115%.

## 0.11.21 — 2026-12-23 (build 166, internal test)

**Review**

- **Notes.** Hold a move in the list, or open the ⋮ menu, and choose Note…: the text shows under that decision's analysis, and a small icon
  marks its row. Notes stay when a game is analyzed again, and are synced on their own: the newer note wins, whichever device has the
  newer analysis.
- **Error strip.** The new button at the end of the Previous / Next row shows the whole game's errors as small bars, in place of Board, After,
  Save and Deep dive: yours up, the opponent's down. Tap near a bar to go to that mistake, or slide along the strip. The board keeps its size.
- **Colours of mistakes** (Settings → Display): PlyGround's as before, those of eXtreme Gammon or GNU Backgammon, or your own, for lists,
  arrows and shared pictures. In a review's list a mistake now colours its whole row; the same page turns that off.
- **Analysis queue.** Add to queue… analyzes a decision more deeply in the background, and the ⋮ menu can add all your mistakes of the match.
  The queue shows what waits, and can put one first or take it out. It is empty again when the app closes.
- **Analyze this decision and Analyze again** on one position ask only for the depth that applies: checker play or cube.
- **Luck icons** (Settings → Display): choose the icons for lucky and unlucky rolls, and whether the opponent's luck is shown from your side.

**Playing and positions**

- **Play from here.** From a review, My positions or Analyze Position, play the position on against the computer, on either side. It is a
  practice game: it doesn't count, its errors are not collected, and your match in progress stays as it is. An unfinished one is not kept.
- **Quick scores in Analyze Position:** U (unlimited), D (double match point), S (gammon save) and G (gammon go), and your own saved scores.
- **Race counts** are in Learning tools for every race, with the effective pip count and the wastage of both players.
- **My positions:** each row shows the folders the position is in; an open position has a folder button beside Deep dive. The list can be
  filtered by the opponent's name, as can New errors, where Clear then takes only the errors listed.
- **The end of a quiz** shows which labels got better or worse, your strong and weak labels, and the costliest mistakes.

**Match Library**

- **When a match was played** is shown beside the day it was imported, and the list can be sorted by it.
- **Undo** after deleting a match, for 10 seconds.
- Dates are written 2026-12-23 in the library, the lists and the quizzes, whatever the phone's language.

**Fixed**

- The quick quiz could fail to open, with an error and then an endless wait.

## 0.11.20 — 2026-12-21 (build 165)

- **Analyses made with Fast search now say so.** The engine description ends in "prefilter" ("PureTD 4L 4-ply, fast, prefilter") for every
  checker play and cube decision searched 2 plies or deeper with the option on, on the screens and in shared pictures. Before, only
  cube decisions that T-Roller played out were marked, with the text of Fast T-Roller. Analyses made in build 164 did not record it, so
  they stay as they are: analyze again to see it.
- **Shared pictures:** a long engine description is drawn smaller when it would run into "boldblot.com".
- **The FSRS quick quiz can ask 10, 20, 30 or all positions.** Settings → FSRS Quiz → Positions per quick quiz (20 as before). All asks
  everything that is due, then today's new positions. Hold the ⚡ button on the main screen to pick a number for one quiz.

## 0.11.19 — 2026-12-21 (build 164, internal test)

- **Faster 2-ply, 3-ply and 4-ply searches with the same picks.** The networks now use the processor's combined multiply-and-add
  instruction. On a Galaxy S25, 3-ply and 4-ply fast checker plays are about 1.4× faster and cube decisions 1.2× to 1.4×. Equities move
  by about 0.00001 at most, and no pick changed on the 983 checker plays and 723 cube decisions we compared.
- **New option: Fast search (approximate)**, in Settings → Advanced engine settings, off by default. Inside the search, a small network
  picks the 8 most promising plays of each roll, and the full network chooses among those. On a Galaxy S25, checker plays are about
  1.5× faster again (2.1× faster than build 163) and cube decisions 1.1× to 1.5×. T-Roller's games use it too, and run about 2× to 3×
  faster, on the processor: the GPU is not used while the option is on. It chooses differently in about 1 of 50 checker plays and 1 of
  700 cube decisions, with no measurable loss on average.
- With the option off, T-Roller's games are played exactly as before, on the processor and on the GPU.

## 0.11.18 — 2026-12-21 (build 163)

- **Faster fast searches (2-ply, 3-ply and 4-ply "fast")** for checker plays: the funnels keep fewer candidate plays, and the
  4-ply stage skips the least likely branches. On the 4,600 checker positions we tested, 4-ply fast is about 2.5× faster and
  2-ply and 3-ply fast about 1.5× faster, with the same pick on 98% to 99.6% of positions.
- **Fast 3-ply and 4-ply cube decisions in matches are more accurate and 4-ply is faster.** They no longer go through 2-ply, whose
  results were off in a way the 1-ply and 3-ply results are not. 4-ply fast is about 1.07× faster.
- **Cube decisions at T-Roller 48 are about 1.4× faster** and slightly more accurate: clear decisions are settled sooner.
- **Checker plays at T-Roller 48, 144 and 288 are about 1.27× faster:** plays that are clearly behind after a batch of 36 games stop
  being played out.
- Games that are the same on both sides are evaluated once, which saves a few percent at every deep depth. Results are unchanged.

## 0.11.17 — 2026-12-20 (build 162)

- **Fixed: analysis threads could run at the wrong priority.** PureTD's helper threads kept the priority of whichever search started
  them first: after background analysis, a search you asked for could run most of its threads at background priority (slower), and
  after a search you asked for, background analysis could run at full priority (stutter, heat). Foreground and background work now
  each have their own helper threads. Results are unchanged.

## 0.11.16 — 2026-12-20 (build 161, internal test)

- **Fixed: some popups and menus closed when the phone was turned** (the folder and put-back dialogs under a quiz answer, Deep dive's
  analysis, legend and More menus, the Filter, Sort and ID popups on the folder pages). They now stay open.
- **The Filter button on the folder pages (My positions and the others) opens the new popup** instead of a long menu: every
  group as a row of chips, two columns in landscape, Clear and Done in the title row. Changes apply as you tap, as before. "Add an ID…"
  opens the ID popup in the same style.

## 0.11.15 — 2026-12-20 (build 160, internal test)

- **Option and filter popups use the whole screen in landscape.** The Match Library filter, New autofilter, Analyze again, folders and
  labels pickers, Export/Import positions, My answer, Quiz this set, set details, Edit profile, Save to a set, the colour picker,
  "Stop at" and the match import dialogs share one frame: in landscape it fills the width, the title row is short and carries the
  buttons (the confirming one filled), the options are laid out in two columns or with the label beside its chips, and a scrollbar
  shows when they do not fit. In portrait the buttons sit in a row at the bottom. The options and what the buttons do are unchanged;
  "Clear all" in the Match Library filter is greyed out when no filter is set.

## 0.11.14 — 2026-12-20 (build 159, internal test)

- **The quiz score counts your first answer to each card.** A missed card that comes back in the round is practice: it is graded and
  scheduled as before, but no longer added to "Right X of Y" or to the quiz statistics; the card says it is practice and the score
  line counts the repeats. "Count repeats in the score" (Settings → FSRS Quiz, off) brings back the old count. Answers given before
  this version are all counted, as before.
- The quick quiz button's red (positions due) is now the same solid red as the New match button.

## 0.11.13 — 2026-12-20 (build 158, internal test)

- **Fixed: sharing a position crashed** (build 157), from the quiz and elsewhere, while adding the name strips to the picture.
  A share that fails now says so instead of closing the app.
- The Match Library's side rail in landscape follows the left/right setting like the other side rails.

## 0.11.12 — 2026-12-20 (build 157, internal test)

- **Player profiles (Statistics → Players).** Every name in your matches is a player: you, the computer and the players
  of imported and watched matches. A profile groups names (aliases, such as a site name and a short one), marks which one is
  you, and shows that player's statistics and a rating worked out over all the matches with every player together (the
  FIBS formula; your own stored rating is unchanged). Profiles sync with the desktop. Matches now keep the date they were
  played. Import picks you as the player by default when one of the names is yours.
- **Names on the board.** Slim strips above and below the board show each player's name, the score (or points away) and who
  is on roll, in play, review, My positions and the quiz; shared pictures get fuller strips. "You" is replaced by your name. The
  Played/Best buttons are now a setting (Settings → Display, "Show Played/Best buttons", off by default; the quiz result keeps them).
- **Statistics by experience:** Last 100 XP and Last 500 XP periods, and the PR chart can show a rolling PR over the last
  50, 100, 200 or 500 XP as well as per match. Unlimited sessions are not counted in XP.
- **Training: a custom feedback level** with its own error threshold (a slider in mEq).
- **Positions kept:** Unlimited and a custom number (100 or more).
- **Landscape:** the Match Library's controls move to a side rail, the cube information window shows both players side by
  side, and the new autofilter menu is wider and scrolls, with selected chips filled.
- The depth estimate compares Unlimited with 4-ply too. Sync with desktop links to the desktop download page.
- **Fixed: a crash in the quiz result card** ("Your answers") after going back to an earlier card, and in game-quiz cards,
  which could show another position's answers. An answer that cannot be shown is now skipped and logged instead.

## 0.11.11 — 2026-12-19 (build 156, internal test)

- **The GPU check no longer fails at random.** In build 155 the check's last step (a full game turn on the GPU against the
  processor) sometimes reported "use the CPU" on a phone whose GPU was fine, about one run in two on a PC: when two plays have exactly the
  same value, the one generated first is chosen, and the processor generated them in the order the dice were thrown while the GPU plays
  the roll low die first. The processor now plays the roll thrown low die first too, so the two agree, and the check includes a
  constructed tie that fails every time they do not. Only plays of exactly equal value can differ from 0.11.10, and equal plays are
  equally good. A "use the CPU" result that build 155 stored is ignored: run the GPU check again (Settings → Advanced engine settings)
  if GPU games went off after updating to build 155.

## 0.11.10 — 2026-12-19 (build 155, internal test)

- **T-Roller's games are a little faster, with the same numbers.** The first two turns of the games share their work between games, the
  match cube's cash point is worked out in one step instead of 40 bisection steps, the 3-ply match cube's leaf cube lives are evaluated in
  one batch, and on the GPU the games of one position share their moves and picks and run on a pool of workers kept between turns. Values
  equal 0.11.9's (the cash point to better than a billionth), on the processor and on the GPU. Measured on a PC only: about 5 to 10% less
  time for a T-Roller cube decision on the processor, 2 to 13% on the GPU. Please run the speed test on the phone and report what it says.
- **Fast T-Roller (new setting, off by default; Settings → Advanced engine settings).** The cube games of T-Roller 144 and 288 stop as
  soon as the decision is clear (at 72, 108, 144 … games), and each turn's luck is valued with the compact network, on the processor
  and on the GPU alike. On a PC and a Galaxy S25 this took a third to a half off a T-Roller 144 cube decision (S25 on the GPU: 2.8 s to 1.7 s), and in the 60
  decisions tested it changed the answer in 2 close ones (loss under 0.11 mEq on average). A cube
  decision made this way says "fast (approximate)" in its engine description. Checker play is not affected.

## 0.11.9 — 2026-12-19 (build 154, internal test)

- **A faster search, with the same numbers.** The 2-, 3- and 4-ply searches (checker play and cube decisions, money and
  match, also the first plies of T-Roller) share their network calls between rolls, expand repeated positions once and
  remember the network's answers, and the network's matrix work is tiled for the phone's vector unit. Every value and
  every pick is identical to 0.11.8: on a PC the 3-ply and 4-ply searches take about a fifth to a sixth of the time.
  Not timed on a phone yet: please run the speed test and report what it says. The search
  uses up to about 32 MB more memory while it works.

## 0.11.8 — 2026-12-19 (build 153)

- **The quick quiz button can show a number.** "Show the number waiting" in Settings → FSRS Quiz (with Align Quick
  Quiz on): the button shows how many positions are due or new today instead of the ⚡, and widens to fit. With
  nothing waiting it shows the ⚡.

## 0.11.7 — 2026-12-19 (build 152, internal test)

- **Align Quick Quiz** (Settings → FSRS Quiz, on for new installs): the ⚡ button on the main screen asks the Due order
  over all your positions, 20 at most, with missed positions coming back in the round and no clock. Your own saved quick
  quiz waits while it is on; saving another quick quiz in the quiz menu turns it off.
- **The ⚡ button shows what is due** while aligned: red with a white ⚡ while positions are due or new ones are left
  today, white with a green ⚡ when nothing is due. "Quick quiz colours" in Settings → FSRS Quiz turns this off. The
  red button of 0.11.3 (new positions left today) is gone: the plain button stays plain.

## 0.11.6 — 2026-12-18 (build 151)

- **Cubeless equity as XG shows it.** Under the winning chances of a cube decision: a bar from −1 to +1 with a marker at
  the equity, and two numbers, **N** (the cube as it is) and **D** (after a double and take: in money twice N, in a match
  the dead cube at twice the cube's value). The small ⓘ beside "Cubeless equity" opens the Cube information window.
- **The Cube points window is now XG's Cube information.** Both players, each with Dead cube and Live cube: Take Point,
  Double Point, Cash Point and Too Good Point (XG's order; a player's take point is 1 minus the other's cash point),
  then each player's Gammon ratio and Bg. ratio. As in XG, a point that never comes reads 100.00% and the cube's owner is
  ignored (each player's points are those of a player who may double); a player who cannot double (the Crawford game)
  has "–". The gammon prices stay below. Side by side on a wide screen, one under the other on a phone.
- **Swap players moved to the ⋮ menu in Review** (it was a button next to Board and After). It shows a check mark while on.

## 0.11.5 — 2026-12-18 (build 150, internal test)

- **Cube points use XG's names.** The Cube points window now reads Double point, Cash point, Too good point and
  Take point, as in XG.
- **Cubeless equity** under the winning chances of a cube decision (Review, Analyze Position, My positions, game
  review), as in XG: in money the plain equity of the chances, in a match the dead-cube equity at the score.
- **A match opened from the Match Library starts at game 1**, not at the last game. Finishing a match, Review my
  mistakes and the Summary keep their own starting points.
- **Swap players** in Review (next to Board and After): puts the opponent at the bottom and you at the top, with
  the checkers, dice, cube, arrows and pip counts following. It is for matches recorded from the other player's
  seat; it is not saved and goes back to normal when you leave the review.
- **Fixed: 4-ply plays showed the XG Roller icon in an imported .xg match.** When XG's top play was a Roller++, every
  4-ply play listed below it got the "XG" icon too. Only the plays XG's Rollers evaluated carry it now, also in matches
  already in the library (no re-import needed).
- **Plays from XG's opening book get an open-book icon** in an imported .xg match, instead of a full 4-bar depth icon.
  A match imported before this build shows it too, on the deepest plays of a book position.
- **Plays XG rolled out get a die icon** in an imported .xg match (they showed the plain 4-bar icon).

## 0.11.4 — 2026-12-18 (build 149, internal test)

- **Settings → FSRS Quiz: one Easy | Good | Hard bar.** The two + and − steppers for the Easy and Hard times are now
  two thumbs on one bar, with the three bands (Easy, Good, Hard) drawn under it and the values written above it. A right
  answer before the first thumb is Easy, after the second Hard, in between Good. Hard could not be set below 31 s before;
  now the thumbs can be a second apart anywhere on the bar. A "Bar goes up to" setting (30 to 600 s, 60 s at first) sets
  how long the bar is; lowering it pulls the thumbs in with it.
- **The Hard border starts at 30 s** (it was 60 s) on a fresh install and after "Reset to the defaults"; a value you
  saved is kept.

## 0.11.3 — 2026-12-18 (build 148, internal test)

- **The Quick quiz button turns red** while spaced repetition (FSRS) is on, a daily cap of new positions is set
  (Settings → FSRS Quiz) and you have not yet met today's quota: there are still new positions to ask today. It goes
  back to its usual colour once the quota is met, when no new positions are left, or with "No limit".
- **The I guessed / Felt hard / Easy buttons stand out more**: a clearer border, and filled when picked.
- Opening My positions on a big library no longer works out the quiz grades twice when two screens ask at once.

## 0.11.2 — 2026-12-18 (build 147, internal test)

- **Quiz grade and FSRS state labels.** Every position now carries the grade of its last quiz answer (**Again**,
  **Hard**, **Good**, **Easy**; the one you set yourself counts) and where it stands in spaced repetition (**New**,
  **Due**, **Mastered**, **Leech**, by your Settings → FSRS Quiz values). They are in the Filter of My positions,
  Learned and the Quiz menu, so you can, for example, quiz only the Again positions that are due. They are worked out
  from your answers each time, so they are never out of date, and Settings → Labels can switch them off.
- **A new order for My positions and Learned: Quiz grade, Again first** (Again, Hard, Good, Easy; positions never
  answered last).
- The quiz shows the new grade label as soon as you answer, and changes it when you tap **I guessed**, **Felt hard**
  or **Easy**.
- Settings → Labels no longer lets you name your own label Again, Hard, Good, Easy, New, Due, Mastered or Leech
  (labels you already have keep working).

## 0.11.1 — 2026-12-18 (build 146, internal test)

- **Mastered replaces the balance rule for Learned** when spaced repetition is on. A position is mastered when your
  memory of it is set to last 90 days or more (60, 90, 120 or 180 in Settings → FSRS Quiz) and you have not
  forgotten it for 180 days. With Move to Learned on, a mastered position moves to Learned after a right answer; with
  it off, the answer offers **Move to Learned**. The right and missed counts are still kept, and Settings → Quiz
  greys out "When the balance reaches" while spaced repetition is on.
- **Bring missed positions back**, a switch in the Quiz menu (spaced repetition on): a position you miss, or grade
  **I guessed**, returns after 3 cards, up to 3 times, so the round asks more cards than the number you picked. It
  replaces "Repeat missed positions until all are right" for that round. A repeat is never graded Easy, and a miss
  seconds after another counts for mastery but is not counted as a lapse.
- **Recurring trouble**: a position you have forgotten 4 times (3, 4, 5, 6 or off) after you had learned it is marked
  on its answer, with **Add a note** and **Tweak it** (Deep dive). Quiz statistics counts them.
- **Flip the board at random** (Settings → FSRS Quiz, off by default): in the Due order each card is shown mirrored
  left to right half of the time, so you read the structure and not the screen layout. Moves, arrows and the answer
  follow the flip.
- The statistics and the Due counts read less from the database and work off the main thread.

## 0.11.0 — 2026-12-18 (build 145, internal test)

- **Spaced repetition**: a new quiz order, **Due**, asks the positions that are about to slip from your memory,
  then new ones, using the FSRS scheduler (Free Spaced Repetition Scheduler, open source). The Quiz menu shows how
  many are due and how many new ones are left for today. There are no decks and no overdue banners: pick 10, 20 or
  30 questions and the most urgent come first.
- It works from the quiz answers you already have, so existing libraries get dates at once. A missed answer brings
  the position back soon, a neutral one counts as hard, a right one after longer and longer, and a quick right one
  as easy. Learned positions are never asked.
- The answer shows **Next review in N days (Good)**, and three quiet buttons let you say better: **I guessed**
  (counts as missed), **Felt hard** and **Easy**. Tap the same one again to go back to the automatic grade.
- The time you took to answer and its grade are kept with the answer (database schema 15) and sync with the desktop.
- Settings → **FSRS Quiz** (a page of its own): spaced repetition on or off; how often positions come back (the
  presets Light 82%, Balanced 88% and Intensive 93%, or any value from 70% to 97%); new positions per day (5, 10,
  20 or no limit); and how an answer is graded: whether the time you take decides, right in under N seconds is Easy
  (default 10), right in over N seconds is Hard (default 60), and what a neutral answer counts as (Hard, Good or
  Again). Each answer keeps the grade it got when you gave it, so changing these later affects only new answers and
  the schedule is the same on the phone and the desktop. Reset to the defaults is there too.
- Quiz statistics has a **Spaced repetition** card: positions due now, new ones today, how much you remembered in
  the last 30 days against your target, and a chart of what is due in the next 7 days.

## 0.10.22 — 2026-12-17 (build 144, internal test)

- **Timed quiz**: a switch in the Quiz menu gives every position a countdown (15, 30, 60 or 90 seconds, or set
  your own from 5 seconds to 10 minutes). Out of time, the answer is shown and the card counts as missed, with no
  equity lost in the averages. The clock stops while the app is in the background.
- **Include the results** (on by default) decides whether a timed quiz is kept: right and missed counts, last
  answers, Learned and the quiz statistics. Off, nothing is saved.
- **Mark the rolls that hit**, a new learning tool under the book button: mark every roll that can hit, after a
  move or before the roll, then Reveal to see how many of the 36 rolls hit, what you missed and marked wrongly,
  and a hitting play for each.

## 0.10.21 — 2026-12-17 (build 143, internal test)

- The **Temperature map** shows under the Jokers and Anti-jokers percentages how many rolls out of 36 each is, in
  brackets.

## 0.10.20 — 2026-12-17 (build 142, internal test)

- The **book button** is also at the top of the review (in place of ⋮ → Learning tools) and of a saved position
  in My positions.
- **Temperature map colours** are steps instead of a gradual blend: grey close to the average, and up to three
  shades each way (pale, solid, dark). Jokers and anti-jokers are the solid colour or darker. A scale under the
  map shows where each shade starts.
- Settings → Learning tools → **Temperature map colours**: one, two or three shades each way, where the pale and
  dark shades start, and green and red or blue and orange.
- **Practice** says what to mark (jokers and anti-jokers, with their threshold), and after Reveal shows the
  average and the equity a joker or anti-joker starts at.

## 0.10.19 — 2026-12-17 (build 141, internal test)

- **Learning tools**: an open-book button beside Share on the game screen. The same tools are under ⋮ → Learning
  tools in the game, the review and Analyze Position. It holds the match equity table (moved there from ⋮) and two
  new tools:
- **Temperature map**: what each of the next rolls is worth, with its best play, as eXtreme Gammon's Dice
  Distribution: a coloured map, a list and a graph, the average, and the share of jokers and anti-jokers. Before the
  roll or after a move, at 1-, 2- or 3-ply. It sits beside the board; tap a roll to see its play there.
- **Practice good / bad rolls**: mark the rolls you think are very good or very bad after a move, then Reveal to see
  the map and what you found, missed and got wrong.
- Settings → **Learning tools**: the map's depth, what counts as a joker, numbers on the map, what you mark in
  practice, and whether the book button is shown.
- Looking at the Temperature map of a decision you have not finished counts as a hint.

## 0.10.18 — 2026-12-17 (build 140, internal test)

- **My positions has a limit**, 1000 positions to start with (Learned ones do not count). At the limit no new
  positions are added: errors stay in New errors, and saving or importing says why. My positions then shows a note
  with a link to the setting. Settings → My positions → Limit: 500 to 10000; check the free space on your phone
  before you raise it.
- **The quiz analyzes again** positions below its standard also with PureTD's compact net: an analysis at T-Roller 48
  was left alone when the standard was T-Roller 288. Analyses read from XG or GNU files are kept as before.

## 0.10.17 — 2026-12-15 (build 139)

- The **cube table shows the gain as well as the loss**, as eXtreme Gammon and GNU Backgammon do: every row is set
  against the best action, so when the opponent would be wrong to take (or to pass), the other row shows the
  doubler's gain in grey, for example **+0.167** on Double, pass. The coloured pill stays on the error of the
  decision made. This is in Analyze Position, My positions, quizzes, the game, the review, the Deep dive and
  shared pictures.
- A **take decision shows the doubler's three rows** (No double, Double take, Double pass) with the answer marked,
  as XG does, and a "Best answer" line. The Deep dive shows the doubler's equities there too.

## 0.10.16 — 2026-12-14 (build 138)

- The summaries, the marked play on shared pictures and the chart legends use **your name** (Settings → Data and
  help) in place of "You". The computer is named by engine and level, for example **PureTD Advanced**, on the game
  screen, in the Match Library and in the summaries. Exported .mat files are as before.
- Shared pictures of game decisions name the **engine and depth** in place of "Game analysis", and credit Bold
  Blot's search and roller where they were used.
- Imported eXtreme Gammon analyses show an **XG icon** for XG Roller (no dots), XG Roller+ (one dot) and XG
  Roller++ (two dots).

## 0.10.15 — 2026-12-14 (build 137)

- The summary **stays open when you turn the phone**, on the same view and game.
- **Shared pictures** show the analysis level icons too, without the "Only X-ply below this line" line.
- The buttons at the top of the summary keep their size; tap **Game x/y** to pick any game of the match.
- In portrait, Delete and Quiz this match go under ⋮ only when the buttons don't fit on one line.

## 0.10.14 — 2026-12-14 (build 136, internal test)

- **New Game and Match summaries**, with views as in eXtreme Gammon. Match: Summary, Game per Game, Match
  progression, Errors, Luck and Dice. Game: Summary, Winning chances, Equity, Errors, Luck and Dice. Pick the view
  from the menu (in landscape, the side panel, which follows your Side panel setting). The Match summary has a red
  title; the Game summary a plain one. All the buttons are still there; in portrait, the less used ones are under ⋮.
- The Summary table now has XG's rows: Level of Play, Performance Rating, errors with their cost in equity and
  match winning chances, wrong and missed doubles, wrong takes and passes, Jokers, luck cost, and luck based rating
  and Elo. Dice adds doubles streaks, entering from the bar and race dice.
- Charts fill the screen and scroll sideways, with the scale kept in place.
- **Analysis level icons** on each move in the candidate list (bars for 1- to 4-ply, a T for T-Roller), in place of
  the "Only X-ply below this line" line.

## 0.10.13 — 2026-12-12 (build 135, internal test)

- A match file that marks an illegal play as Snowie does, **"Illegal play (…)"** with the board after it, now imports.
- A .mat file from eXtreme Gammon with a game **resigned after a roll** ("???") now imports.

## 0.10.12 — 2026-12-12 (build 134, internal test)

- **Imported matches get their dice luck**: it is worked out in the background, so they show Luck and the
  luck-adjusted result like games played here. Matches imported before get theirs too.
- A match file with an **illegal play** now imports: the play is kept as written, marked as illegal, and not counted
  in PR or errors. Before, a .mat file failed and an .xg file lost that game.
- Importing: the players' names now come from the score line, as some files have the name tags the wrong way round.

## 0.10.11 — 2026-12-12 (build 133, internal test)

- **Import** a match as **Neither** player: it is listed by both names, stays out of your statistics, and nothing in it
  counts as yours. New errors gets both players' mistakes, or none.
- New label: **Missed slot**.
- Quiz statistics: answers per **day, week or month**, with a choice of how many, and those without any answers shown.
- The **luck-adjusted result** now sits under Net luck, shows a dash when unknown, and is worked out for games played
  before 0.10.10 too, where they kept the dice luck.
- **Cube points** and **Race counts** are clearer buttons.

## 0.10.10 — 2026-12-12 (build 132, internal test)

- New under a cube analysis: **Cube points** (double, cash, too-good and take points with a dead and a live cube, and
  the gammon prices) and, in races, **Race counts** (Keith, Thorp, Trice).
- New in the share menu: a **text diagram**, and a copy button that puts each item on the clipboard.
- New in the review menu: **Analyze this decision**, what **Previous/Next** stop at, and the **match equity table**
  (also in the game and Analyze Position menus).
- New: **Resign match** (counts as a loss), and **automatic doubles** in unlimited games.
- Game and match summaries show the **luck-adjusted result**, and Statistics its average: the result with the dice
  luck taken out. Games played before this version do not have it.
- With manual dice, the board now shows while the opening roll is asked for.

## 0.10.9 — 2026-12-08 (build 131)

- New: **Sync with desktop**, on the main menu and in Settings, Data and help. Scan the QR code that Backgammon
  PlyGround for desktop (0.5.0 or newer) shows under File, Sync with phone, and the Match Library and its analyses,
  errors, My positions, folders, sets, quiz history, your labels and board designs are brought up to date on both.
- The two talk directly over your own Wi-Fi, encrypted with a key that is only in the QR code. Nothing goes over the
  internet. The app now asks for network access, and for the camera the first time you scan.
- Deletions are synced too, including Clear match history and Delete all positions: what you cleared on one device is
  removed from the other at the next sync. The limits (Match Library, Learned, New errors) stay each device's own.
- A match in progress is not synced. A position's ID tag can differ between the phone and the computer.

## 0.10.8 — 2026-12-08 (build 130)

- The Clear filter button is now filled, like the action buttons, so it stands out.

## 0.10.7 — 2026-12-08 (build 129, internal test)

- My positions: a Clear button beside Filter while a filter is on (also in Learned, New errors, New Marked and the
  quiz menu).
- A folder's Quiz, Move, Copy and Delete now fit on one row, and the selection buttons take less room.
- To keep the filter row on one line, an active filter shows as 12/140 and the sort button uses short names.

## 0.10.6 — 2026-12-08 (build 128, internal test)

- Fixed: checker mistakes judged as you played (as with Show mistakes immediately) were not saved to My positions or
  New errors, since 0.9.21. Add earlier ones with Save in the match review.
- My positions: Move and Copy to folder, for selected positions or the whole list as filtered.
- New Best opponent: now T-Roller 48, so it thinks longer.
- The old 3/36/7 and 3/144/7 depths are gone from Training and Autofinish.

## 0.10.5 — 2026-12-06 (build 127)

- Quiz: tapping an empty point (or an opponent's blot) now makes that point, as it does in a game and in Analyze
  Position, and tapping the bear-off tray bears off as many checkers as the roll allows. Before, only a tap on one of
  your own checkers did anything. When several plays make the point the quiz takes the first rather than the engine's
  pick, so it never gives the answer away.
- Deep dive, Settings → Deep dive → Colours: Double (as against No double) is now a sixth colour of every palette, and
  Custom can change it. It is still yellow in Standard; the Red-green and Blue-yellow sets have a yellow of their own.

## 0.10.4 — 2026-12-06 (build 126, internal test)

- Deep dive, the grid of two changes: its options moved from the top to just above the grid, where they belong:
  Colour, Lead, Equity and Within (the close limit). The chart keeps its own options (Loss to best, Equity).
  Equity is new: each square shows the best play's equity.
- Deep dive, Colour: the colours can show how close the other followed plays are. Settings → Deep dive → Grid fill:
  Solid (as before), Fixed bars (a bar per followed play, as high as it is close), Expandable bars (only the plays
  within the close limit, sharing the width) and Blocks (the square split into blocks as big as the plays are close).
  When the best play is not one you follow, the bars get a grey background (blocks: a grey block). On cube grids the
  verdict fills the square and the nearest other action gets a part as big as it is close.
- Deep dive, Settings → Deep dive → Colours: palettes for colour blindness (Red-green, Blue-yellow) and a Custom one
  where each of the four play colours and "too good to double" can be picked. The chart, arrows, legend and grid all
  follow. Double stays yellow.
- Deep dive: the captions under the grid's options now say what each option shows.

## 0.10.3 — 2026-12-05 (build 125)

- Background analysis: between games and after the match, the analysis kept running on the CPU while the GPU sat idle.
  It now keeps the GPU's games whenever nothing else is searching, so the last decisions of a game or match finish
  sooner (race cube decisions in about 1 s instead of 7 s).
- Races: 3-ply is the new default for the deepest race search (Settings → Analysis → Races). 4-ply runs on the CPU
  only, and close race plays took 10 to 23 s each on a phone; 3-ply picks the same plays in a fraction of the time.
  Race cube decisions keep their search at 3-ply and 4-ply. The setting starts at 3-ply once: if you had picked a
  depth, pick it again.

## 0.10.2 — 2026-12-05 (build 124)

- Deep dive: a second tap on a version's row (or bar) folds its details again. The version stays selected on the board.

## 0.10.1 — 2026-12-04 (build 123, internal test)

- Races in games: once contact is broken, checker plays are no longer played out with T-Roller games (4-ply ranks close
  race plays as well, in about half the time), so the analysis keeps up with quick plays at the end of a game.
- Settings → Analysis → Races: the deepest search in a race, 4-ply (default), 3-ply, 2-ply or 1-ply, for slower phones.
  It applies to the computer's play and the analysis during a game, not to the quiz, Analyze Position or Analyze
  again. Below 4-ply, race cube decisions are capped too.

## 0.10.0 — 2026-12-03 (build 122, internal test)

- PureTD is now the only engine: GNU Backgammon and Open Sage were removed (the app is about 15 MB smaller on the
  phone). A match in progress against either carries on against PureTD; past matches keep their opponent's name, and
  analyses they made stay as they are.
- My positions → Export writes a text file with one XGID per line (positions only, no analysis or notes). Files
  exported before still import.
- Luck ratings in the game summary: Very lucky, Lucky, Average, Unlucky, Very unlucky.
- About: the PureTD version is shown, and the Kazaross XG2 match equity table's notice in full.
- PureTD's move generator updated to Alex Strehl's current release (no change in play).

## 0.9.40 — 2026-12-02 (build 121, internal test)

- Analyze Position: the analysis settings are behind an Analysis settings button; under it, the engine and depth Analyze
  will use (the checker play depth with dice, the cube depth without).
- Board preview (Settings → Board): Catalin and Swirl checkers each have a different pattern.
- Board designer: one checker is picked on the preview, to show the highlight colour.

## 0.9.39 — 2026-11-30 (build 120, internal test)

- Deep dive, cube decisions in the Full view: each version shows two pills, No double / Double (or Too good) above
  Take / Pass (or Beaver), also when opened, where the lines no longer show losses. The two narrower views keep their
  losses.
- Deep dive: Double is a warm yellow.
- Deep dive: the initial pass is 1-ply by default, for everyone once; Off or another level chosen after that stays.
- Deep dive: the Remove chip of the second change is beside Checkers, Score and Cube.

## 0.9.38 — 2026-11-30 (build 119, internal test)

- Deep dive: after the initial pass, the closest decisions are analyzed first (the best play's lead over the next; for
  the cube, the distance to the next decision in the view shown).
- Deep dive, grid: squares not fully analyzed yet have the dashed underline in every view, with or without a number.
- Deep dive: the second change is removed with a Remove chip with a bin icon.

## 0.9.37 — 2026-11-30 (build 118, internal test)

- Settings → Advanced engine settings, "Slow analysis modes" (off): 2-ply and deeper run Fast, saved Standard and
  Pruned choices included (they are kept, and used again with the switch on). The speed test recommends Fast too.
- Deep dive: the two changes are on tabs; ⋯ → Edit position opens the position (or the version shown) in Analyze
  Position, and Back returns to the deep dive.
- Deep dive, cube decisions: Full, Double / No double or Take / Pass for every decision, takes included; the chart,
  the grid's colours, the best decision and the marked rows follow the view.
- Deep dive, cube decisions: the distance to the next decision under each version, and in the grid with Lead.
- Deep dive, cube decisions: score changes leave out the Crawford game and the doubler's 1-away (the cube is dead).
- My positions: ⋯ → Modify position starts a new position in Analyze Position from this one.
- New match: a shorter description of New Best.

## 0.9.36 — 2026-11-29 (build 117)

- Fixed: the search bar at the bottom could stay up after a quick analysis, counting on with nothing running, and its Stop did nothing.

## 0.9.35 — 2026-11-28 (build 116, internal test)

- Deep dive: the analysis is labelled with the network it ran on (it said 5L when the compact 4L was selected, in shared pictures too).
- Deep dive saved as a set: the set keeps the whole deep dive; a Deep dive button in the set (beside Delete set) opens it again on its results, with the saved analysis. Sets saved before this build have no button.

## 0.9.34 — 2026-11-28 (build 115, internal test)

- Deep dive, Share: the chart and the grid are drawn in the colours of the picture (no more dark chart under light text), with square corners.
- Settings → Display → Shared pictures: Light (white, dark text) or Dark (dark grey, light text), for every shared picture.

## 0.9.33 — 2026-11-28 (build 114, internal test)

- Fixed: Deep dive closed the app when sharing the chart or the grid.
- Quiz statistics, rolling average: over the last 10, 20, 50 or 100 answers; the axis never goes below 0 (or 0%) nor
  above 100%.

## 0.9.32 — 2026-11-28 (build 113, internal test)

- A position of My positions: Delete is a trash bin again (the row stays on one line with long counts); the last quiz
  answer, the quiz answers, the note, the favourite and the labels are back up, before the analysis.
- Deep dive: a best play found in another version is named properly in Best elsewhere and the legend (it showed "?").
- Deep dive: the values of the full pass after an initial pass lose their brackets and dashed underlines (they stayed).
- Deep dive: changing the analysis keeps the initial pass's values; only the full pass runs again.
- Deep dive: everything under the board scrolls together (portrait); in landscape only the play pickers stay under the
  board, Show all / Show best and Best elsewhere are at the top of the side panel.
- Depth pickers: picking 2-, 3- or 4-ply sets Fast; Standard and Pruned are a tap away.

## 0.9.31 — 2026-11-28 (build 112, internal test)

- New errors, New marked and a position of My positions, Learned or a set: one layout. Portrait: everything under the
  board scrolls together. Landscape: the top row and the view chips stay in the side panel, played / best and the details
  scroll under them, and the board takes the rest with ‹ n / N ›, Keep and Delete (Learned and Delete; a set's position:
  Save) under it. A position of My positions has no full-width bar any more, Delete is a chip, and its details start like
  New errors' (what was played and its error, the context, the analysis), then what was played in the game, my answer,
  the quiz lines, the note and the labels. Analyzing shows a small row and keeps the analysis.
- Deep dive: Compare only the followed plays is on the Deep dive screen (its depth and cut-off beside it), no longer in
  Settings.
- Deep dive: a tap on a stack with every checker picked lets it go, so another checker or stack can be picked.
- Deep dive: Best elsewhere shows once every version has a value, after the initial pass too (and with "Follow the best
  plays automatically" they are followed then, before the full pass).
- Deep dive: values not fully analyzed (the initial pass, a search stopped early, a play searched less deeply than the
  best) are in brackets on the chart and underlined with a dashed line in the grid.
- Deep dive: Back from a run goes to the setup with its changes and plays (asking to save results first); Back from the
  setup leaves.
- Deep dive: one change with two groups of checkers (A and B) shows the grid, A across and B down.
- Deep dive: Share the chart / grid is one picture: the version shown (board, dice, arrows) with its plays, the followed
  plays in their colours, then the chart or the grid.
- Deep dive, cube on roll: All actions, Double / No double, or Take / Pass; Take / Pass shows the responder's error
  against the other choice.

## 0.9.30 — 2026-11-28 (build 111, internal test)

- Fixed: Deep dive closed the app when a change moved away a checker of a followed play (the play can't be made in some
  versions).
- Deep dive: Settings → Deep dive → Initial pass (Off, 1-ply, 2-ply, 3-ply fast) analyzes every version at that level
  first; the line reads "Initial pass (2-ply): 3 of 12", then "Analyzing 3 of 12" at the analysis level. Step up on
  becomes a 1-ply initial pass.
- Deep dive: every checker picked with a multi-tap is ringed on the board, not only the top one.
- Deep dive, a version's details: Save is a chip and Share an icon.
- My positions, landscape: the played / best line (stacked), the arrows and Learned are in the side panel, so the board
  takes the full height.
- A second tap on the play shown closes its details (Analysis, a position of My positions, hints during play).

## 0.9.29 — 2026-11-28 (build 110, internal test)

- The background analysis of a match plays T-Roller's games again: "games on a tap" (build 108) is gone, with the Play out
  row in the review. Decisions analyzed to the gate in builds 108–109 get their games with Analyze again.
- My positions, a position: laid out as New errors. The bar shows the position's name, Share and ⋯ (in landscape also Deep
  dive and the trash bin); under the board the played / best line, ‹ n / N ›, Learned and the trash bin (a set's position:
  Save), then Board / Arrows, Before / After and Deep dive. After shows the board after the selected play.
- Quiz: the row with the trend, Learned, the star and the trash bin stays on one line (it scrolls sideways when narrow).
- Quiz statistics: the rolling average shows % good or the average error.

## 0.9.28 — 2026-11-28 (build 109, internal test)

- Fixed: build 108 closed as soon as a game's background analysis started, and then at every start while that game was
  saved.
- Settings → Analysis: a tap on the time box under a depth times that exact level on this phone (the three reference
  positions) and keeps the result; tap again to time it again. The full speed test is still under the button below.

## 0.9.27 — 2026-11-28 (build 108, internal test)

- Deep dive: Settings → Deep dive → Step up analyzes every version at 1-ply first, then at 2-, 3- and 4-ply up to the
  analysis level, so the whole chart is there early and sharpens with each pass ("Analyzing (2-ply pass): 3 of 12").
- Deep dive: Compare only the followed plays (Settings → Deep dive): no other plays are searched; the followed plays go one
  ply deeper at a time up to the deepest level chosen, and a play that loses more than the cut-off stops deepening.
- Deep dive: a play followed after the run is valued on its own at the analysis level instead of analyzing every play of
  each version again, which is much faster. "Analyzing x of y" counts only the versions in the current pass.
- Deep dive: the score change reaches up to 25-away whatever the match length (a longer match is made where needed).
- Deep dive: chips above the chart pick which followed play the board's numbers, the red band and "best in" are about;
  Loss to best or Equity on the chart; Show all or Show best (only the best play's arrows) under the board.
- Deep dive, two changes: the axes are named (You / Opp before a score, A / B for groups of checkers); the squares can show
  the best play's lead over the next play ("+.034") or the number of plays within 0.02 of the best (adjustable in Settings
  → Deep dive).
- Deep dive, cube decisions: the grid takes the best action's colour from the doubler's view, the same for a double and
  for a take: No double, Double/take, Double/pass and a fourth colour, green, for Too good; with a key under it. Unlimited
  games can count beavers (a Beavers chip).
- Deep dive: a ⋯ menu with Share the chart, Share the grid (two changes) and Settings (straight to Deep dive). The version
  shown lists win, gammon and backgammon chances for each side under each play, and has Save (to My positions) and Share.
- Deep dive: the checker instruction mentions tapping the stack again to move more of its checkers.
- My positions, a position: Set my answer, Note, Folders, Labels and Favourite moved to the ⋯ menu with Analyze again and
  Settings; Deep dive is an icon on the bar, Remove a trash bin, Learned stays a chip. A position of a set has the same
  menu with Save to My positions.
- My positions: Settings in the ⋯ menu (straight to the My positions section).
- New errors and New marked: Analyze again and Settings in a ⋯ menu.
- Quiz: Favourite is a star beside Learned, with the trash bin next to it, so the row stays on one line. The play made in
  the game is a chip: a tap shows it on the board. Your earlier answers to the position are listed with how often you gave
  each (recorded from this build on); a tap shows that play. A long press on a play deepens it on answered cards too.
- Quiz summary: the average error of the original decisions beside yours.
- Quiz statistics: a rolling average of right answers over the last 5, 10, 20 or 50; the answers-per-day dates are written
  upwards so they no longer overlap.
- Settings → Analysis: under each depth, the time per analysis on this phone (best to worst reference position) from the
  speed test, or a tap to run it, and the average gap in mEq to the top search (T-Roller 288) on the real-match benchmark
  (estimates marked ≈). The speed test now keeps its timings for this.
- Background analysis of a match with T-Roller stops at the T-Roller gate, before the played-out games (Advanced engine
  settings, on by default): checker plays keep their 4-ply values, cube decisions their 3-ply ones. In the review, Play
  out on such a decision plays its games. The quiz, Analyze Position and Deep dive keep the full search.
- GPU load limit (Advanced engine settings, 30 to 100%): below 100% the GPU pauses after each step of the games so the
  screen does not stutter.
- Spinning wheels: white for an analysis you wait for, yellow for background analysis.
- Cube tables: the coloured error pill sits only on the decision made; the other lines show their difference in grey
  (a right pass no longer shows a pill on Take).

## 0.9.26 — 2026-11-26 (build 107, internal test)

- Engine speed test rewritten: it times six reference positions from real matches (an easy, an average and a hard checker
  play and cube decision) as an analysis runs (all cores, the GPU for T-Roller), judges each level by the hard position,
  starts at the level predicted to fit the budget and steps one level at a time, so it no longer times every level or
  heats the phone. Each position stops at three times the budget; each result shows as soon as it is measured; the test
  pauses while the phone is warm.
- Speed test: a custom test, any reference position (or a pasted XGID) at any level, as in its match or as an unlimited
  game, with its time, threads and whether the GPU played the games.
- Fixed: a 3-ply match cube decision stopped part way (Stop, leaving the screen, the quiz's answer going first) could
  crash the app (since 0.9.21).
- GPU games: the GPU check now depends only on the GPU code and PureTD's engine, not the app's bridge to it, so fixes there
  no longer turn the GPU off; checks from builds 102 to 106 stay valid.

## 0.9.25 — 2026-11-25 (build 106, internal test)

- Quiz look-ahead: outside a game it now runs with the main analysis (all cores and the GPU) instead of the background
  analysis's threads without the GPU; during a game it stays in the background. It starts no new card while an answer is
  being judged.
- Settings → Quiz: Analyze ahead, how many cards after the one shown are analyzed ahead (Off, 1, 2, 3, 5, 10; default 2).
- Settings → Quiz: My answer goes first (on by default): when judging an answer needs a search, the card being analyzed
  ahead stops at once and is analyzed again afterwards.

## 0.9.24 — 2026-11-25 (build 105, internal test)

- GPU games: a passing GPU check now stays valid across app updates that leave the GPU code alone (it was tied to the build
  number, so every update turned the GPU off silently; checks from builds 102 to 104 carry over). When a check no longer
  applies, the home screen says so (tap: Advanced engine settings), and the log says why.
- Advanced engine settings: "Threads during a game" (was "Game threads") limits the searches only while a game is in play;
  Analyze Position, quizzes, deep dive and reviews outside a game use all cores.
- Quiz look-ahead: the card shown, when still waiting in the look-ahead's queue, is analyzed at once in the main slot; when
  each analysis takes longer than you take per card, the look-ahead stays 3 cards ahead instead of 10.

## 0.9.23 — 2026-11-25 (build 104, internal test)

- Data and help, Being analyzed now: every search is named ("Deep dive: version 5", "Quiz: card 412 analyzed again",
  "Review: game 2, decision 14") and has its own Stop; a deep dive and Analyze again (review, game quiz) show as jobs whose
  Stop ends the whole run. Before, some showed only as "Background analysis" with no way to stop them.
- A background search whose screen is closed (a deep dive left mid-run, for example) now stops at once instead of running on
  unseen to its end.

## 0.9.22 — 2026-11-25 (build 103, internal test)

- My positions lists: the delete button (and the quiz mark) sit in the bottom right corner, and the tags wrap before them.
- Settings → Data and help: "Being analyzed now" at the bottom, each background job (a match, a set, the quiz's look-ahead)
  with what is left, the time left once three are done, and Stop; the search being waited for too. Stopping a match's
  analysis during play leaves its decisions unanalyzed (Analyze again in the review finishes them).
- Advanced engine settings, GPU games: during a game the GPU can go to the background analysis (T-Roller), the game's own
  searches using the processor; out of the game it returns to the analysis you open once the background position in
  progress is done. With it, a recommended number of background analysis threads (half the cores) and Use it.
- A label at the top of the screen while a match is still being analyzed after you leave the game: decisions and time left,
  "GPU" while the background analysis holds it. Tap: Data and help.
- Quiz: the current card and the next 10 are analyzed ahead in the background (those with no analysis, or an obsolete or
  below-standard one), one at a time; an answer uses that analysis instead of waiting for a new one.

## 0.9.21 — 2026-11-25 (build 102, internal test)

- Analysis depths: 1 to 4 plies, each from 2-ply in three versions: Standard (every move), Pruned and Fast (a funnel: each
  deeper stage on fewer moves; 4-ply fast is what "4-ply, fast" was). Cube decisions: Standard or Fast (the shallower depth
  first, the full depth only when the decision is close; unlimited games at 4-ply start at 3-ply). Fast is the default of a
  new installation. The 3-ply match cube now decides double / no double with a cube life worked out at each position of the
  search (the take keeps the plain values); every saved analysis is marked obsolete once.
- T-Roller (Truncated Roller) replaces the X/YY/Z searches in matches: checker play at 4-ply fast, then short played-out games
  for the closest plays, valued half and half; cube decisions at 3-ply, then games when close. Number of games 48, 144 or 288;
  for checker play a T-gate (Off: the top 3 within 0.04; T3: within 0.02; T2: the top 2 within 0.02). In every game the first
  reply is chosen at 2-ply. Settings that used an X/YY/Z search (a new installation's default for matches: 5 to 15 s a move on
  a phone) move to 3-ply fast, and after the update the welcome screen asks once how long an analysis may take and runs the
  speed test; saved analyses keep their labels.
- GPU games (experimental, Advanced engine settings): T-Roller's games can run the network on the GPU, with the same values as
  the processor. Only after the GPU check (run by hand: every setting against the processor, bit for bit, and its speed)
  finds an exact setting faster than the processor; tested only on a Samsung Galaxy S25 so far. The error report includes
  the phone, the GPU path's state and the last check's report.
- Welcome screen: how long may an analysis take (Instant, Minimum visible, Non-intrusive, 2 seconds); the speed test then
  recommends the best analysis that fits, for unlimited games and matches. The speed test has the same budget chips.
- Deep dive: "Checkers" (one checker, a stack or several; a tap on the stack moves one more checker with it, with all of them
  back to one); the slots and the play list show each play's loss by the position's last analysis; "Best elsewhere" lists the
  best plays nobody follows (a tap follows one), and Settings → Deep dive can follow them automatically; a play searched less
  deeply than the best is searched again by itself, and shows as [•] on the chart (and * on its pill); "Analyze again" under a
  version; "Your score × opponent's" in one tap; cube decisions always follow No double, Double/take and Double/pass (Take and
  Pass when doubled), always in the same colours; the pills of a row two by two. New icon.
- Long press on a play in the analysis (Analyze Position, the review, My positions, the quiz): that play searched to full depth.
- Review: lucky rolls get a yellow horseshoe (two when very lucky), unlucky ones 💩 (two when very unlucky): 0.10 and 0.25
  from an average roll. New labels Lucky and Unlucky (the roll played, for the player who rolled it).
- New errors and New Marked: Deep dive. My positions: the tags run across the row under the board, the quiz lines beside it;
  a tap on "Played in the game" or "Last quiz answer" shows that play on the board.
- "Money" is now "unlimited" (games, sessions, labels).
- The log keeps more (1 MB) and cuts very long entries; it records each deep dive run, each deepened play, the GPU games and
  the speed test.

## 0.9.20 — 2026-11-23 (build 101)

- Sets: a position opens on the same page as a position of My positions (board, played move and its cost, last quiz
  answer, the analysis, Previous / Next through the set, Deep dive, Analyze again), with Save to My positions in the
  ⋮ menu; folders, labels, notes and Learned stay with My positions.
- Deep dive: a play followed after the run, which the analysis had only from its first, shallower pass, is now
  searched as deeply as the best play (before, it kept the shallow value). A followed play that is still shallower
  shows its depth and Deepen under the row; a long press on its line does the same.
- Quiz: after "Analyze again" the answer you gave is searched with the rest, so judging it again needs no second
  search (one that could wait behind other analysis, with the spinner never stopping). After a minute of waiting the
  card offers Stop. The log now names each card's position ID, Next, and what the engine is busy with when the quiz
  waits.

## 0.9.19 — 2026-11-22 (build 100, internal test)

- Match review in landscape: the left panel is wider, so Board, After, Save and Deep dive fit in one row; the board
  and the Played / Best boxes are a little narrower.
- Set quiz: How many (All, 5, 10, 20, or − and +). Shuffled takes that many at random; in the set's order a quiz
  carries on where the last one stopped (positions 11–20 after 1–10, then round to the start), with From 1 to start
  again. The number is remembered per set.
- Settings → My positions: Include marked positions (on). A position you mark while playing now goes through the
  automatic filing once it is analyzed, like any error: your automatic folders, the threshold or adaptive threshold,
  and Top X. One that is filed leaves New Marked and keeps its Marked label. Off: marked positions wait in New
  Marked as before (until 0.9.18 they always did, however big the error).

## 0.9.18 — 2026-11-22 (build 99, internal test)

- Sets: another app can send the move played with each position (com.boldblot.backgammonplyground.extra.PLAYED with
  action.IMPORT_SET: a string array parallel to the ID lines, "13/7 8/7", "8/5(2) 6/3(2)", "bar/22*", "6/off", ""
  when not known). The New set dialog counts them ("3 positions, 2 with the move played"); an entry that is not a
  legal play, or another number of entries, is left out without failing the set. The set's rows show the move played
  and, once analyzed, what it cost; opening a position in Analyze Position sets it as the decision; the background
  analysis searches it as deeply as the best play; the quiz shows it with the answer; Save to My positions keeps it.
  Deep dive from such a position follows it first.

## 0.9.17 — 2026-11-22 (build 98, internal test)

- Deep dive, the score: Pre-Crawford, Crawford game and Post-Crawford switches under each score range (all on): the
  scores 2-away and more, 1-away in the Crawford game, 1-away after it; turn any off to look at the others only. With
  both scores, both players 1-away (double match point) comes with Post-Crawford on for both. The 1-away steps are
  now called "1a Crawford" and "1a post".
- Deep dive: the grid of two changes always fits the width (no columns out of sight to the right).

## 0.9.16 — 2026-11-22 (build 97, internal test)

- Deep dive:
  - Your score and your opponent's score as the two changes: every combination, the Crawford game worked out from
    the score (both 1-away only as post-Crawford). Each score change has its range (From n-away to m-away, − and +),
    and with one score change a switch adds the money game.
  - The analysis used is shown at the top (engine, checker and cube depth), with Change: the same choices as Analyze
    Position. After a run every version is analyzed again.
  - The details of a version open under its row in the list (no longer under the chart): the best play and each
    followed play with its equity, loss and match winning chances (match play), the cube actions with theirs, and
    Open in analysis.
  - From My positions and the quiz the colour slots start with what was played in the game, the last quiz answer and
    the best play (the same play once).

## 0.9.15 — 2026-11-22 (build 96, internal test)

- Deep dive:
  - Also from My positions (an opened position's ⋮ → Deep dive…; it follows your answer, else the best play) and from
    the quiz (the layers button after you answer).
  - Stacks: − and + beside a checker change set how many checkers on that point move together.
  - Two changes at once (Add a second change), for example a checker and the score: every combination is analyzed
    (up to 100). The chart shows the first change for one value of the second, picked with the chips above it; Swap
    exchanges them. A grid under the chart shows both at once, each cell in the colour of the followed play that is
    best there (grey: none of them).
  - Up to four plays (or cube actions) followed at once, each in its colour: tap a coloured slot under the board to
    pick from the plays, + Add for another. Each gets its own line in the chart and its own arrows on the board; for
    cube decisions the version's No double / Double, take / Double, pass (or Take / Pass) rows are marked in the
    colours. Each slot shows its loss in the version shown. A play added after the analysis is filled in for the
    versions that do not have it yet.
  - In landscape the board is a little smaller, with the colour slots under it, and the chart gets the room.

## 0.9.14 — 2026-11-22 (build 95, internal test)

- Deep dive: one position analyzed in versions that differ in one thing, following one decision through them. Open it
  from Analyze Position (the layers button at the top, or ⋮ → Deep dive…; it follows the play selected in the list,
  or the best cube action) or from a match review (Deep dive beside Save; it follows the play or cube action made).
  - What to change: one checker (tap a checker, yours or your opponent's, then the points it may stand on, or All
    open points), several checkers (up to three, every combination), the score (one player's, from the match length
    away down to 1-away, Crawford and post-Crawford, then money) or the cube (centred, or owned at 2, 4 and 8 where
    the decision exists).
  - The versions are analyzed one by one at the engine and depths of the analysis (from a review: Settings →
    Analysis). The chart shows the loss of the followed decision in each version, 0 (best) at the top, with a red band
    where it is not best and a gap marked [!] where it cannot be played. Several checkers are ranked as bars instead.
    Tap a version to see it on the board; for one checker each point shows its loss. Open in analysis takes a version
    to Analyze Position.
  - The results are not kept unless saved: Save to set makes a set in the Match Library (all versions, those where
    the decision is not best, or the one shown), with the analyses. Leaving asks whether to save.

## 0.9.13 — 2026-11-22 (build 94, internal test)

- Sets: analysis in the background. The New set dialog has Analyze the positions (on by default): they are analyzed
  one by one at the depths of Settings → Analysis, in the background analysis slot, and the set keeps the analyses.
  The set's card and its screen show "Analyzing: 3 of 12 left"; Stop analysis ends it. A long press selects
  positions: Analyze (again, also ones already analyzed) and Save to My positions. Analyze the rest (n) does the
  ones without an analysis. Each row shows the best play or cube action and the depth, or "Not analyzed yet".
- Speed: a game won (or lost) whatever is played no longer waits for a deeper search when the gammon chances differ
  between the plays but a gammon cannot count, as at double match point (4-4 in a 5-point match a won 6-1
  bear-off took 28 s on a phone, now it is immediate). Gammons still count where they can change the score.

## 0.9.12 — 2026-11-21 (build 93, internal test)

- Sets: Match Library has Matches and Sets at the top. A set is a series of positions imported together, in order,
  for example the positions of one match. Import one with the button at the top (paste, or a text file with one
  XGID or GNU ID per line), from My positions' import of a plain list of IDs ("Make a set"), or from another app
  (action com.boldblot.backgammonplyground.action.IMPORT_SET: the IDs in EXTRA_TEXT, the name in EXTRA_TITLE, the
  players in extra.BOTTOM_PLAYER and extra.TOP_PLAYER).
  - From one match (when the positions share a match length; can be turned off): the players at the bottom and the
    top get names, and each position says who decides and the score by name.
  - A set opens like a folder, its positions numbered, with Quiz on top. A position opens in Analyze Position; its
    folder button saves it to My positions (it stays in the set too); Save all to My positions saves them all.
    The ⋮ menu changes the name and the players, or deletes the set.
  - Sets are not part of My positions: not in its folders or counts, and their quiz answers are never in the
    statistics. The set quiz goes in the set's order or shuffled; the set keeps each position's analysis and last
    answer (shown in its list), except with Quiz a friend, which keeps nothing. Learned is not offered.
- Licence: an additional term under section 7(b) of the AGPL, from this version: modified versions and works based
  on Backgammon PlyGround must show "Based on Backgammon PlyGround by Bold Blot (boldblot.com)" in their About
  screen, or where their credits are shown. In LICENSE, the README and About.

## 0.9.11 — 2026-11-20 (build 92)

- Shared images with the top moves: where the plays shown were searched at different depths (4-ply fast: 4-ply,
  3-ply, 2-ply), each depth's plays end with a line under them and the depth above it. "Analysis: …" at the foot
  stays as before.
- Obsolete analyses. Settings → Data and help → Mark all analyses obsolete: every analysis in My positions, New
  errors and New Marked gets "(obsolete)" after its label; nothing is analyzed then. The quiz analyzes an obsolete
  position again the next time it shows it, at the quiz standard (also with Analyze again what is below the
  standard off); analyzing it again from its screen clears it too. The mark goes with an error added to My
  positions. Analyses read from XG or GNU files are never marked. After an update that changes the searches, the
  app marks them all by itself, once.

## 0.9.10 — 2026-11-19 (build 91, internal test)

- Played-out games only for close decisions: a decision the rule settles as clear (no games played) is now labelled
  with the depth it got (3-ply), in the analysis and the log, not the played-out depth that was asked for.
- Settings → Quiz → Analysis in the quiz → Own quiz standard (off by default): checker and cube depths for money
  and match play for the quiz alone. With Analyze again what is below the standard, the quiz analyzes again the
  positions below them, at them; a quiz position without analysis is analyzed at them too. Games, Analyze
  Position and My positions keep Settings → Analysis. Nothing else changes until you turn it on.

## 0.9.9 — 2026-11-19 (build 90)

- My positions, the lists (folders, All positions, No folder, New errors, New Marked, Learned) made alike:
  - One row: the board (the same size everywhere: 120 dp wide in portrait, 160 dp in landscape), the play with its
    error, three lines (match; score and cube; date), then the note, labels and quiz lines. In New errors the
    player who decides is at the bottom with the dice, as in My positions.
  - The row's buttons sit in its bottom right corner at a fixed size. Folder rows get a Delete button. Deleting one
    row asks nothing and offers Undo for a few seconds.
  - Every title shows the count. A folder has Quiz and Delete all (what the list shows, with the filter).
  - Learned has the sort order and the filter; its explanation is behind the help button.
  - The filter is kept between visits (one for all folders, one for Learned), like New errors'.
  - Selecting (a long press, now in Learned too) keeps the layout: the bottom bar or the side column shows how many
    are selected, All / None, the list's actions for the selection (Add to library, Put back, Remove from folder,
    Delete) and Done.
  - A position opened from a folder or Learned has Previous / Next through the list as filtered and sorted.
  - The same empty-list line and loading spinner everywhere; Learned has the same margins as the others.

## 0.9.8 — 2026-11-19 (build 89, internal test)

- My positions: the lists (a folder, All positions, No folder, New errors, New Marked, Learned) share one layout.
  Portrait: the top bar holds only the back arrow and the name; the options (sort order, filter) are a row under
  it; the actions are white buttons at the bottom (a folder: Quiz; New errors and New Marked: Add to library and
  Clear; Learned: Put all back and Delete all, which were in the ⋮ menu). Landscape: a side column with the
  options first and the actions under them, on the side set in Settings → Board for the side column. Selecting
  (a long press) still turns the top bar into the selection bar.

## 0.9.7 — 2026-11-18 (build 88, internal test)

- New errors, New Marked and Learned: the board is as tall as the row only in landscape. In portrait it is back
  to its former size (120 dp). The buttons stay at the right under the description.
- New errors and New Marked in landscape: Biggest / Newest and the filter moved into the top bar (a sort icon
  with a menu and the filter button, before Clear), so the list gets the height back. Portrait is unchanged.

## 0.9.6 — 2026-11-18 (build 87, internal test)

- Played-out games only for close decisions: the check of the gap now happens inside the games search, after its
  3-ply stage, so a decision that is not close stops there and a close one goes on into the games without
  repeating the 3-ply stage (build 86 did it twice, which made a close decision 30-40% slower than playing every
  decision out). The slider now goes down to 0.001, in steps of 0.001.
- Stop: the Stop of the end-of-game summary and of the "search is taking too long" notice now also interrupt the
  analysis of a game that is running in the background (what it had is kept, marked incomplete, or dropped when
  the summary's Stop dropped the decision). Before, they only reached the searches someone waits for.
- The app log says more about each background analysis: depth, how many plays went to the games, the gap between
  the best two plays and the settings behind it.
- Game quiz: its answers are now kept in the quiz statistics like any quiz's (right rate, answers per day,
  streak, average error, checker and cube, match and money). A "Quiz a friend" switch in its menu turns that
  off. These positions are not in My positions, so they carry no counts, folders or labels.
- New errors, New Marked and Learned: the buttons are aligned to the right and the board is as tall as the row
  (it grows wider with it). New errors and New Marked show three lines under the play: match length and
  opponent; score and cube; date.
- Analyze Position: Opposite swipe works in the reverse direction (a swipe that adds checkers removes them on the
  point across the board). The selected play in a list of plays has a much brighter fill and a border (in the
  reviews and the quiz too).

## 0.9.5 — 2026-11-18 (build 86, internal test)

- Quiz, Analyze again: if you moved on to the next question while it was still running, its result no longer
  brings the previous question back and makes the next one disappear. The position keeps its new analysis, the
  round's score is corrected, and what is on the screen stays. The quiz also writes what it analyzes and how long
  it took to the app log (Send error report), to track down a question that stays on "Analyzing".
- Settings → Quiz → Analysis in the quiz (new): "Analyze again what is below the standard" analyzes a position
  again when it comes up if its analysis is shallower than the depths of Settings → Analysis (or was stopped
  early), by the same engine, while you look at the position; the answer is judged by the new analysis. "Keep
  analyses from other programs" (on) leaves XG and GNU analyses as they are.
- Quiz statistics: "Hardest labels" replaces "Missed most": for each label how many positions carry it (in
  library) and how the quiz answers to them went; tap a label to see its positions in All positions. A tap on a
  hardest folder opens it in My positions.
- Settings → My positions: "Average error is based on" (Original error / Original error and last answer / Last
  answer only). The average feeds the Adaptive levels of New errors and the quiz. The default is the original
  error and the last answer, averaged per position, so as you answer positions well the Adaptive levels come
  down a little.
- Settings → Analysis: "Played-out games only for close decisions" with a slider: whole games are played out only
  where the second play is within that equity of the best (it was: only for errors). The other decisions stay at
  3-ply and their analysis says so.
- Chances (win, gammon, backgammon) are always shown under plays and in the cube table: the Chances button and its
  setting are gone. In a shared picture of a cube decision the chances are one line under all the rows, not under
  No double.
- My positions and the quiz summary: the "Last quiz" line ends with the error of that answer in brackets, in the
  same colour.
- Learned: Put back and Delete sit under the description and the board is 25% bigger. New errors and New Marked
  use the same rows: a board, the description, and Keep and Delete under it.
- New errors and New Marked, browsing one by one: the arrows with the count and the Keep and Delete buttons share
  one row.
- Arrows with After: the arrows start on the slot the checker left and end on the top checker of the point.
- Analyze Position: "Tap places" (and the hint) moved to the scrolling part, so the board can be bigger. In Your
  decision nothing is shown under the board: the cube decision is made with chips on the board (No double /
  Double, or Take / Pass). A new "Opposite swipe" option changes the point across the board when you swipe.
- Analyze again: in landscape the dialog uses two columns and fits without scrolling.
- Game quiz: the menu says that a game quiz saves nothing, so it can be handed to a friend.
- Exporting positions: the analysis of each position is exported with its engine and level, also for positions
  saved from a game.
- A marked decision that is already in My positions (filed by a rule) no longer shows in New Marked.
- Settings → Data and help → Debug: an "Analysis indicator" (off) shows a spinning wheel in the top left corner
  for each call into the engine (the computer's decisions, analyses you wait for, background work), with the
  number of decisions in the analysis queue inside.

## 0.9.4 — 2026-11-17 (build 85)

- Review, Blunders, My positions and the quiz result: the three view chips (Arrows, Board, After) are now two
  buttons that name what a tap shows: Arrows / Board, and Before / After, which work together (the move's arrows
  can be shown on the position after it too). Beside them a Chances button turns win, gammon and backgammon
  chances on and off in every list of plays and in the cube table (Settings → Display, "Chances under plays and
  cube actions"; on by default). It replaces the quiz's own Chances chip from build 84.
- Statistics: a Quiz chip in the top right switches to the quiz statistics and then reads Games. The chart icon in
  the quiz menu opens the Statistics screen on the quiz.
- Shared pictures with chances: the highlight of the play covers its chances line, the equity is centred in the
  highlight, and the rows have more room.
- Game quiz: an Analyze match button in the match's block analyzes every decision of the match, the opponent's too
  (engine and depths as asked); it also works for a match that was never analyzed.

## 0.9.3 — 2026-11-17 (build 84, internal test)

- Quiz statistics (new): a chart icon in the quiz menu opens them. Right rate for the last 7 days, 30 days or all
  time, streak of days with a quiz, average equity lost, checker plays against cube decisions, match against money,
  a chart of the right rate and the answers per day, the hardest folders and the positions missed most (tap to
  open). The answers are kept from this build on, so the history starts now. Game quizzes and Quiz a friend are
  not counted.
- Quiz result: a Chances chip shows win, gammon and backgammon chances for each play in the list (Settings →
  Display, "Chances in the quiz's result", keeps the choice).
- Shared pictures of a position with its analysis print the chances under each play or cube action (Settings →
  Display, "Chances in shared pictures", on by default).
- Game quiz: the Folder button is back; it saves the position to My positions (in the folders you tick) with what
  was played in the game.
- Game quiz: if the opponent's moves in the match were never reviewed, the menu says so and offers "Review the
  opponent's moves" (at the depths of Settings → Analysis), so their decisions can be asked.

## 0.9.2 — 2026-11-16 (build 83, internal test)

- Game quiz: "Quiz this match" is also in a match's summary (Match Library and review) and in the summary at the
  end of a match, once its analysis is finished.

## 0.9.1 — 2026-11-16 (build 82, internal test)

- Match play, checker plays at 2-ply to 4-ply (and the plies before the played-out games): each position after a
  play is now valued with the cube inside the search. Both sides may double at every turn of the tree, and the
  match cube formula is applied at each leaf with the cube as it is there; before, the search averaged cubeless
  chances and applied the formula once. On our test decisions with rolled-out answers the loss per decision fell
  by about a third at 3-ply and 4-ply, all of it with a centred cube. About a quarter slower. Money games are
  unchanged.
- Game quiz (new): a quiz on the decisions of a saved match. Choose what to stop at (close decisions, where the
  two best are within an error, a blunder or your own value; errors made in the game, at least an error, a
  blunder or your own value; any decision), whose decisions (both players, mine, the opponent's), cube decisions
  or not, how many, which stay when the match has more (biggest errors, first, last, random) and the order (as in
  the game, random). The opponent's decisions are shown at the bottom in their colour, at the bottom in my
  colour, or at the top as in the game. Nothing is saved. Open it from a match's menu in the Match Library
  ("Quiz this match"), from the review's ⋮ menu, or from the quiz menu ("From a match…").
- Quiz: "Quiz a friend" in the quiz menu. The answers are judged and counted for the round, and nothing is
  written to the positions: no right or missed counts, last answers, trends or moves to Learned.
- Quiz: leaving a quiz under way (the system's back or the arrow) asks first.
- Quiz: after "Analyze again", a position whose saved answer the new analysis calls an error says so and asks
  whether to keep it, change it to the best answer or clear it (a saved answer decides Right and Wrong).
- Match Library: a filter (won or lost, matches or money games, match length, my PR grade, opponent, favourites,
  analyzed or not, when played) and an order (newest, oldest, my PR, the opponent's PR, rating after the match,
  rating change). Both are remembered, and the game quiz's match list uses them.
- Match Library: "Favourite" in a match's menu puts a star on it.
- My positions: a folder can be ordered by quiz balance, lowest or highest first (positions never answered last).
- Analyze Position: the rings on the checkers that can move sit on the top player's checkers when the top
  player is on roll.

## 0.9.0 — 2026-11-15 (build 81)

- Licence: Backgammon PlyGround is now free software under the GNU Affero General Public License, version 3 or
  later (releases up to 0.8.17 were under the GNU General Public License, version 3 or later). The GNU Backgammon
  code it includes stays under the GNU GPL.
- My positions: the play set as "Played in the game" or as "My answer" is searched as deeply as the best plays,
  as in Analyze Position. Setting a play the analysis had not searched that deeply analyzes the position again,
  and Analyze again keeps both plays. The play is selected, with its arrows in its error level's colour.
- My positions: the cube answer of the player on roll is the whole decision, No double, Double/take or
  Double/pass, as in Analyze Position and the quiz; its error adds the error of the answer expected. Answers set
  before as "Double" are kept.
- My positions: a shared picture with the analysis marks what was played in the game ("played") and my answer
  ("my answer"), each tinted and tagged with its error level.

## 0.8.17 — 2026-11-15 (build 80, internal test)

- Analyze Position: "Your decision" beside "Set up". With dice, play the roll on the board as in a game (taps and
  drags), for whichever side is on roll; Undo and Clear are beside the play. Without dice, choose the cube
  decision. Analyze always includes your play, searched as deeply as the best plays (as the analysis of a game
  does with the play made), and marks it in the results with its error. A play entered after an analysis is
  shown at once, or analyzed again if the analysis had not searched it deeply enough.
- Analyze Position: a cube decision is either "On roll decides" (No double, Double/take or Double/pass: the whole
  decision, with the error of the answer chosen added to the doubler's) or "Double offered" (the player on roll
  has doubled; the other player takes or passes). An XGID with a double on offer opens as "Double offered", and
  Copy XGID keeps the double.
- Shared pictures with the analysis: the decision made (yours, the game's, or the one entered in Analyze
  Position) is tinted in its error level's colour and tagged with it ("decision · Blunder"). The footer names
  PureTD's network (PureTD 5L or PureTD 4L) and boldblot.com.
- Match Library: several match files (.xg and .mat) can be picked at once. When the matches share a player, one
  dialog asks which player you are for all of them; otherwise each file has its own. Files that cannot be read
  are listed, and the rest are imported.
- An XGID or GNU ID shared to PlyGround as text (selected on a web page, for example, then Share) opens Analyze
  Position with that position set up. Text with several positions still goes to My positions.
- Other apps can open Analyze Position with a position (an XGID).
- Match play cube decisions: after the Crawford game, when doubling costs nothing (any win already gives the
  opponent the match), the played-out games' noise could list No double ahead of Double/take; it is now always
  just behind it.

## 0.8.16 — 2026-11-14 (build 79)

- Match play with PureTD: a take that leaves the taker a redouble at no risk was valued far too low.
  At 6-away against 2-away, for example, once the cube is on 2 any loss costs the trailer the match,
  so the trailer redoubles at once; the cube formula valued the take as if the trailer kept the
  cube on 2, about 0.2 too low, and called takes passes. With the played-out games depths (3/36/7
  and the others) every play they valued could show -1.000. The take is now valued at the redoubled
  cube. This also corrects 1-ply cube decisions at such scores and the values the deeper searches
  end on.
- Match play with PureTD now uses the Kazaross XG2 match equity table, as eXtreme Gammon and the
  GNU Backgammon engine do, in place of the app's own table (the two were within 0.4%). Match
  equities and errors of new analyses change slightly. Past 25-away, where Kazaross XG2 ends, the
  table is carried on from its entries.
- Move list: plays searched more deeply are listed first, and a line ("Only 3-ply below this
  line") now marks where the plays searched less deeply start, as values on either side of it are
  not on the same scale.

## 0.8.15 — 2026-11-14 (build 78)

- Match Library: .xg files with a roll the player resigned after (no play made) failed to import
  with "the move …: 1/1 1/1 1/1 1/1 is not legal". Such rolls are now read as resigned.
- .xg import is more forgiving: a game that cannot be replayed (for example one whose position was
  edited in eXtreme Gammon part-way through) is left out, and the rest of the match is imported;
  the message after the import names the games left out.
- Review of a match: Analyze again and Restore original analysis (for .xg imports, once analyzed
  again) are in a ⋮ menu at the top. The notice about the .xg file's analysis and the message after
  analyzing again or restoring are gone.
- New installations start with PureTD's Compact 4L network, and match play analyzed with short
  played-out games: checker 3/36/7, cube 3/44/7. Existing installations keep their settings.

## 0.8.14 — 2026-11-14 (build 77, internal test)

- Match Library: an .xg file with a checker borne off by a larger die than it needed (a 6 from the
  5-point) failed to import with "a roll of … without a move". Such plays are now read correctly.

## 0.8.13 — 2026-11-14 (build 76, internal test)

- Quiz result: the verdict chip (Right, Neutral, Wrong) is back in the top row, beside Share, Folder,
  Delete and Next; the buttons sit a little closer so it fits in landscape too. The trend chip
  stays in the row with Learned and Favourite.
- Quiz trend: the first quiz answer to a position is compared with the play made in the match or
  game, so it gets Improved, Same, Worse or Well done too. Positions set up by hand still get a
  trend from their second answer.

## 0.8.12 — 2026-11-14 (build 75, internal test)

- Quiz result: the verdict is now a coloured chip, Right (green), Neutral (yellow) or Wrong (red;
  was "Not this time"), followed by the quiz trend chip, Learned and Favourite. The chips wrap onto
  a new line when space is short, so the trend shows in landscape too and never pushes the Next
  button aside. Neutral answers are marked in yellow in the lists too.
- Quiz trend: a new label, Well done, for an answer that is right and as good as the last one;
  Same is now for an equal answer that is neutral or wrong.
- Quiz trend: a position asked again in the same session (Repeat until all are right, Repeat,
  Another) is compared with the answer just given, not with the one from before the quiz, so a
  worse second try now says Worse.
- Quiz trend: when the last answer was a play outside the analysis's candidates, the engine now
  values it, so the trend is no longer left out.
- The lists after the quiz (Positions in this quiz, Learned) show each position's trend label.

## 0.8.11 — 2026-11-14 (build 74, internal test)

- Quiz: a neutral answer. An answer that is not right but stays within the neutral level counts
  neither as right nor as missed, so the position's balance stays as it is; it never moves a
  position to Learned and does not come back with "Repeat until all are right". By default an
  error is neutral and only a blunder is missed. Settings → Quiz, "A neutral answer is": Not an
  error, Not a blunder, Fixed level or Adaptive, also under a training plan. With the neutral level
  at or below the level for a right answer, no answer is neutral. Positions count their neutral
  answers, and the Filter menus have "Neutral".
- Settings → Quiz, "A right answer is": the choices now run from the strictest to the most lax
  (Best play only, Not an error, Fixed level, Adaptive). Adaptive starts at 20% of the library's
  average error for a right answer and 50% for a neutral one (a share you had already set stays),
  and the sliders go down to 10%.
- Quiz: each answer is compared with your last answer to the same position. The position gets the
  label Improved, Same or Worse (group "Quiz trend", in green, grey and red), shown beside the
  verdict and with the position's labels; the Filter menus can pick positions by it.
- Match Library: eXtreme Gammon's .xg files can be imported directly, from the import button or by
  opening the file with PlyGround. The match comes with the analysis in the file, named in the
  analysis ("eXtreme Gammon 3-ply", "eXtreme Gammon XG Roller++", "from the .xg file"); decisions
  the file has no analysis for are analyzed in the background. After Analyze again, "Restore
  original" in the review puts the file's analysis back.

## 0.8.10 — 2026-11-12 (build 73, internal test)

- Matches with PureTD: new, experimental analysis depths that end in short played-out games, named
  X/YY/Z: X-ply first, then YY games of Z turns each. Checker play: 3/36/7, 3/108/7, 3/144/7 and
  3/288/7 (the games are played for the best 3 to 5 plays, on the same dice), and "4-ply, fast"
  (2-ply and 3-ply narrow the plays before 4-ply). Cube decisions: 3/44/7, 3/48/11 and 3/288/11
  (played out when 3-ply leaves the decision closer than 0.1). In each game both sides play 1-ply
  moves by match-winning chance and handle the cube; the luck of every roll is taken off the result,
  which is why so few games are enough. The same position always gives the same values. On
  406 cube decisions and 186 checker plays that XG rolled out, the equity lost per
  decision fell from 0.0029 (4-ply) to 0.0015 (3/44/7, about the same time) and
  0.0009 (3/288/11); for checker plays from 0.0051 (4-ply) to 0.0030 (3/144/7).
  Timed on a PC only so far.
- Settings → Analysis now has separate depths for money games (as before) and for match play (the
  plies, plus the new depths). Match play starts with your money settings.
- A search you wait for now shows a progress bar that says what it is doing ("3-ply on 16 plays",
  "Played-out games: 96 of 144"). Past a time you set (5, 10, 15 or 30 s, or any number of seconds;
  15 s for an analysis, 5 s during play) it offers to keep waiting, to stop, or to stop and open
  the settings. It never stops by itself. A stopped search shows what it has, marked "incomplete":
  the games played so far, or the last ply that finished. Leaving the screen stops it too.
- Settings → Analysis, "Played-out games only for errors" (on): when whole games are analyzed
  (during play, in the background, Analyze again), games are played out only for the checker plays
  that 3-ply calls an error. An analysis of one position always plays them out.
- Settings → Analysis, "± beside cube decisions from played-out games" (off): a small ± under the
  cube table opens the standard error of the games.
- New opponent "New Best (experimental)": in matches with PureTD it plays 3/36/7 and doubles by
  3/44/7; in money games and with the other engines it plays as PR <1.
- Intuition training and autofinish can use 3/36/7 (and Intuition 3/144/7) in matches; in money
  games they use 3-ply.
- Speed test: also times the new depths and recommends match settings: the deepest whose average
  stays within half the time an analysis may take before it offers to stop.

## 0.8.9 — 2026-11-09 (build 72)

- PureTD, matches: inside its search, each side now picks its moves by its match-winning chance at
  the score, not by money equity (where gammons always count double). In a Crawford game, for
  example, the leader no longer plays for gammons that are worth nothing and leaves fewer shots.
  Errors fell by about 10% on 6,692 rolled-out decisions from 5-point matches (by almost a quarter
  once the cube is dead). Money games are unchanged.
- Training: when the mistake shown is a missed double, the dice are rolled only after Continue (or
  Try again), so no move can be started under the card. The mark button now works while a mistake
  is shown: it marks the decision the card is about.
- Speed in endgames, on the computer's turn: its own cube analysis stops at 2-ply when that settles
  the decision by a wide margin (as the background analysis does since 0.8.8); its roll is shown
  before its move is worked out; Grandmaster's search is no longer done a second time for the
  analysis of its move; and once both sides are bearing off with a checker off each, checker plays
  are not searched deeper than 1-ply, where PureTD's bear-off table is already exact.
- Import: .mat files with "Cannot Move" after a roll, or BackgammonGalaxy's "Losses 1 point" on a
  game's last line, now import (one such line used to fail the whole file with "Unreadable move").
- Error report: the attached file now starts with all your settings (your name left out). "Send
  error report" is also in About.

## 0.8.8 — 2026-11-08 (build 71)

- Analysis: the background analysis no longer lags behind at the end of a game. A cube decision that
  a 2-ply search settles by a wide margin (about 0.3 or more between the two options) is not
  searched to the full cube depth; its analysis then says 2-ply. "Analyze again" always uses the
  depth you pick. The log now records the time of each background analysis.
- Game: a tap on the bear-off tray now bears off as many checkers as possible (the best by 1-ply
  when several plays take the same number), as Max Bearoff does.
- Game: making a point is now a plain tap on an empty point or an opponent's blot (the long press
  is gone); a tap on your own blot or point moves that checker as before. It keeps the moves
  already made, adds only the checkers that make the point (two, with a double) and leaves the
  other checkers where they are.
- Settings → Data: "Me first in .mat files" is now on by default (your choice stays if you set it).

## 0.8.7 — 2026-11-07 (build 70, internal test)

- PureTD: the new networks of November 2026 (a small gain over the earlier ones in 80,000 games of
  self-play), and a second, compact network pair: Settings → Advanced engine settings, "PureTD
  network", Wide 5L (the default, strongest) or Compact 4L (about 1.9 times faster, but weaker in
  full games). The network in use is named in each analysis ("PureTD 4L"). Analyses made with the
  earlier network may differ slightly from a new analysis of the same position.
- Money games: checker plays are now scored with the cubeful network (the cube is part of the choice)
  for the computer's moves, hints and analysis. Settings → Advanced engine settings, "Cubeful checker
  play (money games)" turns it off (about 25% slower when on). Matches are unchanged.
- Library: a match that is being analyzed after an import shows a progress bar on its tile.
- Game: a tap on the bear-off tray sets up a play that bears off two checkers (the best by 1-ply
  when several do; the most there is when two is not possible).
- Game: a long press on a point sets up a play that makes that point (replaced by a tap in 0.8.8).
- Settings → Data: "Me first in .mat files" writes you as Player 1 (left column) when exporting, and
  preselects the first player as you when importing.

## 0.8.6 — 2026-11-06 (build 69)

- Landscape game screen: Max Bearoff (without its icon here) and Keep rolling now share one row.
- My positions: the cog is gone from the top bar. The shortcut to Settings → My positions is now
  in the ⋮ menu of a position (open a folder, pick a position).

## 0.8.5 — 2026-11-06 (build 68, internal test)

- Landscape game screen: the side panel no longer needs scrolling. Resign takes Keep rolling's
  place beside Hint, the back and forward arrows sit at the end of that row (under the blot), and
  Max Bearoff and Keep rolling share the row below.
- Game: the "Back to game" button on the board is wider, so its text is no longer cut.
- Game: with "Match score as away" on (Settings → Display), the players' scores read 2-away,
  3-away during play too.
- My positions: a cog in the top bar opens Settings → My positions.
- Settings → My positions: the duplicate "Method" heading in New errors is gone.

## 0.8.4 — 2026-11-06 (build 67, internal test)

- Fixed a crash in 0.8.3: starting a match closed the app whenever the Match Library held fewer
  games than its limit (the limit check counted a negative number of games to delete).

## 0.8.3 — 2026-11-06 (build 66, internal test)

- Game: before your roll, the Undo and Done chips become Roll and Double (the buttons that are
  on the board), so the chips stay in one place.
- Game: the blot (mark) chip is lit in negative colours when it is on.
- Game: back and forward arrows left of the chips step through the positions of your earlier
  turns in the game, with their dice and cube. The arrows keep their place, and the position you
  look at has a "Back to game" chip (and button on the board) in place of the usual chips. The
  blot marks that position, or takes its mark off, and the marked position goes to New Marked.
  Settings → Display, at the top, turns the arrows off.
- Settings → Display: "Match score as away" shows 2-away, 3-away instead of the score and the
  length of the match in My positions, the quiz and shared pictures.
- Settings: Quiz and My positions are two pages now. New errors, with the training plan, is at
  the top of My positions.
- Quiz: the summary lists the positions that went to Learned in the round, under "Learned"; tap
  one to put it back in My positions.
- Putting a position back from Learned (in Learned, on the position, or in the quiz) asks
  whether to reset its right, missed and balance counters.
- Quiz: after an answer, Played and Best are the same boxes as in the match review, and tapping
  one shows that play on the board and in the list.
- Quiz: when you lower the Learned balance (Settings → Quiz), you are asked whether to go through
  My positions now and move the positions at the new balance to Learned.
- Quiz menu: 10, 20, 30 or All questions, 10 first.
- My positions: the average error of the saved positions is shown under the buttons.
- Match Library: it keeps at most 100 games by default (Settings → Data and help: any number;
  0 is no limit, with a warning for 0 and for more than 1000). The oldest game is deleted when a
  new one is saved. The Library shows how many games it holds, with a cog to the setting. Positions
  you saved from a deleted match stay.
- Every saved position has an ID tag such as #AB012, the first tag shown. My positions and the
  quiz filter has an "ID#" part to show a position by its ID.
- New errors and New Marked: Keep and Delete are chips, midway between the Played / Best boxes and
  the arrows row (portrait), or between the arrows row and the edge of the screen (landscape).
- Three new labels for a blunder: Missed hit, Missed point and Missed running, when the best play
  hit, made a point or moved a checker out of the opponent's home board, you did not, and no
  play without it was acceptable. Positions saved before this version don't get them.

## 0.8.2 — 2026-11-06 (build 65)

- Played and Best in review: always two boxes side by side, so the board and buttons no longer
  jump. Their small labels sit on a line above each box, and long moves shrink a little before
  they are cut.
- Review: Next mistake is now Next, with a Previous beside it. Both stop at your mistakes (and
  marked positions); the arrows step through every decision.
- New errors and New Marked: cube errors, and errors without analysis, show Played and Best too.
- New errors: Keep and Delete replace "Keep, next". Keep files the error into My positions the way
  the automatic methods do (Settings → Sort into: no folder, or the Checker and Cube folders) and
  shows the next one; Delete removes it.
- My positions: the New Marked and Learned buttons stay on one line (Marked, Learned). A ? button
  shows or hides the help text.
- Folders in My positions have a sort button: Newest first, or Biggest first (the error you made in
  the game; positions without one come last).

## 0.8.1 — 2026-11-05 (build 64, internal test)

- Winning chances bar: fixed. It always worked out the chances as if you were on roll, so during
  the computer's turn it was wrong (it could call you the favourite when the computer was doubling
  in a bearoff it was winning). It now evaluates whoever is on roll and, once the dice are down,
  the best play of that roll, so it matches the review.
- Marked positions: a blot chip next to Undo and Done marks your next decision (roll or double,
  take or pass, or a move).
  - The game and match summary has "Review marked" next to Review, showing only the marked
    positions: that game's, or the whole match's at its end.
  - Review has a Marked chip, on when you open it from the summary. With All, every decision
    stays listed and Next mistake also stops at marked ones. With Mine or My mistakes, or on its
    own, only marked positions are listed. Opening a finished match later from the Match Library
    has no Marked chip.
  - My positions has a New Marked button, between New errors and Learned. Marked positions wait
    there instead of in New errors, even when they weren't errors, and are not filed
    automatically. Saved from there or from the review, they keep a Marked label.
- Training plan (Settings → My positions): Error (0.02+), Blunder (0.08+) or Big blunder (0.12+)
  set both the level for My positions and what the quiz accepts. Custom, the default, keeps your
  settings and sets them separately.
- Quiz: a right answer can now also be a Fixed level, or Adaptive: a share of My positions'
  average error, never below 0.02.
- Favourites: a star on a saved position, and on the quiz card after answering, puts it in a
  Favourites folder. A favourite does not move to Learned.
- Quiz: a Learned chip on the card after answering, Finish is a chip, and the results show a green
  check or a red X on each position.
- Double match point: a DMP sign stands on the bar instead of the cube, like the Crawford sign
  (the same setting turns both off).
- Played and Best chips in review: moves are no longer cut short ("Doubl…"). When they don't fit
  side by side, the chips stack.

## 0.8.0 — 2026-11-03 (build 63)

- The first closed-test (alpha) release since 0.7.10: everything from 0.7.11 to 0.7.17 below.
  The app is the same as 0.7.17; only the version number changed.

## 0.7.17 — 2026-11-03 (build 62, internal test)

- Quiz: the chip back from the answered cards is now "Back to Quiz", so it fits.
- A folder's Quiz button (top right) is a chip in negative colours, like Undo and Done.

## 0.7.16 — 2026-11-03 (build 61, internal test)

- Checkers: two new styles, flat with a pattern of their own on every checker. Catalin has soft
  forking veins in a deeper shade of the checker's colour (tan on white and ivory), like old
  catalin checkers; Swirl has smoky folds, like swirled resin. Catalin replaces Marble: if you
  had Marble or Domed, you now have Catalin.
- A saved position: a Learned chip next to Labels sends it to Learned (the chip lights up) and,
  pressed again, puts it back in My positions, in the folders it was in. It is lit on every
  position in Learned.
- My positions: the Experimental tags are gone.
- Quiz menu: "Start the quiz" is now Start, in the top bar.
- Quiz: "Back to the quiz" is a chip, in negative colours like Undo and Done.
- The ⚡ Quick quiz button is in negative colours too.
- The Labels and Folders lists, and the label filter menu, show a scroll bar when they scroll.

## 0.7.15 — 2026-11-03 (build 60, internal test)

- Move arrows: a checker that hits on its way is drawn as two arrows, cut at the hit (24/18*/13).
  One long arrow now always means no hit on the way. The computer's arrows do the same.
- Checkers: the Domed style is gone; the new Marble style (flat, with marble veins) takes its
  place, and anyone who had Domed now has Marble.
- Quick quiz: a small ⚡ button beside My positions on the main screen starts a quiz right
  away: all positions, 10 of them, in random order. In the quiz menu, "Save as quick quiz" makes
  the menu's choices the quick quiz, and "Load quick quiz" brings them back. Settings → My
  positions → Quick quiz puts the button on the left or the right.
- Quiz: "Finish" in the top bar ends the quiz early and shows its summary. At the end, "Again"
  is now "Repeat" (the same cards again), and with 10 or 20 cards "Another 10" starts a new quiz
  with the same settings, using cards not yet asked since you opened the quiz.
- Quiz order: "Worst blunders" next to Random and Newest first: the biggest error in the game
  first.
- Learned: "Delete learned positions" is now "Move to Learned". A position that reaches the
  balance goes to My positions → Learned instead of being deleted: out of the quiz and the
  folder counts, and you can put it back (it returns to its folders) or delete it. Learned keeps
  the newest 50 (Settings → My positions → Quiz → "Learned keeps"). Turn "Learned" off and
  learned positions are deleted at once, as before. Saving a learned position again puts it back.
- New errors: saving an error to My positions from its own screen now takes it off New errors,
  as "Add to My positions" does.

## 0.7.14 — 2026-11-02 (build 59, internal test)

- My positions filters: the quiz balance options are now "≤ −3 … ≤ 0, 0, ≥ 0 … ≥ +3" and include
  their bound (≤ −1 takes in −1). A saved "Below 0" filter becomes "≤ 0", so it now also takes in
  a balance of 0.
- A saved position: "Analyze again" moved into ⋮ (in place of Copy XGID, which Share already
  does) and asks for the engine and depths, as in the quiz. A folder's ⋮ in My positions has
  "Analyze again" too: every position in it, one after another, with the progress and a Stop
  button at the top. It goes on if you leave the screen.
- Shared board pictures show a checker in each player's colour by the score ("● 2–1 ●").
- Undo and Done: always there during play, greyed out until you can use them. Portrait now uses
  the same chips as landscape, and they are centred in the panel. The quiz board does the same.

## 0.7.13 — 2026-11-02 (build 58, internal test)

- Winning chances bar: single wins are now in the checker colour, gammons a shade brighter and
  backgammons brighter still (light checkers get darker instead).
- Scores show a checker in each player's colour on either side ("● 3–5 ●", your score by your
  checker): in the quiz, My positions, a saved position and New errors.
- Landscape: Undo and Done are back in the side panel, as small chips in negative colours (bright
  in dark mode, dark in light mode). Undo appears once a checker has moved, Done once the move is
  complete. Settings → Board → "Undo and Done on the board" puts them on the board as in 0.7.11
  (off for everyone after this update). The quiz uses the same chips in landscape.
- Quiz: a Settings button in the title bar; changes apply when you come back. The card arrows and
  "Back to the quiz" sit under the position line, above the answer.
- New errors: the Filter shows how many errors pass it ("Filter: 12 of 40") and how many each
  option would leave.

## 0.7.12 — 2026-11-02 (build 57, internal test)

- Share everywhere a position is shown, with the same three choices: the XGID, the board picture,
  and the board with the top 5 plays (or the cube actions) with the engine and depth under them.
  New in My positions (a share icon next to ⋮, replacing the file share) and in games (next to
  ⋮). In a game the top 5 comes from an open hint; without one, PlyGround says to open Hint.
- Analyze Position: the board with the top 5 is always offered; without an analysis it analyzes
  the position first. Import moved to ⋮ → Import XGID…, so the title fits on one line.
- My positions: ⋮ → Import XGID… saves a position from an XGID or a GNU Backgammon ID, and it is
  analyzed after saving.
- Analyses name their engine everywhere, also in positions saved before 0.7.11 (taken from the
  position's analysis label). Where an older analysis did not record it: "Engine unknown". Cube
  analyses start with the engine and depth ("PureTD 4-ply · cubeless chances").
- Game: a hint no longer stops play. The dice stay, you can move and finish the turn (or roll,
  double, take or pass) with the hint open, and finishing closes it. Choosing a play in the hint
  shows its arrows on the board; a partly entered move is taken back first, and moving a checker
  clears the arrows.

## 0.7.11 — 2026-11-02 (build 56, internal test)

- Review: the computer's moves played without its analysis no longer show "No legal move." They
  get a quick 1-ply analysis while you play (kept out of the computer's PR), and in older matches
  they say "Not analyzed". Analyze again includes the computer's decisions by default when some
  were never analyzed.
- Review: a "Cube" chip on any checker play shows that turn's cube decision, no doubles included
  (analyzed on the spot when it wasn't recorded).
- Review: the played/best bar stays for cube decisions and positions not analyzed ("[n/a]"), so
  the arrows below no longer jump, and the arrows go on into the previous or next game.
- Review: errors in My positions have a folder mark; with Top X per match, an outlined one marks
  the errors that go in when the match ends.
- Cube analysis: the chances show for both players, each behind a checker in its colour (win,
  gammon, backgammon), with a chances bar; the engine and depth are named under it. Checker plays
  name the engine too ("PureTD 3-ply, pruned"), and so do shared pictures with the top plays.
- The chances bar keeps wins, gammons and backgammons apart with dark (and very light) checkers.
- The checkers beside plays and chances are drawn in your board's checker style.
- Analyze Position: Share, as in the review: the XGID, the board, or the board with the top 5.
- Game: the Max Bearoff chip (Autofinish is in the ⋮ menu): for the rest of the game, once
  contact is broken and all your checkers are home, it bears off as many checkers as possible
  each turn (1-ply picks between plays that take off the same number). These plays count in PR.
- Landscape: Undo is on the board, in the half without the dice, and Done appears next to your
  dice when the move is complete (tapping the dice ends the turn too). Settings → Board brings
  them back to the side panel.
- New errors: a minimum-error slider, from every error up to 0.500 (enormous blunders only),
  replaces "Blunders only / Errors and blunders" (it starts where that was set). Four methods:
  Manual, Fixed threshold, Adaptive (experimental: errors above a share of My positions' average
  error, 90% by default, and at least the minimum; the average shows under the slider) and Top X
  per match (checker and cube together; a money session at its end).
- New errors with the automatic methods: the button stays and holds the errors left out, the
  newest 50 by default, so any of them can still be added by hand. The end-of-game summary says
  how many errors of the match went to My positions.
- Quiz: arrows back through the cards answered this round (view only), a folder button to move
  a card to other folders, and a tap on the dice (or where they would be) goes to the next card.
- Quiz: when it ends, its positions are listed below the results, as in a folder.
- Quiz settings for cube decisions: your own as No double / Double, No double / Double / Too good,
  or the full decision; when you're doubled, take or pass, take or pass then "was the double
  right?" (both must be right), or the board turned for the doubler's full decision.
- Quiz filter: balance chips from below −3 to above +3.

## 0.7.10 — 2026-11-01 (build 55)

- Checker analysis: a game that can no longer be won (or lost), with no gammon at stake between
  the plays, stops at 1-ply: every play is worth the same, and it isn't counted as a decision. A
  pruned search takes at most 16 plays deeper (the best at 1-ply, and always the play made), so big
  doubles in an endgame no longer keep "Analyzing your move…" or the auto bear-off running for
  minutes.
- Automatic labels: positions where both players need one point (a 1-point match too) get the new
  DMP (double match point) label instead of Post-Crawford, positions already saved too.
- My positions: a play tapped in a saved position's analysis draws its arrows in the colour of its
  error level, as in the review.
- The text in the coloured error pills is centred (it sat off-centre in landscape).
- After passing the computer's double, the computer no longer works out a reply in the finished
  game (the next game logged an error at each of its moves).
- The background analysis has its own match equity table, so it can't disturb the game's.

## 0.7.9 — 2026-11-01 (build 54)

- Quick cube check (Settings → Training, with analysis during play and 3- or 4-ply cube decisions; off
  by default): a 1-ply or 2-ply check stands in for the deep one when it finds doubling a blunder, or
  the game hopeless either way, so endgames no longer wait on every roll. Doubling always gets the
  full analysis; Analyze again in the review checks any position deeper.
- Quiz result: the analysis behind the verdict is named ("Analysis: PureTD 3-ply, pruned"), and
  Analyze again redoes it with another engine or depth. The new analysis is kept on the position and
  the result follows it; if right and missed swap, the position's counts and the score do too.
- Quiz: the position's labels show under the board after you answer (Settings → My positions → Quiz
  can turn them off). The Crawford sign stands on the bar in Crawford games.
- Undo after Delete (quiz and New errors) disappears after 5 seconds.
- The match summary can delete the match (at the end of a match and in the Match Library): it leaves
  history, statistics and the Match Library, and with "Also delete its errors" (ticked) its errors
  leave New errors and the positions they made leave My positions.
- Intuition training in landscape: a long error badge wraps instead of squeezing Continue; the Try
  again buttons wrap too.
- The checkers beside the winning chances are always drawn as the board's Rimmed checkers.
- The welcome screen shows only on a new install (or after clearing the app's data), no longer after
  every update. A finished speed test is remembered: the welcome screen, Settings → Analysis and
  About say when it ran and what it recommended.

## 0.7.8 — 2026-11-01 (build 53)

- Errors in the lists are marked by tinted pills around the numbers, no more coloured dots: the
  plays and cube actions of an analysis, the review's move list (the selected decision's pill names
  it, e.g. "Error -0.023") and New errors. The played row is tinted in its error's colour and
  outlined. The error badge has the same look.
- Small checkers in the players' colours replace the dots before the winning chances and in the
  review's move list, so the red player no longer looks like a blunder.
- "Try again" in the review: a decision tried again shows the first try, the one PR counts, as the
  played move (row, PLAYED, arrows, After). The plays tried and taken back are marked "tried", the
  play made at last "final".
- "My answer" in My positions is a tag beside the play instead of a ✓.

## 0.7.7 — 2026-11-01 (build 52)

- Quiz result: tap a play in the analysis to see it on the board, with the Arrows / Board / After
  chips of the review, and share the position (XGID, board picture, board with the top 5).
- Quiz result: Delete takes the position out of My positions and all its folders, with Undo. The
  summary says how many were deleted during the quiz, and how many of them as learned.
- Cube decisions in the quiz are answered as on FlashBack cards: No double, Too good to double,
  Double, take or Double, pass. A wrong guess of the opponent's answer costs what that answer loses.
- Settings → Display → Errors in: Eq (default) or mEq, for every error in the app. The quiz summary
  gives the average error that way ("0.0124 Eq" or "12.4 mEq").
- Errors in 1-point matches show the plain equity lost everywhere, as the list of plays does, and
  the badge notes the weighting: "Error -0.026 (×1.5 in PR)". Severities and PR are unchanged.
- Filters in My positions and the quiz menu show how many positions each option would leave, e.g.
  "Race (12)", and the button how many pass: "Filter: 12 of 40".
- Quiz from a folder with a filter on: the quiz menu opens with that filter too.
- Quiz in landscape: the board takes the full height, centred, with the title beside it.
- New errors: the empty list points to Settings → My positions → New errors.

## 0.7.6 — 2026-10-31 (build 51)

- Quiz: every position counts its right and missed answers, and their balance (right minus missed).
  My positions and the position show them; a position answered before starts with its last answer.
- Filter menus of My positions and the quiz: Quiz answers (Not tried yet, Answered right, Missed)
  and Quiz balance (below 0, 0, above 0).
- Settings → My positions → Quiz: "Delete learned positions" (off by default) deletes a position
  once its balance reaches +2, +3, +4, +5 or +10 after a right answer.
- Delete all positions: Settings → My positions, and Data and help. Folders, autofilters and labels
  stay.
- The computer resigns a backgammon again when one is certain; since 0.7.3 it could offer only a
  gammon there.

## 0.7.5 — 2026-10-31 (build 50)

- New errors settings moved to Settings → My positions, above My autofilters, and say plainly that
  Manual has a New errors button and Automatic doesn't.
- Review in landscape: a thin scroll bar under the game and filter chips shows that the row scrolls.

## 0.7.4 — 2026-10-31 (build 49)

Choose how your mistakes reach My positions, make your own autofilters, enter the dice yourself, and
Intuition training waits less.

- Settings → Training → New errors: Manual (go through them with the New errors button, as before)
  or Automatic (every new error is filed at once, no button). Sort them into no folder or into the
  Checker and Cube folders, made when needed. Add to library asks the same.
- Checker blunders and Cube blunders are now called Checker and Cube (only if you hadn't renamed
  them). If one of them collected new errors, filing is set to Automatic.
- My autofilters (Settings → My positions): a folder that takes every new error matching all its
  conditions, an error level and any labels. Labels that can't both be true (Checker or Cube,
  Contact or Race…) count as either.
- Manual dice (Settings → Play): enter every roll, yours, the computer's and the opening roll, from
  two columns of dice. Such matches are left out of the statistics unless you count them.
- Intuition training: the engine starts on your decision while you think (your roll as soon as the
  dice land, your cube decision as soon as the computer has chosen its move) and works out the
  computer's reply while you read the feedback. Its own analysis depth, if you want it quicker.
- Autofinish strength: 1-ply (now the default, quickest), 2-ply or 3-ply, without noise; the pause
  after each move is 0.3 s by default.
- The side panel setting moved next to Bear off direction (Settings → Display → Board).
- A shared board picture has the match, score and roll above it, like the one with the top five.
- Arrows, Board, After and Save are chips; in landscape they sit beside the board, which keeps its
  size from one decision to the next. After is greyed out for decisions without a move.
- Back from a review to the game's summary works like the back arrow; if the summary ever
  disappears, a Show game summary button brings it back.

## 0.7.3 — 2026-10-31 (build 48)

New errors: the mistakes from your games wait in My positions until you file them or delete them.
Share a position as an XGID or a picture.

- New errors (once My blunders) moved from the Match Library to My positions, next to Quiz. Go
  through them with Delete and Keep, or long-press to delete several; Add to library asks whether to
  split them into Checker blunders and Cube blunders or put them all in All blunders, and takes them
  off the list. Folders that collect new errors by themselves (Settings → My positions) skip it.
- Share in the review and in New errors: the XGID, a picture of the board, or the board with the
  five best plays (or the cube actions) and the XGID.
- Reviews show Arrows, Board (the position alone) or After; After shows the position after the move
  picked in the list, not only the one played. Save is a labelled button.
- Match Library review: tap the open decision again to close its analysis and see the whole list.
- Settings → Display → Side panel: put the column with Undo and Done right of the board in
  landscape, next to Roll and Double.
- The computer no longer thinks before every roll in lost races: it looks deeper into resigning only
  when a quick look says it would resign.
- The ring around a stack of more than five checkers sits on its top checker.
- The CRAWFORD sign lies under the checkers, so a checker on the bar is no longer hidden.

## 0.7.2 — 2026-10-30 (build 39)

Match Library: import matches from eXtreme Gammon or GNU Backgammon and study both players'
mistakes.

Labels, filters and folders that fill themselves: My blunders and My positions sort your mistakes
by what they are, and the quiz asks the ones you pick.

Build 39 — 2026-10-30:
- Match Library (once History): import a match from a .mat file (eXtreme Gammon, GNU Backgammon or
  PlyGround), or open or share one with PlyGround. Choose which player you are and whether the
  opponent's mistakes go on your blunder list too; the match is analyzed in the background and
  left out of your statistics.
- Labels on every blunder and saved position: checker or cube, double or take side, contact, race
  or bear-off, money, match, Crawford or post-Crawford, error or blunder, opening, gammonish, whose
  mistake, and themes by rule of thumb (on the bar, hit, prime vs prime, holding game, backgame).
  Settings → My positions turns labels off and adds your own.
- My blunders: a Filter menu by labels; Clear clears only what the filter shows; the + button
  copies the blunders shown to My positions, to the folder linked to the filter, or split into
  Checker blunders and Cube blunders. A linked folder can collect new blunders by itself
  (Settings → My positions).
- My positions: categories are now folders. Checker blunders and Cube blunders are there from the
  start. Each position shows what was played in the game (set it by hand for others), its labels
  and your last quiz answer. Long-press to select several positions, then remove them from the
  folder or delete them. My positions explains which files Import reads.
- Quiz menu (Quiz… in My positions, or Quiz in a folder): folders, labels, 10, 20 or all questions,
  random or newest first; the result shows what was played in the game.
- In the Crawford game a CRAWFORD sign stands on the bar instead of the cube, in the review too
  (Settings → Display).
- Next mistake moves on to the next game of the match after a game's last mistake.
- Manual: a Manual button on the home screen and in About opens boldblot.com/plyground/manual.
- The welcome screen selects the depths in use (Put me on hold on a new install), and Continue
  keeps what is selected. A new install no longer drops to 1-ply when you just tap Continue.
- New installs show mistakes after the match by default.

## 0.7.1 — 2026-10-30 (build 38)

My positions: a library of positions you save into your own categories and quiz yourself on.

With PureTD analyzing, a second copy of the engine analyzes your game in the background while the
first one plays, so analysis no longer holds up the game.

Build 38 — 2026-10-30:
- My positions (experimental): save a position from your blunder list, a game review or Analyze
  Position into categories of your own, with a note and, if you like, your own right answer (marked
  with a ✓ in the analysis). Quiz yourself on the categories you pick: make the play or the cube
  decision, and see how it compares. Export categories as a file to share by Bluetooth, Quick Share
  or email; PlyGround imports it, and also imports a list of XGIDs.
- Analysis no longer holds up play when nothing is shown during the game ("Show mistakes after the
  match", or immediately with the practice prompt off): with PureTD analyzing it runs on a second
  copy of the engine in the background, or not at all (Settings → Training); with GNU BG or Open
  Sage it runs between games. The summary shows how many decisions are left and about how long,
  with Stop.
- Settings → Advanced engine settings: threads for the game and for the background analysis,
  analyze during play, background priority.
- Settings are grouped into Training, Analysis, Advanced engine settings, Play, Display, and Data
  and help; the game's ⋮ menu opens them during a match.
- Double and Pass ask for confirmation (Settings → Play): a bar across the board with Cancel and
  Double or Pass, and "Don't ask again".
- Hint, Keep rolling, Autofinish and Resign stay in place beside the board and grey out when they
  can't be used.
- Keep rolling: rolls for you even when you could double, until you turn it off, the cube changes
  hands or the game ends.
- Auto-roll no longer skips your cube decision when you are on the bar against a closed board.
- Bear off automatically once contact is broken (Settings → Play, off by default; not counted).
- Arrows for the computer's move: until your move, for 1 second, or off (Settings → Display).
- Winning chances meter: one bar for both sides with gammons and backgammons, in portrait too;
  numbers on request (Settings → Display). Turning it on mid-game shows it at once.
- Blunder list: blunders only, or errors and blunders (Settings → Training).
- When the computer's cube decision is analyzed at the same depth and engine it played with, it is
  worked out once instead of twice.
- About shows the Bold Blot logo.

Build 37 — 2026-10-28:
- Welcome screen, shown once on a new install or after an update, and again for each new version:
  what a ply is, and how long you want to wait for analysis during the game. Zero wait (1-ply),
  Almost zero wait (2-ply), Minimum wait (3-ply) or Put me on hold (4-ply cube decisions, 3-ply
  checker play). Without a choice, a new install analyzes at 1-ply and an update keeps your
  settings. About → Welcome screen opens it again.
- Checker play analysis: pruning is now on or off (Settings → Analysis, Analyze Position). When on,
  moves within 0.16 of the best at 1-ply are searched, and now always at least the five best: the
  filter could cut the best play when it looked more than 0.16 worse at 1-ply.
- About shows the build number.

## 0.7 — 2026-10-27 (build 36)

Three engines: GNU Backgammon and Open Sage join PureTD.
- New match → Engine: play PureTD, GNU Backgammon or Open Sage, at every PR level. The engine is
  saved with the match and shown in its name, e.g. "GNU BG PR <1".
- Settings → Analysis → Engine: the engine that analyzes your games, hints, PR, errors and luck
  (PureTD by default). Analyze again in the review and Analyze Position can use any of the three.
- Each engine uses its own networks, bear-off database, cube handling and match equity table;
  checker play goes through the same depths and move filters.
- PureTD's match play cube decisions use a cube-aware search, like its money ones: every cube
  state is followed through the tree, both sides deciding at every turn. Short races at 2-away and
  the last rolls of a match are now right; at 3-ply its cube error on FlashBack's match-score positions
  fell from 22.8 to 0.6 thousandths of a point.
- Match play: a player too good to double plays on for the gammon (the match cube model's values
  above the cash point now rise to the full win, as in money play).
- About: credits and licences for GNU Backgammon (GPL v3) and Open Sage (MPL 2.0).

Build 35 — 2026-10-27:
- Roll and Double fit between the checkers in portrait: smaller where the board is narrow, and
  kept within the four middle points, clear of the stacks on the 6- and 19-points.
- When the computer doubles: Pass sits in the computer's half beside the offered cube; Take and
  Beaver share one row in yours. The computer's faded last roll is hidden meanwhile. With the home
  board on the left, the offered cube no longer sits in your half.
- After a beaver: Play on and Raccoon on one row (the cube shows the value).

Build 34 — 2026-10-27:
- Game summaries: arrows step through the games of a match or session, in the review, in History
  and at the end of a match.
- Settings → After each game: the switch for the summary after each game now has its own section.
  When it is off, the end of a match offers to turn it back on, and the game's ⋮ menu has "Last
  game's summary".

Build 33 — 2026-10-26:
- Training mode "Show mistakes after the match" (was "after the game"): your errors and blunders
  are shown when the match ends, with "Review my mistakes"; in a money session, when you end it.
- The summary after each game can be turned off: in Settings → Training mode, or with "Don't show
  this after each game" on the summary itself. The end of a match always shows it.
- Mistake prompt: the board shows only your move, its arrows coloured as an error or a blunder;
  pick the best move in the list to see it. Settings → Training mode can show both moves' arrows.
- Opponents: PR <2 now plays at 2-ply (faster), and a new PR <1 plays at 3-ply (the former PR <2).

Build 32 — 2026-10-26:
- Eight boards to choose from, each shown with a small preview: Matt's (the grey board), Classic,
  Claude's, Walnut & ivory, Navy tournament, Red leather, Olive & cream and High contrast. Every
  board lets you choose your checker colour.
- Checker styles: Rimmed, Flat, Double ring and Domed.
- Settings → Board: "Bear off direction: Left / Right" replaces the mirrored-board switch (the same
  setting, kept as it was).
- Board designer (experimental): a colour for each part of the board and for both sides' checkers;
  save up to four designs, which appear in the board list.

Build 31 — 2026-10-26:
- Settings → Board: "Home board on the left (mirrored board)": the board, its numbers, the tray,
  dice, arrows and touch input all mirror; games and exports are unchanged.
- The end-of-game summary (PR, rating, luck, errors) for saved matches: "Summary" in a match's menu in
  History, and the Summary chip in the review (this game or the whole match).
- The computer is called by its engine and PR everywhere (History, My blunders, the game screen),
  e.g. "PureTD PR 4", as in exported files.

Build 30 — 2026-10-26:
- The engine's networks are stored at full precision (float32) instead of half precision: exactly
  PureTD's published weights. The app is about 4 MB larger.

Build 29 — 2026-10-25:
- Exported .mat files: set your own name in Settings (Exported files); the computer gets a short
  name: its engine and PR, such as "PureTD PR 4". (#1)
- The computer's own moves are no longer analyzed by default: about half the work per move, so the
  phone stays cooler. Turn it on in Settings, or use Analyze again in the review. (#2)

## 0.6 — 2026-10-25 (build 28)

First public release of Backgammon PlyGround.
