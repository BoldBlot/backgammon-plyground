package com.boldblot.backgammonplyground.ui.deepdive

import android.content.Context
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DeepDive
import com.boldblot.backgammonplyground.core.DeepDive.Slot
import com.boldblot.backgammonplyground.core.DeepDive.Tracked
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.PositionAnalysis
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.data.AppJson
import kotlinx.serialization.Serializable
import java.io.File

/**
 * A deep dive kept with the set its results were saved to (files/deepdive/<set id>.json), so that the set can open it
 * again with its analysis: the base position, the changes, the followed decisions, the analysis and every version's result.
 */
@Serializable
data class DiveSave(
    val xgid: String,
    val doubled: Boolean,
    val beavers: Boolean,
    /** By colour slot: a play, or a cube action's name; null for an empty slot. */
    val tracked: List<SavedTracked?>,
    val dims: List<SavedDim>,
    val engine: String? = null,
    val checker: Int? = null,
    val cube: Int? = null,
    val primary: Int = 0,
    val results: List<SavedResult?> = emptyList(),
    /** Which versions [results] belong to: 0 up to build 117, 1 since cube decisions leave out the dead scores. */
    val rules: Int = 0,
) {
    @Serializable
    data class SavedTracked(val move: Move? = null, val cube: String? = null) {
        fun tracked(): Tracked? = move?.let { Tracked.Play(it) } ?: cube?.let { c -> runCatching { Tracked.Cube(DecisionKind.valueOf(c)) }.getOrNull() }
    }

    @Serializable
    data class SavedSlot(val player: Int, val from: Int, val targets: List<Int>, val count: Int = 1)

    @Serializable
    data class SavedDim(
        val mode: String, val slots: List<SavedSlot> = emptyList(), val scorePlayer: Int, val from: Int, val to: Int,
        val money: Boolean, val pre: Boolean, val crawford: Boolean, val post: Boolean,
    ) {
        fun dim() = DimSetup(
            DiveMode.valueOf(mode), slots.map { Slot(it.player, it.from, it.targets, it.count) }, scorePlayer, from, to, money, pre, crawford, post,
        )
    }

    @Serializable
    data class SavedResult(val analysis: PositionAnalysis? = null, val failed: Boolean = false, val stage: Int = VersionResult.FINAL) {
        fun result() = VersionResult(analysis = analysis, failed = failed, stage = stage)
    }

    /**
     * The saved results of [versions] (the plan of [base] and [changes] today). A save of rules 0 lists them in the order
     * of its own versions, which could hold more: each is found by its position.
     */
    fun resultsFor(base: StudyPosition, changes: List<DeepDive.Change>, versions: List<DeepDive.Version>): List<VersionResult?> {
        if (rules >= 1) return List(versions.size) { results.getOrNull(it)?.result() }
        val then = DeepDive.plan(base, changes, deadScores = true).first
        return versions.map { v -> results.getOrNull(then.indexOfFirst { it.position == v.position })?.result() }
    }

    fun base(): StudyPosition = StudyPosition(PositionIds.parseXgid(xgid), doubled, beavers)
    fun engineKind(): EngineKind? = engine?.let { e -> EngineKind.entries.firstOrNull { it.name == e } }

    companion object {
        fun of(st: DeepDiveState) = DiveSave(
            xgid = PositionIds.toXgid(st.base.setup), doubled = st.base.doubled, beavers = st.base.beavers,
            tracked = st.tracked.map { t ->
                when (t) {
                    is Tracked.Play -> SavedTracked(move = t.move)
                    is Tracked.Cube -> SavedTracked(cube = t.kind.name)
                    null -> null
                }
            },
            dims = st.dims.map { d ->
                SavedDim(d.mode.name, d.slots.map { SavedSlot(it.player, it.from, it.targets, it.count) }, d.scorePlayer, d.from, d.to, d.money, d.pre, d.crawford, d.post)
            },
            engine = st.engine?.name, checker = st.checkerDepth?.code, cube = st.cubeDepth?.code, primary = st.primary,
            results = st.results.map { r -> r?.let { SavedResult(it.analysis, it.failed, it.stage) } },
            rules = 1,
        )

        private fun file(context: Context, setId: Long) = File(File(context.filesDir, "deepdive"), "$setId.json")

        fun write(context: Context, setId: Long, save: DiveSave) {
            runCatching {
                val f = file(context, setId)
                f.parentFile?.mkdirs()
                f.writeText(AppJson.encodeToString(serializer(), save))
            }.onSuccess { AppLog.i("Deep dive: kept with set $setId (${save.results.size} versions)") }
                .onFailure { AppLog.error("Deep dive: could not keep it with set $setId: $it") }
        }

        fun exists(context: Context, setId: Long) = file(context, setId).exists()

        fun read(context: Context, setId: Long): DiveSave? = runCatching {
            AppJson.decodeFromString(serializer(), file(context, setId).readText())
        }.onFailure { AppLog.error("Deep dive: could not read the one kept with set $setId: $it") }.getOrNull()

        fun delete(context: Context, setId: Long) { file(context, setId).delete() }
    }
}
