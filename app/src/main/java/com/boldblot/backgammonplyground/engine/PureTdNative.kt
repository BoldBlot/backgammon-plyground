package com.boldblot.backgammonplyground.engine

import android.content.Context
import java.io.File

/**
 * JNI binding to the PureTD engine (engine/puretd: PureTD's networks and move generator, MIT
 * licence, with our own search, bear-off database and cube logic). Positions are int[29] each:
 * points[24] (positive = the side called WHITE), bar[WHITE], bar[BLACK], off[WHITE], off[BLACK],
 * turn (0 = WHITE, 1 = BLACK).
 */
object PureTdNative {
    @JvmStatic external fun nativeOpen(cubeless: String, cubeful: String, bearoffCache: String?, threads: Int): Long
    @JvmStatic external fun nativeClose(handle: Long)
    /** A second engine on [handle]'s networks (they are read-only) with its own thread count; close it first. */
    @JvmStatic external fun nativeShare(handle: Long, threads: Int): Long
    /**
     * [handle]'s searches with the arithmetic of the GPU path (no fused multiply-add) and without the small network, bit for bit: for the
     * played-out games of T-Roller and any handle whose values feed them, while the fast search is off. A handle starts with the fused arithmetic.
     */
    @JvmStatic external fun nativeSetExact(handle: Long)
    /** Fused multiply-add for [handle]'s searches ([nativeSetExact] switches it off, with the small network). */
    @JvmStatic external fun nativeSetFused(handle: Long, fused: Boolean)
    /**
     * The small prefilter network (the file at [path], loaded once per process) for [handle]'s searches, or off for null. False when the
     * file cannot be loaded (then the setting is off).
     */
    @JvmStatic external fun nativeSetSmallNet(handle: Long, path: String?): Boolean
    /** Worker threads for [handle]'s next searches. */
    @JvmStatic external fun nativeSetThreads(handle: Long, threads: Int)
    /** Abandons ([stop]) the search running on [handle], from any thread; clear it before the next search. Its results are meaningless. */
    @JvmStatic external fun nativeSetStop(handle: Long, stop: Boolean)
    /** Whether [handle] has the bear-off table (exact values once both sides are bearing off). */
    @JvmStatic external fun nativeHasBearoff(handle: Long): Boolean
    /** Probabilities for the side that just moved (turn = the other side), 5 per position. */
    @JvmStatic external fun nativePostProbs(handle: Long, states: IntArray, plies: Int, matchWeights: FloatArray?): FloatArray?
    /** Money cube decision for the side on roll: {nd, dt, 5 cubeless probabilities}. */
    /** Cubeful network values of int[29 n] positions for the three cube states: float[3 n]. */
    @JvmStatic external fun nativeCubefulViews(handle: Long, states: IntArray): FloatArray?
    @JvmStatic external fun nativeCube(handle: Long, state: IntArray, plies: Int, owner: Int, jacoby: Boolean): FloatArray?
    /**
     * The match cube search tree from [state], [levels] rolls deep (see ptd_cube_tree): the points
     * won at every node (level 1 first), then 7 floats per leaf (on-roll probabilities, race, average pips).
     */
    @JvmStatic external fun nativeCubeTree(handle: Long, state: IntArray, levels: Int, matchWeights: FloatArray?): FloatArray?
    /** [nativeCubeTree] with optional selective level-3 pruning (4-ply fast). */
    @JvmStatic external fun nativeCubeTreeSelective(handle: Long, state: IntArray, levels: Int, matchWeights: FloatArray?, skipDd: Int, l3KeepPct: Int): FloatArray?
    /** [nativeCubeTree], and in [statesOut] (int[29 x 21^levels]) the position at each live leaf (30B). */
    @JvmStatic external fun nativeCubeTreeStates(handle: Long, state: IntArray, levels: Int, matchWeights: FloatArray?, statesOut: IntArray): FloatArray?
    /**
     * One rollout turn: the side to move in [io] (int[29]) plays roll ([d1], [d2]) as inside the search (1-ply
     * best, by [matchWeights] in matches); [io] becomes the position after it. [out] gets the mover's 5
     * probabilities, race (1/0) and the average pip count. Returns the points the mover won, else 0.
     */
    @JvmStatic external fun nativePlay(handle: Long, io: IntArray, d1: Int, d2: Int, matchWeights: FloatArray?, out: FloatArray): Int
    /** Resulting positions (int[29] each) of every legal play with dice (d1, d2). */
    @JvmStatic external fun nativeLegalStates(state: IntArray, d1: Int, d2: Int): IntArray?
    /**
     * Speed test over up to [n] positions: {milliseconds per decision, decisions timed}. [kind] 0
     * checker play, 1 cube decision, 2 checker play with doubles; [within] is the checker root
     * filter (negative: every legal move). Stops after the decision that crosses [budgetMs].
     */
    @JvmStatic external fun nativeBench(handle: Long, kind: Int, plies: Int, within: Float, n: Int, threads: Int, budgetMs: Double): DoubleArray?
    /** Stops a running [nativeBench] after its current decision. */
    @JvmStatic external fun nativeBenchCancel()

    /** Loads the native library (by name on Android, or from an explicit path in host tests). */
    fun load(libraryPath: String? = null) = EngineFiles.load(libraryPath)

    /** Network files unpacked from the assets (copied once per app version). */
    fun files(context: Context): File = EngineFiles.unpack(context, "puretd")
}
