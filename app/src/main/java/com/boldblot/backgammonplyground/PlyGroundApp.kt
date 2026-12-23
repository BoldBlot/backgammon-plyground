package com.boldblot.backgammonplyground

import com.boldblot.backgammonplyground.data.gpuSetting
import com.boldblot.backgammonplyground.data.gpuOffReason
import com.boldblot.backgammonplyground.core.NewErrors
import com.boldblot.backgammonplyground.ui.positions.libraryAverageError
import android.app.Application
import com.boldblot.backgammonplyground.data.AppDatabase
import com.boldblot.backgammonplyground.data.BackgroundPriority
import com.boldblot.backgammonplyground.data.ErrorsMode
import com.boldblot.backgammonplyground.data.ErrorsSort
import com.boldblot.backgammonplyground.data.PositionsRepository
import com.boldblot.backgammonplyground.data.Repository
import com.boldblot.backgammonplyground.data.SettingsStore
import com.boldblot.backgammonplyground.engine.EngineService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlyGroundApp : Application() {

    val appScope = CoroutineScope(SupervisorJob())

    val engine: EngineService by lazy { EngineService(this) }
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val repository: Repository by lazy { Repository(database).also { r -> r.hidden = { deletions.hidden } } }
    /** Decisions picked in reviews for a deeper analysis, done in the background. */
    val queue: com.boldblot.backgammonplyground.data.DecisionQueue by lazy {
        com.boldblot.backgammonplyground.data.DecisionQueue(appScope) { q ->
            val match = repository.match(q.game.matchId)
            val old = repository.savedGame(q.game.matchId, q.game.number)?.second?.decisions?.getOrNull(q.index)
            if (match == null || old == null) return@DecisionQueue null
            val search: com.boldblot.backgammonplyground.engine.SearchEngine.() -> com.boldblot.backgammonplyground.core.DecisionRecord = {
                com.boldblot.backgammonplyground.core.Reanalysis(this, q.checker.code, q.cube.code).decision(old, match.length, match.jacoby)
            }
            val label = com.boldblot.backgammonplyground.engine.EngineLabel("Analysis queue: game ${q.game.number}, decision ${q.index + 1}", owned = true)
            val new = kotlinx.coroutines.withContext(label) { if (engine.twoSlots) engine.runBackground(search) else engine.run(q.engine, null, search) }
            new.takeIf { repository.saveDecision(q.game, q.index, old, new) }
        }
    }
    /** Matches deleted in the library, which can be undone for a few seconds. */
    val deletions: com.boldblot.backgammonplyground.data.MatchDeletions by lazy {
        com.boldblot.backgammonplyground.data.MatchDeletions(appScope) { id, errors -> com.boldblot.backgammonplyground.ui.review.deleteMatchEverywhere(this, id, errors) }
    }
    val positions: PositionsRepository by lazy { PositionsRepository(database) }
    val sets: com.boldblot.backgammonplyground.data.PositionSetsRepository by lazy { com.boldblot.backgammonplyground.data.PositionSetsRepository(database) }
    /** The background analysis of sets' positions. */
    val setAnalysis: com.boldblot.backgammonplyground.ui.sets.SetAnalysis by lazy { com.boldblot.backgammonplyground.ui.sets.SetAnalysis(this) }
    val settings: SettingsStore by lazy { SettingsStore(this) }
    private var gpuOffLogged: String? = null
    /** The background jobs running now, for Data and help and the top label. */
    val work = com.boldblot.backgammonplyground.engine.BackgroundWork()
    /** A positions file opened with PlyGround (or picked in My positions), waiting for its import dialog. */
    val pendingImport = MutableStateFlow<String?>(null)
    /** A .mat match file opened with PlyGround, waiting for the Match Library's import dialog. */
    val pendingMatch = MutableStateFlow<String?>(null)
    /** An eXtreme Gammon .xg file opened with PlyGround from another app, waiting for the Match Library to import it. */
    val pendingMatchFile = MutableStateFlow<ByteArray?>(null)
    /** A position (XGID) another app sent to Analyze Position ([MainActivity.ACTION_ANALYZE_POSITION]), waiting to be set up there. */
    val pendingAnalyze = MutableStateFlow<String?>(null)
    /** Sync with desktop to be opened: a sync link from outside, or "" for the screen alone. */
    val pendingSync = MutableStateFlow<String?>(null)
    /** With [pendingAnalyze]: the play to set as the decision (a set position's move played), read once. */
    var pendingAnalyzePlayed: com.boldblot.backgammonplyground.core.Move? = null
    /** A series of positions for a new set (another app's [MainActivity.ACTION_IMPORT_SET], or My positions' import), waiting for the Match Library's Sets. */
    val pendingSet = MutableStateFlow<PendingSet?>(null)
    /** A deep dive asked for (Analyze Position, the review), waiting to open; then [deepDive] while its screen shows. */
    val pendingDeepDive = MutableStateFlow<com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest?>(null)
    var deepDive: com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest? = null
    /** The requests opened since the app started, by [com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest.id]: one per screen. */
    val deepDives = mutableMapOf<Long, com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest>()

    /** A position (XGID) to play on from, waiting for its dialog ("Play from here"). */
    val pendingPractice = MutableStateFlow<String?>(null)
    /** The practice games started since the app opened, by number: one per screen. */
    val practices = mutableMapOf<Long, com.boldblot.backgammonplyground.core.PracticeStart>()

    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        // Warm up the engine (data extraction + neural net loading) in the background.
        appScope.launch { engine.start() }
        // 0.7.4, for the testers' phones; remove before the production release (see Positions.migrateFolders074).
        appScope.launch {
            if (!settings.settings.first().folders074) {
                val collecting = positions.migrateFolders074()
                settings.update { it.copy(folders074 = true, errorsMode = if (collecting) ErrorsMode.AUTOMATIC else it.errorsMode) }
            }
        }
        // Games stored before 0.10.10 get their luck-adjusted result, once.
        appScope.launch {
            if (settings.settings.first().luckBackfilled) return@launch
            val t0 = System.currentTimeMillis()
            runCatching { repository.backfillLuckAdjusted() }
                .onSuccess { n ->
                    settings.update { it.copy(luckBackfilled = true) }
                    AppLog.i("Luck-adjusted result worked out for $n older games in ${System.currentTimeMillis() - t0} ms")
                }
                .onFailure { AppLog.error("Luck-adjusted backfill failed", it) }
        }
        // The searches changed since the saved analyses were made ([SEARCH_VERSION] raised): mark them all obsolete, once.
        // A first start only records the version.
        appScope.launch {
            val seen = settings.settings.first().searchVersion
            if (seen == com.boldblot.backgammonplyground.core.SEARCH_VERSION) return@launch
            if (seen >= 0) {
                val n = positions.markAllObsolete() + repository.markBlundersObsolete() + sets.markAllObsolete()
                AppLog.i("Searches changed (version $seen → ${com.boldblot.backgammonplyground.core.SEARCH_VERSION}): $n analyses marked obsolete")
            }
            settings.update { it.copy(searchVersion = com.boldblot.backgammonplyground.core.SEARCH_VERSION) }
        }
        // A new error: autofilters take the ones they match; the automatic methods file it at once when it
        // passes the fixed or adaptive threshold ([Settings.errorsSort]), Top X at the end of the match. A filed
        // error skips New errors; with the automatic methods New errors keeps the others, a rolling list.
        repository.onNewBlunder = { b ->
            val s = settings.settings.first()
            var filed = false
            for (c in positions.categories()) {
                val filter = c.filter?.takeIf { c.autoAdd }?.let { com.boldblot.backgammonplyground.core.Labels.decode(it) } ?: continue
                if (com.boldblot.backgammonplyground.core.Labels.matchesAll(b.labels, s.visible(filter))) {
                    if (positions.addBlunders(listOf(b), c.id, jacoby).refused.isEmpty()) filed = true
                }
            }
            val threshold = when (s.errorsMode) {
                ErrorsMode.AUTOMATIC -> s.errorMin
                ErrorsMode.ADAPTIVE -> NewErrors.adaptiveThreshold(s.errorMin, s.adaptiveRatio, libraryAverageError(this))
                else -> null
            }
            if (!b.entity.opponent && threshold != null && b.entity.error >= threshold) {
                if (positions.fileErrors(listOf(b), s.errorsSort == ErrorsSort.SPLIT, jacoby).refused.isEmpty()) filed = true
            }
            if (filed) repository.removeBlunder(b.entity.id)
            // An error analyzed after its match ended (the background analysis) can still be among its top X.
            if (!filed && s.errorsMode == ErrorsMode.TOP_X && repository.matchOver(b.entity.matchId)) fileTopX(b.entity.matchId)
            // With My positions full, errors wait in New errors: none is trimmed away.
            if (s.errorsMode != ErrorsMode.MANUAL && !positions.isFull()) trimNewErrors(s.excludedKeep)
        }
        repository.libraryMax = { settings.settings.first().libraryMax }
        positions.maxPositions = { settings.settings.first().positionsMax }
        positions.srsRules = {
            settings.settings.first().let { if (it.srsEnabled) com.boldblot.backgammonplyground.core.Labels.SrsRules(it.srsRetention, it.srsMasteredDays, it.srsLeechLapses) else null }
        }
        repository.fileMarked = { settings.settings.first().fileMarked }
        repository.onMatchFinished = { id -> if (settings.settings.first().errorsMode == ErrorsMode.TOP_X) fileTopX(id) }
        // Analysis uses the engine chosen in Settings.
        appScope.launch {
            settings.settings.collect {
                engine.analysisKind = it.analysisEngine
                // Advanced engine settings (0 = the default: all cores for the game, a quarter for the analysis).
                engine.gameThreads = it.gameThreads.takeIf { n -> n > 0 } ?: engine.cores
                engine.backgroundThreads = it.backgroundThreads.takeIf { n -> n > 0 } ?: EngineService.defaultBackgroundThreads(engine.cores)
                engine.backgroundLow = it.backgroundPriority == BackgroundPriority.LOW
                engine.net = it.puretdNet
                engine.fastTRoller = it.fastTRoller
                if (engine.smallNet != it.smallNet) engine.smallNet = it.smallNet
                engine.gpuWanted = if (it.gpuGames) it.gpuSetting() else null
                // Logged when it changes: GPU games switched on but not run, and why.
                val off = it.gpuOffReason()
                if (off != gpuOffLogged) { gpuOffLogged = off; if (off != null) AppLog.i("GPU games are on in Settings but off: $off") }
                engine.gpuToBackground = it.gpuGames && it.gpuBackground
                engine.cubefulCheckers = it.cubefulCheckers
                engine.analysisLimitMs = it.analysisLimit * 1000L
                engine.playLimitMs = it.playLimit * 1000L
                engine.gamesOnErrorsOnly = it.gamesOnErrorsOnly
                engine.backgroundGatesOnly = it.backgroundGatesOnly
                com.boldblot.backgammonplyground.engine.GpuGames.load = it.gpuLoad
                engine.gamesGap = it.gamesGap
                engine.raceDepth = it.raceDepth
            }
        }
    }

    private val jacoby: suspend (Long) -> Boolean = { id -> repository.match(id)?.jacoby ?: true }

    /** Top X per match: files the biggest errors of match [id] still in New errors, up to X with the ones filed before. */
    private suspend fun fileTopX(id: Long) {
        val s = settings.settings.first()
        val waiting = repository.blundersOf(id, marked = s.fileMarked)
        val already = s.topXFiledOf(id)
        val chosen = NewErrors.topX(waiting.map { it.entity.id to it.entity.error }, s.topX, s.errorMin, already).toSet()
        if (chosen.isEmpty()) return
        val refused = positions.fileErrors(waiting.filter { it.entity.id in chosen }, s.errorsSort == ErrorsSort.SPLIT, jacoby).refused
        val filed = chosen - refused
        repository.removeBlunders(filed)
        settings.update { it.copy(topXFiled = it.withTopXFiled(id, already + filed.size)) }
    }

    /** The automatic methods' New errors: only the [keep] newest errors left out stay. */
    private suspend fun trimNewErrors(keep: Int) {
        val ids = repository.blunders(com.boldblot.backgammonplyground.data.BlunderSort.NEWEST).map { it.entity.id }
        NewErrors.overflow(ids, keep).takeIf { it.isNotEmpty() }?.let { repository.trimBlunders(it) }
    }

    /** The GPU check's last full report (Advanced engine settings), kept for the error report. */
    val gpuCheckFile: java.io.File get() = java.io.File(filesDir, "gpu-check.txt")

    /** The GPU games' state for the error report: the phone, whether the GPU path is on, the last GPU check and its report. */
    fun gpuReport(): String = buildString {
        append("Phone: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
        if (android.os.Build.VERSION.SDK_INT >= 31) append(", SoC ${android.os.Build.SOC_MANUFACTURER} ${android.os.Build.SOC_MODEL}")
        append(", Android ${android.os.Build.VERSION.RELEASE} (${android.os.Build.VERSION.INCREMENTAL})\n")
        append("GPU path: ${engine.gpuState}\n")
        com.boldblot.backgammonplyground.engine.VkGamesNative.loadError?.let { append("Library: $it\n") }
        append("Last GPU check: ").append(gpuCheckFile.takeIf { it.exists() }?.let { "\n" + it.readText().takeLast(6000) } ?: "never run").append('\n')
    }
}

/** Positions for a new set: [text] with one ID per line; the set's name and players when the sender gave them. */
data class PendingSet(
    val text: String, val name: String? = null, val bottomName: String? = null, val topName: String? = null,
    /** The move played in each position (one entry per position line, "" when not known), when the sender sent them. */
    val played: List<String>? = null,
)
