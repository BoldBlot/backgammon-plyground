package com.boldblot.backgammonplyground.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.boldblot.backgammonplyground.data.sync.SyncControlEntity
import com.boldblot.backgammonplyground.data.sync.SyncDao
import com.boldblot.backgammonplyground.data.sync.SyncRowEntity
import com.boldblot.backgammonplyground.data.sync.SyncSql
import com.boldblot.backgammonplyground.data.sync.SyncTimeEntity
import kotlinx.serialization.Serializable

object MatchStatus {
    const val IN_PROGRESS = 0
    const val FINISHED = 1
    const val ABANDONED = 2
}

/** One match, or one money session (length 0). */
@Serializable
@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val length: Int,
    val cpuLevel: String,
    val useCube: Boolean,
    val jacoby: Boolean,
    val crawford: Boolean,
    val humanScore: Int = 0,
    val cpuScore: Int = 0,
    /** 0 = human, 1 = computer, null while unfinished (or a money session). */
    val winner: Int? = null,
    val status: Int = MatchStatus.IN_PROGRESS,
    val games: Int = 0,
    /** Rating before/after the match (matches only). */
    val eloBefore: Double? = null,
    val eloAfter: Double? = null,
    /** JSON of PerformanceTotals for the human and the computer. */
    val humanPerformance: String? = null,
    val cpuPerformance: String? = null,
    /** False if the player excluded this match from statistics (and the rating). Schema 3. */
    @ColumnInfo(defaultValue = "1") val inStats: Boolean = true,
    /** True once the move-by-move records of its games were deleted (results kept). Schema 3. */
    @ColumnInfo(defaultValue = "0") val recordsCleared: Boolean = false,
    /** Imported from a .mat file (schema 3): the opponent is a name ([Opponent.imported]), not a computer level. */
    @ColumnInfo(defaultValue = "0") val imported: Boolean = false,
    /** Imported: the opponent's mistakes go on the blunder list too (schema 3). */
    @ColumnInfo(defaultValue = "0") val blundersBoth: Boolean = false,
    /** A favourite of the Match Library (schema 9): the star on its row, and the library's Favourites filter. */
    @ColumnInfo(defaultValue = "0") val favourite: Boolean = false,
    /** When an imported match was actually played (schema 16); null for played games or earlier imports. */
    val playedAt: Long? = null,
) {
    /** Date used for profile ordering and ratings: [playedAt] when known, else [startedAt]. */
    val playedOrStarted: Long get() = playedAt ?: startedAt
}

/** A finished game, with its full record for review and its summary for statistics. */
@Serializable
@Entity(
    tableName = "games",
    indices = [Index("matchId")],
)
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: Long,
    val number: Int,
    val finishedAt: Long,
    val winner: Int,
    val winType: String,
    val points: Int,
    /** JSON of GameSummary. */
    val summary: String,
    /** JSON of the final GameState (decisions with analysis). */
    val record: String,
    /** Score before this game and match length, for display. */
    val scoreBeforeHuman: Int,
    val scoreBeforeCpu: Int,
    /**
     * The game as it came from an .xg file, with the file's own analysis (schema 8): JSON of the GameState, kept
     * from the first time the game is analyzed again so that the original can be restored; null = nothing to restore.
     */
    val originalRecord: String? = null,
    /** JSON of the GameSummary that went with [originalRecord]. */
    val originalSummary: String? = null,
)

/**
 * A position in My positions (schema 2): an XGID with the player who decides at the bottom
 * (see core/SavedPositions.kt), and with [doubled] their opponent has doubled.
 */
@Serializable
@Entity(tableName = "positions")
data class PositionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val xgid: String,
    val doubled: Boolean = false,
    /** Money game with beavers allowed. */
    val beavers: Boolean = false,
    val note: String = "",
    /** Where it came from: "Blunder list", "Game review", "Analyze Position", "Imported". */
    val source: String = "",
    val savedAt: Long,
    /** JSON of PositionAnalysis; null until analyzed. */
    val analysis: String? = null,
    /** JSON of MyAnswer; null = the engine's best is the right answer. */
    val myAnswer: String? = null,
    /** The last quiz answer: null = not tried yet. */
    val lastRight: Boolean? = null,
    /** Its labels' keys, one per line ([com.boldblot.backgammonplyground.core.Labels]; schema 3). */
    @ColumnInfo(defaultValue = "") val labels: String = "",
    /** JSON of MyAnswer: what was played in the game it comes from (schema 4); null = not known. */
    val played: String? = null,
    /** JSON of MyAnswer: the last quiz answer (schema 4); [lastRight] says whether it was right. */
    val lastAnswer: String? = null,
    /** Quiz answers so far, right and missed (schema 5); their balance is right minus missed. */
    @ColumnInfo(defaultValue = "0") val quizRight: Int = 0,
    @ColumnInfo(defaultValue = "0") val quizWrong: Int = 0,
    /** Neutral quiz answers so far (schema 8): they leave the balance alone. */
    @ColumnInfo(defaultValue = "0") val quizNeutral: Int = 0,
    /** The last quiz answer was neutral (schema 8); [lastRight] is then false. */
    @ColumnInfo(defaultValue = "0") val lastNeutral: Boolean = false,
    /** How the last quiz answer compares with the one before (schema 8): an [com.boldblot.backgammonplyground.core.AutoLabel] of the trend group; null = no earlier answer. */
    val lastTrend: String? = null,
    /** When it went into Learned (schema 6); null = in My positions. Learned ones keep their folders but stay out of lists and counts. */
    val learnedAt: Long? = null,
)

/** A category of My positions, in the player's order ([sort]). */
@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sort: Int = 0,
    /** A folder linked to a blunder list filter ([Labels.encode]; "" = no filter); null = an ordinary folder (schema 3). */
    val filter: String? = null,
    /** Linked folders: new blunders that pass the filter are added at once (schema 3). */
    @ColumnInfo(defaultValue = "0") val autoAdd: Boolean = false,
)

/** One quiz answer, kept for the quiz statistics (schema 10). Quiz a friend leaves none; a game quiz's answers carry the negative id of their card. */
@Serializable
@Entity(tableName = "quiz_answers", indices = [Index("at"), Index("positionId")])
data class QuizAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val positionId: Long,
    /** A [com.boldblot.backgammonplyground.data.QuizVerdict] name. */
    val verdict: String,
    /** The equity the answer lost (plain, not scaled to the match). */
    val error: Float,
    /** A cube decision (otherwise a checker play). */
    val cube: Boolean,
    /** A match position (otherwise money). */
    val match: Boolean,
    /** The answer given ([com.boldblot.backgammonplyground.core.MyAnswer] as JSON); null before 0.9.27. */
    val answer: String? = null,
    /** Schema 15: milliseconds from the position being ready to the answer; null = not measured (before 0.11.0). */
    val thinkMs: Long? = null,
    /** Schema 15: the player's grade for spaced repetition, a [com.boldblot.backgammonplyground.core.Fsrs.Rating] name; null = worked out from the verdict and the time. */
    val rating: String? = null,
    /** Schema 15: the grade the rules in Settings → FSRS Quiz gave the answer when it was given, kept so that changing them leaves it alone; null = from before 0.11.0. */
    val autoRating: String? = null,
)

/** What spaced repetition needs of a quiz answer, without the answer itself (a JSON blob): a lighter read of a long history. */
data class SrsAnswer(val id: Long, val at: Long, val positionId: Long, val verdict: String, val rating: String?, val autoRating: String?)

/** A position and a folder it is in, for the quiz statistics. */
data class FolderLink(val positionId: Long, val name: String, val categoryId: Long = 0)

/** A position's place in a category (a position can be in several). */
@Entity(tableName = "position_categories", primaryKeys = ["positionId", "categoryId"], indices = [Index("categoryId")])
data class PositionCategoryEntity(val positionId: Long, val categoryId: Long)

/** A category with its number of positions. */
data class CategoryCount(val id: Long, val name: String, val sort: Int, val count: Int, val filter: String? = null, val autoAdd: Boolean = false)

/** A position's labels ([PositionEntity.labels]). */
data class PositionLabels(val id: Long, val labels: String)

/** A game by its match and number. */
data class GameKey(val matchId: Long, val number: Int)

/** The match in progress, so it can be resumed after the app is closed. */
@Entity(tableName = "current_match")
data class CurrentMatchEntity(
    @PrimaryKey val slot: Int = 0,
    val json: String,
)

/**
 * One of the human's blunders, saved for study until the player removes it. Kept when its
 * match is deleted; one row per decision (matchId, gameNumber, decisionIndex).
 */
@Serializable
@Entity(
    tableName = "blunders",
    indices = [Index(value = ["matchId", "gameNumber", "decisionIndex"], unique = true)],
)
data class BlunderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: Long,
    val gameNumber: Int,
    /** Index into the game's decisions. */
    val decisionIndex: Int,
    val playedAt: Long,
    val matchLength: Int,
    val cpuLevel: String,
    /** Error after the 1-point-match factor. */
    val error: Float,
    /** JSON of the DecisionRecord, turned so that its player is at the bottom. */
    val record: String,
    /** The opponent's mistake (imported matches; schema 3). */
    @ColumnInfo(defaultValue = "0") val opponent: Boolean = false,
    /** Marked by the player while playing: it waits in New Marked instead of New errors, and is never filed automatically (schema 7). */
    @ColumnInfo(defaultValue = "0") val marked: Boolean = false,
)

@Dao
interface MatchDao {
    @Insert
    suspend fun insertMatch(m: MatchEntity): Long

    @Upsert
    suspend fun upsertMatch(m: MatchEntity)

    @Query("SELECT * FROM matches WHERE id = :id")
    suspend fun match(id: Long): MatchEntity?

    @Query("SELECT * FROM matches WHERE (status != ${MatchStatus.IN_PROGRESS} OR games > 0) AND recordsCleared = 0 ORDER BY startedAt DESC")
    suspend fun history(): List<MatchEntity>

    /** Finished matches (not money sessions) that count for the rating, oldest first. */
    @Query("SELECT * FROM matches WHERE status = ${MatchStatus.FINISHED} AND length > 0 AND inStats = 1 ORDER BY finishedAt ASC")
    suspend fun ratedMatchesChronological(): List<MatchEntity>

    @Query("SELECT * FROM matches WHERE status = ${MatchStatus.FINISHED} AND length > 0 ORDER BY finishedAt ASC")
    suspend fun finishedMatchesChronological(): List<MatchEntity>

    @Query("UPDATE matches SET inStats = :inStats WHERE id = :id")
    suspend fun setInStats(id: Long, inStats: Boolean)

    /** The day an imported match was played (null: not known). */
    @Query("UPDATE matches SET playedAt = :at WHERE id = :id AND imported = 1")
    suspend fun setPlayedAt(id: Long, at: Long?)

    @Query("UPDATE matches SET favourite = :favourite WHERE id = :id")
    suspend fun setFavourite(id: Long, favourite: Boolean)

    @Query("UPDATE matches SET inStats = 0 WHERE status != ${MatchStatus.IN_PROGRESS}")
    suspend fun excludeFinishedFromStats()

    @Query("UPDATE matches SET eloBefore = :before, eloAfter = :after WHERE id = :id")
    suspend fun setRating(id: Long, before: Double?, after: Double?)

    /** Deletes the game records (not the summaries) of finished matches started before [before]. */
    @Query("UPDATE games SET record = '' WHERE matchId IN (SELECT id FROM matches WHERE status != ${MatchStatus.IN_PROGRESS} AND startedAt < :before)")
    suspend fun clearRecordsBefore(before: Long)

    @Query("UPDATE matches SET recordsCleared = 1 WHERE status != ${MatchStatus.IN_PROGRESS} AND startedAt < :before")
    suspend fun markRecordsClearedBefore(before: Long)

    @Transaction
    suspend fun clearRecords(before: Long) {
        clearRecordsBefore(before)
        markRecordsClearedBefore(before)
    }

    @Query("SELECT * FROM matches")
    suspend fun allMatches(): List<MatchEntity>

    @Insert
    suspend fun insertGame(g: GameEntity): Long

    @Update
    suspend fun updateGame(g: GameEntity)

    @Update
    suspend fun updateBlunder(b: BlunderEntity)

    @Query("SELECT * FROM games WHERE matchId = :matchId ORDER BY number")
    suspend fun games(matchId: Long): List<GameEntity>

    @Query("SELECT * FROM games WHERE matchId = :matchId AND number = :number")
    suspend fun game(matchId: Long, number: Int): GameEntity?

    /** Games with decisions waiting for the background analysis ("pending":true in the record). */
    @Query("SELECT matchId, number FROM games WHERE record LIKE '%\"pending\":true%' ORDER BY finishedAt")
    suspend fun gamesWithPending(): List<GameKey>

    /** Games without a luck-adjusted result: those whose rolls may still need their luck (an imported match). */
    @Query("SELECT matchId, number FROM games WHERE summary NOT LIKE '%\"luckAdjusted\":%' OR summary LIKE '%\"luckAdjusted\":null%' ORDER BY finishedAt")
    suspend fun gamesWithoutLuckAdjusted(): List<GameKey>

    @Query("SELECT id, matchId, number, finishedAt, winner, winType, points, summary, '' AS record, scoreBeforeHuman, scoreBeforeCpu FROM games")
    suspend fun allGameSummaries(): List<GameEntity>

    @Query("SELECT * FROM current_match WHERE slot = 0")
    suspend fun current(): CurrentMatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCurrent(c: CurrentMatchEntity)

    @Query("DELETE FROM current_match")
    suspend fun clearCurrent()

    @Query("DELETE FROM games")
    suspend fun deleteAllGames()

    @Query("DELETE FROM matches WHERE status != ${MatchStatus.IN_PROGRESS}")
    suspend fun deleteFinishedMatches()

    @Query("DELETE FROM matches WHERE id = :id")
    suspend fun deleteMatch(id: Long)

    @Query("DELETE FROM games WHERE matchId = :id")
    suspend fun deleteGamesOf(id: Long)

    @Transaction
    suspend fun deleteMatchWithGames(id: Long) {
        deleteGamesOf(id)
        deleteMatch(id)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBlunder(b: BlunderEntity): Long

    @Query("SELECT * FROM blunders WHERE marked = :marked ORDER BY playedAt DESC, matchId DESC, gameNumber DESC, decisionIndex DESC")
    suspend fun blunders(marked: Boolean = false): List<BlunderEntity>

    @Query("SELECT * FROM blunders WHERE matchId = :matchId AND gameNumber = :gameNumber AND decisionIndex = :index")
    suspend fun blunderAt(matchId: Long, gameNumber: Int, index: Int): BlunderEntity?

    @Query("UPDATE blunders SET marked = 1, error = :error, record = :record WHERE id = :id")
    suspend fun setMarkedBlunder(id: Long, error: Float, record: String)

    /** The matches that are practice games: one game that started from a position (its record says from where). */
    @Query("SELECT g.matchId FROM games g JOIN matches m ON m.id = g.matchId WHERE m.inStats = 0 AND m.imported = 0 AND m.games = 1 AND instr(g.record, '\"start\":') > 0")
    suspend fun practiceMatches(): List<Long>

    @Query("SELECT COUNT(*) FROM blunders WHERE marked = :marked")
    suspend fun blunderCount(marked: Boolean = false): Int

    @Query("DELETE FROM blunders WHERE id = :id")
    suspend fun deleteBlunder(id: Long)

    @Query("DELETE FROM blunders WHERE marked = 0")
    suspend fun deleteAllBlunders()

    @Query("DELETE FROM blunders WHERE id IN (:ids)")
    suspend fun deleteBlunders(ids: List<Long>)

    @Query("SELECT * FROM blunders WHERE matchId = :matchId")
    suspend fun blundersOfMatch(matchId: Long): List<BlunderEntity>

    @Query("DELETE FROM blunders WHERE matchId = :matchId")
    suspend fun deleteBlundersOfMatch(matchId: Long): Int

    @Query("SELECT * FROM blunders WHERE id = :id")
    suspend fun blunder(id: Long): BlunderEntity?
}

@Dao
interface PositionDao {
    @Insert
    suspend fun insert(p: PositionEntity): Long

    @Update
    suspend fun update(p: PositionEntity)

    @Query("SELECT * FROM positions WHERE id = :id")
    suspend fun position(id: Long): PositionEntity?

    @Insert
    suspend fun insertAnswer(a: QuizAnswerEntity): Long

    @Query("UPDATE quiz_answers SET rating = :rating WHERE id = :id")
    suspend fun setAnswerRating(id: Long, rating: String?)

    @Query("SELECT * FROM quiz_answers ORDER BY at")
    suspend fun quizAnswers(): List<QuizAnswerEntity>

    @Query("SELECT id, at, positionId, verdict, rating, autoRating FROM quiz_answers WHERE positionId > 0 ORDER BY at, id")
    suspend fun srsAnswers(): List<SrsAnswer>

    @Query("SELECT id FROM positions WHERE learnedAt IS NULL")
    suspend fun activePositionIds(): List<Long>

    @Query("SELECT * FROM quiz_answers WHERE positionId = :id ORDER BY at, id")
    suspend fun quizAnswersOf(id: Long): List<QuizAnswerEntity>

    @Query("SELECT pc.positionId AS positionId, c.name AS name, pc.categoryId AS categoryId FROM position_categories pc JOIN categories c ON c.id = pc.categoryId")
    suspend fun folderLinks(): List<FolderLink>

    @Query("SELECT * FROM positions WHERE learnedAt IS NULL ORDER BY savedAt DESC")
    suspend fun all(): List<PositionEntity>

    /** My positions' size, Learned ones left out. */
    @Query("SELECT COUNT(*) FROM positions WHERE learnedAt IS NULL")
    suspend fun activeCount(): Int

    @Query("SELECT p.* FROM positions p JOIN position_categories c ON c.positionId = p.id WHERE c.categoryId = :categoryId AND p.learnedAt IS NULL ORDER BY p.savedAt DESC")
    suspend fun inCategory(categoryId: Long): List<PositionEntity>

    @Query("SELECT DISTINCT p.* FROM positions p JOIN position_categories c ON c.positionId = p.id WHERE c.categoryId IN (:ids) AND p.learnedAt IS NULL")
    suspend fun inCategories(ids: List<Long>): List<PositionEntity>

    @Query("SELECT * FROM positions WHERE xgid = :xgid AND doubled = :doubled LIMIT 1")
    suspend fun find(xgid: String, doubled: Boolean): PositionEntity?

    @Query("DELETE FROM positions WHERE id = :id")
    suspend fun deletePosition(id: Long)

    @Query("DELETE FROM positions")
    suspend fun deleteAllPositions()

    @Query("DELETE FROM position_categories")
    suspend fun unlinkAll()

    @Query("SELECT c.id, c.name, c.sort, (SELECT COUNT(*) FROM position_categories pc JOIN positions p ON p.id = pc.positionId WHERE pc.categoryId = c.id AND p.learnedAt IS NULL) AS count, c.filter, c.autoAdd FROM categories c ORDER BY c.sort, c.id")
    suspend fun categories(): List<CategoryCount>

    @Insert
    suspend fun insertCategory(c: CategoryEntity): Long

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun renameCategory(id: Long, name: String)

    @Query("UPDATE categories SET autoAdd = :on WHERE id = :id")
    suspend fun setAutoAdd(id: Long, on: Boolean)

    @Query("UPDATE categories SET filter = :filter WHERE id = :id")
    suspend fun setCategoryFilter(id: Long, filter: String)

    @Query("UPDATE categories SET filter = NULL, autoAdd = 0 WHERE id = :id")
    suspend fun unlinkFolder(id: Long)

    @Query("UPDATE positions SET labels = :labels WHERE id = :id")
    suspend fun setLabels(id: Long, labels: String)

    @Query("SELECT id, labels FROM positions WHERE labels != ''")
    suspend fun allLabels(): List<PositionLabels>

    @Query("UPDATE categories SET sort = :sort WHERE id = :id")
    suspend fun setSort(id: Long, sort: Int)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("SELECT categoryId FROM position_categories WHERE positionId = :positionId")
    suspend fun categoriesOf(positionId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(l: PositionCategoryEntity)

    @Query("DELETE FROM position_categories WHERE positionId = :positionId AND categoryId = :categoryId")
    suspend fun unlink(positionId: Long, categoryId: Long)

    @Query("DELETE FROM position_categories WHERE positionId = :positionId")
    suspend fun unlinkPosition(positionId: Long)

    @Query("DELETE FROM position_categories WHERE categoryId = :categoryId")
    suspend fun unlinkCategory(categoryId: Long)

    @Query("SELECT COUNT(*) FROM positions p WHERE p.learnedAt IS NULL AND NOT EXISTS (SELECT 1 FROM position_categories c WHERE c.positionId = p.id)")
    suspend fun uncategorized(): Int

    @Query("SELECT * FROM positions p WHERE p.learnedAt IS NULL AND NOT EXISTS (SELECT 1 FROM position_categories c WHERE c.positionId = p.id) ORDER BY savedAt DESC")
    suspend fun uncategorizedPositions(): List<PositionEntity>

    /** Learned positions, the newest first. */
    @Query("SELECT * FROM positions WHERE learnedAt IS NOT NULL ORDER BY learnedAt DESC")
    suspend fun learned(): List<PositionEntity>

    @Query("UPDATE positions SET learnedAt = :at WHERE id = :id")
    suspend fun setLearned(id: Long, at: Long?)
}

/**
 * A set of positions (schema 11): a series imported together (one ID per line), listed under Sets in the Match
 * Library. It is not part of My positions: its positions are in no folder, count nowhere and stay out of the quiz
 * statistics. From one match ([fromMatch]) it names the players at the bottom and the top of the imported IDs.
 */
@Serializable
@Entity(tableName = "position_sets")
data class PositionSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val fromMatch: Boolean = false,
    val bottomName: String = "",
    val topName: String = "",
    /** The match's length (0 = money); only with [fromMatch]. */
    val matchLength: Int = 0,
)

/** A position of a set, at its place [number] (from 1), stored as My positions stores one (the player who decides as X). */
@Serializable
@Entity(tableName = "set_positions", indices = [Index("setId")])
data class SetPositionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val setId: Long,
    val number: Int,
    val xgid: String,
    val doubled: Boolean = false,
    val beavers: Boolean = false,
    /** The imported ID's bottom player decides (false: the top player, and the position was turned). */
    val bottomDecides: Boolean = true,
    /** JSON of PositionAnalysis; null until analyzed (the set quiz analyzes it and keeps it). */
    val analysis: String? = null,
    /** The last set quiz answer (not Quiz a friend): null = not tried; [lastNeutral] then [lastRight] false. */
    val lastRight: Boolean? = null,
    val lastNeutral: Boolean = false,
    /** JSON of MyAnswer: the last set quiz answer. */
    /** JSON of MyAnswer: the move played there, when the sender knew it (schema 12). */
    val played: String? = null,
    val lastAnswer: String? = null,
)

/** A set with its number of positions. */
data class SetCount(
    val id: Long, val name: String, val createdAt: Long, val fromMatch: Boolean, val bottomName: String, val topName: String,
    val matchLength: Int, val count: Int,
)

@Dao
interface SetDao {
    @Insert
    suspend fun insertSet(s: PositionSetEntity): Long

    @Insert
    suspend fun insertPositions(p: List<SetPositionEntity>)

    @Transaction
    suspend fun create(s: PositionSetEntity, positions: List<SetPositionEntity>): Long {
        val id = insertSet(s)
        insertPositions(positions.map { it.copy(setId = id) })
        return id
    }

    @Query("SELECT s.id, s.name, s.createdAt, s.fromMatch, s.bottomName, s.topName, s.matchLength, (SELECT COUNT(*) FROM set_positions p WHERE p.setId = s.id) AS count FROM position_sets s ORDER BY s.createdAt DESC, s.id DESC")
    suspend fun sets(): List<SetCount>

    @Query("SELECT * FROM position_sets WHERE id = :id")
    suspend fun set(id: Long): PositionSetEntity?

    @Update
    suspend fun updateSet(s: PositionSetEntity)

    @Query("SELECT * FROM set_positions WHERE setId = :setId ORDER BY number")
    suspend fun positions(setId: Long): List<SetPositionEntity>

    @Query("SELECT * FROM set_positions WHERE id = :id")
    suspend fun position(id: Long): SetPositionEntity?

    @Query("SELECT * FROM set_positions WHERE analysis IS NOT NULL")
    suspend fun analyzed(): List<SetPositionEntity>

    @Update
    suspend fun updatePosition(p: SetPositionEntity)

    @Query("UPDATE set_positions SET analysis = :analysis WHERE id = :id")
    suspend fun setAnalysis(id: Long, analysis: String)

    @Query("UPDATE set_positions SET lastRight = :right, lastNeutral = :neutral, lastAnswer = :answer WHERE id = :id")
    suspend fun setLast(id: Long, right: Boolean, neutral: Boolean, answer: String?)

    @Query("DELETE FROM set_positions WHERE setId = :setId")
    suspend fun deletePositionsOf(setId: Long)

    @Query("DELETE FROM position_sets WHERE id = :id")
    suspend fun deleteSetOnly(id: Long)

    @Transaction
    suspend fun deleteSet(id: Long) {
        deletePositionsOf(id)
        deleteSetOnly(id)
    }
}

@Database(
    entities = [
        MatchEntity::class, GameEntity::class, CurrentMatchEntity::class, BlunderEntity::class,
        PositionEntity::class, CategoryEntity::class, PositionCategoryEntity::class, QuizAnswerEntity::class,
        PositionSetEntity::class, SetPositionEntity::class,
        SyncRowEntity::class, SyncTimeEntity::class, SyncControlEntity::class,
    ],
    version = 16,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = QuizCountsMigration::class), AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7), AutoMigration(from = 7, to = 8), AutoMigration(from = 8, to = 9), AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11), AutoMigration(from = 11, to = 12), AutoMigration(from = 12, to = 13),
        // Sync between devices: new tables only.
        AutoMigration(from = 13, to = 14),
        // 0.11.0: spaced repetition adds the time of an answer and the player's grade to the quiz answers.
        AutoMigration(from = 14, to = 15),
        // 0.12.0: nullable playedAt for imported match dates.
        AutoMigration(from = 15, to = 16),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun matches(): MatchDao
    abstract fun positions(): PositionDao
    abstract fun sets(): SetDao
    abstract fun sync(): SyncDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "plyground.db")
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) = SyncSql.onOpen.forEach { db.execSQL(it) }
                })
                .build()
    }
}

/** Schema 5 counts quiz answers: a position answered before starts with its last answer counted. */
class QuizCountsMigration : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE positions SET quizRight = 1 WHERE lastRight = 1")
        db.execSQL("UPDATE positions SET quizWrong = 1 WHERE lastRight = 0")
    }
}
