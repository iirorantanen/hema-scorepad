package io.github.iirorantanen.hemascoreboard.bout

// A shared ruleset (GLOSSARY.md) goes between releases and between the Android app and the browser version, so every
// later release reads the form of version 1. A form that cannot stay readable that way gets the next version: version 2
// adds the double rules, which version 1 would read past, and hit points, which version 1 cannot read (ADR 0015).
// Version 3 adds the exchange limit after the double rules, which version 2 would read past (ADR 0018).
private const val SHARED_RULESET_MARK = "HSR"
private const val SHARED_RULESET_VERSION = 3

/**
 * The ruleset as a shared ruleset: a line naming it and HEMA Scorepad, then the ruleset on one line, starting with the
 * version mark. It holds the ruleset only, none of the referee's other settings. Each ruleset is written in the earliest
 * version that holds it, so the releases before a rule it does not use add it: version 1 without hit points, double rules
 * or an exchange limit, version 2 without an exchange limit, and version 3 with one, on or kept at another value than 10.
 */
fun Ruleset.sharedText(): String = "$label, a ruleset for HEMA Scorepad\n" + when {
    !plainExchangeLimit -> "$SHARED_RULESET_MARK$SHARED_RULESET_VERSION ${toWords()}"
    plainDoubles && !hitPoints -> "${SHARED_RULESET_MARK}1 ${toWordsBeforeDoubles()}"
    else -> "${SHARED_RULESET_MARK}2 ${toWordsBeforeDoubles()} ${doubleWords()}"
}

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
    // A messenger can double a space or make it a tab or a non-breaking one.
    val words = line.split(' ', '\t', Typography.nbsp).filter { it.isNotEmpty() }
    val version = words[0].removePrefix(SHARED_RULESET_MARK).toIntOrNull()
    if (version != null && version > SHARED_RULESET_VERSION) return SharedRulesetReading.NeedsNewerRelease
    // Version 1 has no double rules, version 2 has them whole after the name, and version 3 the exchange limit after them.
    val doubleWords = when (version) {
        1 -> 0
        2 -> DOUBLE_RULE_WORDS
        SHARED_RULESET_VERSION -> DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS
        else -> return SharedRulesetReading.NotASharedRuleset
    }
    val rules = words.drop(1)
    // The name's plain spaces are escaped, so a space left between its words was a non-breaking one, or a messenger's
    // change of one. Words after the name are therefore read into it: a form that adds words takes the next version.
    val name = rules.drop(RULESET_WORDS - 1).dropLast(doubleWords).joinToString(Typography.nbsp.toString())
    val ruleset = readOrNull {
        require(rules.size >= RULESET_WORDS + doubleWords)
        readRuleset(rules.take(RULESET_WORDS - 1) + name + rules.takeLast(doubleWords))
    } ?: return SharedRulesetReading.NotASharedRuleset
    // The first name that is free, or that an equal ruleset already has, so pasting the same text again adds nothing.
    val named = generateSequence(1) { it + 1 }
        .map { n -> ruleset.copy(label = if (n == 1) ruleset.label else "${cutName(ruleset.label, LONGEST_NAME - " $n".length)} $n") }
        .first { named -> named in held || held.none { it.label == named.label } }
    return if (named in held) SharedRulesetReading.AlreadyOnDevice(named) else SharedRulesetReading.Adds(named)
}
