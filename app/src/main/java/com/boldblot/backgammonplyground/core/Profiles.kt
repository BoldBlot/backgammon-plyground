package com.boldblot.backgammonplyground.core

import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A named player profile (the user or an opponent from imported/watched matches).
 * Removed profiles are kept as tombstones ([name] empty and [aliases] empty) so sync does not revive them.
 */
@Serializable
data class PlayerProfile(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val isMe: Boolean = false,
) {
    /** True for a tombstone left when a profile is removed. */
    val isRemoved: Boolean get() = name.isBlank() && aliases.isEmpty()

    /** Every normalized name belonging to this profile (its main name and all aliases). */
    fun allNormalized(): Set<String> = buildSet {
        if (name.isNotBlank()) add(Profiles.normalize(name))
        aliases.forEach { if (it.isNotBlank()) add(Profiles.normalize(it)) }
    }
}

object Profiles {
    const val IMPLICIT_PREFIX = "name:"
    private val spaces = Regex("\\s+")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** Trims, lowercases, and collapses inner whitespace for case-insensitive matching. */
    fun normalize(name: String): String = name.trim().lowercase().replace(spaces, " ")

    fun decode(raw: String): List<PlayerProfile> =
        if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<PlayerProfile>>(raw) }.getOrDefault(emptyList())

    fun encode(profiles: List<PlayerProfile>): String = json.encodeToString(profiles)

    fun decodeOne(raw: String): PlayerProfile? =
        runCatching { json.decodeFromString<PlayerProfile>(raw) }.getOrNull()

    fun encodeOne(profile: PlayerProfile): String = json.encodeToString(profile)

    /** The active profile representing the user (stored `isMe`, or implicit [playerName]). */
    fun meProfile(profiles: List<PlayerProfile>, playerName: String): PlayerProfile {
        profiles.firstOrNull { !it.isRemoved && it.isMe }?.let { return it }
        val fallback = playerName.trim().ifEmpty { "Player" }
        return profileOf(fallback, profiles, fallback).copy(isMe = true)
    }

    /** Finds the stored profile owning [name], or returns an implicit single-name profile. */
    fun profileOf(name: String, profiles: List<PlayerProfile>, playerName: String = "Player"): PlayerProfile {
        val clean = name.trim().ifEmpty { playerName.trim().ifEmpty { "Player" } }
        val norm = normalize(clean)
        profiles.firstOrNull { !it.isRemoved && norm in it.allNormalized() }?.let { return it }
        return PlayerProfile(id = "$IMPLICIT_PREFIX$norm", name = clean, isMe = false)
    }

    /** True if [name] belongs to the user's "me" profile (its name, any alias, or [playerName]). */
    fun isMeName(name: String, profiles: List<PlayerProfile>, playerName: String): Boolean {
        val norm = normalize(name)
        if (norm.isEmpty()) return false
        val me = profiles.firstOrNull { !it.isRemoved && it.isMe }
        return if (me != null) norm in me.allNormalized()
        else norm == normalize(playerName.trim().ifEmpty { "Player" })
    }

    /**
     * Names at side 0 (`human*` fields) and side 1 (`cpu*` fields) of a match:
     * - played vs computer: `(me, null)` (computer levels are not profiles)
     * - imported (not watched): `(me, opponent)`
     * - watched: `(first, second)`
     */
    fun sides(cpuLevel: String, imported: Boolean, me: String): Pair<String?, String?> {
        val watched = Opponent.watchedNames(cpuLevel)
        if (watched != null) return watched.first to watched.second
        val imp = Opponent.importedName(cpuLevel)
        if (imp != null || imported) return me to (imp ?: Opponent.displayName(cpuLevel))
        return me to null
    }

    /** All visible profiles (stored and implicit from [matches]), with "me" pinned first. */
    fun collect(
        matches: List<Pair<String, Boolean>>,
        stored: List<PlayerProfile>,
        playerName: String,
    ): List<PlayerProfile> {
        val live = stored.filter { !it.isRemoved }
        val byId = LinkedHashMap<String, PlayerProfile>()
        val me = meProfile(stored, playerName)
        byId[me.id] = me
        live.forEach { p -> if (p.id != me.id) byId[p.id] = p }
        val meName = playerName.trim().ifEmpty { "Player" }
        for ((cpuLevel, imported) in matches) {
            val (a, b) = sides(cpuLevel, imported, meName)
            listOfNotNull(a, b).forEach { n ->
                val p = profileOf(n, stored, meName)
                if (p.id !in byId) byId[p.id] = p
            }
        }
        return byId.values.toList()
    }

    /** Materializes an implicit profile into a stored UUID profile when edited. */
    private fun materialize(profiles: List<PlayerProfile>, id: String, fallbackName: String): Pair<List<PlayerProfile>, Int> {
        val idx = profiles.indexOfFirst { it.id == id }
        if (idx >= 0) return profiles to idx
        val rawName = if (id.startsWith(IMPLICIT_PREFIX)) fallbackName.ifBlank { id.removePrefix(IMPLICIT_PREFIX) } else fallbackName.ifBlank { "Player" }
        val created = PlayerProfile(id = UUID.randomUUID().toString(), name = rawName.trim())
        return (profiles + created) to profiles.size
    }

    fun rename(profiles: List<PlayerProfile>, id: String, newName: String, fallbackName: String): List<PlayerProfile> {
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return profiles
        val (list, idx) = materialize(profiles, id, fallbackName)
        val old = list[idx]
        val nextAliases = if (old.name.isNotBlank() && normalize(old.name) != normalize(clean)) {
            (old.aliases + old.name).distinctBy { normalize(it) }.filter { normalize(it) != normalize(clean) }
        } else old.aliases.filter { normalize(it) != normalize(clean) }
        return list.toMutableList().also { it[idx] = old.copy(name = clean, aliases = nextAliases) }
    }

    fun addAlias(profiles: List<PlayerProfile>, id: String, alias: String, fallbackName: String): List<PlayerProfile> {
        val clean = alias.trim().take(40)
        if (clean.isEmpty()) return profiles
        val (list, idx) = materialize(profiles, id, fallbackName)
        val old = list[idx]
        if (normalize(clean) in old.allNormalized()) return list
        // Remove the alias from any other profile to keep ownership unambiguous.
        val norm = normalize(clean)
        return list.mapIndexed { i, p ->
            if (i == idx) p.copy(aliases = (p.aliases + clean).distinctBy { normalize(it) })
            else if (p.isRemoved) p
            else p.copy(aliases = p.aliases.filter { normalize(it) != norm })
        }
    }

    fun removeAlias(profiles: List<PlayerProfile>, id: String, alias: String): List<PlayerProfile> {
        val norm = normalize(alias)
        return profiles.map { p ->
            if (p.id == id) p.copy(aliases = p.aliases.filter { normalize(it) != norm }) else p
        }
    }

    fun setMe(profiles: List<PlayerProfile>, id: String, fallbackName: String): List<PlayerProfile> {
        val (list, idx) = materialize(profiles, id, fallbackName)
        return list.mapIndexed { i, p -> p.copy(isMe = i == idx && !p.isRemoved) }
    }

    /** Merges [other] into [keep]; if [other] is stored, leaves a tombstone so sync does not revive it. */
    fun merge(
        profiles: List<PlayerProfile>,
        keepId: String,
        keepFallback: String,
        other: PlayerProfile,
    ): List<PlayerProfile> {
        if (keepId == other.id) return profiles
        val (withKeep, keepIdx) = materialize(profiles, keepId, keepFallback)
        val keep = withKeep[keepIdx]
        val extraNames = (listOf(other.name) + other.aliases)
            .map { it.trim() }
            .filter { it.isNotEmpty() && normalize(it) != normalize(keep.name) }
        val mergedAliases = (keep.aliases + extraNames).distinctBy { normalize(it) }
        val mergedMe = keep.isMe || other.isMe
        return withKeep.mapIndexed { i, p ->
            when {
                i == keepIdx -> keep.copy(aliases = mergedAliases, isMe = mergedMe)
                p.id == other.id -> p.copy(name = "", aliases = emptyList(), isMe = false)
                mergedMe && p.isMe -> p.copy(isMe = false)
                else -> p
            }
        }
    }

    /** Removes a stored profile by leaving a tombstone (so sync does not bring it back). */
    fun remove(profiles: List<PlayerProfile>, id: String): List<PlayerProfile> =
        profiles.map { p -> if (p.id == id) p.copy(name = "", aliases = emptyList(), isMe = false) else p }

    /** Picks the default "you" index for a single-file import: matches the "me" profile first, else [fallbackIndex]. */
    fun pickDefaultIndex(
        names: List<String>,
        profiles: List<PlayerProfile>,
        playerName: String,
        fallbackIndex: Int,
    ): Pair<Int, Boolean> {
        val hit = names.indexOfFirst { isMeName(it, profiles, playerName) }
        return if (hit >= 0) hit to true else fallbackIndex.coerceIn(0, (names.size - 1).coerceAtLeast(0)) to false
    }

    /** Picks the default "you" name for a multi-file import: matches the "me" profile first, then [playerName], [firstColumn], else first. */
    fun pickDefaultName(
        common: List<String>,
        firstColumn: String?,
        profiles: List<PlayerProfile>,
        playerName: String,
    ): Pair<String, Boolean> {
        common.firstOrNull { isMeName(it, profiles, playerName) }?.let { return it to true }
        val fallback = playerName.takeIf { it in common } ?: firstColumn?.takeIf { it in common } ?: common.first()
        return fallback to false
    }
}
