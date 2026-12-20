package com.boldblot.backgammonplyground.ui.stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.platform.LocalFocusManager
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.Elo
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.PerformanceTotals
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PlayerProfile
import com.boldblot.backgammonplyground.core.ProfileRating
import com.boldblot.backgammonplyground.core.ProfileRatings
import com.boldblot.backgammonplyground.core.Profiles
import com.boldblot.backgammonplyground.core.RatingMatch
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.data.AppJson
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.MatchStatus
import com.boldblot.backgammonplyground.data.MatchTypeFilter
import com.boldblot.backgammonplyground.data.PeriodFilter
import com.boldblot.backgammonplyground.data.PrPoint
import com.boldblot.backgammonplyground.data.StatsFilter
import com.boldblot.backgammonplyground.data.aggregateStats
import com.boldblot.backgammonplyground.data.matchesInLastXp
import com.boldblot.backgammonplyground.data.rollingXpPr
import com.boldblot.backgammonplyground.ui.components.Labelled
import com.boldblot.backgammonplyground.ui.components.LineChart
import com.boldblot.backgammonplyground.ui.components.fmt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Minimum analyzed decisions before showing XG rating equivalent on a player profile. */
const val PROFILE_ELO_MIN_DECISIONS = 50

private val profileDateFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
private val profileChartDateFmt = SimpleDateFormat("d MMM", Locale.getDefault())

private data class ProfileListRow(
    val profile: PlayerProfile,
    val matches: Int,
    val pr: Double?,
    val rating: ProfileRating?,
    val lastPlayedAt: Long?,
)

private data class LoadedPlayersData(
    val matches: List<MatchEntity>,
    val summaries: List<GameEntity>,
    val storedElo: Double,
    val storedExp: Int,
    val profiles: List<PlayerProfile>,
    val rows: List<ProfileListRow>,
    val ratings: Map<String, ProfileRating>,
    val allLibraryNames: List<String>,
)

private fun sideForProfile(
    m: MatchEntity,
    profile: PlayerProfile,
    stored: List<PlayerProfile>,
    playerName: String,
): Int? {
    val (s0, s1) = Profiles.sides(m.cpuLevel, m.imported, playerName)
    val id0 = s0?.let { Profiles.profileOf(it, stored, playerName).id }
    val id1 = s1?.let { Profiles.profileOf(it, stored, playerName).id }
    return when {
        id0 == profile.id -> Player.HUMAN
        id1 == profile.id -> Player.CPU
        else -> null
    }
}

private suspend fun loadPlayersData(
    app: PlyGroundApp,
    storedProfiles: List<PlayerProfile>,
    playerName: String,
): LoadedPlayersData = withContext(Dispatchers.Default) {
    val (matches, summaries, storedEloPair) = app.repository.profileRawData()
    val t0 = System.nanoTime()
    val ratingMatches = matches
        .filter { it.status == MatchStatus.FINISHED }
        .map { RatingMatch(it.id, it.playedOrStarted, it.length, it.winner, it.cpuLevel, it.imported) }
    val ratings = ProfileRatings.replay(ratingMatches, storedProfiles, playerName)
    val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
    val profiles = Profiles.collect(
        matches.map { it.cpuLevel to it.imported },
        storedProfiles,
        playerName,
    )
    AppLog.i("Profiles: replayed ratings for ${ratingMatches.size} matches and ${profiles.size} profiles in $elapsedMs ms")

    val libraryNames = LinkedHashSet<String>()
    val meName = playerName.trim().ifEmpty { "Player" }
    for (m in matches) {
        val (s0, s1) = Profiles.sides(m.cpuLevel, m.imported, meName)
        s0?.takeIf { it.isNotBlank() }?.let { libraryNames += it }
        s1?.takeIf { it.isNotBlank() }?.let { libraryNames += it }
    }

    val rows = profiles.map { prof ->
        val relevant = matches.filter { m ->
            if (m.status != MatchStatus.FINISHED) return@filter false
            if (prof.isMe && !m.inStats) return@filter false
            sideForProfile(m, prof, storedProfiles, meName) != null
        }
        var totalError = 0.0
        var decisions = 0
        for (m in relevant) {
            val side = sideForProfile(m, prof, storedProfiles, meName) ?: continue
            val raw = if (side == Player.HUMAN) m.humanPerformance else m.cpuPerformance
            val perf = raw?.let { runCatching { AppJson.decodeFromString<PerformanceTotals>(it) }.getOrNull() } ?: continue
            totalError += perf.totalError
            decisions += perf.decisions
        }
        val pr = if (decisions > 0) XgRules.PR_SCALE * totalError / decisions else null
        ProfileListRow(
            profile = prof,
            matches = relevant.size,
            pr = pr,
            rating = ratings[prof.id],
            lastPlayedAt = relevant.maxOfOrNull { it.playedOrStarted },
        )
    }.sortedWith(compareByDescending<ProfileListRow> { it.profile.isMe }.thenByDescending { it.matches }.thenBy { it.profile.name.lowercase() })

    LoadedPlayersData(
        matches = matches,
        summaries = summaries,
        storedElo = storedEloPair.first,
        storedExp = storedEloPair.second,
        profiles = profiles,
        rows = rows,
        ratings = ratings,
        allLibraryNames = libraryNames.sortedBy { it.lowercase() },
    )
}

/** Players tab inside Statistics: searchable list of profiles, with a detail page per profile. */
@Composable
fun PlayersBody(
    app: PlyGroundApp,
    selectedProfileId: String?,
    onSelectProfile: (String?) -> Unit,
    onOpenMatch: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by app.settings.settings.collectAsState(initial = null)
    val s = settings ?: return Box(modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }
    val stored = remember(s.playerProfilesJson) { Profiles.decode(s.playerProfilesJson) }
    val playerName = s.playerName.ifBlank { "Player" }
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<LoadedPlayersData?>(null) }
    LaunchedEffect(s.playerProfilesJson, playerName) {
        data = loadPlayersData(app, stored, playerName)
    }

    val loaded = data ?: return Box(modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.align(Alignment.Center)) }

    if (selectedProfileId != null) {
        val profile = loaded.profiles.firstOrNull { it.id == selectedProfileId }
        if (profile == null) {
            onSelectProfile(null)
        } else {
            ProfileDetailPage(
                profile = profile,
                stored = stored,
                allProfiles = loaded.profiles,
                allLibraryNames = loaded.allLibraryNames,
                allMatches = loaded.matches,
                allSummaries = loaded.summaries,
                playerName = playerName,
                libraryMax = s.libraryMax,
                storedElo = if (profile.isMe) loaded.storedElo else null,
                storedExp = if (profile.isMe) loaded.storedExp else null,
                replayedRating = loaded.ratings[profile.id],
                onOpenMatch = onOpenMatch,
                onSaveProfiles = { next, logMsg ->
                    AppLog.i(logMsg)
                    scope.launch {
                        app.settings.update { it.copy(playerProfilesJson = Profiles.encode(next)) }
                    }
                },
                onRemoved = { onSelectProfile(null) },
                modifier = modifier,
            )
            return
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(loaded.rows, query) {
        val q = Profiles.normalize(query)
        if (q.isEmpty()) loaded.rows
        else loaded.rows.filter { r ->
            Profiles.normalize(r.profile.name).contains(q) ||
                r.profile.aliases.any { Profiles.normalize(it).contains(q) }
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search players") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = if (query.isNotEmpty()) {
                { IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear") } }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.profile.id }) { row ->
                Card(
                    Modifier.fillMaxWidth().clickable { onSelectProfile(row.profile.id) },
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Person, null, Modifier.size(18.dp), tint = if (row.profile.isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(row.profile.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (row.profile.isMe) {
                                    Text("Me", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            val sub = buildList {
                                add("${row.matches} match${if (row.matches == 1) "" else "es"}")
                                row.lastPlayedAt?.let { add("last ${profileDateFmt.format(Date(it))}") }
                                if (row.profile.aliases.isNotEmpty()) add("aka ${row.profile.aliases.joinToString(", ")}")
                            }.joinToString(" · ")
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(row.pr?.let { "PR ${fmt(it, 1)}" } ?: "PR –", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(row.rating?.let { fmt(it.rating, 0) } ?: "–", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailPage(
    profile: PlayerProfile,
    stored: List<PlayerProfile>,
    allProfiles: List<PlayerProfile>,
    allLibraryNames: List<String>,
    allMatches: List<MatchEntity>,
    allSummaries: List<GameEntity>,
    playerName: String,
    libraryMax: Int,
    storedElo: Double?,
    storedExp: Int?,
    replayedRating: ProfileRating?,
    onOpenMatch: (Long) -> Unit,
    onSaveProfiles: (List<PlayerProfile>, String) -> Unit,
    onRemoved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(StatsFilter()) }
    var editing by remember { mutableStateOf(false) }

    val profileMatchesAll = remember(allMatches, profile, stored, playerName) {
        allMatches.filter { m ->
            if (m.status != MatchStatus.FINISHED) return@filter false
            if (profile.isMe && !m.inStats) return@filter false
            sideForProfile(m, profile, stored, playerName) != null
        }
    }
    val hasUnknownDates = remember(profileMatchesAll) {
        profileMatchesAll.any { it.imported && it.playedAt == null }
    }
    val since = filter.period.days?.let { System.currentTimeMillis() - it * 86_400_000L }
    val xpIds = filter.period.xp?.let { xp ->
        matchesInLastXp(profileMatchesAll, xp) { it.playedOrStarted }
    }
    val matchMap = remember(profileMatchesAll) { profileMatchesAll.associateBy { it.id } }
    fun included(m: MatchEntity): Boolean {
        if (filter.type == MatchTypeFilter.MATCHES && m.length == 0) return false
        if (filter.type == MatchTypeFilter.MONEY && m.length != 0) return false
        if (xpIds != null && m.id !in xpIds) return false
        if (since != null && m.playedOrStarted < since) return false
        return true
    }

    val filteredMatches = remember(profileMatchesAll, filter) {
        profileMatchesAll.filter(::included).sortedWith(compareByDescending<MatchEntity> { it.playedOrStarted }.thenByDescending { it.id })
    }
    val agg = remember(matchMap, allSummaries, filter, stored, playerName) {
        aggregateStats(
            matches = matchMap,
            summaries = allSummaries,
            included = ::included,
            sideOf = { m -> sideForProfile(m, profile, stored, playerName) },
            since = null,
            usePlayedAt = true,
        )
    }
    val realMatches = filteredMatches.filter { it.length > 0 }
    val matchesWon = realMatches.count { m ->
        val side = sideForProfile(m, profile, stored, playerName)
        side != null && m.winner == side
    }
    val xp = realMatches.sumOf { it.length }

    val prHistory = remember(filteredMatches, profile, stored, playerName) {
        filteredMatches.reversed().mapNotNull { m ->
            val side = sideForProfile(m, profile, stored, playerName) ?: return@mapNotNull null
            val raw = if (side == Player.HUMAN) m.humanPerformance else m.cpuPerformance
            val p = raw?.let { runCatching { AppJson.decodeFromString<PerformanceTotals>(it) }.getOrNull() }
            val pr = p?.pr ?: return@mapNotNull null
            PrPoint(m.playedOrStarted, pr, p.checkerPr, p.cubePr, m.length, totals = p)
        }
    }

    Column(modifier.fillMaxSize()) {
        // Filter chips + Edit button
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (profile.aliases.isNotEmpty()) {
                    Text("Also: ${profile.aliases.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            AssistChip(
                onClick = { editing = true },
                leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(16.dp)) },
                label = { Text("Edit") },
            )
        }
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(MatchTypeFilter.entries) { t ->
                FilterChip(selected = filter.type == t, onClick = { filter = filter.copy(type = t) }, label = { Text(t.label) })
            }
            items(PeriodFilter.entries) { p ->
                FilterChip(selected = filter.period == p, onClick = { filter = filter.copy(period = p) }, label = { Text(p.label) })
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp)) {
                // Rating card
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Rating (FIBS formula)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        val mainRating = storedElo ?: replayedRating?.rating ?: Elo.START
                        val mainExp = storedExp ?: replayedRating?.experience ?: 0
                        Text(fmt(mainRating, 0), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text("${Elo.title(mainRating)} · experience $mainExp", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (storedElo != null && replayedRating != null && abs(replayedRating.rating - storedElo) >= 0.5) {
                            Spacer(Modifier.height(4.dp))
                            Labelled("Replayed (all players)", "${fmt(replayedRating.rating, 0)} (exp ${replayedRating.experience})")
                        }
                        val history = replayedRating?.history.orEmpty()
                        if (history.size >= 2) {
                            Spacer(Modifier.height(8.dp))
                            LineChart(
                                values = history.map { it.second },
                                labels = history.map { profileChartDateFmt.format(Date(it.first)) },
                                valueFormat = { fmt(it, 0) },
                            )
                        }
                        if (libraryMax > 0) {
                            Text(
                                "Note: the library limit ($libraryMax matches) deletes old matches, so ratings can differ from an uncapped library.",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        if (hasUnknownDates) {
                            Text(
                                "Some imported matches have date unknown, ordered by import.",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }

                // Performance card
                val perf = agg.player
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Performance (XG PR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(perf.pr?.let { fmt(it, 2) } ?: "–", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text(perf.pr?.let { XgRules.ratingName(it) } ?: "No analyzed decisions", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Labelled("Checker play PR", perf.checkerPr?.let { fmt(it, 2) } ?: "–")
                        Labelled("Cube PR", perf.cubePr?.let { fmt(it, 2) } ?: "–")
                        Labelled("Decisions (checker / cube)", "${perf.checkerDecisions} / ${perf.cubeDecisions}")
                        Labelled("Checker errors / blunders", "${perf.checkerErrors} / ${perf.checkerBlunders}")
                        Labelled("Double errors / blunders", "${perf.doubleErrors} / ${perf.doubleBlunders}")
                        Labelled("Take errors / blunders", "${perf.takeErrors} / ${perf.takeBlunders}")
                        if (perf.pr != null && perf.decisions >= PROFILE_ELO_MIN_DECISIONS) {
                            Labelled("XG Elo equivalent", fmt(XgRules.eloEquivalent(perf.pr!!), 0))
                        } else if (perf.decisions > 0) {
                            Text(
                                "XG Elo equivalent is shown after at least $PROFILE_ELO_MIN_DECISIONS analyzed decisions (${perf.decisions} so far).",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // PR Chart card
                if (prHistory.size >= 2) {
                    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("PR per match", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            var kind by rememberSaveable { mutableStateOf(0) }
                            var windowXp by rememberSaveable { mutableStateOf(0) }
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                                listOf("Total", "Checker", "Cube").forEachIndexed { i, lbl ->
                                    SegmentedButton(selected = kind == i, onClick = { kind = i }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(lbl) }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                                items(listOf(0, 50, 100, 200, 500)) { w ->
                                    FilterChip(selected = windowXp == w, onClick = { windowXp = w }, label = { Text(if (w == 0) "Per match" else "Last $w XP") })
                                }
                            }
                            val pts = if (windowXp > 0) rollingXpPr(prHistory, windowXp, kind)
                            else prHistory.mapNotNull { p ->
                                val v = when (kind) { 1 -> p.checkerPr; 2 -> p.cubePr; else -> p.pr }
                                v?.let { p.time to it }
                            }
                            val avg = when (kind) { 1 -> perf.checkerPr; 2 -> perf.cubePr; else -> perf.pr }
                            if (pts.size >= 2) {
                                LineChart(
                                    values = pts.map { it.second },
                                    labels = pts.map { profileChartDateFmt.format(Date(it.first)) },
                                    valueFormat = { fmt(it, 1) },
                                    reference = avg,
                                    referenceLabel = avg?.let { "average ${fmt(it, 1)}" },
                                )
                            } else {
                                Text("Not enough matches yet.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // Results & Luck card
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Results & luck", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        val pct = { a: Int, b: Int -> if (b == 0) "–" else "${fmt(100.0 * a / b)}%" }
                        Labelled("Matches won", "$matchesWon of ${realMatches.size} (${pct(matchesWon, realMatches.size)})")
                        Labelled("XP played", "$xp pts")
                        Labelled("Games won", "${agg.gamesWon} of ${agg.gamesPlayed} (${pct(agg.gamesWon, agg.gamesPlayed)})")
                        Labelled("Gammons won / lost", "${agg.gammonsWon} / ${agg.gammonsLost}")
                        Labelled("Backgammons won / lost", "${agg.backgammonsWon} / ${agg.backgammonsLost}")
                        if (agg.moneyGames > 0) {
                            Labelled("Unlimited: points won / lost", "${agg.moneyPointsWon} / ${agg.moneyPointsLost}")
                        }
                        if (agg.gamesPlayed > 0) {
                            Labelled("Luck per game", fmt(perf.luck / agg.gamesPlayed, 3))
                            Labelled("Net luck per game", fmt((perf.luck - agg.opponent.luck) / agg.gamesPlayed, 3))
                        }
                        if (agg.adjustedMatchGames > 0) Labelled(
                            "Luck-adjusted / match game (MWC)",
                            com.boldblot.backgammonplyground.ui.game.luckAdjustedText(agg.adjustedMatchSum / agg.adjustedMatchGames, money = false),
                        )
                        if (agg.adjustedMoneyGames > 0) Labelled(
                            "Luck-adjusted / unlimited game",
                            com.boldblot.backgammonplyground.ui.game.luckAdjustedText(agg.adjustedMoneySum / agg.adjustedMoneyGames, money = true),
                        )
                    }
                }

                // Match list
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Matches (${filteredMatches.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        if (filteredMatches.isEmpty()) {
                            Text("No matches in this filter.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            filteredMatches.forEachIndexed { idx, m ->
                                if (idx > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                val side = sideForProfile(m, profile, stored, playerName) ?: Player.HUMAN
                                val (s0, s1) = Profiles.sides(m.cpuLevel, m.imported, playerName)
                                val oppName = (if (side == Player.HUMAN) s1 else s0) ?: Opponent.displayName(m.cpuLevel)
                                val score = if (side == Player.HUMAN) "${m.humanScore}–${m.cpuScore}" else "${m.cpuScore}–${m.humanScore}"
                                val res = when {
                                    m.length == 0 -> "Unlimited"
                                    m.winner == side -> "Won"
                                    m.winner != null -> "Lost"
                                    else -> "–"
                                }
                                val perfRaw = if (side == Player.HUMAN) m.humanPerformance else m.cpuPerformance
                                val pr = perfRaw?.let { runCatching { AppJson.decodeFromString<PerformanceTotals>(it).pr }.getOrNull() }
                                val dateStr = if (m.imported && m.playedAt == null) "date unknown" else profileDateFmt.format(Date(m.playedOrStarted))
                                Row(
                                    Modifier.fillMaxWidth().clickable { onOpenMatch(m.id) }.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("vs $oppName · ${if (m.length == 0) "Unlimited" else "${m.length}-pt"} ($score)", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$dateStr · $res" + if (m.recordsCleared) " · records cleared" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(pr?.let { "PR ${fmt(it, 1)}" } ?: "–", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (editing) {
        ProfileEditDialog(
            profile = profile,
            stored = stored,
            allProfiles = allProfiles,
            allLibraryNames = allLibraryNames,
            onDismiss = { editing = false },
            onSave = { next, msg ->
                editing = false
                onSaveProfiles(next, msg)
            },
            onRemoved = {
                editing = false
                onRemoved()
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditDialog(
    profile: PlayerProfile,
    stored: List<PlayerProfile>,
    allProfiles: List<PlayerProfile>,
    allLibraryNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<PlayerProfile>, String) -> Unit,
    onRemoved: () -> Unit,
) {
    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var aliasInput by remember(profile.id) { mutableStateOf("") }
    var merging by remember { mutableStateOf(false) }

    val availableNames = remember(allLibraryNames, profile) {
        val owned = profile.allNormalized()
        allLibraryNames.filter { Profiles.normalize(it) !in owned }
    }
    val mergeTargets = remember(allProfiles, profile) {
        allProfiles.filter { it.id != profile.id }
    }

    val focus = LocalFocusManager.current
    AdaptiveOptionDialog(
        title = "Edit profile",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction(
            "Save",
            enabled = name.isNotBlank(),
            onClick = {
                val next = Profiles.rename(stored, profile.id, name, profile.name)
                onSave(next, "Profiles: renamed ${profile.id} (stored=${next.size})")
            },
        ),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            left = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (profile.aliases.isNotEmpty()) {
                        Text("Aliases", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            profile.aliases.forEach { alias ->
                                InputChip(
                                    selected = false,
                                    onClick = {
                                        focus.clearFocus()
                                        val next = Profiles.removeAlias(stored, profile.id, alias)
                                        onSave(next, "Profiles: removed alias from ${profile.id} (remaining=${next.firstOrNull { it.id == profile.id }?.aliases?.size ?: 0})")
                                    },
                                    label = { Text(alias) },
                                    trailingIcon = { Icon(Icons.Default.Close, "Remove alias", Modifier.size(16.dp)) },
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = aliasInput,
                            onValueChange = { aliasInput = it.take(40) },
                            label = { Text("Add alias") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = aliasInput.isNotBlank(),
                            onClick = {
                                val next = Profiles.addAlias(stored, profile.id, aliasInput, profile.name)
                                onSave(next, "Profiles: added alias to ${profile.id} (count=${next.size})")
                            },
                        ) { Icon(Icons.Default.Add, "Add alias") }
                    }
                    if (availableNames.isNotEmpty()) {
                        Text("From library:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            availableNames.take(12).forEach { libName ->
                                AssistChip(
                                    onClick = {
                                        focus.clearFocus()
                                        val next = Profiles.addAlias(stored, profile.id, libName, profile.name)
                                        onSave(next, "Profiles: added library alias to ${profile.id} (count=${next.size})")
                                    },
                                    label = { Text(libName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                }
            },
            right = {
                Column(
                    Modifier.padding(top = if (isLandscape) 0.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!profile.isMe) OutlinedButton(
                            onClick = {
                                focus.clearFocus()
                                val next = Profiles.setMe(stored, profile.id, profile.name)
                                onSave(next, "Profiles: marked ${profile.id} as me")
                            },
                        ) { Text("This is me") }
                        if (mergeTargets.isNotEmpty()) OutlinedButton(onClick = {
                            focus.clearFocus()
                            merging = !merging
                        }) {
                            Icon(Icons.Default.Merge, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Merge…")
                        }
                    }
                    if (merging) {
                        Text("Merge another profile into this one:", style = MaterialTheme.typography.labelSmall)
                        mergeTargets.forEach { other ->
                            TextButton(
                                onClick = {
                                    focus.clearFocus()
                                    val next = Profiles.merge(stored, profile.id, profile.name, other)
                                    onSave(next, "Profiles: merged ${other.id} into ${profile.id} (stored=${next.size})")
                                },
                            ) { Text(other.name) }
                        }
                    }
                    if (stored.any { it.id == profile.id && !it.isRemoved }) {
                        TextButton(
                            onClick = {
                                focus.clearFocus()
                                val next = Profiles.remove(stored, profile.id)
                                onSave(next, "Profiles: removed ${profile.id} (tombstone, stored=${next.size})")
                                onRemoved()
                            },
                        ) {
                            Icon(Icons.Default.Delete, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text("Remove profile", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
        )
    }
}
