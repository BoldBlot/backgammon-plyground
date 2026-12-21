package com.boldblot.backgammonplyground.engine

import android.content.Context
import android.os.Process
import com.boldblot.backgammonplyground.core.AnalysisEngine
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.MatchEquityTable
import com.boldblot.backgammonplyground.core.PureTdNet
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.SearchMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.BuildConfig
import java.util.EnumMap
import java.util.concurrent.Executors

/** Who waits for a search: the limits differ (Settings → Analysis). */
enum class Waiting { ANALYSIS, PLAY }

/** What a call into the engine is for, for the analysis indicator (Settings → Data and Help → Debug). */
enum class ActivityKind { PLAY, ANALYSIS, BACKGROUND }

/** One call into the engine that has not returned: running, or waiting its turn on the engine thread. */
class EngineActivity(
    val id: Long, val kind: ActivityKind,
    /** What it is, for Data and help ("Deep dive: version 5 of 12"); from the caller's [EngineLabel]. */
    val what: String,
    /** Shown in Data and help as part of a [WorkItem] (with its own Stop), not on a line of its own. */
    val owned: Boolean,
    val label: EngineLabel? = null,
) {
    /** The engine searching for it once it runs (null while it waits its turn). */
    @Volatile var engine: SearchEngine? = null
}

/** The name of the engine calls made under it ([kotlinx.coroutines.withContext]), and whether a [WorkItem] stands for them. */
class EngineLabel(
    val what: String, val owned: Boolean = false,
    /** Work ahead (the quiz's look-ahead): stopped at once when someone waits for the main slot ([preempted] is then set). */
    val preemptible: Boolean = false,
    /** Someone waits for this one (like a watched search): it stops a [preemptible] search running in the main slot. */
    val preempts: Boolean = false,
) : kotlin.coroutines.AbstractCoroutineContextElement(EngineLabel) {
    /** Stopped to let a waiting search go first: its result is incomplete and should be thrown away. */
    @Volatile var preempted: Boolean = false
    companion object Key : kotlin.coroutines.CoroutineContext.Key<EngineLabel>
}

private class ActivityElement(val a: EngineActivity) : kotlin.coroutines.AbstractCoroutineContextElement(ActivityElement) {
    companion object Key : kotlin.coroutines.CoroutineContext.Key<ActivityElement>
}

/**
 * A search someone waits for, as the screen shows it: what it is doing, [done] of [total] steps (0 of 0: not
 * counted), when it started ([startedAt], elapsed real time) and after how long the notice comes up.
 */
data class SearchProgress(val id: Long, val waiting: Waiting, val what: String, val done: Int, val total: Int, val startedAt: Long, val limitMs: Long)

/**
 * Owns the engine (PureTD, one copy per network size). It is not thread-safe, so every call
 * goes through [run] (or the [analysis] / [of] views called inside it), which executes on one
 * dedicated thread, the game's slot (the deeper searches spread their own work over
 * [gameThreads] cores). PureTD loads at start.
 *
 * The background analysis has a slot of its own ([twoSlots]): a second PureTD on the same networks,
 * on its own thread ([runBackground]) with [backgroundThreads] and [backgroundLow] priority, so the
 * game never waits for it.
 */
class EngineService(private val context: Context) {

    /** Single engine thread (the C searches keep large buffers on the heap, not the stack). */
    val dispatcher: CoroutineDispatcher = Executors.newSingleThreadExecutor { r ->
        Thread(null, r, "engines", 4L * 1024 * 1024).apply { isDaemon = true }
    }.asCoroutineDispatcher()

    /** PureTD's network size for the game and the analysis (Advanced engine settings); the other net loads on first use. */
    @Volatile var net: PureTdNet = PureTdNet.WIDE

    /**
     * Fast T-Roller ([com.boldblot.backgammonplyground.data.Settings.fastTRoller]): applied to every PureTD before its search ([applyFast]); the GPU
     * games get the luck net when they open ([applyGpu]).
     */
    @Volatile var fastTRoller: Boolean = false

    /** The compact net's handle for [e]'s luck term, 0 when [e] runs the compact net itself. Opens the compact net on first use. */
    private fun luckHandleFor(e: PureTdEngine): Long {
        if (e.name == PureTdNet.COMPACT.engineName) return 0L
        return ptd(PureTdNet.COMPACT).handle
    }

    private fun applyFast(e: PureTdEngine) {
        val on = fastTRoller
        if (e.fastTRoller == on) return
        e.setFast(on, if (on) luckHandleFor(e) else 0L)
        AppLog.i("Fast T-Roller ${if (on) "on" else "off"} (${e.name}${if (on && e.name != PureTdNet.COMPACT.engineName) ", luck from the compact net" else ""})")
    }

    /**
     * Fast search ([com.boldblot.backgammonplyground.data.Settings.smallNet]): applied to every PureTD before its search ([applySmallNet]).
     * It stays off when the small network's file fails to load.
     */
    @Volatile var smallNet: Boolean = false
        set(v) { field = v; smallNetFailed = false }
    /** The small network failed to load: not tried again until the setting changes. */
    @Volatile private var smallNetFailed = false

    private fun applySmallNet(e: PureTdEngine) {
        val on = smallNet
        if (e.smallNet == on || (on && smallNetFailed)) return
        val ok = e.setSmallNet(if (on) File(PureTdNative.files(context), SMALL_NET_FILE).path else null)
        if (on && !ok) { smallNetFailed = true; AppLog.error("Fast search: the small network failed to load (${e.name}); the search stays exact") }
        else AppLog.i("Fast search ${if (on) "on" else "off"} (${e.name})")
    }

    /** Money checker plays scored with the cubeful network ([PureTdEngine.cubefulCheckers]), for every PureTD. */
    @Volatile var cubefulCheckers: Boolean = true

    /** One PureTD (handle and engine) per network size, opened on first use on the engine thread. */
    private class Ptd(val handle: Long, val engine: PureTdEngine)
    private val ptds = EnumMap<PureTdNet, Ptd>(PureTdNet::class.java)

    /** The active network's engine. Call after [start], on the engine thread. */
    val engine: PureTdEngine get() = ptd(net).engine
    private val ptdHandle: Long get() = ptd(net).handle

    /** The GPU check's setting the GPU games run with: the shader's multiply-add mode and tile. */
    data class GpuSetting(val fma: Boolean, val tile: String)

    /**
     * T-Roller's games on the GPU (experimental, Advanced engine settings): the setting to use, or null (off, or no passing GPU
     * check for this app version, net and Android version). Applied on the engine thread before each search.
     */
    @Volatile var gpuWanted: GpuSetting? = null
    private var gpuOpen: Triple<PureTdNet, GpuSetting, GpuGames>? = null
    /** A setting that failed (opening, or a search): not tried again until the settings change. */
    @Volatile private var gpuFailedFor: GpuSetting? = null
    /** What the GPU path is doing, for the error report ("off", "on: Adreno 830 ...", "failed: ..."). */
    @Volatile var gpuState: String = "off"
        private set

    /**
     * Advanced engine settings: during a game ([inGame]) the GPU games belong to the background analysis, and the game's own
     * searches play their games on the CPU. Outside a game the GPU goes back to the main analysis once the background
     * position in progress is done, unless the main analysis is idle while the background one runs (between games, the
     * match's last decisions): then the background keeps it (0.10.3). One engine holds the GPU at a time, never both.
     */
    @Volatile var gpuToBackground: Boolean = false
        set(v) { field = v; settleGpu() }
    /** The game screen is open with a match in play. */
    @Volatile var inGame: Boolean = false
        set(v) { if (field != v) { field = v; settleGpu() } }

    internal enum class GpuSlot { MAIN, BACKGROUND }

    private val gpuLock = Any()
    private var gpuOwner = GpuSlot.MAIN
    private var mainBusy = false
    private var backBusy = false
    /** The main search ran on the CPU because the background analysis held the GPU (logged once per spell). */
    private var mainWithoutGpu = false
    @Volatile private var backEngine: PureTdEngine? = null

    /** The slot that holds the GPU now, for the top label ("GPU" while the background analysis has it). */
    val gpuWithBackground: Boolean get() = synchronized(gpuLock) { gpuOpen != null && gpuOwner == GpuSlot.BACKGROUND }

    /** Moves the GPU games to the slot that should have them, when the slot holding them is not searching. */
    private fun settleGpu() = synchronized(gpuLock) {
        val open = gpuOpen
        val main = open?.let { ptds[it.first]?.engine }
        val back = backEngine
        if (open == null || gpuFailedFor == open.second) {
            main?.gpu = null; back?.gpu = null
            return@synchronized
        }
        val want = gpuSlotWanted(gpuToBackground, inGame, twoSlots, mainBusy, backBusy)
        if (gpuOwner != want && !(if (gpuOwner == GpuSlot.MAIN) mainBusy else backBusy) && (want == GpuSlot.MAIN || back != null)) {
            gpuOwner = want
            AppLog.i("GPU games moved to the ${if (want == GpuSlot.MAIN) "main analysis" else "background analysis"} (in game: $inGame, setting: $gpuToBackground, main busy: $mainBusy, background busy: $backBusy)")
        }
        main?.gpu = if (gpuOwner == GpuSlot.MAIN) open.third else null
        back?.gpu = if (gpuOwner == GpuSlot.BACKGROUND) open.third else null
        if (back != null && back.onGpuFailure == null) back.onGpuFailure = main?.onGpuFailure
    }

    private fun enterSlot(main: Boolean) = synchronized(gpuLock) {
        if (main) mainBusy = true else backBusy = true
        settleGpu()
        if (main && gpuOpen != null && gpuOwner == GpuSlot.BACKGROUND) {
            if (!mainWithoutGpu) AppLog.i("GPU games held by the background analysis: the main search plays its games on the CPU until it is done")
            mainWithoutGpu = true
        } else if (main) mainWithoutGpu = false
    }

    private fun exitSlot(main: Boolean) = synchronized(gpuLock) {
        if (main) mainBusy = false else backBusy = false
        settleGpu()
    }

    /** Opens, reopens (another net or setting) or closes the GPU games as [gpuWanted] says. On the engine thread. */
    private fun applyGpu() {
        val want = gpuWanted?.takeIf { it != gpuFailedFor }
        val cur = gpuOpen
        // Fast T-Roller on the GPU: the luck net (the compact one) is open on it, or not, as the setting says (the wide net has no other to use).
        val wantLuck = fastTRoller && net != PureTdNet.COMPACT
        if (cur != null && (want == null || cur.first != net || cur.second != want || cur.third.luckWanted != wantLuck)) {
            synchronized(gpuLock) {
                ptds[cur.first]?.engine?.gpu = null
                backEngine?.gpu = null
                gpuOwner = GpuSlot.MAIN
            }
            runCatching { cur.third.close() }
            gpuOpen = null
            AppLog.i("GPU games closed (${if (want == null) "off" else "net or setting changed"})")
            gpuState = "off"
        }
        if (want == null || gpuOpen != null) return
        val t0 = android.os.SystemClock.elapsedRealtime()
        if (!VkGamesNative.load()) {
            gpuFailedFor = want; gpuState = "failed: library not loaded (${VkGamesNative.loadError})"; AppLog.error("GPU games: $gpuState"); return
        }
        val dir = PureTdNative.files(context)
        VkGamesNative.nativeSetTile(want.tile)
        val vk = VkGamesNative.nativeOpen(File(dir, net.cubeless).path, File(context.filesDir, "puretd-bearoff.bin").path, cores, 16384, -1, want.fma, false)
        if (vk == 0L) { gpuFailedFor = want; gpuState = "failed: the GPU could not be opened"; AppLog.error("GPU games: $gpuState (fma ${want.fma}, tile ${want.tile}, net ${net.name})"); return }
        val device = runCatching { VkGamesNative.nativeDevice(vk) }.getOrDefault("?")
        val g = GpuGames(ptdHandle, vk, cores)
        g.luckWanted = wantLuck
        if (wantLuck) {
            if (!g.openLuckNet(File(dir, PureTdNet.COMPACT.cubeless).path)) AppLog.error("GPU games: the luck net (compact) failed to open; fast T-Roller stops early but values every roll with the wide net")
        }
        val e = engine
        e.onGpuFailure = { why -> gpuFailedFor = want; gpuState = "failed: $why" }
        gpuOpen = Triple(net, want, g)
        settleGpu()
        gpuState = "on: $device, fma ${want.fma}, tile ${want.tile}, net ${net.name}${if (g.luckNet) ", luck net on" else ""}"
        AppLog.i("GPU games opened in ${android.os.SystemClock.elapsedRealtime() - t0} ms: $gpuState")
    }

    /**
     * The GPU check (Advanced engine settings): every shader setting against the CPU code, bit for bit, and its speed, with the
     * selected net. The report's last line is "BEST fma=F tile=T" or "BEST none (...)". Runs on the engine thread (up to about a
     * minute); the GPU games are closed first.
     */
    suspend fun gpuCheck(): String = withContext(dispatcher) {
        val keep = gpuWanted
        gpuWanted = null
        applyGpu()
        gpuWanted = keep
        gpuFailedFor = null
        if (!VkGamesNative.load()) return@withContext "Library not loaded: ${VkGamesNative.loadError}\nBEST none (no library)"
        val dir = PureTdNative.files(context)
        runCatching { VkGamesNative.nativeSelfTest(File(dir, net.cubeless).path, File(context.filesDir, "puretd-bearoff.bin").path, -1) }
            .getOrElse { "GPU check failed: $it\nBEST none (error)" }
    }

    /** Cores the phone has online (Android tells any app, no permission needed). */
    val cores: Int = Runtime.getRuntime().availableProcessors()

    /** Threads for the game's searches and for the background analysis (Advanced engine settings). */
    @Volatile var gameThreads: Int = cores
    private var lastThreads = 0
    @Volatile var backgroundThreads: Int = defaultBackgroundThreads(cores)
    /** The background analysis runs at low priority: Android gives the game's searches the cores first. */
    @Volatile var backgroundLow: Boolean = true

    /** After this long a watched search offers to stop (Settings → Analysis): one-position analyses, and play. */
    @Volatile var analysisLimitMs: Long = 15_000
    @Volatile var playLimitMs: Long = 5_000
    /** [SearchEngine.gamesOnErrorsOnly] for everything but the analysis of one position (Settings → Analysis). */
    @Volatile var gamesOnErrorsOnly: Boolean = true

    /** [SearchEngine.gatesOnly] for the background analysis (Settings → Advanced engine settings). */
    @Volatile var backgroundGatesOnly: Boolean = true
    @Volatile var gamesGap: Float = SearchEngine.DEFAULT_GAMES_GAP
    /** [SearchEngine.raceDepth] (Settings → Analysis → Races) for a game's own searches ([GameRun]); other searches have no race rule. */
    @Volatile var raceDepth: Int = com.boldblot.backgammonplyground.core.Depth.RACE_DEFAULT

    private val _activity = MutableStateFlow<List<EngineActivity>>(emptyList())

    /** Every call into the engine now (the computer's decisions, analyses someone waits for, background work). */
    val activity: StateFlow<List<EngineActivity>> = _activity
    private var activityId = 0L

    private suspend fun <T> tracked(kind: ActivityKind, block: suspend () -> T): T {
        val label = kotlinx.coroutines.currentCoroutineContext()[EngineLabel]
        val what = label?.what ?: when (kind) { ActivityKind.PLAY -> "The computer's move"; ActivityKind.ANALYSIS -> "Analysis"; ActivityKind.BACKGROUND -> "Background search" }
        val a = synchronized(this) { EngineActivity(++activityId, kind, what, label?.owned == true, label) }
        _activity.update { it + a }
        try { return withContext(ActivityElement(a)) { block() } } finally { _activity.update { it - a } }
    }

    private val watchedProgress = WatchedProgress()
    /** The watched search running now ([run] with a [Waiting]), for the progress bar and the notice. */
    val progress: StateFlow<SearchProgress?> = watchedProgress.flow
    @Volatile private var watched: SearchMonitor? = null
    private var searchId = 0L

    /** Stops the watched search: it returns what it has ([com.boldblot.backgammonplyground.core.Depth.incomplete]). */
    fun stopSearch() {
        val mon = watched
        if (mon != null) mon.requestStop() else progress.value?.let {
            // No search to stop: the bar must go all the same.
            AppLog.i("Stop: no search running, cleared a leftover progress bar (\"${it.what}\", ${(android.os.SystemClock.elapsedRealtime() - it.startedAt) / 1000} s)")
            watchedProgress.end(it.id)
        }
        stopBackground()
    }

    /** The engines running a search nobody watches (the background analysis of games). */
    private val unwatched = java.util.Collections.synchronizedList(mutableListOf<SearchEngine>())

    /**
     * Makes the searches nobody watches return at once with what they have (marked incomplete): the background analysis
     * of a game that is dropped, or the Stop of the dialog that says a search takes too long.
     */
    fun stopBackground() { synchronized(unwatched) { unwatched.toList() }.forEach { it.stopNow() } }

    /**
     * Runs a search nobody watches. When its caller is cancelled (left the screen, Stop on a job) the search stops at once
     * instead of running to its end unseen.
     */
    private suspend fun <T> unwatchedRun(e: SearchEngine, block: SearchEngine.() -> T): T {
        val a = kotlinx.coroutines.currentCoroutineContext()[ActivityElement]?.a
        a?.engine = e
        unwatched += e
        try {
            return coroutineScope {
                var finished = false
                val guard = launch(Dispatchers.Default) {
                    try { kotlinx.coroutines.awaitCancellation() } finally {
                        if (!finished) { AppLog.i("Search stopped: its caller went away (${a?.what ?: "background search"})"); e.stopNow() }
                    }
                }
                try { e.block() } finally { finished = true; guard.cancel() }
            }
        } finally { unwatched -= e; a?.engine = null }
    }

    /** Stop on a line of Data and help: that search returns at once with what it has (the watched one as [stopSearch]). */
    fun stopActivity(a: EngineActivity) {
        AppLog.i("Data and help: Stop on \"${a.what}\" (${a.kind})")
        if (a.kind == ActivityKind.BACKGROUND) a.engine?.stopNow() else stopSearch()
    }

    /** The background analysis has its own slot (a second PureTD). */
    val twoSlots: Boolean get() = analysisKind.current == EngineKind.PURETD

    /** The background slot's thread and its PureTD (on the game PureTD's networks). */
    private val backgroundDispatcher: CoroutineDispatcher = Executors.newSingleThreadExecutor { r ->
        Thread(null, r, "analysis", 4L * 1024 * 1024).apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val backgrounds = EnumMap<PureTdNet, Ptd>(PureTdNet::class.java)

    /** Retired engines asked for (each logged once). */
    private val retiredAsked = java.util.Collections.synchronizedSet(mutableSetOf<EngineKind>())

    private val ready = CompletableDeferred<Unit>()

    /** The engine that analyzes (Settings → Analysis), for [analysis]. */
    @Volatile var analysisKind: EngineKind = EngineKind.PURETD

    /** [kind]'s engine: PureTD (a retired engine's choice is played and analyzed by PureTD). Call on the engine thread. */
    fun get(kind: EngineKind): SearchEngine {
        if (kind.retired && retiredAsked.add(kind)) AppLog.i("${kind.label} is no longer in the app: PureTD plays and analyzes instead")
        return engine.also { it.cubefulCheckers = cubefulCheckers; applyFast(it); applySmallNet(it) }
    }

    /**
     * [kind]'s engine for objects created before it has loaded (a screen restored straight into a
     * game): each call looks the engine up when it is made. Calls go through [run], which waits for it.
     */
    fun view(kind: () -> EngineKind): AnalysisEngine = object : AnalysisEngine {
        private val e get() = get(kind())
        override val name: String get() = kind().current.label
        override val prefilter: Boolean get() = e.prefilter
        override fun rankMoves(board: Board, ctx: CubeContext, d1: Int, d2: Int, plies: Int, played: Move?) = e.rankMoves(board, ctx, d1, d2, plies, played)
        override fun chooseMove(board: Board, ctx: CubeContext, d1: Int, d2: Int, level: CpuLevel) = e.chooseMove(board, ctx, d1, d2, level)
        override fun bestPlayChances(board: Board, ctx: CubeContext, d1: Int, d2: Int) = e.bestPlayChances(board, ctx, d1, d2)
        override fun cubeDecision(board: Board, ctx: CubeContext, plies: Int) = e.cubeDecision(board, ctx, plies)
        override fun cubeDecisionAtLevel(board: Board, ctx: CubeContext, level: CpuLevel) = e.cubeDecisionAtLevel(board, ctx, level)
        override fun cachedCube(board: Board, ctx: CubeContext, plies: Int) = e.cachedCube(board, ctx, plies)
        override fun luck(board: Board, ctx: CubeContext, d1: Int, d2: Int, firstRoll: Boolean) = e.luck(board, ctx, d1, d2, firstRoll)
        override fun positionId(board: Board, onRoll: Int) = e.positionId(board, onRoll)
        override fun matchId(ctx: CubeContext, d1: Int, d2: Int) = e.matchId(ctx, d1, d2)
    }

    /** The analysis engine ([analysisKind]). */
    val analysis: AnalysisEngine = view { analysisKind }

    /** [kind]'s engine (the computer's in a match, or one chosen for an analysis). */
    fun of(kind: EngineKind): AnalysisEngine = view { kind }

    /** Extracts data files (first launch / after an update) and initializes PureTD. */
    suspend fun start() {
        if (ready.isCompleted) return
        withContext(dispatcher) {
            if (ready.isCompleted) return@withContext
            runCatching { PureTdNative.load() }.onFailure { AppLog.error("Engine library failed to load", it); throw it }
            AppLog.i("Engine library loaded: PureTD ${BuildConfig.PURETD_VERSION}")
            removeRetiredFiles()
            ptd(net)
            ready.complete(Unit)
        }
    }

    /** Engine data of GNU Backgammon and Open Sage left on the phone by versions before 0.10.0: removed once. */
    private fun removeRetiredFiles() {
        for (name in listOf("gnubg", "sage")) {
            val dir = File(context.filesDir, name)
            if (!dir.exists()) continue
            val bytes = dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
            val ok = dir.deleteRecursively()
            AppLog.i("Removed the old $name engine files (${bytes / 1024} KB)${if (ok) "" else ": not all could be deleted"}")
        }
    }

    /** [n]'s PureTD, opened on first use (the wide nets' bear-off database is built once, about a second, and cached). */
    @Synchronized private fun ptd(n: PureTdNet): Ptd = ptds.getOrPut(n) {
        val t0 = android.os.SystemClock.elapsedRealtime()
        val dir = PureTdNative.files(context)
        val handle = PureTdNative.nativeOpen(
            File(dir, n.cubeless).path, File(dir, n.cubeful).path,
            File(context.filesDir, "puretd-bearoff.bin").path, Runtime.getRuntime().availableProcessors(),
        )
        if (handle == 0L) {
            AppLog.error("PureTD ${BuildConfig.PURETD_VERSION} failed to open networks ${n.label} (${n.cubeless}, ${n.cubeful})")
            error("PureTD engine failed to load its networks")
        }
        AppLog.i("Engine opened: PureTD ${BuildConfig.PURETD_VERSION}, networks ${n.label} (${n.cubeless}, ${n.cubeful}), " +
            "${android.os.SystemClock.elapsedRealtime() - t0} ms")
        Ptd(handle, PureTdEngine(handle, netName = n.engineName))
    }

    /**
     * Runs [block] on the engine thread with [kind]'s engine (the analysis engine by default). With [waiting]
     * (someone waits for the result) the search is watched: it shows in [progress], can be stopped
     * ([stopSearch]) and stops when the caller is cancelled.
     */
    suspend fun <T> run(kind: EngineKind? = null, waiting: Waiting? = null, block: SearchEngine.() -> T): T {
        // Someone waits: work ahead running in the main slot (the quiz's look-ahead) makes way at once.
        if (waiting != null || kotlinx.coroutines.currentCoroutineContext()[EngineLabel]?.preempts == true) {
            mainRunning?.takeIf { it.label?.preemptible == true }?.let { r ->
                r.label?.preempted = true
                r.engine?.stopNow()
                AppLog.i("\"${r.what}\" stopped: a search someone waits for goes first")
            }
        }
        return tracked(when (waiting) { Waiting.PLAY -> ActivityKind.PLAY; Waiting.ANALYSIS -> ActivityKind.ANALYSIS; null -> ActivityKind.BACKGROUND }) {
            runTracked(kind, waiting, block)
        }
    }

    /** The call searching in the main slot now. */
    @Volatile private var mainRunning: EngineActivity? = null

    private suspend fun <T> runTracked(kind: EngineKind?, waiting: Waiting?, block: SearchEngine.() -> T): T {
        start()
        return withContext(dispatcher) {
            // The limit applies only while a game is in play; everything else gets every core (0.9.24).
            val threads = (if (inGame) gameThreads else cores).coerceIn(1, cores)
            if (threads != lastThreads) { lastThreads = threads; AppLog.i("Main searches: $threads threads (${if (inGame) "in a game" else "outside a game"})") }
            PureTdNative.nativeSetThreads(ptdHandle, threads)
            runCatching { applyGpu() }.onFailure { AppLog.error("GPU games could not be set up", it) }
            enterSlot(main = true)
            val act = kotlinx.coroutines.currentCoroutineContext()[ActivityElement]?.a
            mainRunning = act
            try { onEngineThread(kind, waiting, threads, block) } finally { mainRunning = null; exitSlot(main = true) }
        }
    }

    private suspend fun <T> onEngineThread(kind: EngineKind?, waiting: Waiting?, threads: Int, block: SearchEngine.() -> T): T {
            val e = get(kind ?: analysisKind)
            // The analysis of one position always plays its games out.
            e.gamesOnErrorsOnly = gamesOnErrorsOnly && waiting != Waiting.ANALYSIS
            e.gamesGap = gamesGap
            e.raceDepth = if (kotlinx.coroutines.currentCoroutineContext()[GameRun] != null) raceDepth else 0
            // Nobody waits and it is not the computer's move: the background's T-Roller stops at its gate.
            e.gatesOnly = false   // T-Roller on a tap was removed in build 110: the background plays its games again
            (e as? PureTdEngine)?.let { it.gameThreads = threads; it.workerInit = { Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT) } }
            if (waiting == null) return unwatchedRun(e, block)
            val mon = SearchMonitor()
            val id = ++searchId
            val started = android.os.SystemClock.elapsedRealtime()
            val limit = if (waiting == Waiting.PLAY) playLimitMs else analysisLimitMs
            return coroutineScope {
                var finished = false
                val ticker = launch(Dispatchers.Default) {
                    try {
                        while (true) {
                            watchedProgress.publish(SearchProgress(id, waiting, mon.what, mon.done, mon.total, started, limit))
                            delay(150)
                        }
                    } finally {
                        // The caller went away (left the screen): nobody waits for the result any more.
                        if (!finished) mon.requestStop()
                    }
                }
                e.monitor = mon
                watched = mon
                try { e.block() } finally {
                    finished = true
                    e.monitor = null
                    watched = null
                    ticker.cancel()
                    watchedProgress.end(id)
                    val ms = android.os.SystemClock.elapsedRealtime() - started
                    if (ms >= limit) AppLog.i("Watched search ($waiting) ran past its limit: $ms ms, \"${mon.what}\" ${mon.done} of ${mon.total}, stop asked: ${mon.stop}")
                }
            }
    }

    /**
     * Runs [block] in the background analysis slot ([twoSlots] only): the second PureTD, on its own
     * thread. Its search threads start from that thread, so they share its priority.
     */
    suspend fun <T> runBackground(block: SearchEngine.() -> T): T = tracked(ActivityKind.BACKGROUND) { runBackgroundTracked(block) }

    private suspend fun <T> runBackgroundTracked(block: SearchEngine.() -> T): T {
        start()
        // Only the match's background analysis stops at the T-Roller gate (not the quiz's look-ahead).
        val gates = false   // T-Roller on a tap was removed in build 110
        val race = if (kotlinx.coroutines.currentCoroutineContext()[GameRun] != null) raceDepth else 0
        return withContext(backgroundDispatcher) {
            Process.setThreadPriority(if (backgroundLow) Process.THREAD_PRIORITY_BACKGROUND else Process.THREAD_PRIORITY_DEFAULT)
            val threads = backgroundThreads.coerceIn(1, cores)
            val n = net
            val b = backgrounds[n] ?: openBackground(n, threads)
            PureTdNative.nativeSetThreads(b.handle, threads)
            b.engine.cubefulCheckers = cubefulCheckers
            applyFast(b.engine)
            applySmallNet(b.engine)
            b.engine.gamesOnErrorsOnly = gamesOnErrorsOnly
            b.engine.gamesGap = gamesGap
            b.engine.raceDepth = race
            b.engine.gatesOnly = gates
            b.engine.gameThreads = threads
            val priority = if (backgroundLow) Process.THREAD_PRIORITY_BACKGROUND else Process.THREAD_PRIORITY_DEFAULT
            b.engine.workerInit = { Process.setThreadPriority(priority) }
            if (backEngine !== b.engine) { synchronized(gpuLock) { backEngine?.gpu = null; backEngine = b.engine } }
            enterSlot(main = false)
            try { unwatchedRun(b.engine, block) } finally { exitSlot(main = false) }
        }
    }

    private fun openBackground(n: PureTdNet, threads: Int): Ptd {
        val handle = PureTdNative.nativeShare(ptd(n).handle, threads)
        check(handle != 0L) { "PureTD background engine failed" }
        // Its own match equity table: the table fills a cache as it goes, which two threads can't share.
        return Ptd(handle, PureTdEngine(handle, MatchEquityTable(), n.engineName)).also { backgrounds[n] = it }
    }

    companion object {
        /** The small network of the fast search (an asset of puretd/). */
        const val SMALL_NET_FILE = "prob5_small.ptw"

        /** The background analysis' default: a quarter of the cores, at least 1. */
        fun defaultBackgroundThreads(cores: Int) = (cores / 4).coerceAtLeast(1)
        /**
         * The slot that should hold the GPU games: the background analysis during a game (with the setting and two slots), and
         * also outside a game while it runs and the main analysis is idle, so the match's last decisions don't fall back to the
         * CPU (0.10.3); the main analysis otherwise.
         */
        internal fun gpuSlotWanted(setting: Boolean, inGame: Boolean, twoSlots: Boolean, mainBusy: Boolean, backBusy: Boolean): GpuSlot =
            if (setting && twoSlots && (inGame || (backBusy && !mainBusy))) GpuSlot.BACKGROUND else GpuSlot.MAIN
    }
}

/** Marks a coroutine as a game's own engine work (the computer's play, the analysis during the game): [SearchEngine.raceDepth] applies. */
class GameRun : kotlin.coroutines.AbstractCoroutineContextElement(Key) {
    companion object Key : kotlin.coroutines.CoroutineContext.Key<GameRun>
}

/** Marks a coroutine as the match's background analysis in the main slot (one slot): [SearchEngine.gatesOnly] applies. */
class BackgroundRun : kotlin.coroutines.AbstractCoroutineContextElement(Key) {
    // The key is the companion: an object that is its own key reads itself as null while it is built (crash in build 108).
    companion object Key : kotlin.coroutines.CoroutineContext.Key<BackgroundRun>
}
