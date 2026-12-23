package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.QuizBucket
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.MistakeRate
import com.boldblot.backgammonplyground.core.MoveFilter
import com.boldblot.backgammonplyground.core.PureTdNet
import com.boldblot.backgammonplyground.core.Severity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** When to show the practice-mode prompt after one of the human's decisions. */
enum class FeedbackLevel(val label: String, val minSeverity: Severity?) {
    OFF("Off", null),
    BLUNDERS("Blunders only", Severity.BLUNDER),
    ERRORS("Errors and blunders", Severity.ERROR),
    ALL("Any non-best move", Severity.INACCURACY),
    CUSTOM("Custom", null),
}

/** When and how the player learns about a mistake. */
enum class TrainingMode(val label: String, val description: String) {
    IMMEDIATE("Show mistakes immediately", "Intuition training: the right play and how much yours cost, straight after each mistake."),
    /** Mistakes are held back until the match ends (a money session: when it is ended). */
    AFTER_GAME("Show mistakes after the match", "Play the whole match undisturbed, then review your mistakes. In an unlimited session: when you end it."),
    TRY_AGAIN("Try again", "You are told only that it was an error or a blunder. Try the decision again, or show the answer. Your first try counts in PR."),
}

/**
 * How the player's decisions are analyzed when nothing is shown during play ("after the match"
 * training, or immediate training with the practice prompt off).
 */
enum class AnalysisTiming(val label: String, val description: String) {
    BACKGROUND("In the background", "PR and mistakes are ready when the match ends; play never waits for the analysis."),
    NONE("None", "Play at full speed and analyze later: Analyze now at the end of the match, or Analyze again in the review."),
}

/** The background analysis' thread priority (Advanced engine settings). */
enum class BackgroundPriority(val label: String) { LOW("Low"), NORMAL("Normal") }

/** The error thresholds (core's XgRules), for the defaults here. */
private object XgRulesDefaults {
    const val ERROR = com.boldblot.backgammonplyground.core.XgRules.ERROR_THRESHOLD
    const val BLUNDER = com.boldblot.backgammonplyground.core.XgRules.BLUNDER_THRESHOLD
}

/** Which of the human's mistakes went on the blunder list (before [Settings.errorMin], 0.7.11). */
enum class BlunderListLevel(val label: String, val minSeverity: Severity) {
    BLUNDERS("Blunders only", Severity.BLUNDER),
    ERRORS("Errors and blunders", Severity.ERROR),
}

/** How long the arrows of the computer's last move stay on the board. */
enum class CpuArrows(val label: String) { UNTIL_MOVE("Until my move"), ONE_SECOND("1 second"), OFF("Off") }

/** The winning chances meter during play. */
enum class MeterMode(val label: String) { OFF("Off"), BAR("Bar"), BAR_AND_NUMBERS("Bar and numbers") }

/** What counts as a right answer in the My positions quiz. */
/**
 * Training during play with deep cube analysis: a quick check at this depth stands in for the deep one
 * when it finds doubling a blunder (the player rolls), so obvious turns such as endgames don't wait.
 */
enum class QuickCubeCheck(val label: String, val plies: Int) { OFF("Off", 0), ONE("1-ply", 1), TWO("2-ply", 2) }

/** Deep dive grid, Colour mode: how a square shows the followed plays that are close to the best. */
enum class GridFill(val label: String) {
    SOLID("Solid"), FIXED_BARS("Fixed bars"), BARS("Expandable bars"), BLOCKS("Blocks")
}

/** Deep dive colours: the standard set, two for colour-blind users, or the user's own. */
enum class DivePalette(val label: String, val note: String) {
    STANDARD("Standard", "The original colours."),
    RED_GREEN("Red-green", "For protanopia and deuteranopia (the common red-green colour blindness): blue, orange, pink, sky blue."),
    BLUE_YELLOW("Blue-yellow", "For tritanopia: red, teal, sky blue, plum."),
    CUSTOM("Custom", "Pick each colour yourself."),
}

/** How errors (equity lost) are shown everywhere: equity (-0.026) or thousandths of it (-26.0 mEq). */
enum class ErrorUnit(val label: String) { EQ("Eq (0.026)"), MEQ("mEq (26.0)") }

/** Settings → Display: the colours of inaccuracies, errors and blunders. */
enum class SeverityPalette(val label: String, val note: String) {
    PLYGROUND("PlyGround", "Yellow inaccuracies, orange errors, red blunders."),
    XG("XG", "As in eXtreme Gammon: green errors, red blunders; inaccuracies are grey, as XG doesn't colour them."),
    GNU("GNU", "As in GNU Backgammon: green inaccuracies (its \"doubtful\"), blue errors, red blunders."),
    CUSTOM("Custom", "Pick each colour yourself."),
}

/** Settings → Display: what marks a lucky roll in the lists. */
enum class GoodLuck(val label: String) {
    HORSESHOE("Horseshoe"), SMILEY("Smiley"), CLOVER("Clover"), STAR("Star"), PARTY("Party popper"), THUMB_UP("Thumb up"), TRIANGLE("Green triangle"), NONE("None")
}

/** Settings → Display: what marks an unlucky roll in the lists. */
enum class BadLuck(val label: String) {
    POOP("Pile of poo"), SAD("Red sad face"), RAIN("Rain cloud"), SKULL("Skull"), BROKEN_HEART("Broken heart"), THUMB_DOWN("Thumb down"), TRIANGLE("Red triangle"), NONE("None")
}

/** What the quiz takes as a right answer, the strictest first (stored by name). */
enum class QuizCorrect(val label: String) { BEST_ONLY("Best play only"), NOT_ERROR("Not an error"), FIXED("Fixed level"), ADAPTIVE("Adaptive") }

/** Up to where an answer that is not right is neutral (it counts neither as right nor as missed), the strictest first. */
/** Presets of how much the Due quiz asks: the percentage of positions you should still remember when they come back (0.11.0). */
enum class ReviewIntensity(val label: String, val percent: Int) {
    LIGHT("Light", 82), BALANCED("Balanced", 88), INTENSIVE("Intensive", 93)
}

enum class QuizNeutral(val label: String) { NOT_ERROR("Not an error"), NOT_BLUNDER("Not a blunder"), FIXED("Fixed level"), ADAPTIVE("Adaptive") }

/** The quiz's verdict on an answer: [NEUTRAL] leaves the position's counts and balance alone. */
enum class QuizVerdict { RIGHT, NEUTRAL, WRONG }

/**
 * Sets the level of errors kept for My positions and the level the quiz accepts, both to [level].
 * [CUSTOM] leaves them to their own settings.
 */
enum class TrainingPlan(val label: String, val level: Float?) {
    ERROR("Error", XgRulesDefaults.ERROR),
    BLUNDER("Blunder", XgRulesDefaults.BLUNDER),
    BIG_BLUNDER("Big blunder", 0.12f),
    CUSTOM("Custom", null),
}

/** The quiz's answers to the player's own cube decisions. */
enum class QuizMyCube(val label: String) {
    TWO("No double / Double"), THREE("No double / Double / Too good"), FULL("Full decision"),
}

/** The quiz's questions when the opponent has doubled. */
enum class QuizTheirCube(val label: String) {
    TAKE_PASS("Take or pass"), THEN_DOUBLE("Take or pass, then: was the double right?"), FLIP("Turn the board: the doubler's full decision"),
}

/**
 * How new errors reach My positions: through New errors ([MANUAL]), or filed at once ([ErrorsSort]) when
 * they pass the minimum ([AUTOMATIC]), the adaptive threshold ([ADAPTIVE]) or are among a match's
 * biggest ([TOP_X], at its end). AUTOMATIC keeps its released name.
 */
enum class ErrorsMode(val label: String) {
    MANUAL("Manual"), AUTOMATIC("Fixed threshold"), ADAPTIVE("Adaptive (experimental)"), TOP_X("Top X per match"),
}

/** Where new errors are filed: in no folder, or checker plays in Checker and cube decisions in Cube. */
enum class ErrorsSort(val label: String) { NO_FOLDER("No folder"), SPLIT("Checker and Cube folders") }

/** What the review's Previous and Next stop at: decisions at least this bad. */
enum class ReviewStopLevel(val label: String, val severity: Severity) {
    INACCURACY("Inaccuracy", Severity.INACCURACY), ERROR("Error", Severity.ERROR), BLUNDER("Blunder", Severity.BLUNDER),
}

/** Whose decisions Previous and Next stop at. */
enum class ReviewStopPlayer(val label: String) { YOU("You"), COMPUTER("Opponent"), BOTH("Both") }

/** Which decisions Previous and Next stop at. */
enum class ReviewStopType(val label: String) { CHECKER("Checker"), CUBE("Cube"), BOTH("Both") }

/** Order of the blunder list. */
enum class BlunderSort(val label: String, val short: String) { BIGGEST("Biggest first", "Biggest"), NEWEST("Newest first", "Newest") }

/**
 * The order of a My positions folder. BIGGEST and NEWEST keep [BlunderSort]'s names (the stored value, shared up to 0.9.0);
 * the balance orders go by quiz answers right minus missed, positions never answered last.
 */
enum class PositionsSort(val label: String, /** On the chip, which shares its row with Filter and Clear. */ val short: String) {
    BIGGEST("Biggest first", "Biggest"), NEWEST("Newest first", "Newest"),
    BALANCE_LOW("Quiz balance: lowest first", "Balance \u2191"), BALANCE_HIGH("Quiz balance: highest first", "Balance \u2193"),
    /** Again, Hard, Good, Easy by the grade of the last quiz answer (0.11.2); positions never answered last. */
    GRADE_AGAIN("Quiz grade: Again first", "Again first");

    /**
     * [all] (newest first, as stored) in this order; [error]: what was played in the game cost, null when not known;
     * [grade]: the grade of the last quiz answer (1 Again to 4 Easy), null when never answered.
     */
    fun <T> sort(all: List<T>, error: (T) -> Float?, balance: (T) -> Int, answered: (T) -> Boolean, grade: (T) -> Int? = { null }): List<T> = when (this) {
        NEWEST -> all
        BIGGEST -> all.sortedByDescending { error(it) ?: -1f }
        BALANCE_LOW -> all.filter(answered).sortedBy(balance) + all.filterNot(answered)
        BALANCE_HIGH -> all.filter(answered).sortedByDescending(balance) + all.filterNot(answered)
        GRADE_AGAIN -> all.filter { grade(it) != null }.sortedBy { grade(it) } + all.filter { grade(it) == null }
    }
}

/** The analysis depth while mistakes are shown immediately (Intuition training); [plies] 0 = as in Settings → Analysis. */
enum class IntuitionDepth(val label: String, val plies: Int) {
    SAME("Same as Analysis", 0), ONE("1-ply", 1), TWO("2-ply", 2), THREE("3-ply", 3),
}

/** How deep autofinish looks when it plays the human's side; never noise. */
enum class AutoFinishDepth(val label: String, val plies: Int) {
    ONE("1-ply", 1), TWO("2-ply", 2), THREE("3-ply", 3),
}

/** Pause after each move while autofinish plays the game out. */
enum class AutoFinishSpeed(val label: String, val pauseMillis: Long) {
    S01("0.1 s", 100), S03("0.3 s", 300), S05("0.5 s", 500), S10("1 s", 1000), S20("2 s", 2000)
}

enum class AnimationSpeed(val label: String, val stepMillis: Long) {
    SLOW("Slow", 650), NORMAL("Normal", 380), FAST("Fast", 180), INSTANT("Instant", 0)
}

/** The ready-made boards (see ui/board/BoardThemes.kt), and [CUSTOM]: one of the player's own designs. */
enum class BoardTheme(val label: String) {
    GRAY("Matt's"), CLASSIC("Classic"), CLAUDE("Claude's"), WALNUT("Walnut & ivory"), NAVY("Navy tournament"),
    LEATHER("Red leather"), OLIVE("Olive & cream"), CONTRAST("High contrast"),
    /** The design in [Settings.customSlot]. */
    CUSTOM("My design"),
}

/** Which of the board's two checker colours is the human's (the computer gets the other). */
enum class CheckerSide { FIRST, SECOND }

/**
 * Checker looks. [CATALIN] (veined) and [SWIRL] (swirled resin) are flat with a pattern per checker
 * ([com.boldblot.backgammonplyground.ui.board.CheckerPatterns]). Catalin replaced Marble (0.7.15, internal)
 * and Domed: a stored "MARBLE" or "DOMED" reads as [CATALIN].
 */
enum class CheckerStyle(val label: String) { RIMMED("Rimmed"), FLAT("Flat"), DOUBLE_RING("Double ring"), CATALIN("Catalin"), SWIRL("Swirl") }

/** A board made in the board designer; colours are ARGB. */
@Serializable
data class CustomBoard(
    val name: String,
    val frame: Long,
    val surface: Long,
    val pointLight: Long,
    val pointDark: Long,
    val mine: Long,
    val theirs: Long,
    val numbers: Long,
    val highlight: Long,
)

const val CUSTOM_SLOTS = 4

/** Limits of the FSRS Quiz settings (0.11.0): easy and hard times in seconds, and the retention in percent. */
const val SRS_RETENTION_MIN = 70
const val SRS_RETENTION_MAX = 97
/** The Easy | Good | Hard time bar (0.11.4): 1 s up to the bar's maximum [SRS_SCALE_MIN]..[SRS_SCALE_MAX], and Easy < Hard always. */
const val SRS_TIME_MIN = 1
const val SRS_SCALE_MIN = 30
const val SRS_SCALE_MAX = 600
const val SRS_SCALE_STEP = 30

/**
 * Brings the easy and hard boundaries and the bar's maximum (seconds) to a state that fits: a Hard above the maximum raises the
 * maximum (to the next 30 s) when [raiseScale], else is cut to it; Hard is at least 2 s, Easy at least 1 s and below Hard.
 * Returns (easy, hard, scale).
 */
fun fitSrsTimes(easy: Int, hard: Int, scale: Int, raiseScale: Boolean = true): Triple<Int, Int, Int> {
    var sc = scale.coerceIn(SRS_SCALE_MIN, SRS_SCALE_MAX)
    if (raiseScale && hard > sc) sc = (((hard + SRS_SCALE_STEP - 1) / SRS_SCALE_STEP) * SRS_SCALE_STEP).coerceIn(SRS_SCALE_MIN, SRS_SCALE_MAX)
    val h = hard.coerceIn(SRS_TIME_MIN + 1, sc)
    val e = easy.coerceIn(SRS_TIME_MIN, h - 1)
    return Triple(e, h, sc)
}

data class Settings(
    val cpuLevel: CpuLevel = CpuLevel.MISTAKES,
    val matchLength: Int = 5,
    val useCube: Boolean = true,
    val jacoby: Boolean = true,
    val crawford: Boolean = true,
    /** Money games: beavers allowed, and with them raccoons. */
    val beavers: Boolean = false,
    val raccoons: Boolean = false,
    /** Money games: the most automatic doubles in a game (0 = off, see [MatchRules.autoDoubles]). */
    val autoDoubles: Int = 0,
    val reviewStopLevel: ReviewStopLevel = ReviewStopLevel.ERROR,
    val reviewStopPlayer: ReviewStopPlayer = ReviewStopPlayer.YOU,
    val reviewStopType: ReviewStopType = ReviewStopType.BOTH,
    /** Opponent's error and blunder rates for [CpuLevel.MISTAKES]. */
    val mistakes: MistakeRate = MistakeRate.PR8,
    /** The engine the computer plays with in a new match. */
    val opponentEngine: EngineKind = EngineKind.PURETD,
    /** The engine that analyzes games, hints and positions. */
    val analysisEngine: EngineKind = EngineKind.PURETD,
    /** Analyze the computer's decisions too (its PR and review), at the same depths as the human's. Off by default: it doubles the work per move. */
    val cpuAnalysis: Boolean = false,
    /** The player's name in exported .mat files. */
    val playerName: String = "Player",
    /** .mat files: the player first (left column) on export, and the first player preselected as "you" on import. */
    val meFirstInFiles: Boolean = true,
    /** Checker-play analysis depth (XG plies 1-4) and which moves are searched to that depth. */
    val checkerPlies: Int = 3,
    val moveFilter: MoveFilter = MoveFilter.WIDE,
    /** Cube analysis depth (XG plies 1-4); 4-ply halves the cube error of 3-ply against XG. */
    val cubePlies: Int = 4,
    /** Unlimited games' cube decisions: the fast version of [cubePlies] (3-ply first, deeper only when close). */
    val cubeFast: Boolean = false,
    /**
     * Fast T-Roller (Advanced engine settings, 0.11.10; approximate): the cube games stop early once the decision is clear and the luck term of each
     * turn comes from the compact net. Cube decisions only; on the processor and on the GPU alike.
     */
    val fastTRoller: Boolean = false,
    /**
     * Fast search (Advanced engine settings; approximate): inside the 2-, 3- and 4-ply searches a small network picks the 8 most promising
     * plays of each roll and the full network chooses among those. T-Roller's games use it too, with the fused multiply-add, on the processor
     * (the GPU games are not used while it is on). Off by default.
     */
    val smallNet: Boolean = false,
    /** T-Roller's games on the GPU (experimental, Advanced engine settings); used only with a passing [gpuCheck]. */
    val gpuGames: Boolean = false,
    /** During a game the GPU games belong to the background analysis (Advanced engine settings, 0.9.22). */
    val gpuBackground: Boolean = false,
    /** The GPU load limit for T-Roller games, per cent of the time the GPU may be busy (100: no limit). */
    val gpuLoad: Int = 100,
    /** How long an analysis may take (ms, the welcome screen's budget): the speed test recommends the best search within it. */
    val analysisBudget: Int = 1000,
    /** The analysis budget was asked (welcome screen, 0.9.21): an update from an older version shows it once. */
    val budgetAsked: Boolean = false,
    /** Settings → Deep dive: after a run, the best plays no slot follows go into the free slots. */
    val deepDiveAutoBest: Boolean = false,
    /** Deep dive: every version at 1-ply first, then 2-, 3-, 4-ply up to the analysis level (the chart fills early). */
    val deepDiveStaggered: Boolean = false,
    /** Deep dive: an initial pass over every version before the analysis level: 0 off, 1 1-ply, 2 2-ply, 3 3-ply fast. */
    val deepDiveInitial: Int = 1,
    /** Deep dive, the 2D board's "within" count: plays within this equity of the best. */
    val deepDiveClose: Float = 0.02f,
    /** Deep dive grid, Colour mode: how close plays share a square. */
    val deepDiveGridFill: GridFill = GridFill.SOLID,
    /** Deep dive colours; [deepDiveCustomColours] ("AARRGGBB" x5: plays 1-4, too good) are used with [DivePalette.CUSTOM]. */
    val deepDivePalette: DivePalette = DivePalette.STANDARD,
    val deepDiveCustomColours: String = "",
    /** Deep dive comparison: only the followed plays, ply by ply up to [deepDiveCompareMax], a play left once it loses [deepDiveCompareCut]. */
    val deepDiveCompare: Boolean = false,
    val deepDiveCompareMax: Int = 3,
    val deepDiveCompareCut: Float = 0.1f,
    /**
     * The last GPU check: "fma tile|key" when a setting passed ("0 48|..."), "none|key" when none did, "" never run. The key
     * ([gpuCheckKey]) is the GPU code, net, Android build and phone: the check must be run again when any of them changes.
     */
    val gpuCheck: String = "",
    /**
     * Match play's own depths, as [Depth] codes (plies, or a [GameSearch]); -1 = as money games above, which is
     * where they start. Money games keep [checkerPlies], [moveFilter] and [cubePlies].
     */
    val matchChecker: Int = -1,
    val matchCube: Int = -1,
    /**
     * The quiz's own standard (Settings → Quiz → Analysis in the quiz): off = the depths above. On: [Depth] codes for
     * money and match play, -1 = as above. The quiz analyzes at them, and judges what is below the standard by them.
     */
    val quizOwnDepths: Boolean = false,
    val quizChecker: Int = -1,
    val quizCube: Int = -1,
    /** The [com.boldblot.backgammonplyground.core.SEARCH_VERSION] the saved analyses were last checked against; -1 = a new install. */
    val searchVersion: Int = -1,
    val quizMatchChecker: Int = -1,
    val quizMatchCube: Int = -1,
    /** Seconds after which a one-position analysis offers to stop (the search goes on until told). */
    val analysisLimit: Int = 15,
    /** The same for the searches of play: the computer's decisions, Intuition training, autofinish. */
    val playLimit: Int = 5,
    /**
     * Analyses of whole games (during play, in the background, Analyze again): played-out games only for the
     * checker plays the search before them leaves with a close second play (true; from build 86 the toggle's
     * meaning, its key is the old one), or for every decision.
     */
    val gamesOnErrorsOnly: Boolean = true,
    /** Background analysis with T-Roller stops at the gate (before the games); the games are played on a tap in the review. */
    val backgroundGatesOnly: Boolean = true,
    /** The largest equity gap between the best and the second play that [gamesOnErrorsOnly] still plays out. */
    val gamesGap: Float = 0.005f,
    /** The deepest search in a pure race, XG plies, in games only: the computer's play and the analysis during the game (0.10.1; [Depth.inRace]). */
    val raceDepth: Int = Depth.RACE_DEFAULT,
    /** The quiz analyzes a position again, when it comes up, if its analysis is below the standard of Settings → Analysis (build 86). */
    val quizReanalyze: Boolean = false,
    /** Quiz: how many cards after the one shown are analyzed ahead (0 = none; 0.9.25). */
    val quizLookAhead: Int = 2,
    /** Quiz: an answer that needs a search stops the look-ahead's card in progress (analyzed again afterwards; 0.9.25). */
    val quizAnswerFirst: Boolean = true,
    /** Analyze Position: a swipe on the board changes the checkers on the opposite point of the board (build 86). */
    val oppositeSwipe: Boolean = false,
    /** Debug: a spinner in the top left corner for each call into the engine, with the analysis queue (build 86). */
    val analysisIndicator: Boolean = false,
    /** With [quizReanalyze]: analyses read from other programs' files (XG, GNU) stay as they are. */
    val quizKeepForeign: Boolean = true,
    /** What My positions' average error counts per position (build 86); it feeds the Adaptive levels. */
    val averageBasis: com.boldblot.backgammonplyground.core.AverageBasis = com.boldblot.backgammonplyground.core.AverageBasis.ORIGINAL_AND_LAST,
    /** A small ± beside cube decisions that came from played-out games: tap for their standard error. */
    val showCubeSpread: Boolean = false,
    /** The colours of inaccuracies, errors and blunders; [severityCustom] ("RRGGBB" x3) are used with [SeverityPalette.CUSTOM]. */
    val severityPalette: SeverityPalette = SeverityPalette.PLYGROUND,
    val severityCustom: String = "",
    /** A review's list of moves: a mistake colours its whole row. */
    val severityRows: Boolean = true,
    /** A review shows the strip of the game's errors in place of the view buttons. */
    val errorStrip: Boolean = false,
    /** Shared pictures with an analysis print win / gammon / backgammon chances under each play (build 84). */
    val shareChances: Boolean = true,
    val blunderSort: BlunderSort = BlunderSort.BIGGEST,
    /** The order of a My positions folder: newest saved, or the biggest error made in the game (positions without one last). */
    val positionsSort: PositionsSort = PositionsSort.NEWEST,
    val autoFinishSpeed: AutoFinishSpeed = AutoFinishSpeed.S03,
    val autoFinishDepth: AutoFinishDepth = AutoFinishDepth.ONE,
    /** Every roll (both sides' and the opening roll) is entered by the player instead of rolled. */
    val manualDice: Boolean = false,
    /** Matches with entered dice still count in statistics and rating (otherwise they are left out). */
    val manualDiceStats: Boolean = false,
    val feedback: FeedbackLevel = FeedbackLevel.ERRORS,
    val trainingMode: TrainingMode = TrainingMode.AFTER_GAME,
    val intuitionDepth: IntuitionDepth = IntuitionDepth.SAME,
    /** Wait for the player to dismiss the prompt before the computer continues. */
    val pauseOnMistake: Boolean = true,
    /** The mistake prompt draws the best move's arrows too (otherwise only the played move's). */
    val bestMoveArrows: Boolean = false,
    /** The summary after each game of a match or session (the end of a match always shows one). */
    val gameSummary: Boolean = true,
    /** Roll automatically when no cube decision is possible. */
    val autoRoll: Boolean = true,
    /** Submit the move as soon as it is complete (otherwise a Done button is shown). */
    val autoConfirm: Boolean = false,
    /** Play the human's move automatically when the roll can only be played one way. */
    val autoForced: Boolean = true,
    val animation: AnimationSpeed = AnimationSpeed.NORMAL,
    val showPips: Boolean = true,
    /** Shared pictures on a dark grey background with light text (key share_dark). */
    val shareDark: Boolean = false,
    /** Win/gammon chances meter during play (off by default: it is a hint). */
    val meter: MeterMode = MeterMode.OFF,
    /** Analysis while nothing is shown during play ([analyzesInBackground]). */
    val analysisTiming: AnalysisTiming = AnalysisTiming.BACKGROUND,
    /** Play the human's bear-off for them once contact is broken (the analysis engine's best play). */
    val autoBearOff: Boolean = false,
    val cpuArrows: CpuArrows = CpuArrows.UNTIL_MOVE,
    /** Double and Pass ask for confirmation (a bar across the board). */
    val confirmDouble: Boolean = true,
    val confirmPass: Boolean = true,
    val blunderList: BlunderListLevel = BlunderListLevel.BLUNDERS,
    val errorsMode: ErrorsMode = ErrorsMode.MANUAL,
    /**
     * New errors' minimum (weighted, as PR counts it): what goes to New errors (Manual), or to My positions
     * (Fixed threshold); the floor of Adaptive and Top X. Replaces [blunderList] (0.7.11), which set its start.
     */
    val errorMin: Float = XgRulesDefaults.BLUNDER,
    /** Adaptive: errors above this share of My positions' average error go in. */
    val adaptiveRatio: Float = 0.9f,
    /** Top X per match: how many errors of a match (or money session) go in. */
    val topX: Int = 3,
    /** The automatic methods: New errors keeps this many of the errors left out, newest first. */
    val excludedKeep: Int = 50,
    /** Top X per match: errors filed so far, per match ("id:count"; the newest matches only). */
    val topXFiled: Set<String> = emptySet(),
    val errorsSort: ErrorsSort = ErrorsSort.SPLIT,
    /** Marked decisions, once analyzed, go through the automatic filing too (autofilters, the methods); off: they wait in New Marked. */
    val fileMarked: Boolean = true,
    /** Per set ("setId:index"): where a quiz in the set's order with a number of positions carries on. */
    val setQuizNext: Set<String> = emptySet(),
    val quizCorrect: QuizCorrect = QuizCorrect.NOT_ERROR,
    /** [QuizCorrect.FIXED]: an answer costing up to this is right. */
    val quizFixedError: Float = 0.04f,
    /** [QuizCorrect.ADAPTIVE]: an answer costing up to this share of My positions' average error is right (never below the error threshold). */
    val quizAdaptiveRatio: Float = 0.2f,
    /** Answers that are not right but cost no more than this level are neutral; at or below the right level nothing is. */
    val quizNeutral: QuizNeutral = QuizNeutral.NOT_BLUNDER,
    /** [QuizNeutral.FIXED]: an answer costing up to this is neutral. */
    val quizNeutralFixedError: Float = 0.08f,
    /** [QuizNeutral.ADAPTIVE]: an answer costing up to this share of My positions' average error is neutral (never below the error threshold). */
    val quizNeutralAdaptiveRatio: Float = 0.5f,
    val trainingPlan: TrainingPlan = TrainingPlan.CUSTOM,
    /** The quiz brings missed positions back until each has been answered right. */
    val quizRepeat: Boolean = false,
    /** Quiz answers to the player's own cube decisions, and to the opponent's doubles. */
    val quizMyCube: QuizMyCube = QuizMyCube.FULL,
    val quizTheirCube: QuizTheirCube = QuizTheirCube.TAKE_PASS,
    /**
     * "Move to Learned": a position whose quiz balance (right minus missed) reaches [quizDeleteAt] leaves
     * My positions: into Learned ([quizLearned]), or deleted at once when Learned is off.
     */
    val quizAutoDelete: Boolean = false,
    val quizDeleteAt: Int = 3,
    /** Learned positions are kept (out of the quiz and the folders) until [learnedKeep] newer ones push them out. */
    val quizLearned: Boolean = true,
    val learnedKeep: Int = 50,
    /** The saved quick quiz ([com.boldblot.backgammonplyground.ui.positions.QuizSpec.encode]); blank = the default. */
    val quickQuiz: String = "",
    /** The Quick quiz button on the main screen: to the right of My positions (or the left). */
    val quickQuizRight: Boolean = true,
    /**
     * Align Quick Quiz (0.11.7): with spaced repetition on, the Quick quiz button asks the Due order
     * ([com.boldblot.backgammonplyground.ui.positions.QuizSpec.ALIGNED]) instead of the saved quick quiz. On for new installs
     * only (decided when the key is first read); off for existing users.
     */
    val srsAlignQuick: Boolean = false,
    /** While aligned, the Quick quiz button shows what is due: red with a white bolt, or white with a green one when nothing is. */
    val srsQuickColours: Boolean = true,
    /** While aligned, the Quick quiz button shows how many positions are waiting instead of the bolt (0.11.8). */
    val srsQuickCount: Boolean = false,
    /**
     * While aligned, how many positions the Quick quiz button asks: one of [com.boldblot.backgammonplyground.ui.positions.QuizSpec.SIZES]
     * (10, 20, 30; 0 = all that are due, then today's new ones). Any other stored value reads as 20.
     */
    val srsQuickLimit: Int = 20,
    /** When false, only the first answer to each card in a round counts in the quiz score and statistics; repeats are practice. */
    val srsCountRepeats: Boolean = false,
    /** The timed quiz's time per position, as last chosen in the quiz menu. */
    val quizTimeSeconds: Int = 60,
    /** Whether a timed quiz's results are kept (counts, last answers, Learned, statistics), as last chosen. */
    val quizTimedRecord: Boolean = true,
    /** Spaced repetition: the Due order in the quiz and its dates (0.11.0). */
    val srsEnabled: Boolean = true,
    /** The share of positions you should still remember when they come back, 70 to 97 (the presets are [ReviewIntensity]). */
    val srsRetentionPct: Int = 88,
    /** How an answer is graded when it is given ([com.boldblot.backgammonplyground.core.Fsrs.GradeRules]); the grade is kept with the answer. */
    val srsUseTime: Boolean = true,
    val srsEasyUnderSec: Int = 10,
    val srsHardOverSec: Int = 30,
    /** The time bar's maximum in Settings → FSRS Quiz (0.11.4), 30 to 600 s; Hard never goes past it. */
    val srsTimeScaleSec: Int = 60,
    val srsNeutralGrade: com.boldblot.backgammonplyground.core.Fsrs.Rating = com.boldblot.backgammonplyground.core.Fsrs.Rating.HARD,
    /** Mastered (0.11.1): its memory lasts this many days (stability) with no lapse for 180 days; with spaced repetition on this decides Learned instead of the balance. */
    val srsMasteredDays: Int = 90,
    /** Recurring trouble: forgotten this many times; 0 = no badge. */
    val srsLeechLapses: Int = 4,
    /** Mirror the board at random on each Due card. */
    val srsFlip: Boolean = false,
    /** Positions answered for the first time each day by the Due quiz; 0 = no limit. */
    val srsNewPerDay: Int = 10,
    val boardTheme: BoardTheme = BoardTheme.GRAY,
    val checkerSide: CheckerSide = CheckerSide.FIRST,
    val checkerStyle: CheckerStyle = CheckerStyle.RIMMED,
    /** The board designer's save slots ([CUSTOM_SLOTS]; null = empty) and the one in use with [BoardTheme.CUSTOM]. */
    val customBoards: List<CustomBoard?> = List(CUSTOM_SLOTS) { null },
    val customSlot: Int = 0,
    /** Bear off to the left: your home board on the left (checkers move clockwise) instead of the right. */
    val mirrorBoard: Boolean = false,
    /** The version name whose welcome screen was last seen ("" = none yet). */
    val welcomeSeen: String = "",
    /** Advanced engine settings: threads for the game's searches and the background analysis (0 = default). */
    val gameThreads: Int = 0,
    val backgroundThreads: Int = 0,
    /** The background analysis runs during play (its own slot, PureTD only); otherwise between games. */
    val analyzeDuringPlay: Boolean = true,
    val backgroundPriority: BackgroundPriority = BackgroundPriority.LOW,
    /** PureTD's network size, and money checker plays scored with its cubeful network (Advanced engine settings). */
    val puretdNet: PureTdNet = PureTdNet.WIDE,
    val cubefulCheckers: Boolean = true,
    /** The Standard and Pruned searches are offered (Advanced engine settings); off, saved ones run as Fast ([Depth.offered]). */
    val slowModes: Boolean = false,
    /** In the Crawford game a "CRAWFORD" sign stands on the bar instead of the cube (off: the bar is empty). */
    val crawfordSign: Boolean = true,
    /** Errors in equity or in thousandths of it (mEq), everywhere. */
    val errorUnit: ErrorUnit = ErrorUnit.EQ,
    val goodLuck: GoodLuck = GoodLuck.HORSESHOE,
    val badLuck: BadLuck = BadLuck.POOP,
    /** The opponent's luck is marked as it is for me: a good roll of theirs as bad luck. */
    val luckFromMySide: Boolean = false,
    /** The quick cube check before the deep one during play ([QuickCubeCheck]). */
    val quickCubeCheck: QuickCubeCheck = QuickCubeCheck.OFF,
    /** The quiz shows the position's labels under the board. */
    val quizLabels: Boolean = true,
    /** The last finished speed test: when (0 = never) and what it recommended ("checker play 3-ply, pruned, cube decisions 3-ply"). */
    val speedTestAt: Long = 0L,
    val speedTestResult: String = "",
    /** The speed test's timings: "c,m,code=easy/average/hard" (ms) per level measured, ";" between (c, m: 1 or 0). */
    val speedTestTimes: String = "",
    /** Landscape: the side column (players, Undo / Done, menus) right of the board instead of left. */
    val railRight: Boolean = false,
    /** Landscape: Undo on the board and Done by the dice, instead of as chips in the side column. */
    val onBoardMoveButtons: Boolean = false,
    /** The most games kept in the Match Library; the oldest go first. 0 = no limit. */
    val libraryMax: Int = 100,
    /** The most positions My positions takes (Learned ones do not count); past it no new ones go in. 0 = no limit. */
    val positionsMax: Int = 1000,
    /** The Match Library's filter ([LibraryFilter.encode]; blank = everything) and order; the game quiz's match list uses them too. */
    val libraryFilter: String = "",
    val librarySort: LibrarySort = LibrarySort.NEWEST,
    /** The game quiz's choices as last started ([com.boldblot.backgammonplyground.ui.positions.GameQuizSpec.encode], without the match). */
    val gameQuiz: String = "",
    /** Minimum weighted equity error for [FeedbackLevel.CUSTOM] (default 0.050 = 50 mEq). */
    val feedbackCustomError: Float = 0.05f,
    /** Match scores in My positions, the quiz and exports as "2-away, 3-away" instead of the score and the match length. */
    val scoreAway: Boolean = false,
    /** Show the Played/Best action bar in games, reviews, New errors and My positions (quiz results always show it). */
    val showPlayedBest: Boolean = false,
    /** The game screen has arrows to look at (and mark) the positions of earlier turns. */
    val pastPositions: Boolean = true,
    /** Learning tools: the Temperature map's depth (XG plies 1-3) and the equity swing that makes a joker. */
    val tempDepth: Int = 2,
    val tempJoker: Float = 0.3f,
    /** The Temperature map's squares show their equity. */
    /** Its colours: shades each way (1-3), where the pale and the dark shade start, and the pair of colours. */
    val tempSteps: Int = 3,
    val tempPale: Float = 0.1f,
    val tempDark: Float = 0.6f,
    val tempPalette: Int = 0,
    val tempNumbers: Boolean = true,
    /** Its practice asks for every roll (above or below the average), not only jokers and anti-jokers. */
    val practiceAllRolls: Boolean = false,
    /** The game screen has the book button for the learning tools (off: they stay in the ⋮ menu). */
    val learningButton: Boolean = true,
    /** Analyze Position's saved scores ([com.boldblot.backgammonplyground.core.FavouriteScores]). */
    val favouriteScores: String = "",
    /** Automatic labels turned off in Settings → My positions ([com.boldblot.backgammonplyground.core.AutoLabel] names): hidden everywhere. */
    val labelsOff: Set<String> = emptySet(),
    /** The player's own labels, in their order. */
    val myLabels: List<String> = emptyList(),
    /** This installation, for sync with another device ("" = not synced yet). */
    val syncDeviceId: String = "",
    /** When [myLabels] and [customBoards] last changed, so that sync keeps the newer lists (0 = not since sync came). */
    val syncLabelsAt: Long = 0,
    val syncBoardsAt: Long = 0,
    /** Stored player profiles as JSON ([com.boldblot.backgammonplyground.core.Profiles]), and when they last changed here. */
    val playerProfilesJson: String = "[]",
    val syncProfilesAt: Long = 0,
    /** The blunder list's filter (label keys). */
    val blunderFilter: Set<String> = emptySet(),
    /** The filter of the folders of My positions (one for all of them) and of Learned, kept between visits. */
    val positionsFilter: Set<String> = emptySet(),
    val learnedFilter: Set<String> = emptySet(),
    /** Learned's order. */
    val learnedSort: PositionsSort = PositionsSort.NEWEST,
    /** Checker blunders and Cube blunders were made in My positions (once; no longer made). */
    val builtInFolders: Boolean = false,
    /** The 0.7.4 folder changes were made ([com.boldblot.backgammonplyground.data.Positions.migrateFolders074]). */
    val folders074: Boolean = false,
    /** The games stored before 0.10.10 were given their luck-adjusted result ([Repository.backfillLuckAdjusted]). */
    val luckBackfilled: Boolean = false,
    /** Quiz statistics, the answers chart: per day, week or month, and how many of them. */
    val quizAnswersUnit: QuizBucket = QuizBucket.DAY,
    val quizAnswersCount: Int = QuizBucket.DAY.usual,
) {
    /** The name set in Data and help, or null while it is blank or the default. */
    val chosenName: String? get() = playerName.trim().takeIf { it.isNotEmpty() && it != "Player" }

    /** The label keys in use: the automatic ones not turned off, then the player's own. */
    val labelKeys: List<String>
        get() = com.boldblot.backgammonplyground.core.AutoLabel.entries.filter { it.name !in labelsOff }.map { it.name } +
            myLabels.map { com.boldblot.backgammonplyground.core.Labels.myKey(it) }

    /** [keys] without the labels turned off or deleted. */
    fun visible(keys: Set<String>): Set<String> = labelKeys.toSet().let { in_ -> keys.filterTo(HashSet()) { it in in_ || com.boldblot.backgammonplyground.core.Labels.isId(it) } }

    /**
     * These settings under [plan]. A plan's level becomes the minimum error and the quiz's fixed level; Adaptive
     * and Top X would treat it as a mere floor, so they give way to the fixed threshold. Custom changes nothing else.
     */
    fun withPlan(plan: TrainingPlan): Settings {
        val level = plan.level ?: return copy(trainingPlan = plan)
        return copy(
            trainingPlan = plan, errorMin = level, quizCorrect = QuizCorrect.FIXED, quizFixedError = level,
            errorsMode = if (errorsMode == ErrorsMode.MANUAL) ErrorsMode.MANUAL else ErrorsMode.AUTOMATIC,
        )
    }

    /** Whether an answer costing [error] (after the 1-point factor) is right; [average] is My positions' average error (Adaptive). */
    fun quizRight(error: Float, average: Float?): Boolean = when (quizCorrect) {
        QuizCorrect.NOT_ERROR -> !com.boldblot.backgammonplyground.core.XgRules.severity(error).atLeast(com.boldblot.backgammonplyground.core.Severity.ERROR)
        QuizCorrect.BEST_ONLY -> error < 0.0005f
        QuizCorrect.FIXED -> error <= quizFixedError
        QuizCorrect.ADAPTIVE -> error <= com.boldblot.backgammonplyground.core.NewErrors.adaptiveThreshold(
            com.boldblot.backgammonplyground.core.NewErrors.MIN_ERROR, quizAdaptiveRatio, average,
        )
    }

    /** The chance of recalling a position when the Due quiz brings it back, as a fraction. */
    val srsRetention: Double get() = srsRetentionPct.coerceIn(SRS_RETENTION_MIN, SRS_RETENTION_MAX) / 100.0

    /** The rules that grade an answer when it is given (Settings → FSRS Quiz). */
    val srsRules: com.boldblot.backgammonplyground.core.Fsrs.GradeRules
        get() = com.boldblot.backgammonplyground.core.Fsrs.GradeRules(srsUseTime, srsEasyUnderSec * 1000L, srsHardOverSec * 1000L, srsNeutralGrade)

    /** Up to what cost (after the 1-point factor) an answer that is not right is neutral. */
    fun quizNeutralLevel(average: Float?): Float = when (quizNeutral) {
        QuizNeutral.NOT_ERROR -> com.boldblot.backgammonplyground.core.XgRules.ERROR_THRESHOLD
        QuizNeutral.NOT_BLUNDER -> com.boldblot.backgammonplyground.core.XgRules.BLUNDER_THRESHOLD
        QuizNeutral.FIXED -> quizNeutralFixedError
        QuizNeutral.ADAPTIVE -> com.boldblot.backgammonplyground.core.NewErrors.adaptiveThreshold(
            com.boldblot.backgammonplyground.core.NewErrors.MIN_ERROR, quizNeutralAdaptiveRatio, average,
        )
    }

    /** The verdict on an answer costing [error] (after the 1-point factor): right, neutral (up to the neutral level) or wrong. */
    fun quizVerdict(error: Float, average: Float?): QuizVerdict = when {
        quizRight(error, average) -> QuizVerdict.RIGHT
        error <= quizNeutralLevel(average) -> QuizVerdict.NEUTRAL
        else -> QuizVerdict.WRONG
    }

    /** Whether the quiz needs My positions' average error to judge an answer. */
    val quizNeedsAverage: Boolean get() = quizCorrect == QuizCorrect.ADAPTIVE || quizNeutral == QuizNeutral.ADAPTIVE

    /** What a new error must cost to enter New errors: the minimum with Manual; any error with the automatic methods (kept on a rolling list). */
    val newErrorsMin: Float get() = if (errorsMode == ErrorsMode.MANUAL) errorMin else XgRulesDefaults.ERROR

    /** Top X per match: errors of match [id] filed so far. */
    /** Where set [id]'s next quiz in order carries on (0: the start), and how many its last quiz had (0: all). */
    fun setQuizNextOf(id: Long): Pair<Int, Int> = setQuizNext.firstNotNullOfOrNull { e ->
        e.split(':').takeIf { it.size >= 2 && it[0] == id.toString() }?.let { (it[1].toIntOrNull() ?: 0) to (it.getOrNull(2)?.toIntOrNull() ?: 0) }
    } ?: (0 to 0)

    /** [setQuizNext] with set [id] at [index] after a quiz of [count], keeping the 50 newest sets. */
    fun withSetQuizNext(id: Long, index: Int, count: Int): Set<String> =
        (setQuizNext.filterNot { it.startsWith("$id:") } + "$id:$index:$count").sortedByDescending { it.substringBefore(':').toLongOrNull() ?: 0L }.take(50).toSet()

    fun topXFiledOf(id: Long): Int = topXFiled.firstNotNullOfOrNull { e -> e.split(':').takeIf { it.size == 2 && it[0] == id.toString() }?.get(1)?.toIntOrNull() } ?: 0

    /** [topXFiled] with match [id] at [count], keeping the 30 newest matches. */
    fun withTopXFiled(id: Long, count: Int): Set<String> =
        (topXFiled.filterNot { it.startsWith("$id:") } + "$id:$count").sortedByDescending { it.substringBefore(':').toLongOrNull() ?: 0L }.take(30).toSet()

    val checkerDepth: Depth get() = Depth(checkerPlies, moveFilter).offered(slowModes)
    val cubeDepth: Depth get() = Depth(cubePlies, if (cubeFast && cubePlies > 1) MoveFilter.FAST else MoveFilter.ALL).offered(slowModes)

    /** The analysis depths for a match ([match]) or a money game. */
    fun checkerDepth(match: Boolean): Depth = if (match && matchChecker >= 0) Depth.of(matchChecker).offered(slowModes) else checkerDepth
    fun cubeDepth(match: Boolean): Depth = if (match && matchCube >= 0) Depth.of(matchCube).offered(slowModes) else cubeDepth

    /** The quiz's depths ([quizOwnDepths]), for a match ([match]) or a money game. */
    fun quizCheckerDepth(match: Boolean): Depth =
        (if (match) quizMatchChecker else quizChecker).takeIf { quizOwnDepths && it >= 0 }?.let { Depth.of(it).offered(slowModes) } ?: checkerDepth(match)
    fun quizCubeDepth(match: Boolean): Depth =
        (if (match) quizMatchCube else quizCube).takeIf { quizOwnDepths && it >= 0 }?.let { Depth.of(it).offered(slowModes) } ?: cubeDepth(match)

    /** Both kinds of game in one number ([Depth.dual]): the engine takes the half that fits the position. */
    val checkerCode: Int get() = Depth.dual(checkerDepth.code, checkerDepth(true).code)
    val cubeCode: Int get() = Depth.dual(cubeDepth.code, cubeDepth(true).code)

    /** The depths decisions are analyzed at during play: in Intuition training [intuitionDepth] when set. */
    val playCheckerCode: Int
        get() = intuitionPlies?.let { Depth(it, moveFilter).offered(slowModes).code } ?: checkerCode
    val playCubeCode: Int
        get() = intuitionPlies?.let { Depth(it).offered(slowModes).code } ?: cubeCode
    /** What autofinish plays the human's side with (see [AutoFinishDepth]). */
    val autoCheckerCode: Int
        get() = autoFinishDepth.plies.let { if (it <= 1) Depth(1).code else Depth(it, MoveFilter.NARROW).code }
    val autoCubeCode: Int
        get() = Depth(autoFinishDepth.plies).code
    private val intuitionPlies: Int?
        get() = intuitionDepth.plies.takeIf { it > 0 && trainingMode == TrainingMode.IMMEDIATE }

    /**
     * Nothing about the player's decisions is shown during play, so they need not be analyzed on the
     * spot: "after the match" training, or immediate training with the practice prompt off.
     */
    val quietPlay: Boolean get() = trainingMode == TrainingMode.AFTER_GAME || (trainingMode == TrainingMode.IMMEDIATE && feedback == FeedbackLevel.OFF)
}

/**
 * The defaults of a new installation (from 0.8.15): PureTD's compact 4L network, and match play analyzed at 3-ply, fast.
 * Installations from before keep [Settings]'s defaults.
 */
val NEW_INSTALL = Settings(
    puretdNet = PureTdNet.COMPACT, moveFilter = MoveFilter.FAST, cubeFast = true,
    matchChecker = Depth(3, MoveFilter.FAST).code, matchCube = Depth(3, MoveFilter.FAST).code,
)

/**
 * What a GPU check is valid for: the GPU code (BuildConfig.GPU_CODE, a fingerprint of the shaders, PureTD's C engine and the
 * games search, so an app update that leaves them alone keeps the check; 0.9.24), PureTD net, Android build and phone.
 */
fun gpuCheckKey(net: PureTdNet): String =
    "g${com.boldblot.backgammonplyground.BuildConfig.GPU_CODE}/${net.name}/${android.os.Build.VERSION.INCREMENTAL}/${android.os.Build.MODEL}"

/**
 * The GPU code of builds 102 to 107 (the fingerprint without the JNI bridge, 0.9.26). Their checks were keyed by the build
 * number (102-104), by the older fingerprint that included the bridge (g699d23e2258d, 105-106) or by this one (107).
 */
private const val GPU_CODE_102_107 = "17056f7bc687"

/**
 * GPU code that plays the games exactly as [GPU_CODE_102_107] does, so its checks stay valid: 0.9.27 (3f23f7f327da) only
 * added the GPU load limit's pauses between steps (same values, same timings per step); 0.10.0 (7da79f923330) only took
 * an unused function out of PureTD's bg_engine.c and updated its licence and version files; 0.11.9 (217bcdd55329) made the
 * CPU search faster with bit-identical results (the GPU parity tests pass unchanged); 0.11.10 (395a78682b4e) made the games share work
 * between games and kept a pool of workers, with the same values as before (the GPU parity tests pass unchanged; its Fast T-Roller option
 * is off by default and has its own luck net, which the network check does not use); the build after 0.11.10 (463741a59569) played the roll thrown low die first
 * on the processor and in the check, as the GPU does (build 155's check compared the other order and failed at random on ties, see
 * [GPU_CODE_FLAKY_CHECK]); splitting the persistent worker pool by priority class (d6f32f8c3f8f) keeps bit-identical results (the GPU
 * parity tests pass unchanged); the selective L3 pruning, batch dedup and checker T-Roller waves (afe98f1e0e8f) keep CPU/GPU parity; the fused
 * multiply-add and the small network for searches (33596f198388) change only the searches' values: the games stay exact (the GPU parity tests
 * pass unchanged), and with the fast search on the games run on the processor.
 */
private val GPU_CODE_SAME_GAMES = setOf(GPU_CODE_102_107, "3f23f7f327da", "7da79f923330", "217bcdd55329", "395a78682b4e", "463741a59569", "d6f32f8c3f8f", "afe98f1e0e8f", "33596f198388")

/** Build 155's GPU check failed at random (about one run in two) on exact ties: a "none" it stored is not a verdict on the phone. */
private const val GPU_CODE_FLAKY_CHECK = "395a78682b4e"

/**
 * Whether a stored check [key] is valid now ([gpuCheckKey], or a key of builds 102 on while the games are unchanged); [result] is the
 * stored verdict ("none" when no setting passed), which build 155's check got wrong at random.
 */
fun gpuCheckValid(key: String, net: PureTdNet, result: String = ""): Boolean {
    if (key == gpuCheckKey(net)) return true
    if (result == "none" && key.substringBefore('/') == "g$GPU_CODE_FLAKY_CHECK") return false
    if (com.boldblot.backgammonplyground.BuildConfig.GPU_CODE !in GPU_CODE_SAME_GAMES) return false
    if (key.substringAfter('/') != gpuCheckKey(net).substringAfter('/')) return false
    val first = key.substringBefore('/')
    return first == "g699d23e2258d" || (first.startsWith("g") && first.drop(1) in GPU_CODE_SAME_GAMES) ||
        first.toIntOrNull() in 102..104
}

/** Why the GPU games are off although they are switched on: null when they can run ([gpuSetting] not null) or are off. */
fun Settings.gpuOffReason(net: PureTdNet = puretdNet): String? {
    if (!gpuGames || gpuSetting(net) != null) return null
    val key = gpuCheck.substringAfter('|', "")
    return when {
        gpuCheck.isEmpty() -> "never checked"
        !gpuCheckValid(key, net, gpuCheck.substringBefore('|')) -> "the last check was for other GPU code, network, Android build or phone ($key)"
        else -> "the last check found no exact setting faster than the processor"
    }
}

/** The setting the last GPU check chose for [net] here, or null (none passed, never run, or run for another version, net or phone). */
fun Settings.gpuSetting(net: PureTdNet = puretdNet): com.boldblot.backgammonplyground.engine.EngineService.GpuSetting? {
    val (r, key) = gpuCheck.split('|', limit = 2).takeIf { it.size == 2 } ?: return null
    if (!gpuCheckValid(key, net, r)) return null
    val p = r.split(' ').takeIf { it.size == 2 } ?: return null
    return com.boldblot.backgammonplyground.engine.EngineService.GpuSetting(p[0] == "1", p[1])
}

/**
 * A depth setting of 0.9.20 or earlier with a games search that T-Roller replaced (3/36/7 ... 3/288/11): 3-ply fast, quick on
 * any phone (those searches took 5 to 15 s a move on phones); the budget screen shown once after the update lets the speed test
 * choose. Other codes (plies, fast, T-Roller, -1 = as for unlimited games) stay as they are.
 */
fun successorCode(code: Int): Int {
    if (code < 0) return code
    val s = Depth.of(code).search ?: return code
    return if (GameSearch.isTRoller(s) || s.games == 0) code else Depth(3, MoveFilter.FAST).code
}

private val Context.dataStore by preferencesDataStore("settings")


class SettingsStore(private val context: Context) {

    private object Keys {
        val level = stringPreferencesKey("cpu_level")
        val length = intPreferencesKey("match_length")
        val cube = booleanPreferencesKey("use_cube")
        val jacoby = booleanPreferencesKey("jacoby")
        val crawford = booleanPreferencesKey("crawford")
        val beavers = booleanPreferencesKey("beavers")
        val raccoons = booleanPreferencesKey("raccoons")
        val autoDoubles = intPreferencesKey("auto_doubles")
        val reviewStopLevel = stringPreferencesKey("review_stop_level")
        val reviewStopPlayer = stringPreferencesKey("review_stop_player")
        val reviewStopType = stringPreferencesKey("review_stop_type")
        val cpuAnalysis = booleanPreferencesKey("analyze_cpu")
        val opponentEngine = stringPreferencesKey("opponent_engine")
        val analysisEngine = stringPreferencesKey("analysis_engine")
        val playerName = stringPreferencesKey("player_name")
        val meFirstInFiles = booleanPreferencesKey("me_first_in_files")
        val checkerPlies = intPreferencesKey("checker_plies")
        val moveFilter = stringPreferencesKey("move_filter")
        val welcomeSeen = stringPreferencesKey("welcome_shown_version")
        val cubePlies = intPreferencesKey("cube_plies")
        val cubeFast = booleanPreferencesKey("cube_fast")
        val gpuGames = booleanPreferencesKey("gpu_games")
        val fastTRoller = booleanPreferencesKey("fast_troller")
        val smallNet = booleanPreferencesKey("small_net")
        val gpuBackground = booleanPreferencesKey("gpu_background")
        val gpuLoad = intPreferencesKey("gpu_load")
        val analysisBudget = intPreferencesKey("analysis_budget")
        val deepDiveAutoBest = booleanPreferencesKey("deep_dive_auto_best")
        val deepDiveStaggered = booleanPreferencesKey("deep_dive_staggered")
        val deepDiveClose = floatPreferencesKey("deep_dive_close")
        val deepDiveGridFill = stringPreferencesKey("deep_dive_grid_fill")
        val deepDivePalette = stringPreferencesKey("deep_dive_palette")
        val deepDiveCustomColours = stringPreferencesKey("deep_dive_custom_colours")
        val deepDiveInitial = intPreferencesKey("deep_dive_initial")
        /** [deepDiveInitial] was saved since 1-ply became its default: what an older version saved is not a choice. */
        val deepDiveInitialChosen = booleanPreferencesKey("deep_dive_initial_chosen")
        val deepDiveCompare = booleanPreferencesKey("deep_dive_compare")
        val deepDiveCompareMax = intPreferencesKey("deep_dive_compare_max")
        val deepDiveCompareCut = floatPreferencesKey("deep_dive_compare_cut")
        val budgetAsked = booleanPreferencesKey("budget_asked")
        val gpuCheck = stringPreferencesKey("gpu_check")
        val matchChecker = intPreferencesKey("match_checker_depth")
        val matchCube = intPreferencesKey("match_cube_depth")
        val quizOwnDepths = booleanPreferencesKey("quiz_own_depths")
        val quizChecker = intPreferencesKey("quiz_checker_depth")
        val quizCube = intPreferencesKey("quiz_cube_depth")
        val searchVersion = intPreferencesKey("search_version")
        val quizMatchChecker = intPreferencesKey("quiz_match_checker_depth")
        val quizMatchCube = intPreferencesKey("quiz_match_cube_depth")
        val analysisLimit = intPreferencesKey("analysis_limit_seconds")
        val playLimit = intPreferencesKey("play_limit_seconds")
        val gamesOnErrorsOnly = booleanPreferencesKey("games_on_errors_only")
        val backgroundGatesOnly = booleanPreferencesKey("background_gates_only")
        val gamesGap = floatPreferencesKey("games_gap")
        val raceDepth = intPreferencesKey("race_depth")
        /** [raceDepth] was saved since 3-ply became its default (0.10.3): what 0.10.1-0.10.2 saved is not a choice. */
        val raceDepthChosen = booleanPreferencesKey("race_depth_chosen")
        val quizReanalyze = booleanPreferencesKey("quiz_reanalyze")
        val quizLookAhead = intPreferencesKey("quiz_look_ahead")
        val quizAnswerFirst = booleanPreferencesKey("quiz_answer_first")
        val oppositeSwipe = booleanPreferencesKey("opposite_swipe")
        val analysisIndicator = booleanPreferencesKey("analysis_indicator")
        val quizKeepForeign = booleanPreferencesKey("quiz_keep_foreign")
        val averageBasis = stringPreferencesKey("average_basis")
        val showCubeSpread = booleanPreferencesKey("show_cube_spread")
        val severityPalette = stringPreferencesKey("severity_palette")
        val severityCustom = stringPreferencesKey("severity_custom")
        val severityRows = booleanPreferencesKey("severity_rows")
        val errorStrip = booleanPreferencesKey("error_strip")
        val shareChances = booleanPreferencesKey("share_chances")
        val errorRate = floatPreferencesKey("mistake_errors")
        val blunderRate = floatPreferencesKey("mistake_blunders")
        val mistakeCheckerPlies = intPreferencesKey("mistake_checker_plies")
        val mistakeCubePlies = intPreferencesKey("mistake_cube_plies")
        val maxMistake = floatPreferencesKey("mistake_max")
        val blunderSort = stringPreferencesKey("blunder_sort")
        val positionsSort = stringPreferencesKey("positions_sort")
        val autoFinish = stringPreferencesKey("autofinish_speed")
        val autoFinishDepth = stringPreferencesKey("autofinish_depth")
        val intuitionDepth = stringPreferencesKey("intuition_depth")
        val manualDice = booleanPreferencesKey("manual_dice")
        val manualDiceStats = booleanPreferencesKey("manual_dice_stats")
        val feedback = stringPreferencesKey("feedback")
        val trainingMode = stringPreferencesKey("training_mode")
        val pause = booleanPreferencesKey("pause_on_mistake")
        val bestArrows = booleanPreferencesKey("best_move_arrows")
        val gameSummary = booleanPreferencesKey("game_summary")
        val autoRoll = booleanPreferencesKey("auto_roll")
        val autoConfirm = booleanPreferencesKey("auto_confirm")
        val autoForced = booleanPreferencesKey("auto_forced")
        val animation = stringPreferencesKey("animation")
        val pips = booleanPreferencesKey("show_pips")
        val shareDark = booleanPreferencesKey("share_dark")
        /** Build 37 and earlier: the meter on or off (on showed the numbers). */
        val oldMeter = booleanPreferencesKey("show_meter")
        val meter = stringPreferencesKey("meter_mode")
        val analysisTiming = stringPreferencesKey("analysis_timing")
        val autoBearOff = booleanPreferencesKey("auto_bear_off")
        val cpuArrows = stringPreferencesKey("cpu_arrows")
        val confirmDouble = booleanPreferencesKey("confirm_double")
        val confirmPass = booleanPreferencesKey("confirm_pass")
        val blunderList = stringPreferencesKey("blunder_list_level")
        val errorsMode = stringPreferencesKey("errors_mode")
        val errorMin = floatPreferencesKey("error_min")
        val adaptiveRatio = floatPreferencesKey("adaptive_ratio")
        val topX = intPreferencesKey("top_x")
        val excludedKeep = intPreferencesKey("excluded_keep")
        val topXFiled = androidx.datastore.preferences.core.stringSetPreferencesKey("top_x_filed")
        val errorsSort = stringPreferencesKey("errors_sort")
        val fileMarked = booleanPreferencesKey("file_marked")
        val setQuizNext = androidx.datastore.preferences.core.stringSetPreferencesKey("set_quiz_next")
        val quizCorrect = stringPreferencesKey("quiz_correct")
        val quizFixedError = floatPreferencesKey("quiz_fixed_error")
        val quizAdaptiveRatio = floatPreferencesKey("quiz_adaptive_ratio")
        val quizNeutral = stringPreferencesKey("quiz_neutral")
        val quizNeutralFixedError = floatPreferencesKey("quiz_neutral_fixed_error")
        val quizNeutralAdaptiveRatio = floatPreferencesKey("quiz_neutral_adaptive_ratio")
        val trainingPlan = stringPreferencesKey("training_plan")
        val quizRepeat = booleanPreferencesKey("quiz_repeat")
        val quizMyCube = stringPreferencesKey("quiz_my_cube")
        val quizTheirCube = stringPreferencesKey("quiz_their_cube")
        val quizAutoDelete = booleanPreferencesKey("quiz_auto_delete")
        val quizDeleteAt = intPreferencesKey("quiz_delete_at")
        val quizLearned = booleanPreferencesKey("quiz_learned")
        val learnedKeep = intPreferencesKey("learned_keep")
        val quickQuiz = stringPreferencesKey("quick_quiz")
        val quickQuizRight = booleanPreferencesKey("quick_quiz_right")
        val srsAlignQuick = booleanPreferencesKey("srs_align_quick")
        val srsQuickColours = booleanPreferencesKey("srs_quick_colours")
        val srsQuickCount = booleanPreferencesKey("srs_quick_count")
        val srsQuickLimit = intPreferencesKey("srs_quick_limit")
        val srsCountRepeats = booleanPreferencesKey("srs_count_repeats")
        val quizTimeSeconds = intPreferencesKey("quiz_time_seconds")
        val quizTimedRecord = booleanPreferencesKey("quiz_timed_record")
        val srsEnabled = booleanPreferencesKey("srs_enabled")
        val srsRetentionPct = intPreferencesKey("srs_retention_pct")
        val srsUseTime = booleanPreferencesKey("srs_use_time")
        val srsEasyUnderSec = intPreferencesKey("srs_easy_under_sec")
        val srsHardOverSec = intPreferencesKey("srs_hard_over_sec")
        val srsTimeScaleSec = intPreferencesKey("srs_time_scale_sec")
        val srsNeutralGrade = stringPreferencesKey("srs_neutral_grade")
        val srsMasteredDays = intPreferencesKey("srs_mastered_days")
        val srsLeechLapses = intPreferencesKey("srs_leech_lapses")
        val srsFlip = booleanPreferencesKey("srs_flip")
        val srsNewPerDay = intPreferencesKey("srs_new_per_day")
        val theme = stringPreferencesKey("board_theme")
        val checker = stringPreferencesKey("checker_color")
        val checkerStyle = stringPreferencesKey("checker_style")
        val customBoards = stringPreferencesKey("custom_boards")
        val customSlot = intPreferencesKey("custom_slot")
        val mirror = booleanPreferencesKey("mirror_board")
        val gameThreads = intPreferencesKey("game_threads")
        val backgroundThreads = intPreferencesKey("background_threads")
        val analyzeDuringPlay = booleanPreferencesKey("analyze_during_play")
        val backgroundPriority = stringPreferencesKey("background_priority")
        val puretdNet = stringPreferencesKey("puretd_net")
        val cubefulCheckers = booleanPreferencesKey("cubeful_checkers")
        val slowModes = booleanPreferencesKey("slow_analysis_modes")
        val crawfordSign = booleanPreferencesKey("crawford_sign")
        val errorUnit = stringPreferencesKey("error_unit")
        val goodLuck = stringPreferencesKey("luck_good")
        val badLuck = stringPreferencesKey("luck_bad")
        val luckFromMySide = booleanPreferencesKey("luck_my_side")
        val quickCubeCheck = stringPreferencesKey("quick_cube_check")
        val quizLabels = booleanPreferencesKey("quiz_labels")
        val speedTestAt = longPreferencesKey("speed_test_at")
        val speedTestResult = stringPreferencesKey("speed_test_result")
        val speedTestTimes = stringPreferencesKey("speed_test_times")
        val railRight = booleanPreferencesKey("rail_right")
        // "side_move_buttons" (0.7.11–0.7.12, side column instead of on the board) is retired: don't reuse it.
        val onBoardMoveButtons = booleanPreferencesKey("board_move_buttons")
        val libraryMax = intPreferencesKey("library_max")
        val positionsMax = intPreferencesKey("positions_max")
        val libraryFilter = stringPreferencesKey("library_filter")
        val librarySort = stringPreferencesKey("library_sort")
        val gameQuiz = stringPreferencesKey("game_quiz")
        val scoreAway = booleanPreferencesKey("score_away")
        val showPlayedBest = booleanPreferencesKey("show_played_best")
        val feedbackCustomError = floatPreferencesKey("feedback_custom_error")
        val tempDepth = intPreferencesKey("temp_depth")
        val tempJoker = floatPreferencesKey("temp_joker")
        val tempNumbers = booleanPreferencesKey("temp_numbers")
        val tempSteps = intPreferencesKey("temp_steps")
        val tempPale = floatPreferencesKey("temp_pale")
        val tempDark = floatPreferencesKey("temp_dark")
        val tempPalette = intPreferencesKey("temp_palette")
        val practiceAllRolls = booleanPreferencesKey("practice_all_rolls")
        val learningButton = booleanPreferencesKey("learning_button")
        val favouriteScores = stringPreferencesKey("favourite_scores")
        val pastPositions = booleanPreferencesKey("past_positions")
        val labelsOff = stringPreferencesKey("labels_off")
        val myLabels = stringPreferencesKey("my_labels")
        val syncDeviceId = stringPreferencesKey("sync_device_id")
        val syncLabelsAt = androidx.datastore.preferences.core.longPreferencesKey("sync_labels_at")
        val syncBoardsAt = androidx.datastore.preferences.core.longPreferencesKey("sync_boards_at")
        val playerProfiles = stringPreferencesKey("player_profiles")
        val syncProfilesAt = androidx.datastore.preferences.core.longPreferencesKey("sync_profiles_at")
        val blunderFilter = stringPreferencesKey("blunder_filter")
        val positionsFilter = stringPreferencesKey("positions_filter")
        val learnedFilter = stringPreferencesKey("learned_filter")
        val learnedSort = stringPreferencesKey("learned_sort")
        val builtInFolders = booleanPreferencesKey("built_in_folders")
        val folders074 = booleanPreferencesKey("folders_074")
        val luckBackfilled = booleanPreferencesKey("luck_backfilled")
        val quizAnswersUnit = stringPreferencesKey("quiz_answers_unit")
        val quizAnswersCount = intPreferencesKey("quiz_answers_count")
    }

    private fun lines(text: String?): List<String> = text?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

    private inline fun <reified E : Enum<E>> Preferences.enum(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

    private fun read(p: Preferences): Settings {
        // Nothing stored yet: a new installation, which starts from the newer defaults. An installation that has
        // settings keeps the old defaults for the keys it lacks, so updating changes nothing it had.
        val d = if (p.asMap().isEmpty()) NEW_INSTALL else Settings()
        val srsTimes = fitSrsTimes(
            p[Keys.srsEasyUnderSec] ?: d.srsEasyUnderSec, p[Keys.srsHardOverSec] ?: d.srsHardOverSec, p[Keys.srsTimeScaleSec] ?: d.srsTimeScaleSec,
        )
        return Settings(
            cpuLevel = p.enum(Keys.level, d.cpuLevel),
            matchLength = p[Keys.length] ?: d.matchLength,
            useCube = p[Keys.cube] ?: d.useCube,
            jacoby = p[Keys.jacoby] ?: d.jacoby,
            crawford = p[Keys.crawford] ?: d.crawford,
            beavers = p[Keys.beavers] ?: d.beavers,
            raccoons = p[Keys.raccoons] ?: d.raccoons,
            autoDoubles = p[Keys.autoDoubles] ?: d.autoDoubles,
            reviewStopLevel = p.enum(Keys.reviewStopLevel, d.reviewStopLevel),
            reviewStopPlayer = p.enum(Keys.reviewStopPlayer, d.reviewStopPlayer),
            reviewStopType = p.enum(Keys.reviewStopType, d.reviewStopType),
            mistakes = MistakeRate(
                p[Keys.errorRate] ?: d.mistakes.errors, p[Keys.blunderRate] ?: d.mistakes.blunders,
                (p[Keys.mistakeCheckerPlies] ?: d.mistakes.checkerPlies).coerceIn(1, Depth.MAX_SEARCH_PLIES),
                (p[Keys.mistakeCubePlies] ?: d.mistakes.cubePlies).coerceIn(1, Depth.MAX_SEARCH_PLIES),
                p[Keys.maxMistake] ?: d.mistakes.maxMistake,
            ),
            cpuAnalysis = p[Keys.cpuAnalysis] ?: d.cpuAnalysis,
            // GNU BG or Open Sage chosen before 0.10.0: PureTD.
            opponentEngine = p.enum(Keys.opponentEngine, d.opponentEngine).current,
            analysisEngine = p.enum(Keys.analysisEngine, d.analysisEngine).current,
            playerName = p[Keys.playerName] ?: d.playerName,
            meFirstInFiles = p[Keys.meFirstInFiles] ?: d.meFirstInFiles,
            checkerPlies = (p[Keys.checkerPlies] ?: d.checkerPlies).coerceIn(1, Depth.MAX_SEARCH_PLIES),
            // Pruning is on or off now; the older ±0.04 and ±0.08 settings become on.
            moveFilter = p.enum(Keys.moveFilter, d.moveFilter).let { if (it == MoveFilter.ALL || it == MoveFilter.FAST) it else MoveFilter.WIDE },
            cubePlies = (p[Keys.cubePlies] ?: d.cubePlies).coerceIn(1, Depth.MAX_SEARCH_PLIES),
            cubeFast = p[Keys.cubeFast] ?: d.cubeFast,
            gpuGames = p[Keys.gpuGames] ?: d.gpuGames,
            fastTRoller = p[Keys.fastTRoller] ?: d.fastTRoller,
            smallNet = p[Keys.smallNet] ?: d.smallNet,
            gpuBackground = p[Keys.gpuBackground] ?: d.gpuBackground,
            gpuLoad = (p[Keys.gpuLoad] ?: d.gpuLoad).coerceIn(30, 100),
            analysisBudget = p[Keys.analysisBudget] ?: d.analysisBudget,
            deepDiveAutoBest = p[Keys.deepDiveAutoBest] ?: d.deepDiveAutoBest,
            deepDiveStaggered = p[Keys.deepDiveStaggered] ?: d.deepDiveStaggered,
            deepDiveClose = p[Keys.deepDiveClose] ?: d.deepDiveClose,
            deepDiveGridFill = p.enum(Keys.deepDiveGridFill, d.deepDiveGridFill),
            deepDivePalette = p.enum(Keys.deepDivePalette, d.deepDivePalette),
            deepDiveCustomColours = p[Keys.deepDiveCustomColours] ?: d.deepDiveCustomColours,
            // Step up (build 108) on: the initial pass at 1-ply.
            // From 0.9.39 everyone starts at 1-ply once (older versions saved Off with any setting); then the choice stays.
            deepDiveInitial = p[Keys.deepDiveInitial].takeIf { p[Keys.deepDiveInitialChosen] == true } ?: d.deepDiveInitial,
            deepDiveCompare = p[Keys.deepDiveCompare] ?: d.deepDiveCompare,
            deepDiveCompareMax = (p[Keys.deepDiveCompareMax] ?: d.deepDiveCompareMax).coerceIn(1, 4),
            deepDiveCompareCut = p[Keys.deepDiveCompareCut] ?: d.deepDiveCompareCut,
            budgetAsked = p[Keys.budgetAsked] ?: d.budgetAsked,
            gpuCheck = p[Keys.gpuCheck] ?: d.gpuCheck,
            matchChecker = successorCode(p[Keys.matchChecker] ?: d.matchChecker),
            matchCube = successorCode(p[Keys.matchCube] ?: d.matchCube),
            quizOwnDepths = p[Keys.quizOwnDepths] ?: d.quizOwnDepths,
            quizChecker = p[Keys.quizChecker] ?: d.quizChecker,
            quizCube = p[Keys.quizCube] ?: d.quizCube,
            searchVersion = p[Keys.searchVersion] ?: d.searchVersion,
            quizMatchChecker = successorCode(p[Keys.quizMatchChecker] ?: d.quizMatchChecker),
            quizMatchCube = successorCode(p[Keys.quizMatchCube] ?: d.quizMatchCube),
            analysisLimit = (p[Keys.analysisLimit] ?: d.analysisLimit).coerceIn(1, 3600),
            playLimit = (p[Keys.playLimit] ?: d.playLimit).coerceIn(1, 3600),
            gamesOnErrorsOnly = p[Keys.gamesOnErrorsOnly] ?: d.gamesOnErrorsOnly,
            backgroundGatesOnly = p[Keys.backgroundGatesOnly] ?: d.backgroundGatesOnly,
            gamesGap = p[Keys.gamesGap] ?: d.gamesGap,
            raceDepth = p[Keys.raceDepth].takeIf { p[Keys.raceDepthChosen] == true && it in Depth.RACE_DEPTHS } ?: d.raceDepth,
            quizReanalyze = p[Keys.quizReanalyze] ?: d.quizReanalyze,
            quizLookAhead = p[Keys.quizLookAhead] ?: d.quizLookAhead,
            quizAnswerFirst = p[Keys.quizAnswerFirst] ?: d.quizAnswerFirst,
            oppositeSwipe = p[Keys.oppositeSwipe] ?: d.oppositeSwipe,
            analysisIndicator = p[Keys.analysisIndicator] ?: d.analysisIndicator,
            quizKeepForeign = p[Keys.quizKeepForeign] ?: d.quizKeepForeign,
            averageBasis = p.enum(Keys.averageBasis, d.averageBasis),
            showCubeSpread = p[Keys.showCubeSpread] ?: d.showCubeSpread,
            severityPalette = p.enum(Keys.severityPalette, d.severityPalette),
            severityCustom = p[Keys.severityCustom] ?: d.severityCustom,
            severityRows = p[Keys.severityRows] ?: d.severityRows,
            errorStrip = p[Keys.errorStrip] ?: d.errorStrip,
            shareChances = p[Keys.shareChances] ?: d.shareChances,
            welcomeSeen = p[Keys.welcomeSeen] ?: d.welcomeSeen,
            blunderSort = p.enum(Keys.blunderSort, d.blunderSort),
            positionsSort = p.enum(Keys.positionsSort, d.positionsSort),
            autoFinishSpeed = p.enum(Keys.autoFinish, d.autoFinishSpeed),
            autoFinishDepth = p.enum(Keys.autoFinishDepth, d.autoFinishDepth),
            intuitionDepth = p.enum(Keys.intuitionDepth, d.intuitionDepth),
            manualDice = p[Keys.manualDice] ?: d.manualDice,
            manualDiceStats = p[Keys.manualDiceStats] ?: d.manualDiceStats,
            feedback = p.enum(Keys.feedback, d.feedback),
            trainingMode = p.enum(Keys.trainingMode, d.trainingMode),
            pauseOnMistake = p[Keys.pause] ?: d.pauseOnMistake,
            bestMoveArrows = p[Keys.bestArrows] ?: d.bestMoveArrows,
            gameSummary = p[Keys.gameSummary] ?: d.gameSummary,
            autoRoll = p[Keys.autoRoll] ?: d.autoRoll,
            autoConfirm = p[Keys.autoConfirm] ?: d.autoConfirm,
            autoForced = p[Keys.autoForced] ?: d.autoForced,
            animation = p.enum(Keys.animation, d.animation),
            showPips = p[Keys.pips] ?: d.showPips,
            shareDark = p[Keys.shareDark] ?: d.shareDark,
            meter = p[Keys.meter]?.let { v -> MeterMode.entries.firstOrNull { it.name == v } }
                ?: if (p[Keys.oldMeter] == true) MeterMode.BAR_AND_NUMBERS else d.meter,
            analysisTiming = p.enum(Keys.analysisTiming, d.analysisTiming),
            autoBearOff = p[Keys.autoBearOff] ?: d.autoBearOff,
            cpuArrows = p.enum(Keys.cpuArrows, d.cpuArrows),
            confirmDouble = p[Keys.confirmDouble] ?: d.confirmDouble,
            confirmPass = p[Keys.confirmPass] ?: d.confirmPass,
            blunderList = p.enum(Keys.blunderList, d.blunderList),
            errorsMode = p.enum(Keys.errorsMode, d.errorsMode),
            // Until the slider is moved, "Errors and blunders" or "Blunders only" set it.
            errorMin = p[Keys.errorMin] ?: if (p.enum(Keys.blunderList, d.blunderList) == BlunderListLevel.ERRORS) XgRulesDefaults.ERROR else XgRulesDefaults.BLUNDER,
            adaptiveRatio = p[Keys.adaptiveRatio] ?: d.adaptiveRatio,
            topX = p[Keys.topX] ?: d.topX,
            excludedKeep = p[Keys.excludedKeep] ?: d.excludedKeep,
            topXFiled = p[Keys.topXFiled] ?: d.topXFiled,
            errorsSort = p.enum(Keys.errorsSort, d.errorsSort),
            fileMarked = p[Keys.fileMarked] ?: d.fileMarked,
            setQuizNext = p[Keys.setQuizNext] ?: d.setQuizNext,
            quizCorrect = p.enum(Keys.quizCorrect, d.quizCorrect),
            quizFixedError = p[Keys.quizFixedError] ?: d.quizFixedError,
            quizAdaptiveRatio = p[Keys.quizAdaptiveRatio] ?: d.quizAdaptiveRatio,
            quizNeutral = p.enum(Keys.quizNeutral, d.quizNeutral),
            quizNeutralFixedError = p[Keys.quizNeutralFixedError] ?: d.quizNeutralFixedError,
            quizNeutralAdaptiveRatio = p[Keys.quizNeutralAdaptiveRatio] ?: d.quizNeutralAdaptiveRatio,
            trainingPlan = p.enum(Keys.trainingPlan, d.trainingPlan),
            quizRepeat = p[Keys.quizRepeat] ?: d.quizRepeat,
            quizMyCube = p.enum(Keys.quizMyCube, d.quizMyCube),
            quizTheirCube = p.enum(Keys.quizTheirCube, d.quizTheirCube),
            quizAutoDelete = p[Keys.quizAutoDelete] ?: d.quizAutoDelete,
            quizDeleteAt = p[Keys.quizDeleteAt] ?: d.quizDeleteAt,
            quizLearned = p[Keys.quizLearned] ?: d.quizLearned,
            learnedKeep = p[Keys.learnedKeep] ?: d.learnedKeep,
            quickQuiz = p[Keys.quickQuiz] ?: d.quickQuiz,
            // A fresh install (no welcome screen seen yet) starts aligned; the save routine then keeps the choice.
            srsAlignQuick = p[Keys.srsAlignQuick] ?: (p[Keys.welcomeSeen] == null),
            srsQuickColours = p[Keys.srsQuickColours] ?: d.srsQuickColours,
            srsQuickCount = p[Keys.srsQuickCount] ?: d.srsQuickCount,
            srsQuickLimit = p[Keys.srsQuickLimit]?.takeIf { it in com.boldblot.backgammonplyground.ui.positions.QuizSpec.SIZES } ?: d.srsQuickLimit,
            srsCountRepeats = p[Keys.srsCountRepeats] ?: d.srsCountRepeats,
            quickQuizRight = p[Keys.quickQuizRight] ?: d.quickQuizRight,
            quizTimeSeconds = p[Keys.quizTimeSeconds] ?: d.quizTimeSeconds,
            quizTimedRecord = p[Keys.quizTimedRecord] ?: d.quizTimedRecord,
            srsEnabled = p[Keys.srsEnabled] ?: d.srsEnabled,
            srsRetentionPct = (p[Keys.srsRetentionPct] ?: d.srsRetentionPct).coerceIn(SRS_RETENTION_MIN, SRS_RETENTION_MAX),
            srsUseTime = p[Keys.srsUseTime] ?: d.srsUseTime,
            srsEasyUnderSec = srsTimes.first,
            srsHardOverSec = srsTimes.second,
            srsTimeScaleSec = srsTimes.third,
            srsNeutralGrade = p.enum(Keys.srsNeutralGrade, d.srsNeutralGrade),
            srsMasteredDays = p[Keys.srsMasteredDays] ?: d.srsMasteredDays,
            srsLeechLapses = p[Keys.srsLeechLapses] ?: d.srsLeechLapses,
            srsFlip = p[Keys.srsFlip] ?: d.srsFlip,
            srsNewPerDay = p[Keys.srsNewPerDay] ?: d.srsNewPerDay,
            boardTheme = p.enum(Keys.theme, d.boardTheme),
            // build 31 and earlier stored the grey board's colour, YELLOW (first) or RED (second)
            checkerSide = if (p[Keys.checker] in setOf("RED", "SECOND")) CheckerSide.SECOND else CheckerSide.FIRST,
            checkerStyle = if (p[Keys.checkerStyle] in setOf("DOMED", "MARBLE")) CheckerStyle.CATALIN else p.enum(Keys.checkerStyle, d.checkerStyle),
            customBoards = p[Keys.customBoards]
                ?.let { runCatching { AppJson.decodeFromString<List<CustomBoard?>>(it) }.getOrNull() }
                ?.let { l -> List(CUSTOM_SLOTS) { l.getOrNull(it) } } ?: d.customBoards,
            customSlot = (p[Keys.customSlot] ?: d.customSlot).coerceIn(0, CUSTOM_SLOTS - 1),
            mirrorBoard = p[Keys.mirror] ?: d.mirrorBoard,
            gameThreads = p[Keys.gameThreads] ?: d.gameThreads,
            backgroundThreads = p[Keys.backgroundThreads] ?: d.backgroundThreads,
            analyzeDuringPlay = p[Keys.analyzeDuringPlay] ?: d.analyzeDuringPlay,
            backgroundPriority = p.enum(Keys.backgroundPriority, d.backgroundPriority),
            puretdNet = p.enum(Keys.puretdNet, d.puretdNet),
            cubefulCheckers = p[Keys.cubefulCheckers] ?: d.cubefulCheckers,
            slowModes = p[Keys.slowModes] ?: d.slowModes,
            crawfordSign = p[Keys.crawfordSign] ?: d.crawfordSign,
            errorUnit = p.enum(Keys.errorUnit, d.errorUnit),
            goodLuck = p.enum(Keys.goodLuck, d.goodLuck),
            badLuck = p.enum(Keys.badLuck, d.badLuck),
            luckFromMySide = p[Keys.luckFromMySide] ?: d.luckFromMySide,
            quickCubeCheck = p.enum(Keys.quickCubeCheck, d.quickCubeCheck),
            quizLabels = p[Keys.quizLabels] ?: d.quizLabels,
            speedTestAt = p[Keys.speedTestAt] ?: d.speedTestAt,
            speedTestResult = p[Keys.speedTestResult] ?: d.speedTestResult,
            speedTestTimes = p[Keys.speedTestTimes] ?: d.speedTestTimes,
            railRight = p[Keys.railRight] ?: d.railRight,
            onBoardMoveButtons = p[Keys.onBoardMoveButtons] ?: d.onBoardMoveButtons,
            libraryMax = p[Keys.libraryMax] ?: d.libraryMax,
            positionsMax = p[Keys.positionsMax] ?: d.positionsMax,
            libraryFilter = p[Keys.libraryFilter] ?: d.libraryFilter,
            librarySort = p.enum(Keys.librarySort, d.librarySort),
            gameQuiz = p[Keys.gameQuiz] ?: d.gameQuiz,
            scoreAway = p[Keys.scoreAway] ?: d.scoreAway,
            showPlayedBest = p[Keys.showPlayedBest] ?: d.showPlayedBest,
            feedbackCustomError = (p[Keys.feedbackCustomError] ?: d.feedbackCustomError).coerceIn(0.005f, 0.3f),
            tempDepth = (p[Keys.tempDepth] ?: d.tempDepth).coerceIn(1, 3),
            tempJoker = p[Keys.tempJoker] ?: d.tempJoker,
            tempNumbers = p[Keys.tempNumbers] ?: d.tempNumbers,
            tempSteps = (p[Keys.tempSteps] ?: d.tempSteps).coerceIn(1, 3),
            tempPale = p[Keys.tempPale] ?: d.tempPale,
            tempDark = p[Keys.tempDark] ?: d.tempDark,
            tempPalette = (p[Keys.tempPalette] ?: d.tempPalette).coerceIn(0, 1),
            practiceAllRolls = p[Keys.practiceAllRolls] ?: d.practiceAllRolls,
            learningButton = p[Keys.learningButton] ?: d.learningButton,
            favouriteScores = p[Keys.favouriteScores] ?: d.favouriteScores,
            pastPositions = p[Keys.pastPositions] ?: d.pastPositions,
            labelsOff = lines(p[Keys.labelsOff]).toSet(),
            myLabels = lines(p[Keys.myLabels]),
            syncDeviceId = p[Keys.syncDeviceId] ?: d.syncDeviceId,
            syncLabelsAt = p[Keys.syncLabelsAt] ?: d.syncLabelsAt,
            syncBoardsAt = p[Keys.syncBoardsAt] ?: d.syncBoardsAt,
            playerProfilesJson = p[Keys.playerProfiles] ?: d.playerProfilesJson,
            syncProfilesAt = p[Keys.syncProfilesAt] ?: d.syncProfilesAt,
            blunderFilter = lines(p[Keys.blunderFilter]).toSet(),
            positionsFilter = lines(p[Keys.positionsFilter]).toSet(),
            learnedFilter = lines(p[Keys.learnedFilter]).toSet(),
            learnedSort = p.enum(Keys.learnedSort, d.learnedSort),
            builtInFolders = p[Keys.builtInFolders] ?: d.builtInFolders,
            folders074 = p[Keys.folders074] ?: d.folders074,
            luckBackfilled = p[Keys.luckBackfilled] ?: d.luckBackfilled,
            quizAnswersUnit = p.enum(Keys.quizAnswersUnit, d.quizAnswersUnit),
            quizAnswersCount = p[Keys.quizAnswersCount] ?: d.quizAnswersCount,
        )
    }

    val settings: Flow<Settings> = context.dataStore.data.map { read(it) }

    /** Every setting with its value, one per line (for the error report). */
    suspend fun reportText(): String = settingsReport(settings.first())

    /** Notes when the lists that sync were changed here (a sync sets the other device's time itself). */
    private fun stamped(old: Settings, new: Settings): Settings {
        var s = new
        if (s.myLabels != old.myLabels && s.syncLabelsAt == old.syncLabelsAt) s = s.copy(syncLabelsAt = System.currentTimeMillis())
        if (s.customBoards != old.customBoards && s.syncBoardsAt == old.syncBoardsAt) s = s.copy(syncBoardsAt = System.currentTimeMillis())
        if (s.playerProfilesJson != old.playerProfilesJson && s.syncProfilesAt == old.syncProfilesAt) s = s.copy(syncProfilesAt = System.currentTimeMillis())
        return s
    }

    /** Writes synced preferences without stamping local edit times (so a merge never looks like a fresh edit). */
    suspend fun saveSyncedPrefs(
        labels: List<String>,
        labelsAt: Long,
        boards: List<CustomBoard?>,
        boardsAt: Long,
        profilesJson: String,
        profilesAt: Long,
    ) {
        context.dataStore.edit { p ->
            p[Keys.myLabels] = labels.joinToString("\n")
            p[Keys.syncLabelsAt] = labelsAt
            p[Keys.customBoards] = AppJson.encodeToString(boards)
            p[Keys.syncBoardsAt] = boardsAt
            p[Keys.playerProfiles] = profilesJson
            p[Keys.syncProfilesAt] = profilesAt
        }
    }

    suspend fun update(transform: (Settings) -> Settings) {
        context.dataStore.edit { p ->
            val old = read(p)
            val s = stamped(old, transform(old))
            p[Keys.level] = s.cpuLevel.name
            p[Keys.length] = s.matchLength
            p[Keys.cube] = s.useCube
            p[Keys.jacoby] = s.jacoby
            p[Keys.crawford] = s.crawford
            p[Keys.beavers] = s.beavers
            p[Keys.raccoons] = s.raccoons
            p[Keys.autoDoubles] = s.autoDoubles
            p[Keys.reviewStopLevel] = s.reviewStopLevel.name
            p[Keys.reviewStopPlayer] = s.reviewStopPlayer.name
            p[Keys.reviewStopType] = s.reviewStopType.name
            p[Keys.errorRate] = s.mistakes.errors
            p[Keys.blunderRate] = s.mistakes.blunders
            p[Keys.mistakeCheckerPlies] = s.mistakes.checkerPlies
            p[Keys.mistakeCubePlies] = s.mistakes.cubePlies
            p[Keys.maxMistake] = s.mistakes.maxMistake
            p[Keys.cpuAnalysis] = s.cpuAnalysis
            p[Keys.opponentEngine] = s.opponentEngine.name
            p[Keys.analysisEngine] = s.analysisEngine.name
            p[Keys.playerName] = s.playerName
            p[Keys.meFirstInFiles] = s.meFirstInFiles
            p[Keys.checkerPlies] = s.checkerPlies
            p[Keys.moveFilter] = s.moveFilter.name
            p[Keys.welcomeSeen] = s.welcomeSeen
            p[Keys.cubePlies] = s.cubePlies
            p[Keys.cubeFast] = s.cubeFast
            p[Keys.gpuGames] = s.gpuGames
            p[Keys.fastTRoller] = s.fastTRoller
            p[Keys.smallNet] = s.smallNet
            p[Keys.gpuBackground] = s.gpuBackground
            p[Keys.gpuLoad] = s.gpuLoad
            p[Keys.analysisBudget] = s.analysisBudget
            p[Keys.deepDiveAutoBest] = s.deepDiveAutoBest
            p[Keys.deepDiveStaggered] = s.deepDiveStaggered
            p[Keys.deepDiveClose] = s.deepDiveClose
            p[Keys.deepDiveGridFill] = s.deepDiveGridFill.name
            p[Keys.deepDivePalette] = s.deepDivePalette.name
            p[Keys.deepDiveCustomColours] = s.deepDiveCustomColours
            p[Keys.deepDiveInitial] = s.deepDiveInitial
            p[Keys.deepDiveInitialChosen] = true
            p[Keys.deepDiveCompare] = s.deepDiveCompare
            p[Keys.deepDiveCompareMax] = s.deepDiveCompareMax
            p[Keys.deepDiveCompareCut] = s.deepDiveCompareCut
            p[Keys.budgetAsked] = s.budgetAsked
            p[Keys.gpuCheck] = s.gpuCheck
            p[Keys.matchChecker] = s.matchChecker
            p[Keys.matchCube] = s.matchCube
            p[Keys.quizOwnDepths] = s.quizOwnDepths
            p[Keys.quizChecker] = s.quizChecker
            p[Keys.quizCube] = s.quizCube
            p[Keys.searchVersion] = s.searchVersion
            p[Keys.quizMatchChecker] = s.quizMatchChecker
            p[Keys.quizMatchCube] = s.quizMatchCube
            p[Keys.analysisLimit] = s.analysisLimit
            p[Keys.playLimit] = s.playLimit
            p[Keys.gamesOnErrorsOnly] = s.gamesOnErrorsOnly
            p[Keys.backgroundGatesOnly] = s.backgroundGatesOnly
            p[Keys.gamesGap] = s.gamesGap
            p[Keys.raceDepth] = s.raceDepth
            p[Keys.raceDepthChosen] = true
            p[Keys.quizReanalyze] = s.quizReanalyze
            p[Keys.quizLookAhead] = s.quizLookAhead
            p[Keys.quizAnswerFirst] = s.quizAnswerFirst
            p[Keys.oppositeSwipe] = s.oppositeSwipe
            p[Keys.analysisIndicator] = s.analysisIndicator
            p[Keys.quizKeepForeign] = s.quizKeepForeign
            p[Keys.averageBasis] = s.averageBasis.name
            p[Keys.showCubeSpread] = s.showCubeSpread
            p[Keys.severityPalette] = s.severityPalette.name
            p[Keys.severityCustom] = s.severityCustom
            p[Keys.severityRows] = s.severityRows
            p[Keys.errorStrip] = s.errorStrip
            p[Keys.shareChances] = s.shareChances
            p[Keys.blunderSort] = s.blunderSort.name
            p[Keys.positionsSort] = s.positionsSort.name
            p[Keys.autoFinish] = s.autoFinishSpeed.name
            p[Keys.autoFinishDepth] = s.autoFinishDepth.name
            p[Keys.intuitionDepth] = s.intuitionDepth.name
            p[Keys.manualDice] = s.manualDice
            p[Keys.manualDiceStats] = s.manualDiceStats
            p[Keys.feedback] = s.feedback.name
            p[Keys.trainingMode] = s.trainingMode.name
            p[Keys.pause] = s.pauseOnMistake
            p[Keys.bestArrows] = s.bestMoveArrows
            p[Keys.gameSummary] = s.gameSummary
            p[Keys.autoRoll] = s.autoRoll
            p[Keys.autoConfirm] = s.autoConfirm
            p[Keys.autoForced] = s.autoForced
            p[Keys.animation] = s.animation.name
            p[Keys.pips] = s.showPips
            p[Keys.shareDark] = s.shareDark
            p[Keys.meter] = s.meter.name
            p[Keys.analysisTiming] = s.analysisTiming.name
            p[Keys.autoBearOff] = s.autoBearOff
            p[Keys.cpuArrows] = s.cpuArrows.name
            p[Keys.confirmDouble] = s.confirmDouble
            p[Keys.confirmPass] = s.confirmPass
            p[Keys.blunderList] = s.blunderList.name
            p[Keys.errorsMode] = s.errorsMode.name
            p[Keys.errorMin] = s.errorMin
            p[Keys.adaptiveRatio] = s.adaptiveRatio
            p[Keys.topX] = s.topX
            p[Keys.excludedKeep] = s.excludedKeep
            p[Keys.topXFiled] = s.topXFiled
            p[Keys.errorsSort] = s.errorsSort.name
            p[Keys.fileMarked] = s.fileMarked
            p[Keys.setQuizNext] = s.setQuizNext
            p[Keys.quizCorrect] = s.quizCorrect.name
            p[Keys.quizFixedError] = s.quizFixedError
            p[Keys.quizAdaptiveRatio] = s.quizAdaptiveRatio
            p[Keys.quizNeutral] = s.quizNeutral.name
            p[Keys.quizNeutralFixedError] = s.quizNeutralFixedError
            p[Keys.quizNeutralAdaptiveRatio] = s.quizNeutralAdaptiveRatio
            p[Keys.trainingPlan] = s.trainingPlan.name
            p[Keys.quizRepeat] = s.quizRepeat
            p[Keys.quizMyCube] = s.quizMyCube.name
            p[Keys.quizTheirCube] = s.quizTheirCube.name
            p[Keys.quizAutoDelete] = s.quizAutoDelete
            p[Keys.quizDeleteAt] = s.quizDeleteAt
            p[Keys.quizLearned] = s.quizLearned
            p[Keys.learnedKeep] = s.learnedKeep
            p[Keys.quickQuiz] = s.quickQuiz
            p[Keys.quickQuizRight] = s.quickQuizRight
            p[Keys.srsAlignQuick] = s.srsAlignQuick
            p[Keys.srsQuickColours] = s.srsQuickColours
            p[Keys.srsQuickCount] = s.srsQuickCount
            p[Keys.srsQuickLimit] = s.srsQuickLimit
            p[Keys.srsCountRepeats] = s.srsCountRepeats
            p[Keys.quizTimeSeconds] = s.quizTimeSeconds
            p[Keys.quizTimedRecord] = s.quizTimedRecord
            p[Keys.srsEnabled] = s.srsEnabled
            p[Keys.srsRetentionPct] = s.srsRetentionPct
            p[Keys.srsUseTime] = s.srsUseTime
            p[Keys.srsEasyUnderSec] = s.srsEasyUnderSec
            p[Keys.srsHardOverSec] = s.srsHardOverSec
            p[Keys.srsTimeScaleSec] = s.srsTimeScaleSec
            p[Keys.srsNeutralGrade] = s.srsNeutralGrade.name
            p[Keys.srsMasteredDays] = s.srsMasteredDays
            p[Keys.srsLeechLapses] = s.srsLeechLapses
            p[Keys.srsFlip] = s.srsFlip
            p[Keys.srsNewPerDay] = s.srsNewPerDay
            p[Keys.theme] = s.boardTheme.name
            p[Keys.checker] = s.checkerSide.name
            p[Keys.checkerStyle] = s.checkerStyle.name
            p[Keys.customBoards] = AppJson.encodeToString(s.customBoards)
            p[Keys.customSlot] = s.customSlot
            p[Keys.mirror] = s.mirrorBoard
            p[Keys.gameThreads] = s.gameThreads
            p[Keys.backgroundThreads] = s.backgroundThreads
            p[Keys.analyzeDuringPlay] = s.analyzeDuringPlay
            p[Keys.backgroundPriority] = s.backgroundPriority.name
            p[Keys.puretdNet] = s.puretdNet.name
            p[Keys.cubefulCheckers] = s.cubefulCheckers
            p[Keys.slowModes] = s.slowModes
            p[Keys.crawfordSign] = s.crawfordSign
            p[Keys.errorUnit] = s.errorUnit.name
            p[Keys.goodLuck] = s.goodLuck.name
            p[Keys.badLuck] = s.badLuck.name
            p[Keys.luckFromMySide] = s.luckFromMySide
            p[Keys.quickCubeCheck] = s.quickCubeCheck.name
            p[Keys.quizLabels] = s.quizLabels
            p[Keys.speedTestAt] = s.speedTestAt
            p[Keys.speedTestResult] = s.speedTestResult
            p[Keys.speedTestTimes] = s.speedTestTimes
            p[Keys.railRight] = s.railRight
            p[Keys.onBoardMoveButtons] = s.onBoardMoveButtons
            p[Keys.libraryMax] = s.libraryMax
            p[Keys.positionsMax] = s.positionsMax
            p[Keys.libraryFilter] = s.libraryFilter
            p[Keys.librarySort] = s.librarySort.name
            p[Keys.gameQuiz] = s.gameQuiz
            p[Keys.scoreAway] = s.scoreAway
            p[Keys.showPlayedBest] = s.showPlayedBest
            p[Keys.feedbackCustomError] = s.feedbackCustomError
            p[Keys.tempDepth] = s.tempDepth
            p[Keys.tempJoker] = s.tempJoker
            p[Keys.tempNumbers] = s.tempNumbers
            p[Keys.tempSteps] = s.tempSteps
            p[Keys.tempPale] = s.tempPale
            p[Keys.tempDark] = s.tempDark
            p[Keys.tempPalette] = s.tempPalette
            p[Keys.practiceAllRolls] = s.practiceAllRolls
            p[Keys.learningButton] = s.learningButton
            p[Keys.favouriteScores] = s.favouriteScores
            p[Keys.pastPositions] = s.pastPositions
            p[Keys.labelsOff] = s.labelsOff.joinToString("\n")
            p[Keys.myLabels] = s.myLabels.joinToString("\n")
            p[Keys.syncDeviceId] = s.syncDeviceId
            p[Keys.syncLabelsAt] = s.syncLabelsAt
            p[Keys.syncBoardsAt] = s.syncBoardsAt
            p[Keys.playerProfiles] = s.playerProfilesJson
            p[Keys.syncProfilesAt] = s.syncProfilesAt
            p[Keys.blunderFilter] = s.blunderFilter.joinToString("\n")
            p[Keys.positionsFilter] = s.positionsFilter.joinToString("\n")
            p[Keys.learnedFilter] = s.learnedFilter.joinToString("\n")
            p[Keys.learnedSort] = s.learnedSort.name
            p[Keys.builtInFolders] = s.builtInFolders
            p[Keys.folders074] = s.folders074
            p[Keys.luckBackfilled] = s.luckBackfilled
            p[Keys.quizAnswersUnit] = s.quizAnswersUnit.name
            p[Keys.quizAnswersCount] = s.quizAnswersCount
        }
    }
}

/**
 * [s] as "name = value" lines, every field of [Settings] (so a setting added later is listed too). The player's
 * name is left out: it is personal and never explains a problem.
 */
fun settingsReport(s: Settings): String {
    val text = s.toString().removePrefix("Settings(").removeSuffix(")")
    val out = StringBuilder()
    var depth = 0
    var start = 0
    fun field(end: Int) {
        val f = text.substring(start, end).trim()
        if (f.isNotEmpty() && !f.startsWith("playerName=") && !f.startsWith("playerProfilesJson=") && !f.startsWith("syncProfilesAt=")) {
            out.append(f.replaceFirst("=", " = ")).append('\n')
        }
    }
    for (i in text.indices) {
        when (text[i]) {
            '(', '[', '{' -> depth++
            ')', ']', '}' -> depth--
            ',' -> if (depth == 0) { field(i); start = i + 1 }
        }
    }
    field(text.length)
    return out.toString()
}
