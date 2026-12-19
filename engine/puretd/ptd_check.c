/*
 * ptd_check.c -- host test: the search with its speed-ups (tiled forward pass, trees built level by level, repeated positions
 * expanded once, evaluation cache, batched 1-ply) gives bit for bit what the plain reference code gives.
 * Usage: ptd_check <dir with prob5_wide.ptw and cubeful_wide.ptw>
 * Copyright (C) 2026 Bold Blot
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "ptd.h"

static int failures, checks;
static unsigned rng_state = 12345;
static unsigned rnd(void) { rng_state = rng_state * 1103515245u + 12345u; return rng_state >> 16; }

#define N_POS 36
static BoardState pos[N_POS];
static int dice[N_POS][2];

/* Positions from random games: every third roll of three games. */
static void make_positions(void) {
    static Play plays[MAX_PLAYS];
    int n = 0;
    for (int g = 0; g < 3 && n < N_POS; g++) {
        BoardState s;
        board_init(&s);
        for (int step = 0; step < 400 && n < N_POS && !board_is_game_over(&s); step++) {
            int d1 = rnd() % 6 + 1, d2 = rnd() % 6 + 1;
            int k = get_legal_plays(&s, d1, d2, plays, MAX_PLAYS);
            if (step % 7 == 3 && k > 0) { pos[n] = s; dice[n][0] = d1; dice[n][1] = d2; n++; }
            if (k > 0) s = plays[rnd() % k].resulting_state; else board_switch_turn(&s);
        }
    }
    for (; n < N_POS; n++) { board_init(&pos[n]); dice[n][0] = 3; dice[n][1] = 1; }
}

static void same(const char *what, int p, const void *a, const void *b, size_t n) {
    checks++;
    if (memcmp(a, b, n)) { failures++; printf("DIFFERENT: %s, position %d\n", what, p); }
}

int main(int argc, char **argv) {
    if (argc < 2) { fprintf(stderr, "usage: ptd_check <puretd asset dir>\n"); return 2; }
    char path[512], err[256];
    snprintf(path, sizeof path, "%s/prob5_wide.ptw", argv[1]);
    ptd_net *p5 = ptd_net_load(path, err, sizeof err);
    snprintf(path, sizeof path, "%s/cubeful_wide.ptw", argv[1]);
    ptd_net *cf = ptd_net_load(path, err, sizeof err);
    if (!p5 || !cf) { fprintf(stderr, "%s\n", err); return 2; }
    ptd_bearoff *bo = ptd_bearoff_open(NULL);
    static const float mw[10] = {0.5f, 0.15f, 0.05f, -0.5f, -0.2f, 0.45f, 0.2f, 0.03f, -0.55f, -0.15f};
    make_positions();
    static Play plays[MAX_PLAYS];
    for (int threads = 1; threads <= 4; threads += 3)
        for (int match = 0; match < 2; match++) {
            ptd_engine e = {.cubeless = p5, .cubeful = cf, .bearoff = bo, .threads = threads, .match_w = match ? mw : NULL};
            for (int p = 0; p < N_POS; p++) {
                int k = get_legal_plays(&pos[p], dice[p][0], dice[p][1], plays, MAX_PLAYS);
                BoardState posts[64];
                int m = k < 64 ? k : 64;
                for (int j = 0; j < m; j++) posts[j] = plays[j].resulting_state;
                float a[64 * 5], b[64 * 5];
                for (int plies = 1; plies <= (p < 3 && threads > 1 ? 3 : 2); plies++) {          /* the roller's posts, 1 to 3 plies */
                    if (m == 0) break;
                    ptd_set_fast(0); ptd_post_probs(&e, posts, m, plies, a);
                    ptd_set_fast(1); ptd_cache_clear(); ptd_post_probs(&e, posts, m, plies, b);
                    same("post_probs", p, a, b, (size_t)m * 5 * sizeof(float));
                }
                if (p < 12) {                                                      /* best move */
                    float ea, eb;
                    for (int plies = 2; plies <= 3; plies++) {
                        if (plies == 3 && (p >= 2 || threads == 1)) break;
                        ptd_set_fast(0); int ia = ptd_best_move(&e, &pos[p], dice[p][0], dice[p][1], plies, 0.16f, &ea);
                        ptd_set_fast(1); ptd_cache_clear(); int ib = ptd_best_move(&e, &pos[p], dice[p][0], dice[p][1], plies, 0.16f, &eb);
                        same("best_move index", p, &ia, &ib, sizeof ia);
                        if (ia >= 0) same("best_move equity", p, &ea, &eb, sizeof ea);
                    }
                }
                for (int levels = 1; levels <= (p < 4 && threads > 1 ? 2 : 1); levels++) {        /* the match tree */
                    long n = 21, tot = 0, last = 21;
                    for (int l = 1; l <= levels; l++) { tot += n; last = n; n *= 21; }
                    int *pa = calloc(tot, sizeof(int)), *pb = calloc(tot, sizeof(int));
                    float *la = calloc(last * 7, sizeof(float)), *lb = calloc(last * 7, sizeof(float));
                    BoardState *sa = calloc(last, sizeof(BoardState)), *sb = calloc(last, sizeof(BoardState));
                    ptd_set_fast(0); ptd_cube_tree_states(&e, &pos[p], levels, pa, la, sa);
                    ptd_set_fast(1); ptd_cache_clear(); ptd_cube_tree_states(&e, &pos[p], levels, pb, lb, sb);
                    same("tree points", p, pa, pb, tot * sizeof(int));
                    same("tree leaves", p, la, lb, last * 7 * sizeof(float));
                    for (long i = 0; i < last; i++) if (la[7 * i] != 0 || la[7 * i + 3] != 0) same("tree states", p, &sa[i], &sb[i], sizeof(BoardState));
                    free(pa); free(pb); free(la); free(lb); free(sa); free(sb);
                }
                if (!match)                                                        /* money cube */
                    for (int plies = 1; plies <= (p < 3 && threads > 1 ? 3 : 2); plies++)
                        for (int owner = 0; owner < 3; owner++) {
                            float na, da, pa[5], nb, db, pb[5];
                            ptd_set_fast(0); ptd_cube(&e, &pos[p], plies, owner, owner == 0, &na, &da, pa);
                            ptd_set_fast(1); ptd_cache_clear(); ptd_cube(&e, &pos[p], plies, owner, owner == 0, &nb, &db, pb);
                            same("cube nd", p, &na, &nb, sizeof na); same("cube dt", p, &da, &db, sizeof da); same("cube probs", p, pa, pb, sizeof pa);
                        }
            }
        }
    ptd_set_fast(1);
    printf("ptd_check: %d comparisons, %d different\n", checks, failures);
    ptd_bearoff_free(bo); ptd_net_free(p5); ptd_net_free(cf);
    return failures ? 1 : 0;
}
