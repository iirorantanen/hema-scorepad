package io.github.iirorantanen.hemascoreboard.bout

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

/**
 * The [index]th pool of the tournament, whose [Tournament.mark] is set, as a shared pool: a line naming it and HEMA
 * Scorepad, then the pool on one line, starting with the version mark. The pool keeps its names in the order dealt, which
 * give its bout order, its recorded scores with who lost a bout at a warning limit and a bout's warnings, its withdrawals,
 * and the settings the tournament fixes for its pools apart from simple mode.
 */
internal fun Tournament.sharedPoolText(index: Int): String {
    val letter = 'A' + index
    val pool = pools[index]
    val sent = pool.copy(settings = pool.settings.fixed(Settings()).copy(simpleModeOn = false), onScoreboard = null, handedOver = false, shared = null)
    return "Pool $letter of a tournament, for HEMA Scorepad\n$SHARED_POOL_MARK$SHARED_POOL_VERSION $letter $mark ${Base64.UrlSafe.encode(sent.toText().encodeToByteArray())}"
}

/** What the scoreboard makes of text pasted into Add shared pool, with the [line] it shows. */
sealed interface SharedPoolReading {
    val line: String

    /** A pool Add shared pool adds once the referee confirms, Pool [SharedFrom.letter] of the tournament [from] names. */
    data class Adds internal constructor(val pool: Pool, internal val from: SharedFrom) : SharedPoolReading {
        override val line get() = "Pool ${from.letter}: ${pool.names.size} fencers, ${isolatedName(pool.settings.ruleset.label)}"
    }

    data object NotASharedPool : SharedPoolReading {
        override val line = "This is not a shared pool"
    }

    /** A form with a version mark newer than this release knows. */
    data object NeedsNewerRelease : SharedPoolReading {
        override val line = "This pool needs a newer release of HEMA Scorepad"
    }
}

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
