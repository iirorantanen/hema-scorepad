package io.github.iirorantanen.hemascoreboard.bout

// A shared ruleset (GLOSSARY.md) goes between releases and between the Android app and the browser version, so every
// later release reads the form of version 1. A form that cannot stay readable that way gets the next version: version 2
// adds the double rules, which version 1 would read past, and hit points, which version 1 cannot read (ADR 0015).
private const val SHARED_RULESET_MARK = "HSR"
private const val SHARED_RULESET_VERSION = 2

/**
 * The ruleset as a shared ruleset: a line naming it and HEMA Scorepad, then the ruleset on one line, starting with the
 * version mark. It holds the ruleset only, none of the referee's other settings. A ruleset without hit points whose
 * double gives no points and that has no double limit is written in version 1, so the releases before the double rules add it.
 */
fun Ruleset.sharedText(): String = "$label, a ruleset for HEMA Scorepad\n" +
    if (plainDoubles && !hitPoints) "${SHARED_RULESET_MARK}1 ${toWordsBeforeDoubles()}" else "$SHARED_RULESET_MARK$SHARED_RULESET_VERSION ${toWords()}"

/**
 * What the ruleset scores, as Add shared ruleset shows it: "hits 4, 1, higher hit minus lower", "hits 3, 2, each hit
 * takes hit points" or "points entered directly".
 */
private val Ruleset.scoring: String get() = when {
    hits.isEmpty() -> "points entered directly"
    else -> "hits ${hits.joinToString(", ")}, " + when {
        hitPoints -> "each hit takes hit points"
        eachHitCounts -> "each fencer's hit counts"
        else -> "higher hit minus lower"
    }
}

/** What the scoreboard makes of text pasted into Add shared ruleset, with the [line] it shows. */
sealed interface SharedRulesetReading {
    val line: String

    /** A ruleset Add shared ruleset adds once the referee confirms, under the name it gets on this device. */
    data class Adds(val ruleset: Ruleset) : SharedRulesetReading {
        override val line get() = "${ruleset.label}: ${ruleset.scoring}"
    }

    /** A ruleset equal in name and rules to one on the device. */
    data class AlreadyOnDevice(val ruleset: Ruleset) : SharedRulesetReading {
        override val line get() = "${ruleset.label} is already on the device"
    }

    data object NotASharedRuleset : SharedRulesetReading {
        override val line = "This is not a shared ruleset"
    }

    /** A form with a version mark newer than this release knows. */
    data object NeedsNewerRelease : SharedRulesetReading {
        override val line = "This ruleset needs a newer release of HEMA Scorepad"
    }
}

/**
 * Reads [text], the whole shared text or its ruleset line alone. A ruleset whose name is on the device with other rules
 * gets the name plus " 2", or the next free number, cut where the name would pass [LONGEST_NAME] characters.
 */
fun BoutState.readSharedRuleset(text: String): SharedRulesetReading {
    // The last line with the mark, as the naming line before it may start with a name that does.
    val line = text.lines().map { it.trim() }.lastOrNull { it.startsWith(SHARED_RULESET_MARK) }
        ?: return SharedRulesetReading.NotASharedRuleset
    // A messenger can double a space or make it a tab or a non-breaking one; the name's own spaces are escaped.
    val words = line.split(' ', '\t', ' ').filter { it.isNotEmpty() }
    val version = words[0].removePrefix(SHARED_RULESET_MARK).toIntOrNull()
    if (version != null && version > SHARED_RULESET_VERSION) return SharedRulesetReading.NeedsNewerRelease
    // Version 1 has no double rules, and version 2 has them whole; words after either are left unread.
    val ruleWords = when (version) {
        1 -> RULESET_WORDS
        SHARED_RULESET_VERSION -> RULESET_WORDS + DOUBLE_RULE_WORDS
        else -> return SharedRulesetReading.NotASharedRuleset
    }
    val ruleset = readOrNull { readRuleset(words.drop(1).take(ruleWords).also { require(it.size == ruleWords) }) }
        ?: return SharedRulesetReading.NotASharedRuleset
    // The first name that is free, or that an equal ruleset already has, so pasting the same text again adds nothing.
    val named = generateSequence(1) { it + 1 }
        .map { n -> ruleset.copy(label = if (n == 1) ruleset.label else "${cutName(ruleset.label, LONGEST_NAME - " $n".length)} $n") }
        .first { named -> named in rulesets || rulesets.none { it.label == named.label } }
    return if (named in rulesets) SharedRulesetReading.AlreadyOnDevice(named) else SharedRulesetReading.Adds(named)
}
