package io.github.iirorantanen.hemascorepad.bout

import kotlin.io.encoding.Base64
import kotlin.random.Random

// A shared pool (GLOSSARY.md) goes between releases and between the Android app and the browser version, so every later
// release reads the form of version 1 (ADR 0025). Its pool line is the version mark, the pool's letter, the tournament's
// mark, and the pool's stored text, without simple mode or a bout on the scoreboard, in URL-safe Base64: a messenger can
// double a space, change a line break or a space in a name, and Base64 holds none. A pool text this release could not
// read, as with a new line or a new built-in ruleset, takes the next version.
private const val SHARED_POOL_MARK = "HSP"
private const val SHARED_POOL_VERSION = 1

private const val MARK_CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private const val MARK_LENGTH = 6

/** A new tournament's mark: letters and digits at random, none a space. */
internal fun newMark(random: Random = Random.Default): String = (1..MARK_LENGTH).map { MARK_CHARACTERS[random.nextInt(MARK_CHARACTERS.length)] }.joinToString("")

/** The [index]th pool of the tournament, whose [Tournament.mark] is set, as a shared pool ([Pool.sharedText]). */
internal fun Tournament.sharedPoolText(index: Int): String = pools[index].sharedText('A' + index, mark!!)

/**
 * The pool as Pool [letter] of the tournament with the [mark], as a shared pool: a line naming it and HEMA Scorepad, then
 * the pool on one line, starting with the version mark. The pool keeps its names in the order dealt, which give its bout
 * order, its recorded scores with who lost a bout at a warning limit or by both, a bout's warnings and its doubles, its withdrawals,
 * and the settings the tournament fixes for its pools apart from simple mode. A bout on the scoreboard is not in it, nor
 * is the role, which v1.9 would not read.
 */
internal fun Pool.sharedText(letter: Char, mark: String): String {
    val sent = copy(settings = settings.fixed(Settings()).copy(simpleModeOn = false), onScoreboard = null, handedOver = false, shared = null, role = null)
    return "Pool $letter of a tournament, for HEMA Scorepad\n$SHARED_POOL_MARK$SHARED_POOL_VERSION $letter $mark ${Base64.UrlSafe.encode(sent.toText().encodeToByteArray())}"
}

/** What the scoreboard makes of text pasted into Add shared pool, with the [line] it shows. */
sealed interface SharedPoolReading {
    val line: String

    /** A pool Add shared pool adds once the referee confirms, Pool [SharedFrom.letter] of the tournament [from] names. */
    data class Adds internal constructor(val pool: Pool, internal val from: SharedFrom) : SharedPoolReading {
        override val line get() = "Pool ${from.letter}: ${pool.names.size} fencers, ${isolatedName(pool.settings.ruleset.label)}"
    }

    /**
     * Pool [index] of the open tournament handed back, A for 0: Add replaces that pool's recorded scores, withdrawals and
     * names with the [pool]'s and ends its hand-over. [namesLine] says which names change, or why none does though the
     * text has others ([namesStay]); null where the text has the pool's own.
     */
    data class HandedBack internal constructor(val index: Int, internal val pool: Pool, internal val namesLine: String?, internal val namesStay: Boolean = false) : SharedPoolReading {
        override val line
            get() = "Pool ${'A' + index}: ${pool.names.size} fencers, ${pool.scores.size} of ${pool.order.size} bouts recorded" + namesLine?.let { "\n$it" }.orEmpty()
    }

    /** A shared pool of another tournament, or with this one's mark and a letter no pool of it has or another count of fencers. */
    data object FromAnotherTournament : SharedPoolReading {
        override val line = "This pool is from another tournament"
    }

    data object NotASharedPool : SharedPoolReading {
        override val line = "This is not a shared pool"
    }

    /** A form with a version mark newer than this release knows. */
    data object NeedsNewerRelease : SharedPoolReading {
        override val line = "This pool needs a newer release of HEMA Scorepad"
    }
}

/** Whether Add takes the pool read: one to add, or one of the open tournament handed back. */
val SharedPoolReading.canAdd: Boolean get() = this is SharedPoolReading.Adds || this is SharedPoolReading.HandedBack

/** Why Add waits with the [role] chosen though the [reading] [canAdd], or null when it does not. A pool handed back takes no role: the tournament has its own. */
fun addProblem(reading: SharedPoolReading, role: Role?): String? = if (reading is SharedPoolReading.Adds) roleProblem(role, tournament = false) else null

/** Reads [text], the whole shared pool text or its pool line alone. */
fun readSharedPool(text: String): SharedPoolReading {
    val line = text.lines().map { it.trim() }.lastOrNull { it.startsWith(SHARED_POOL_MARK) } ?: return SharedPoolReading.NotASharedPool
    // A messenger can double a space or make it a tab or a non-breaking one.
    val words = line.split(' ', '\t', Typography.nbsp).filter { it.isNotEmpty() }
    val version = words[0].removePrefix(SHARED_POOL_MARK).toIntOrNull() ?: return SharedPoolReading.NotASharedPool
    if (version > SHARED_POOL_VERSION) return SharedPoolReading.NeedsNewerRelease
    return readOrNull {
        require(version == SHARED_POOL_VERSION && words.size == 4)
        val letter = words[1].single().also { require(it in poolLetters) }
        val pool = requireNotNull(poolFromText(Base64.UrlSafe.decode(words[3]).decodeToString()))
        // The referee's own settings are those of Add.
        val from = SharedFrom(letter, words[2], Settings())
        // As Hand over writes it, whatever the text says.
        SharedPoolReading.Adds(pool.copy(onScoreboard = null, handedOver = false, shared = from), from)
    } ?: SharedPoolReading.NotASharedPool
}

/** Reads [text] as a pool of this tournament handed back, matched by the tournament's mark, the pool's letter and its count of fencers. */
internal fun Tournament.readHandedBackPool(text: String): SharedPoolReading = when (val reading = readSharedPool(text)) {
    is SharedPoolReading.Adds -> {
        val index = reading.from.letter - 'A'
        val names = pools.getOrNull(index)?.names
        if (reading.from.mark == mark && names?.size == reading.pool.names.size) {
            handedBack(index, reading.pool)
        } else {
            SharedPoolReading.FromAnotherTournament
        }
    }
    else -> reading
}

/**
 * The [index]th pool handed back as [back], of as many fencers: with the names of [back] by place, or with the pool's own
 * where one of [back]'s is alike to a name in another pool.
 */
internal fun Tournament.handedBack(index: Int, back: Pool): SharedPoolReading.HandedBack {
    val names = pools[index].names
    // Alike as [poolNamesProblem] has it, so a tournament kept reads again.
    val poolOf = (pools.indices - index).flatMap { at -> pools[at].names.map { it.lowercase() to 'A' + at } }.toMap()
    back.names.firstOrNull { it.lowercase() in poolOf }?.let { alike ->
        return SharedPoolReading.HandedBack(index, back.renamed(names), "The names stay as they are: ${isolatedName(alike)} is also in Pool ${poolOf[alike.lowercase()]}", namesStay = true)
    }
    val changes = names.zip(back.names).filter { (from, to) -> from != to }.joinToString { (from, to) -> "${isolatedName(from)} becomes ${isolatedName(to)}" }
    return SharedPoolReading.HandedBack(index, back, changes.ifEmpty { null })
}
