package com.boldblot.backgammonplyground.data.sync

import com.boldblot.backgammonplyground.data.AppJson
import com.boldblot.backgammonplyground.data.CUSTOM_SLOTS
import com.boldblot.backgammonplyground.data.CustomBoard
import com.boldblot.backgammonplyground.data.PositionsRepository
import com.boldblot.backgammonplyground.data.Repository
import com.boldblot.backgammonplyground.data.SettingsStore
import java.util.UUID
import kotlinx.coroutines.flow.first

/** A sync of this app's own data; the screen gives the questions and the progress somewhere to show. */
class AppSyncHost(
    private val repository: Repository,
    private val positions: PositionsRepository,
    private val settings: SettingsStore,
    override val deviceName: String,
    override val appVersion: String,
    private val ask: suspend (total: Int, max: Int) -> CapChoice,
    private val onStage: (String) -> Unit,
    private val onLog: (String) -> Unit,
) : SyncHost {

    private suspend fun now() = settings.settings.first()

    override suspend fun deviceId(): String {
        now().syncDeviceId.takeIf { it.isNotEmpty() }?.let { return it }
        val id = UUID.randomUUID().toString()
        settings.update { it.copy(syncDeviceId = id) }
        return id
    }

    override suspend fun prefs(): Prefs {
        val s = now()
        val profiles = com.boldblot.backgammonplyground.core.Profiles.decode(s.playerProfilesJson)
            .map { com.boldblot.backgammonplyground.core.Profiles.encodeOne(it) }
        return Prefs(
            s.myLabels,
            s.syncLabelsAt,
            s.customBoards.map { b -> b?.let { AppJson.encodeToString(CustomBoard.serializer(), it) } },
            s.syncBoardsAt,
            profiles,
            s.syncProfilesAt,
        )
    }

    override suspend fun savePrefs(prefs: Prefs) {
        val boards = List(CUSTOM_SLOTS) { i ->
            prefs.boards.getOrNull(i)?.let { runCatching { AppJson.decodeFromString(CustomBoard.serializer(), it) }.getOrNull() }
        }
        val profiles = prefs.profiles.mapNotNull { com.boldblot.backgammonplyground.core.Profiles.decodeOne(it) }
        settings.saveSyncedPrefs(
            labels = prefs.labels,
            labelsAt = prefs.labelsAt,
            boards = boards,
            boardsAt = prefs.boardsAt,
            profilesJson = com.boldblot.backgammonplyground.core.Profiles.encode(profiles),
            profilesAt = prefs.profilesAt,
        )
    }

    override suspend fun libraryMax(): Int = now().libraryMax
    override suspend fun libraryCount(): Int = repository.history().size
    override suspend fun setLibraryMax(max: Int) = settings.update { it.copy(libraryMax = max) }
    override suspend fun askCap(total: Int, max: Int): CapChoice = ask(total, max)

    override suspend fun applied() {
        repository.enforceLibraryLimit()
        positions.trimLearned(now().learnedKeep)
        repository.recomputeRatings()
    }

    override fun stage(text: String) = onStage(text)
    override fun log(text: String) = onLog(text)
}
