# PureTD engine

- `bg_engine.c`, `bg_engine.h`: PureTD's move generator and board encoding, copied unchanged from
  github.com/alexstrehl/puretd at the commit in `PURETD_VERSION`
  (MIT licence, `LICENSE-PureTD`).
- `ptd.c`, `ptd.h`: our network evaluation, bear-off database and search, written for the app.
- `ptd_levels.inc.c`: the search trees built level by level (included by `ptd.c`). `ptd_check.c`: host test that the
  search's speed-ups give the plain code's results bit for bit.
- Networks: `app/src/main/assets/puretd/*.ptw`, PureTD's weights at full precision (float32),
  exported from its checkpoints with `engine/tools/export_puretd.py`.

## What Bold Blot added to PureTD

PureTD comes with its networks, its move generator and its own C engine: network evaluation,
checker play up to 3-ply with a root move filter, money cube decisions up to 2-ply with its cubeful
network or a Janowski layer, and one- and two-sided bear-off tables (plies in XG numbering; PureTD
counts one less). It plays money games and 1-point matches; longer matches are planned there.

`ptd.c` is a separate implementation of the parts the app needs (PureTD's C library is not used).
What it and the app add:

- **4-ply search**, for checker play and cube decisions, spread over all cores.
- **A faster search with the same results** (0.11.9): a tiled forward pass (vector types, 8 floats with AVX, 4 on the phones;
  products added in the plain code's order), trees built level by level so that the plays of many rolls
  share one network call, repeated positions (a side that dances against a closed board, move orders that meet) expanded once,
  the chosen play's probabilities kept for the leaf, a shared cache of network outputs, batched 1-ply evaluation and
  persistent worker threads. 3-ply and 4-ply run 2 to 5 times faster on a PC; values are identical to the bit.
- **Fused multiply-add**: the searches' networks add each product with one fused instruction where the processor has it (NEON on
  the phones, AVX2 with FMA on a PC). Values move by about 1e-6; T-Roller's played-out games keep the plain arithmetic unless the fast search is on, so that they match
  the GPU path bit for bit, and fused and plain values never share cache entries.
- **A small network for the fast search** (an option, off by default; `assets/puretd/prob5_small.ptw`, layers 256, 32, 5, 59 thousand
  weights, trained by Bold Blot to rank plays like PureTD's compact 4L network; PureTD's MIT licence notice still applies to what
  it was distilled from). Inside the 2-, 3- and 4-ply searches, on a roll with more than 8 plays, it scores them all and only 8 go to
  the main network: the best by winning chance, then of the rest the best by gammon-win chance and the smallest by gammon-loss
  chance, and five by the small network's own value (match equity in a match). Approximate.
- **Cube-aware money cube search**: cube decisions at every node of the tree, both sides deciding
  at every turn, PureTD's cubeful network at the leaves, moves inside the tree picked by the
  cubeless network.
- **Match play**, all of it:
  - the Kazaross XG2 match equity table (`core/KazarossMet.kt`) and our own match Janowski
    (`core/CubeMath.kt`); checker play in matches uses them to turn the network's
    probabilities into match equity;
  - a cube-aware match cube search (`ptd_cube_tree` here, `engine/MatchCubeSearch.kt` in the
    app): the money search's approach in match-winning chance, every cube state followed through
    the tree, our match Janowski at the leaves. It took PureTD's match cube error on FlashBack's
    match-score positions from 22.8 to 0.6 thousandths of a point at 3-ply;
  - too good to double: above the cash point the match cube model's value rises to the full win,
    gammons included, so a player too good to double plays on for the gammon.

Checked against Bold Blot's GPU research implementation: network values agree within 0.0024
equity (the research code runs in fp16), and 3-ply checker play and cube decisions give the same
errors on the FlashBack test positions.
