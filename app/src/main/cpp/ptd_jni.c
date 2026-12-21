/*
 * JNI bridge for com.boldblot.backgammonplyground.engine.PureTdNative (engine/puretd).
 * Copyright (C) 2026 Bold Blot
 *
 * Positions travel as int[29] each: points[24] (positive = WHITE), bar[WHITE], bar[BLACK],
 * off[WHITE], off[BLACK], turn.
 */
#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>

#include "ptd.h"

#define FN(name) Java_com_boldblot_backgammonplyground_engine_PureTdNative_##name
#define STATE_INTS 29

typedef struct {
    ptd_net *cubeless, *cubeful;
    ptd_bearoff *bearoff;
    ptd_engine e;
    int shared;                 /* made by nativeShare: the networks belong to another handle */
    volatile int stop;          /* nativeSetStop: abandon this handle's running search */
} handle;

static jfloatArray cube_tree(JNIEnv *env, jlong ptr, jintArray state, jint levels, jfloatArray weights, jintArray statesOut, int skip_dd, int l3_keep_pct);

static void from_state(const BoardState *s, jint *v)
{
    for (int i = 0; i < 24; i++) v[i] = s->points[i];
    v[24] = s->bar[0]; v[25] = s->bar[1];
    v[26] = s->off[0]; v[27] = s->off[1];
    v[28] = s->turn;
}

static void to_state(const jint *v, BoardState *s)
{
    for (int i = 0; i < 24; i++) s->points[i] = v[i];
    s->bar[0] = v[24]; s->bar[1] = v[25];
    s->off[0] = v[26]; s->off[1] = v[27];
    s->turn = v[28];
}

JNIEXPORT jlong JNICALL
FN(nativeOpen)(JNIEnv *env, jclass cls, jstring cubeless, jstring cubeful, jstring bearoff, jint threads)
{
    char err[256];
    const char *a = (*env)->GetStringUTFChars(env, cubeless, NULL);
    const char *b = (*env)->GetStringUTFChars(env, cubeful, NULL);
    const char *c = bearoff ? (*env)->GetStringUTFChars(env, bearoff, NULL) : NULL;
    handle *h = calloc(1, sizeof *h);
    h->cubeless = ptd_net_load(a, err, sizeof err);
    h->cubeful = h->cubeless ? ptd_net_load(b, err, sizeof err) : NULL;
    if (h->cubeful && c) h->bearoff = ptd_bearoff_open(c);
    (*env)->ReleaseStringUTFChars(env, cubeless, a);
    (*env)->ReleaseStringUTFChars(env, cubeful, b);
    if (c) (*env)->ReleaseStringUTFChars(env, bearoff, c);
    if (!h->cubeless || !h->cubeful) {
        ptd_net_free(h->cubeless);
        free(h);
        return 0;
    }
    h->e.cubeless = h->cubeless;
    h->e.cubeful = h->cubeful;
    h->e.bearoff = h->bearoff;
    h->e.threads = threads;
    h->e.stop = &h->stop;
    h->e.fused = 1;             /* searches use the fused multiply-add where the processor has it; nativeSetExact undoes it */
    return (jlong)(intptr_t)h;
}

JNIEXPORT void JNICALL
FN(nativeClose)(JNIEnv *env, jclass cls, jlong ptr)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (!h) return;
    if (h->shared) {
        free(h);
        return;
    }
    ptd_net_free(h->cubeless);
    ptd_net_free(h->cubeful);
    ptd_bearoff_free(h->bearoff);
    free(h);
}

/*
 * A second engine on ptr's networks and bear-off database (read-only, so both can search at the
 * same time on different threads) with its own thread count. Close it before ptr.
 */
JNIEXPORT jlong JNICALL
FN(nativeShare)(JNIEnv *env, jclass cls, jlong ptr, jint threads)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (!h) return 0;
    handle *c = calloc(1, sizeof *c);
    *c = *h;
    c->shared = 1;
    c->e.threads = threads;
    c->stop = 0;
    c->e.stop = &c->stop;
    return (jlong)(intptr_t)c;
}

/* Abandons (stop) the search running on ptr, from any thread, or clears the request before the next one.
 * An abandoned search returns at once with meaningless results. */
JNIEXPORT void JNICALL
FN(nativeSetStop)(JNIEnv *env, jclass cls, jlong ptr, jboolean stop)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (h) h->stop = stop ? 1 : 0;
}

/* The handle's searches with the arithmetic of the GPU path (no fused multiply-add) and without the small network, bit for bit:
 * for the played-out games of T-Roller (and whatever feeds them) while the fast search is off. Call between searches. */
JNIEXPORT void JNICALL
FN(nativeSetExact)(JNIEnv *env, jclass cls, jlong ptr)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (!h) return;
    h->e.fused = 0;
    h->e.pre = NULL;
}

/* Fused multiply-add on or off for ptr's searches (a handle starts with it on). Call between searches. */
JNIEXPORT void JNICALL
FN(nativeSetFused)(JNIEnv *env, jclass cls, jlong ptr, jboolean fused)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (h) h->e.fused = fused ? 1 : 0;
}

/* The small prefilter network (ptd_engine.pre): loaded from path once per process, then kept; null switches it off for ptr.
 * False if the file cannot be loaded. Call between searches. */
JNIEXPORT jboolean JNICALL
FN(nativeSetSmallNet)(JNIEnv *env, jclass cls, jlong ptr, jstring path)
{
    static pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;
    static ptd_net *small;
    handle *h = (handle *)(intptr_t)ptr;
    if (!h) return JNI_FALSE;
    if (!path) { h->e.pre = NULL; return JNI_TRUE; }
    pthread_mutex_lock(&lock);
    if (!small) {
        char err[256];
        const char *p = (*env)->GetStringUTFChars(env, path, NULL);
        small = ptd_net_load(p, err, sizeof err);
        (*env)->ReleaseStringUTFChars(env, path, p);
    }
    h->e.pre = small;
    pthread_mutex_unlock(&lock);
    return small ? JNI_TRUE : JNI_FALSE;
}

/* Worker threads for ptr's next searches (call between searches, on the thread that searches). */
JNIEXPORT void JNICALL
FN(nativeSetThreads)(JNIEnv *env, jclass cls, jlong ptr, jint threads)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (h) h->e.threads = threads < 1 ? 1 : threads;
}

/* The handle's engine with this call's match weights (ptd_engine.match_w; null = money), as a copy so
 * that calls on one handle from several threads do not share them: 10 floats from
 * PureTdEngine.matchWeights, each colour's 5 weights. 0 if the weights are malformed. */
static int with_weights(JNIEnv *env, const handle *h, jfloatArray w, ptd_engine *e, float buf[10])
{
    *e = h->e;
    e->match_w = NULL;
    if (!w) return 1;
    if ((*env)->GetArrayLength(env, w) != 10) return 0;
    (*env)->GetFloatArrayRegion(env, w, 0, 10, buf);
    e->match_w = buf;
    return 1;
}

/* Whether the handle has the bear-off table (exact values once both sides are bearing off). */
JNIEXPORT jboolean JNICALL
FN(nativeHasBearoff)(JNIEnv *env, jclass cls, jlong ptr)
{
    handle *h = (handle *)(intptr_t)ptr;
    return h && h->e.bearoff ? JNI_TRUE : JNI_FALSE;
}

/* Probabilities for the player who just moved, 5 per position (see ptd_post_probs). */
JNIEXPORT jfloatArray JNICALL
FN(nativePostProbs)(JNIEnv *env, jclass cls, jlong ptr, jintArray states, jint plies, jfloatArray weights)
{
    handle *h = (handle *)(intptr_t)ptr;
    jsize len = (*env)->GetArrayLength(env, states);
    ptd_engine e;
    float w[10];
    if (!h || len % STATE_INTS || !with_weights(env, h, weights, &e, w)) return NULL;
    int n = len / STATE_INTS;
    jint *v = (*env)->GetIntArrayElements(env, states, NULL);
    BoardState *s = malloc((n ? n : 1) * sizeof *s);
    for (int k = 0; k < n; k++) to_state(v + k * STATE_INTS, &s[k]);
    (*env)->ReleaseIntArrayElements(env, states, v, JNI_ABORT);
    float *out = malloc((n ? n : 1) * 5 * sizeof(float));
    ptd_post_probs(&e, s, n, plies, out);
    jfloatArray res = (*env)->NewFloatArray(env, n * 5);
    (*env)->SetFloatArrayRegion(env, res, 0, n * 5, out);
    free(s);
    free(out);
    return res;
}

/* Money cube decision: {nd, dt, probs[5]} for the player on roll (see ptd_cube). */
JNIEXPORT jfloatArray JNICALL
FN(nativeCube)(JNIEnv *env, jclass cls, jlong ptr, jintArray state, jint plies, jint owner, jboolean jacoby)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (!h || (*env)->GetArrayLength(env, state) != STATE_INTS) return NULL;
    jint v[STATE_INTS];
    (*env)->GetIntArrayRegion(env, state, 0, STATE_INTS, v);
    BoardState s;
    to_state(v, &s);
    float out[7];
    if (ptd_cube(&h->e, &s, plies, owner, jacoby, &out[0], &out[1], out + 2) != 0) return NULL;
    jfloatArray res = (*env)->NewFloatArray(env, 7);
    (*env)->SetFloatArrayRegion(env, res, 0, 7, out);
    return res;
}

/* Cubeful values of the positions in states (int[29 n]) for the three cube states: float[3 n]. */
JNIEXPORT jfloatArray JNICALL
FN(nativeCubefulViews)(JNIEnv *env, jclass cls, jlong ptr, jintArray states)
{
    handle *h = (handle *)(intptr_t)ptr;
    jsize len = states ? (*env)->GetArrayLength(env, states) : 0;
    if (!h || len < STATE_INTS || len % STATE_INTS) return NULL;
    int n = len / STATE_INTS;
    jint *v = malloc(sizeof(jint) * (size_t)len);
    BoardState *s = malloc(sizeof(BoardState) * (size_t)n);
    float *out = malloc(sizeof(float) * 3 * (size_t)n);
    (*env)->GetIntArrayRegion(env, states, 0, len, v);
    for (int i = 0; i < n; i++) to_state(v + STATE_INTS * i, &s[i]);
    jfloatArray res = NULL;
    if (ptd_cubeful_views(&h->e, s, n, out) == 0) {
        res = (*env)->NewFloatArray(env, 3 * n);
        if (res) (*env)->SetFloatArrayRegion(env, res, 0, 3 * n, out);
    }
    free(v); free(s); free(out);
    return res;
}

/* Resulting positions of every legal play (int[29] each; empty when there is none). */
JNIEXPORT jintArray JNICALL
FN(nativeLegalStates)(JNIEnv *env, jclass cls, jintArray state, jint d1, jint d2)
{
    if ((*env)->GetArrayLength(env, state) != STATE_INTS) return NULL;
    jint v[STATE_INTS];
    (*env)->GetIntArrayRegion(env, state, 0, STATE_INTS, v);
    BoardState s;
    to_state(v, &s);
    Play *plays = malloc(4096 * sizeof *plays);
    int n = get_legal_plays(&s, d1, d2, plays, 4096);
    if (n < 0) n = 0;
    jint *out = malloc((n ? n : 1) * STATE_INTS * sizeof(jint));
    for (int k = 0; k < n; k++) {
        const BoardState *r = &plays[k].resulting_state;
        jint *o = out + k * STATE_INTS;
        for (int i = 0; i < 24; i++) o[i] = r->points[i];
        o[24] = r->bar[0]; o[25] = r->bar[1]; o[26] = r->off[0]; o[27] = r->off[1]; o[28] = r->turn;
    }
    jintArray res = (*env)->NewIntArray(env, n * STATE_INTS);
    (*env)->SetIntArrayRegion(env, res, 0, n * STATE_INTS, out);
    free(out);
    free(plays);
    return res;
}

/* Speed test: {milliseconds per decision, decisions timed} (see ptd_bench). */
JNIEXPORT jdoubleArray JNICALL
FN(nativeBench)(JNIEnv *env, jclass cls, jlong ptr, jint kind, jint plies, jfloat within, jint n, jint threads, jdouble budgetMs)
{
    handle *h = (handle *)(intptr_t)ptr;
    if (!h) return NULL;
    ptd_engine e = h->e;
    e.threads = threads;
    int done = 0;
    jdouble out[2];
    out[0] = ptd_bench(&e, kind, plies, within, n, 12345u, budgetMs, &done);
    out[1] = done;
    jdoubleArray res = (*env)->NewDoubleArray(env, 2);
    (*env)->SetDoubleArrayRegion(env, res, 0, 2, out);
    return res;
}

JNIEXPORT void JNICALL
FN(nativeBenchCancel)(JNIEnv *env, jclass cls)
{
    ptd_bench_cancel();
}

/* One rollout turn (ptd_play): io holds the position (int[29]) and gets the next one; out gets 7 floats.
 * Returns the points won by the mover if the game ended, else 0; -1 on bad arguments. */
JNIEXPORT jint JNICALL
FN(nativePlay)(JNIEnv *env, jclass cls, jlong ptr, jintArray io, jint d1, jint d2, jfloatArray weights, jfloatArray out)
{
    handle *h = (handle *)(intptr_t)ptr;
    ptd_engine e;
    float w[10], o[7];
    if (!h || (*env)->GetArrayLength(env, io) != STATE_INTS || (*env)->GetArrayLength(env, out) != 7) return -1;
    if (!with_weights(env, h, weights, &e, w)) return -1;
    jint v[STATE_INTS];
    (*env)->GetIntArrayRegion(env, io, 0, STATE_INTS, v);
    BoardState s, n;
    to_state(v, &s);
    int pts = ptd_play(&e, &s, d1, d2, &n, o);
    for (int i = 0; i < 24; i++) v[i] = n.points[i];
    v[24] = n.bar[0]; v[25] = n.bar[1]; v[26] = n.off[0]; v[27] = n.off[1]; v[28] = n.turn;
    (*env)->SetIntArrayRegion(env, io, 0, STATE_INTS, v);
    (*env)->SetFloatArrayRegion(env, out, 0, 7, o);
    return pts;
}

/* The match cube search tree (ptd_cube_tree): float[nodes + 7 * leaves], the points of every node
 * first, then the leaves' data. */
JNIEXPORT jfloatArray JNICALL
FN(nativeCubeTree)(JNIEnv *env, jclass cls, jlong ptr, jintArray state, jint levels, jfloatArray weights)
{
    return cube_tree(env, ptr, state, levels, weights, NULL, 0, 0);
}

/* nativeCubeTree with optional selective level-3 pruning (4-ply fast). */
JNIEXPORT jfloatArray JNICALL
FN(nativeCubeTreeSelective)(JNIEnv *env, jclass cls, jlong ptr, jintArray state, jint levels, jfloatArray weights, jint skipDd, jint l3KeepPct)
{
    return cube_tree(env, ptr, state, levels, weights, NULL, skipDd, l3KeepPct);
}

/* nativeCubeTree, and in statesOut (int[29 x 21^levels]) each live leaf's position (zeros elsewhere). */
JNIEXPORT jfloatArray JNICALL
FN(nativeCubeTreeStates)(JNIEnv *env, jclass cls, jlong ptr, jintArray state, jint levels, jfloatArray weights, jintArray statesOut)
{
    return cube_tree(env, ptr, state, levels, weights, statesOut, 0, 0);
}

static jfloatArray cube_tree(JNIEnv *env, jlong ptr, jintArray state, jint levels, jfloatArray weights, jintArray statesOut, int skip_dd, int l3_keep_pct)
{
    handle *h = (handle *)(intptr_t)ptr;
    ptd_engine e;
    float w[10];
    if (!h || levels < 1 || levels > PTD_MAX_PLIES - 1 || (*env)->GetArrayLength(env, state) != STATE_INTS) return NULL;
    if (!with_weights(env, h, weights, &e, w)) return NULL;
    e.skip_dd = skip_dd;
    e.l3_keep_pct = l3_keep_pct;
    jint v[STATE_INTS];
    (*env)->GetIntArrayRegion(env, state, 0, STATE_INTS, v);
    BoardState s;
    to_state(v, &s);
    long nodes = 0, leaves = 1;
    for (int k = 0; k < levels; k++) { leaves *= 21; nodes += leaves; }
    /* Zeroed: a stopped search leaves parts of the tree unfilled, which must read as "no game over, no value", not garbage. */
    int *pts = calloc((size_t)nodes, sizeof(int));
    float *leaf = calloc(7 * (size_t)leaves, sizeof(float));
    BoardState *states = NULL;
    if (statesOut) {
        if ((*env)->GetArrayLength(env, statesOut) != STATE_INTS * leaves) { free(pts); free(leaf); return NULL; }
        states = calloc((size_t)leaves, sizeof(BoardState));
    }
    ptd_cube_tree_states(&e, &s, levels, pts, leaf, states);
    if (states) {
        jint *sv = malloc(sizeof(jint) * STATE_INTS * (size_t)leaves);
        for (long i = 0; i < leaves; i++) from_state(&states[i], sv + STATE_INTS * i);
        (*env)->SetIntArrayRegion(env, statesOut, 0, (jsize)(STATE_INTS * leaves), sv);
        free(sv);
        free(states);
    }
    jfloatArray out = (*env)->NewFloatArray(env, (jsize)(nodes + 7 * leaves));
    if (out) {
        float *buf = malloc(sizeof(float) * (size_t)nodes);
        for (long i = 0; i < nodes; i++) buf[i] = (float)pts[i];
        (*env)->SetFloatArrayRegion(env, out, 0, (jsize)nodes, buf);
        (*env)->SetFloatArrayRegion(env, out, (jsize)nodes, (jsize)(7 * leaves), leaf);
        free(buf);
    }
    free(pts);
    free(leaf);
    return out;
}
