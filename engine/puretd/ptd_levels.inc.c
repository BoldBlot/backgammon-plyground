/*
 * bfs.inc.c -- the search trees built level by level (included by ptd_fast.c).
 *
 * The reference recurses: for every node 21 rolls, each roll's legal plays evaluated in a batch of its own (about 20 rows), the
 * chosen play searched on. Here a whole level is expanded at a time:
 *  - the plays of several (node, roll) groups go through the network in one batch;
 *  - the probabilities of the chosen play, already computed to choose it, are kept for the leaf (the reference evaluates them again);
 *  - nodes with the same position (a side that dances against a closed board produces the same position for most of its 21 rolls)
 *    are expanded once and their children copied.
 * The outputs are the reference's, bit for bit: every number is computed by the same operations in the same order.
 */

typedef struct {
    BoardState st;      /* position after the move (the other side to roll); a dead node keeps its parent's */
    float p[5];         /* the mover's probabilities after its play (win_probs of a finished game) */
    float q[5];         /* the raw network output for the side on roll in st (set where hasq) */
    int pts;            /* points won by the mover if its play ended the game */
    unsigned char live, hasq, pruned;   /* live: a game still going; pruned: stopped at L2, evaluated directly */
} Node;

/* Per-thread buffers of the expansion. */
#define XROWS 384           /* rows (plays) gathered before a network call; one group may have up to MAX_KIDS */
#define BDEDUP_BITS 13      /* 8192 slots (> MAX_KIDS + XROWS = 4480): cross-roll intra-batch dedup before NN eval */
#define BDEDUP_CAP (1 << BDEDUP_BITS)
#define BDEDUP_MASK (BDEDUP_CAP - 1)
typedef struct {
    BoardState kst[MAX_KIDS + XROWS];
    int kpts[MAX_KIDS + XROWS];
    float q[(MAX_KIDS + XROWS) * 5];
    BoardState live[MAX_KIDS + XROWS];
    int at[MAX_KIDS + XROWS];
    BoardState uniq[MAX_KIDS + XROWS];
    int umap[MAX_KIDS + XROWS];
    float uq[(MAX_KIDS + XROWS) * 5];
    int htab[BDEDUP_CAP];
    int hused[MAX_KIDS + XROWS];
    float pp[MAX_KIDS * 5], mv[MAX_KIDS];
    BoardState mst[MAX_KIDS];       /* cache misses */
    float mq[MAX_KIDS * 5];
    int mat[MAX_KIDS];
    unsigned char keep[MAX_KIDS + XROWS];   /* prefilter: rows for the main network */
    float pv[MAX_KIDS + XROWS], pw[MAX_KIDS + XROWS], pg[MAX_KIDS + XROWS], pl[MAX_KIDS + XROWS];
} xbuf;


static xbuf *tls_xbuf(void) {
    static _Thread_local xbuf *b;
    if (!b) {
        b = malloc(sizeof *b);
        if (b) for (int i = 0; i < BDEDUP_CAP; i++) b->htab[i] = -1;
    }
    return b;
}

static uint64_t state_hash(const BoardState *s);
typedef struct { int par, r, n, off; } xgrp;

typedef struct {
    pool p;
    const Node *par;
    Node *kid;
    const int *reps;    /* parents to expand (indices into par) */
    int nrep, per_task, need_q;
} exp_pool;

static void dead_node(Node *k, const BoardState *s) {
    memset(k, 0, sizeof *k);
    k->st = *s;
}


/* ── evaluation cache (PTDF_CACHE): position -> the network's output, shared by all threads and kept between calls ─────────────
 * Rows of the search are evaluated more than once (the same position reached by different move orders, in different candidates and
 * at different depths); a hit returns exactly what the network would, so results do not change. An entry belongs to one pair of
 * networks (cubeless net, bear-off table) and one generation (bumped when a network is loaded or freed, or by ptd_cache_clear), which
 * is how stale entries are never found. A seqlock per entry, 8 probes, overwrite when full; 2^19 entries of 64 bytes (32 MB,
 * allocated zeroed and so only paid for as it fills). */
typedef struct { uint64_t ctx; _Atomic uint32_t ver; float q[5]; unsigned char key[32]; } centry;
static centry *ctab;
static uint64_t cmask;
static _Atomic uint32_t cache_gen;
#define CACHE_BITS 19

static void cache_init(void) {
    static pthread_mutex_t mu = PTHREAD_MUTEX_INITIALIZER;
    pthread_mutex_lock(&mu);
    if (!ctab) {
        char *raw = calloc(((size_t)64 << CACHE_BITS) + 64, 1);
        if (raw) { ctab = (centry *)(((uintptr_t)raw + 63) & ~(uintptr_t)63); cmask = ((uint64_t)1 << CACHE_BITS) - 1; }
    }
    pthread_mutex_unlock(&mu);
}

void ptd_cache_clear(void) { atomic_fetch_add(&cache_gen, 1); }

static uint64_t cache_ctx(const ptd_engine *e) {
    uint64_t x = (uint64_t)(uintptr_t)e->cubeless * 0x9E3779B97F4A7C15ULL;
    x ^= ((uint64_t)(uintptr_t)e->bearoff + 0x7F4A7C15ULL) * 0xC2B2AE3D27D4EB4FULL;
    if (e->fused) x ^= 0xD6E8FEB86659FD93ULL;
    x ^= (uint64_t)atomic_load(&net_gen) * 0x165667B19E3779F9ULL ^ (uint64_t)atomic_load(&cache_gen) << 32;
    return x | 1;
}

static void cache_key(const BoardState *s, unsigned char key[32]) {
    for (int i = 0; i < NUM_POINTS; i++) key[i] = (unsigned char)s->points[i];
    key[24] = (unsigned char)s->bar[0]; key[25] = (unsigned char)s->bar[1];
    key[26] = (unsigned char)s->off[0]; key[27] = (unsigned char)s->off[1]; key[28] = (unsigned char)s->turn;
    key[29] = key[30] = key[31] = 0;
}
static uint64_t key_hash(const unsigned char key[32], uint64_t ctx) {
    uint64_t h = 1469598103934665603ULL ^ ctx;
    for (int i = 0; i < 29; i++) { h ^= key[i]; h *= 1099511628211ULL; }
    return h ^ (h >> 31);
}

static int cache_get(const unsigned char key[32], uint64_t ctx, uint64_t h, float q[5]) {
    for (int pr = 0; pr < 8; pr++) {
        centry *c = &ctab[(h + pr) & cmask];
        uint32_t v1 = atomic_load_explicit(&c->ver, memory_order_acquire);
        if (v1 & 1) continue;
        if (c->ctx != ctx || memcmp(c->key, key, 32)) continue;
        float t[5]; memcpy(t, c->q, sizeof t);
        atomic_thread_fence(memory_order_acquire);
        if (atomic_load_explicit(&c->ver, memory_order_relaxed) != v1) continue;
        memcpy(q, t, sizeof t);
        return 1;
    }
    return 0;
}

static void cache_put(const unsigned char key[32], uint64_t ctx, uint64_t h, const float q[5]) {
    int pick = -1;
    for (int pr = 0; pr < 8; pr++) {
        centry *c = &ctab[(h + pr) & cmask];
        if (c->ctx != ctx || !memcmp(c->key, key, 32)) { pick = pr; break; }   /* stale, empty (ctx 0) or the same position */
    }
    if (pick < 0) pick = (int)((h >> 40) & 7);
    centry *c = &ctab[(h + pick) & cmask];
    uint32_t v = atomic_load_explicit(&c->ver, memory_order_relaxed);
    if ((v & 1) || !atomic_compare_exchange_strong(&c->ver, &v, v + 1)) return;
    c->ctx = ctx; memcpy(c->key, key, 32); memcpy(c->q, q, 5 * sizeof(float));
    atomic_store_explicit(&c->ver, v + 2, memory_order_release);
}

/* onroll_probs through the cache. */
static void onroll_cached(const ptd_engine *e, scratch *sc, xbuf *b, const BoardState *s, int n, float *out) {
    if (!cfg.cache) { onroll_probs(e, sc, s, n, out); return; }
    if (!ctab) cache_init();
    if (!ctab) { onroll_probs(e, sc, s, n, out); return; }
    unsigned char key[32]; uint64_t hs[MAX_KIDS], ctx = cache_ctx(e); int nm = 0;
    for (int k = 0; k < n; k++) {
        cache_key(&s[k], key);
        hs[k] = key_hash(key, ctx);
        if (cache_get(key, ctx, hs[k], out + 5 * k)) continue;
        b->mst[nm] = s[k]; b->mat[nm++] = k;
    }
    if (!nm) return;
    onroll_probs(e, sc, b->mst, nm, b->mq);
    for (int j = 0; j < nm; j++) {
        int k = b->mat[j];
        memcpy(out + 5 * k, b->mq + 5 * j, 5 * sizeof(float));
        cache_key(&s[k], key);
        cache_put(key, ctx, hs[k], b->mq + 5 * j);
    }
}

/* The network of `e` on the m gathered positions b->live, each distinct one once: b->uq[5 * b->umap[j]]. The small prefilter network
 * is cheaper than the shared cache's bookkeeping is worth. */
static void eval_unique(const ptd_engine *e, scratch *sc, xbuf *b, int m, int cached) {
    int nu = 0, nused = 0;
    for (int j = 0; j < m; j++) {
        uint64_t h = state_hash(&b->live[j]);
        for (int pos = (int)(h & BDEDUP_MASK);; pos = (pos + 1) & BDEDUP_MASK) {
            int id = b->htab[pos];
            if (id < 0) { b->htab[pos] = nu; b->hused[nused++] = pos; b->uniq[nu] = b->live[j]; b->umap[j] = nu++; break; }
            if (!memcmp(&b->uniq[id], &b->live[j], sizeof(BoardState))) { b->umap[j] = id; break; }
        }
    }
    for (int i = 0; i < nused; i++) b->htab[b->hused[i]] = -1;
    for (int u0 = 0; u0 < nu; u0 += MAX_KIDS) {
        int uu = nu - u0 < MAX_KIDS ? nu - u0 : MAX_KIDS;
        if (cached) onroll_cached(e, sc, b, b->uniq + u0, uu, b->uq + 5 * u0); else onroll_probs(e, sc, b->uniq + u0, uu, b->uq + 5 * u0);
    }
}

/* Evaluates the pending groups' rows and writes their chosen children. */
static void exp_flush(const exp_pool *x, scratch *sc, xbuf *b, const xgrp *g, int ng, int total) {
    const ptd_engine *e = x->p.e;
    int m = 0, pre = e->pre != NULL;
    for (int j = 0; j < total; j++) { b->kpts[j] = 0; b->keep[j] = 1; }
    for (int gi = 0; gi < ng; gi++)
        for (int k = 0; k < g[gi].n; k++) { int j = g[gi].off + k; b->kpts[j] = game_points(&b->kst[j]); }
    if (pre) {      /* the small network on every roll with more than PRE_PLACES plays, then its best ones only */
        for (int gi = 0; gi < ng; gi++) {
            if (g[gi].n <= PRE_PLACES) continue;
            for (int k = 0; k < g[gi].n; k++) { int j = g[gi].off + k; if (!b->kpts[j]) { b->live[m] = b->kst[j]; b->at[m++] = j; b->keep[j] = 0; } }
        }
        if (m) {
            ptd_engine e2 = *e; e2.cubeless = e->pre;
            eval_unique(&e2, sc, b, m, 0);
            for (int gi = 0, i = 0; gi < ng; gi++) {
                if (g[gi].n <= PRE_PLACES) continue;
                int i0 = i, end = g[gi].off + g[gi].n, turn = x->par[g[gi].par].st.turn;
                for (; i < m && b->at[i] < end; i++) { float q[5]; invert5(b->uq + 5 * b->umap[i], q); b->pv[i] = mover_value(e, turn, q); b->pw[i] = q[0]; b->pg[i] = q[1]; b->pl[i] = q[3]; }
                pre_pick(b->pv + i0, b->pw + i0, b->pg + i0, b->pl + i0, b->at + i0, i - i0, b->keep);
            }
            m = 0;
        }
    }
    for (int gi = 0; gi < ng; gi++) {
        int n = g[gi].n;
        if (n > 0) {
            for (int k = 0; k < n; k++) { int j = g[gi].off + k; if (!b->kpts[j] && b->keep[j]) { b->live[m] = b->kst[j]; b->at[m++] = j; } }
        } else if (x->need_q) { b->live[m] = b->kst[g[gi].off]; b->at[m++] = g[gi].off; }
    }
    if (m) {
        eval_unique(e, sc, b, m, 1);
        for (int j = 0; j < m; j++) memcpy(b->q + 5 * b->at[j], b->uq + 5 * b->umap[j], 5 * sizeof(float));
    }
    for (int gi = 0; gi < ng; gi++) {
        const BoardState *s = &x->par[g[gi].par].st;
        Node *kid = &x->kid[g[gi].par * 21 + g[gi].r];
        int n = g[gi].n, off = g[gi].off;
        memset(kid, 0, sizeof *kid);
        if (n <= 0) {                       /* forced pass: the position with the turn switched */
            kid->st = b->kst[off];
            kid->live = 1;
            if (x->need_q) { memcpy(kid->q, b->q + 5 * off, 5 * sizeof(float)); kid->hasq = 1; invert5(kid->q, kid->p); }
            continue;
        }
        float *p = b->pp, *mv = b->mv;
        for (int k = 0; k < n; k++) {
            int j = off + k;
            if (b->kpts[j]) win_probs(b->kpts[j], p + 5 * k); else if (b->keep[j]) invert5(b->q + 5 * j, p + 5 * k);
        }
        int bb = 0;
        for (int k = 0; k < n; k++) {
            mv[k] = b->keep[off + k] ? mover_value(e, s->turn, p + 5 * k) : -INFINITY;
            if (mv[k] > mv[bb]) bb = k;
        }
        if (e->match_w) {
            float bv = mv[bb], be = equity5(p + 5 * bb);
            for (int k = 0; k < n; k++)
                if (mv[k] >= bv - 1e-6f && equity5(p + 5 * k) > be) { bb = k; be = equity5(p + 5 * k); }
        }
        int j = off + bb;
        kid->st = b->kst[j];
        kid->pts = b->kpts[j];
        kid->live = kid->pts == 0;
        memcpy(kid->p, p + 5 * bb, 5 * sizeof(float));
        if (!kid->pts) { memcpy(kid->q, b->q + 5 * j, 5 * sizeof(float)); kid->hasq = 1; }
    }
}

static void exp_task(pool *pp, scratch *sc, int t) {
    const exp_pool *x = (const exp_pool *)pp;
    xbuf *b = tls_xbuf();
    xgrp g[64];
    int ng = 0, total = 0, ngroups = x->nrep * 21;
    int g0 = t * x->per_task, g1 = g0 + x->per_task < ngroups ? g0 + x->per_task : ngroups;
    for (int gi = g0; gi < g1; gi++) {
        int par = x->reps[gi / 21], r = gi % 21;
        const BoardState *s = &x->par[par].st;
        int n = get_legal_plays(s, D1[r], D2[r], sc->plays, MAX_KIDS);
        int rows = n > 0 ? n : 1;
        if (ng && (total + rows > XROWS || ng == 64)) { exp_flush(x, sc, b, g, ng, total); ng = 0; total = 0; }
        g[ng].par = par; g[ng].r = r; g[ng].n = n; g[ng].off = total;
        if (n > 0) for (int k = 0; k < n; k++) b->kst[total + k] = sc->plays[k].resulting_state;
        else { b->kst[total] = *s; board_switch_turn(&b->kst[total]); }
        total += rows; ng++;
    }
    if (ng) exp_flush(x, sc, b, g, ng, total);
}

/* 64-bit hash of a position. */
static uint64_t state_hash(const BoardState *s) {
    uint64_t h = 1469598103934665603ULL;
    for (int i = 0; i < NUM_POINTS; i++) { h ^= (unsigned char)s->points[i]; h *= 1099511628211ULL; }
    h ^= (unsigned char)s->bar[0]; h *= 1099511628211ULL; h ^= (unsigned char)s->bar[1]; h *= 1099511628211ULL;
    h ^= (unsigned char)s->off[0]; h *= 1099511628211ULL; h ^= (unsigned char)s->off[1]; h *= 1099511628211ULL;
    h ^= (unsigned char)s->turn; h *= 1099511628211ULL;
    return h ^ (h >> 29);
}
static int state_eq(const BoardState *a, const BoardState *b) { return !memcmp(a, b, sizeof *a); }

/* rep[i]: the first node with the same position as node i (i itself when none); only for live nodes. Returns the count of nodes. */
static void dedup_nodes(const Node *nodes, int n, int *rep, int on) {
    int cap = 16;
    while (cap < 2 * n) cap <<= 1;
    int *tab = malloc(cap * sizeof(int));
    for (int i = 0; i < cap; i++) tab[i] = -1;
    for (int i = 0; i < n; i++) {
        rep[i] = i;
        if (!nodes[i].live || !on) continue;
        uint64_t h = state_hash(&nodes[i].st);
        for (int pos = (int)(h & (cap - 1));; pos = (pos + 1) & (cap - 1)) {
            if (tab[pos] < 0) { tab[pos] = i; break; }
            if (state_eq(&nodes[tab[pos]].st, &nodes[i].st)) { rep[i] = tab[pos]; break; }
        }
    }
    free(tab);
}

/* The children of the n nodes `par`: 21 each, in kid[i * 21 + r]. */
static void expand_level(const ptd_engine *e, const Node *par, int n, Node *kid, int need_q) {
    int *rep = malloc(n * sizeof(int)), *reps = malloc(n * sizeof(int)), nrep = 0;
    dedup_nodes(par, n, rep, cfg.dedup);
    for (int i = 0; i < n; i++) {
        if (!par[i].live) { for (int r = 0; r < 21; r++) dead_node(&kid[i * 21 + r], &par[i].st); continue; }
        if (rep[i] == i) reps[nrep++] = i;
    }
    int groups = nrep * 21, th = e->threads < 1 ? 1 : e->threads;
    int per = groups / (4 * th); if (per < 1) per = 1; if (per > 16) per = 16;
    exp_pool x = {.p = {.e = e, .fn = exp_task, .n_tasks = (groups + per - 1) / per}, .par = par, .kid = kid, .reps = reps,
                  .nrep = nrep, .per_task = per, .need_q = need_q};
    if (groups) run_pool(&x.p);
    for (int i = 0; i < n; i++)
        if (par[i].live && rep[i] != i) memcpy(&kid[i * 21], &kid[rep[i] * 21], 21 * sizeof(Node));
    free(rep); free(reps);
}

typedef struct { int idx; float score; } prune_item;
static int cmp_prune_desc(const void *a, const void *b) {
    const prune_item *x = (const prune_item *)a, *y = (const prune_item *)b;
    if (x->score > y->score) return -1;
    if (x->score < y->score) return 1;
    return x->idx - y->idx;
}

/* Selective level-3 pruning (4-ply fast): skip double x double branches and keep the top l3_keep_pct%
 * of live level-2 nodes per root ranked by branch probability weight * tactical volatility. */
static void prune_level2(const ptd_engine *e, Node **lev, int nroots, long n) {
    Node *cur = lev[2];
    if (e->skip_dd) {
        for (long i = 0; i < n; i++) {
            if (!cur[i].live || !cur[i].hasq) continue;
            int rem = (int)(i % 441), r1 = rem / 21, r2 = rem % 21;
            if (D1[r1] == D2[r1] && D1[r2] == D2[r2]) { cur[i].live = 0; cur[i].pruned = 1; }
        }
    }
    if (e->l3_keep_pct > 0 && e->l3_keep_pct < 100) {
        prune_item items[441];
        for (int rt = 0; rt < nroots; rt++) {
            int cnt = 0;
            long base = (long)rt * 441;
            for (int rem = 0; rem < 441; rem++) {
                long i = base + rem;
                if (!cur[i].live || !cur[i].hasq) continue;
                int r1 = rem / 21, r2 = rem % 21;
                float bw = roll_w(r1) * roll_w(r2);
                const Node *par = &lev[1][i / 21];
                float swing = 0.0f;
                if (par->hasq) {
                    float vc = mover_value(e, par->st.turn, cur[i].p);
                    float vp = mover_value(e, par->st.turn, par->q);
                    swing = fabsf(vc - vp);
                }
                float q0 = cur[i].q[0], unc = q0 * (1.0f - q0);
                float race = 0.0f, pips = 0.0f;
                race_and_pips(&cur[i].st, &race, &pips);
                float vol = (0.05f + swing + 0.5f * unc) * (race > 0.5f ? 0.5f : 1.0f);
                items[cnt].idx = rem; items[cnt].score = bw * vol; cnt++;
            }
            if (cnt <= 1) continue;
            qsort(items, (size_t)cnt, sizeof(prune_item), cmp_prune_desc);
            int keep = (cnt * e->l3_keep_pct + 99) / 100;
            if (keep < 1) keep = 1;
            for (int j = keep; j < cnt; j++) {
                long i = base + items[j].idx;
                cur[i].live = 0; cur[i].pruned = 1;
            }
        }
    }
}

/* The forest of `nroots` roots, `levels` levels deep: lev[k] has nroots * 21^k nodes (lev[0] the roots, live where the game goes on). */
static void build_levels(const ptd_engine *e, const BoardState *roots, int nroots, int levels, Node **lev, int need_q_last) {
    lev[0] = calloc(nroots, sizeof(Node));
    for (int i = 0; i < nroots; i++) { lev[0][i].st = roots[i]; lev[0][i].live = game_points(&roots[i]) == 0; }
    int selective_l3 = levels == 3 && (e->skip_dd || (e->l3_keep_pct > 0 && e->l3_keep_pct < 100));
    long n = nroots;
    for (int k = 1; k <= levels; k++) {
        lev[k] = malloc(n * 21 * sizeof(Node));
        expand_level(e, lev[k - 1], (int)n, lev[k], (k == levels && need_q_last) || (selective_l3 && k <= 2));
        n *= 21;
        if (e->stop && *e->stop) { for (int j = k + 1; j <= levels; j++) lev[j] = NULL; return; }
        if (selective_l3 && k == 2) prune_level2(e, lev, nroots, n);
    }
}

static void free_levels(Node **lev, int levels) { for (int k = 0; k <= levels; k++) free(lev[k]); }

/* ── ptd_post_probs ───────────────────────────────────────────────── */

static void bfs_post_probs(const ptd_engine *e, const BoardState *s, int n, int plies, float *out) {
    int levels = plies - 1;
    Node *lev[PTD_MAX_PLIES + 1] = {0};
    build_levels(e, s, n, levels, lev, 1);
    if (e->stop && *e->stop) { free_levels(lev, levels); return; }
    /* val[k]: probabilities for the mover of each node of level k, from the leaves up. */
    long cnt = n; for (int k = 0; k < levels; k++) cnt *= 21;
    float *val = malloc(cnt * 5 * sizeof(float));
    for (long i = 0; i < cnt; i++) memcpy(val + 5 * i, lev[levels][i].p, 5 * sizeof(float));
    for (int k = levels - 1; k >= 0; k--) {
        long nk = cnt / 21;
        float *up = malloc(nk * 5 * sizeof(float));
        for (long i = 0; i < nk; i++) {
            const Node *nd = &lev[k][i];
            if (k > 0 && (nd->pts || nd->pruned)) { memcpy(up + 5 * i, nd->p, 5 * sizeof(float)); continue; }      /* finished or pruned early */
            if (k == 0 && !nd->live) { win_probs(game_points(&nd->st), up + 5 * i); continue; }
            float acc[5] = {0};
            for (int r = 0; r < 21; r++)
                for (int j = 0; j < 5; j++) acc[j] += roll_w(r) * val[(i * 21 + r) * 5 + j];
            invert5(acc, up + 5 * i);
        }
        free(val); val = up; cnt = nk;
    }
    memcpy(out, val, (size_t)n * 5 * sizeof(float));
    free(val);
    free_levels(lev, levels);
}

/* ── ptd_cube_tree ────────────────────────────────────────────────── */

static void bfs_cube_tree(const ptd_engine *e, const BoardState *s, int levels, int *pts, float *leaf, BoardState *states) {
    Node *lev[PTD_MAX_PLIES + 1] = {0};
    build_levels(e, s, 1, levels, lev, 1);
    if (e->stop && *e->stop) { free_levels(lev, levels); return; }
    long n = 1;
    for (int k = 1; k <= levels; k++) {
        n *= 21;
        long off = level_offset(k);
        for (long i = 0; i < n; i++) pts[off + i] = lev[k][i].pruned ? -1 : lev[k][i].pts;
    }
    for (long i = 0; i < n; i++) {
        const Node *nd = &lev[levels][i];
        float *o = leaf + 7 * i;
        memset(o, 0, 7 * sizeof(float));
        if (!nd->live) continue;
        memcpy(o, nd->q, 5 * sizeof(float));
        race_and_pips(&nd->st, &o[5], &o[6]);
        if (states) states[i] = nd->st;
    }
    /* Pruned internal nodes: store leaf data at their first descendant leaf slot (unused since unexpanded). */
    long stride = n;
    for (int k = 1; k < levels; k++) {
        stride /= 21;
        long nk = n / stride;
        for (long i = 0; i < nk; i++) {
            const Node *nd = &lev[k][i];
            if (!nd->pruned) continue;
            long slot = i * stride;
            float *o = leaf + 7 * slot;
            memcpy(o, nd->q, 5 * sizeof(float));
            race_and_pips(&nd->st, &o[5], &o[6]);
            if (states) states[slot] = nd->st;
        }
    }
    free_levels(lev, levels);
}

/* ── ptd_cube ─────────────────────────────────────────────────────── */

typedef struct {
    pool p;
    const BoardState *st;       /* unique live leaf positions */
    float *v;                   /* 3 per position: cubeful values C, M, O */
    int jacoby, per;
} leaf_pool;

static void leaf_task(pool *pp, scratch *sc, int t) {
    leaf_pool *x = (leaf_pool *)pp;
    int total = *(int *)x->p.out;
    int b0 = t * x->per, bn = total - b0 < x->per ? total - b0 : x->per;
    float vc[BLK_MAX], vm[BLK_MAX], vo[BLK_MAX];
    for (int c0 = 0; c0 < bn; c0 += BLK_MAX) {
        int cn = bn - c0 < BLK_MAX ? bn - c0 : BLK_MAX;
        const BoardState *st = x->st + b0 + c0;
        cubeful_values(x->p.e, sc, st, cn, PTD_CENTRED, 1, vc);
        cubeful_values(x->p.e, sc, st, cn, PTD_MINE, 1, vm);
        cubeful_values(x->p.e, sc, st, cn, PTD_THEIRS, 0, vo);
        for (int j = 0; j < cn; j++) {
            float *o = x->v + 3 * (b0 + c0 + j);
            o[C] = jacoby_centred(vc[j], x->jacoby); o[M] = vm[j]; o[O] = vo[j];
        }
    }
}

static int bfs_cube(const ptd_engine *e, const BoardState *s, int plies, int owner, int jacoby, float *nd, float *dt, float probs[5]) {
    int levels = plies - 1;
    Node *lev[PTD_MAX_PLIES + 1] = {0};
    build_levels(e, s, 1, levels, lev, 1);
    if (e->stop && *e->stop) { free_levels(lev, levels); return 0; }
    long nl = 1; for (int k = 0; k < levels; k++) nl *= 21;      /* nodes of the last level */
    /* the cubeful network on the live leaves (each position once) */
    Node *leafs = lev[levels];
    int *rep = malloc(nl * sizeof(int)), *uid = malloc(nl * sizeof(int)), nu = 0;
    dedup_nodes(leafs, (int)nl, rep, cfg.dedup);
    BoardState *ust = malloc(nl * sizeof(BoardState));
    for (long i = 0; i < nl; i++) {
        uid[i] = -1;
        if (!leafs[i].live) continue;
        if (rep[i] == i) { uid[i] = nu; ust[nu++] = leafs[i].st; }
    }
    float *lv = malloc((nu ? nu : 1) * 3 * sizeof(float));
    if (nu) {
        int th = e->threads < 1 ? 1 : e->threads;
        int per = nu / (4 * th); if (per < 1) per = 1; if (per > 48) per = 48;
        leaf_pool lp = {.p = {.e = e, .fn = leaf_task, .n_tasks = (nu + per - 1) / per, .out = (float *)&nu}, .st = ust, .v = lv, .jacoby = jacoby, .per = per};
        run_pool(&lp.p);
    }
    /* values per node of the last level, then up: W[i] = cube values (3) and probabilities (5) of the player on roll there */
    float *W = malloc(nl * 8 * sizeof(float));
    for (long i = 0; i < nl; i++) {
        float *w = W + 8 * i;
        if (!leafs[i].live) { memset(w, 0, 8 * sizeof(float)); continue; }
        int u = uid[rep[i]];
        memcpy(w, lv + 3 * u, 3 * sizeof(float));
        memcpy(w + 3, leafs[i].q, 5 * sizeof(float));
    }
    /* V of a node of level k (made by a roll of the parent's mover): its values for that mover */
    long cnt = nl;
    float *V = malloc(cnt * 8 * sizeof(float));
    for (long i = 0; i < cnt; i++) {
        const Node *c = &leafs[i];
        float *v = V + 8 * i;
        if (c->pts) { won_values(c->pts, jacoby, v); win_probs(c->pts, v + 3); }
        else if (c->live) flip_values(W + 8 * i, W + 8 * i + 3, v, v + 3);
        else memset(v, 0, 8 * sizeof(float));
    }
    free(W);
    float h[3] = {0}, pr[5] = {0};
    for (int k = levels - 1; k >= 0; k--) {
        long nk = cnt / 21;
        float *Vup = k > 0 ? malloc(nk * 8 * sizeof(float)) : NULL;
        for (long i = 0; i < nk; i++) {
            float a[3] = {0}, b[5] = {0};
            for (int r = 0; r < 21; r++) {
                const float *v = V + 8 * (i * 21 + r);
                for (int j = 0; j < 3; j++) a[j] += roll_w(r) * v[j];
                for (int j = 0; j < 5; j++) b[j] += roll_w(r) * v[3 + j];
            }
            if (k == 0) { memcpy(h, a, sizeof h); memcpy(pr, b, sizeof pr); break; }
            const Node *c = &lev[k][i];
            float *v = Vup + 8 * i;
            if (c->pts) { won_values(c->pts, jacoby, v); win_probs(c->pts, v + 3); continue; }
            if (!c->live) { memset(v, 0, 8 * sizeof(float)); continue; }
            float w[3] = {collapse(a[C], 2 * a[O]), collapse(a[M], 2 * a[O]), a[O]};
            flip_values(w, b, v, v + 3);
        }
        free(V); V = Vup; cnt = nk;
    }
    free(V);
    *nd = owner == PTD_CENTRED ? h[C] : owner == PTD_MINE ? h[M] : h[O];
    *dt = owner == PTD_THEIRS ? *nd : 2 * h[O];
    if (probs) memcpy(probs, pr, sizeof pr);
    free(rep); free(uid); free(ust); free(lv);
    free_levels(lev, levels);
    return 1;
}
