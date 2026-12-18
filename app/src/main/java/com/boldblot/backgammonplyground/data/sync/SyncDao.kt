package com.boldblot.backgammonplyground.data.sync

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.boldblot.backgammonplyground.data.BlunderEntity
import com.boldblot.backgammonplyground.data.CategoryEntity
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.MatchStatus
import com.boldblot.backgammonplyground.data.PositionCategoryEntity
import com.boldblot.backgammonplyground.data.PositionEntity
import com.boldblot.backgammonplyground.data.PositionSetEntity
import com.boldblot.backgammonplyground.data.QuizAnswerEntity
import com.boldblot.backgammonplyground.data.SetPositionEntity

@Dao
interface SyncDao {
    /** Runs [block] in one transaction. */
    @Transaction
    suspend fun transaction(block: suspend () -> Unit) {
        block()
    }

    // ---- sync metadata -----------------------------------------------------------

    @Query("SELECT * FROM sync_rows")
    suspend fun rows(): List<SyncRowEntity>

    @Query("SELECT * FROM sync_times")
    suspend fun times(): List<SyncTimeEntity>

    @Query("SELECT uid FROM sync_rows WHERE kind = :kind AND localId = :localId")
    suspend fun uidOf(kind: String, localId: Long): String?

    @Query("SELECT localId FROM sync_rows WHERE kind = :kind AND uid = :uid ORDER BY localId DESC LIMIT 1")
    suspend fun localId(kind: String, uid: String): Long?

    @Query("SELECT MIN(localId) FROM sync_rows WHERE kind = :kind")
    suspend fun lowestId(kind: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putRow(row: SyncRowEntity)

    @Query("DELETE FROM sync_rows WHERE kind = :kind AND localId = :localId")
    suspend fun deleteRow(kind: String, localId: Long)

    @Query("DELETE FROM sync_rows WHERE kind = :kind AND uid = :uid")
    suspend fun forgetUid(kind: String, uid: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTime(time: SyncTimeEntity)

    @Query("DELETE FROM sync_times WHERE kind = :kind AND uid = :uid AND field = :field")
    suspend fun deleteTime(kind: String, uid: String, field: String)

    @Query("UPDATE sync_rows SET uid = :to WHERE kind = :kind AND uid = :from")
    suspend fun renameRows(kind: String, from: String, to: String)

    @Query("UPDATE OR REPLACE sync_times SET uid = :to WHERE kind = :kind AND uid = :from")
    suspend fun renameTimes(kind: String, from: String, to: String)

    @Query("UPDATE OR REPLACE sync_times SET uid = REPLACE(uid, :from, :to) WHERE kind = '${Kind.LINK}' AND instr(uid, :from) > 0")
    suspend fun renameInLinks(from: String, to: String)

    @Query("UPDATE sync_control SET quiet = :quiet")
    suspend fun setQuiet(quiet: Boolean)

    // ---- limits: removals that stay on this device ------------------------------

    @Query("UPDATE OR REPLACE sync_times SET field = '${Field.DROPPED}' WHERE kind = :kind AND uid = :uid AND field = '${Field.DELETED}'")
    suspend fun drop(kind: String, uid: String)

    @Query("UPDATE OR REPLACE sync_times SET field = '${Field.DROPPED}' WHERE kind = '${Kind.LINK}' AND instr(uid, :positionUid) = 1 AND field = '${Field.DELETED}'")
    suspend fun dropLinks(positionUid: String)

    @Query("SELECT id FROM games WHERE matchId = :matchId")
    suspend fun gameIds(matchId: Long): List<Long>

    /** Deletes match [id] and its games for this device only (the Match Library's limit). */
    @Transaction
    suspend fun dropMatch(id: Long) {
        val games = gameIds(id)
        deleteGamesOf(id)
        deleteMatch(id)
        uidOf(Kind.MATCH, id)?.let { drop(Kind.MATCH, it) }
        games.forEach { g -> uidOf(Kind.GAME, g)?.let { drop(Kind.GAME, it) } }
    }

    /** Deletes position [id] for this device only (Learned's limit). */
    @Transaction
    suspend fun dropPosition(id: Long) {
        unlinkPosition(id)
        deletePosition(id)
        uidOf(Kind.POSITION, id)?.let {
            drop(Kind.POSITION, it)
            dropLinks(it)
        }
    }

    /** Deletes error [id] for this device only (the limit on New errors). */
    @Transaction
    suspend fun dropBlunder(id: Long) {
        deleteBlunder(id)
        uidOf(Kind.BLUNDER, id)?.let { drop(Kind.BLUNDER, it) }
    }

    // ---- the data ----------------------------------------------------------------

    @Query("SELECT * FROM matches WHERE status != ${MatchStatus.IN_PROGRESS}")
    suspend fun matches(): List<MatchEntity>

    @Query("SELECT * FROM matches WHERE status = ${MatchStatus.IN_PROGRESS}")
    suspend fun matchesInProgress(): List<MatchEntity>

    @Query("SELECT * FROM games WHERE matchId = :matchId ORDER BY number")
    suspend fun games(matchId: Long): List<GameEntity>

    @Query("SELECT * FROM blunders")
    suspend fun blunders(): List<BlunderEntity>

    @Query("SELECT * FROM categories")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT * FROM positions")
    suspend fun positions(): List<PositionEntity>

    @Query("SELECT * FROM position_categories")
    suspend fun links(): List<PositionCategoryEntity>

    @Query("SELECT * FROM position_sets")
    suspend fun sets(): List<PositionSetEntity>

    @Query("SELECT * FROM set_positions")
    suspend fun setPositions(): List<SetPositionEntity>

    @Query("SELECT * FROM quiz_answers")
    suspend fun answers(): List<QuizAnswerEntity>

    @Query("SELECT * FROM matches WHERE id = :id")
    suspend fun match(id: Long): MatchEntity?

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun game(id: Long): GameEntity?

    @Query("SELECT * FROM blunders WHERE id = :id")
    suspend fun blunder(id: Long): BlunderEntity?

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun category(id: Long): CategoryEntity?

    @Query("SELECT * FROM positions WHERE id = :id")
    suspend fun position(id: Long): PositionEntity?

    @Query("SELECT * FROM position_sets WHERE id = :id")
    suspend fun set(id: Long): PositionSetEntity?

    @Query("SELECT * FROM set_positions WHERE id = :id")
    suspend fun setPosition(id: Long): SetPositionEntity?

    @Insert
    suspend fun insert(m: MatchEntity): Long

    @Insert
    suspend fun insert(g: GameEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(b: BlunderEntity): Long

    @Insert
    suspend fun insert(c: CategoryEntity): Long

    @Insert
    suspend fun insert(p: PositionEntity): Long

    @Insert
    suspend fun insert(s: PositionSetEntity): Long

    @Insert
    suspend fun insert(p: SetPositionEntity): Long

    @Insert
    suspend fun insert(a: QuizAnswerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(l: PositionCategoryEntity)

    @Update
    suspend fun update(m: MatchEntity)

    @Update
    suspend fun update(g: GameEntity)

    @Update
    suspend fun update(b: BlunderEntity)

    @Update
    suspend fun update(c: CategoryEntity)

    @Update
    suspend fun update(p: PositionEntity)

    @Update
    suspend fun update(s: PositionSetEntity)

    @Update
    suspend fun update(p: SetPositionEntity)

    @Query("SELECT * FROM quiz_answers WHERE id = :id")
    suspend fun answer(id: Long): QuizAnswerEntity?

    @Query("UPDATE quiz_answers SET rating = :rating WHERE id = :id")
    suspend fun setAnswerRating(id: Long, rating: String?)

    @Query("UPDATE quiz_answers SET positionId = :to WHERE positionId = :from")
    suspend fun moveAnswers(from: Long, to: Long)

    @Query("UPDATE blunders SET matchId = :to WHERE matchId = :from")
    suspend fun moveBlunders(from: Long, to: Long)

    @Query("DELETE FROM matches WHERE id = :id")
    suspend fun deleteMatch(id: Long)

    @Query("DELETE FROM games WHERE id = :id")
    suspend fun deleteGame(id: Long)

    @Query("DELETE FROM games WHERE matchId = :matchId")
    suspend fun deleteGamesOf(matchId: Long)

    @Query("DELETE FROM blunders WHERE id = :id")
    suspend fun deleteBlunder(id: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("DELETE FROM positions WHERE id = :id")
    suspend fun deletePosition(id: Long)

    @Query("DELETE FROM position_categories WHERE positionId = :positionId")
    suspend fun unlinkPosition(positionId: Long)

    @Query("DELETE FROM position_categories WHERE categoryId = :categoryId")
    suspend fun unlinkCategory(categoryId: Long)

    @Query("DELETE FROM position_categories WHERE positionId = :positionId AND categoryId = :categoryId")
    suspend fun unlink(positionId: Long, categoryId: Long)

    @Query("DELETE FROM position_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("DELETE FROM set_positions WHERE id = :id")
    suspend fun deleteSetPosition(id: Long)
}
