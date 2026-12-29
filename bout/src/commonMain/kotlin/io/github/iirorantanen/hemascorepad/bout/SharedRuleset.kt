package io.github.iirorantanen.hemascorepad.bout

// A shared ruleset (GLOSSARY.md) goes between releases and between the Android app and the browser version, so every
// later release reads the form of version 1. A form that cannot stay readable that way gets the next version: version 2
// adds the double rules, which version 1 would read past, and hit points, which version 1 cannot read (ADR 0015).
// Version 3 adds the exchange limit after the double rules, which version 2 would read past (ADR 0018). Version 4 adds the
// warning cost, which version 3 would read past, and holds every word as a custom ruleset is stored (ADR 0020). Version 5
// adds the cost of each warning after it, which version 4 would read past (ADR 0021). Version 6 adds the warning limit
// after those, which version 5 would read past (ADR 0022). Version 7 adds the warning limit across bouts after it, which
// version 6 would read past (ADR 0023). Version 8 adds whether scores go below 0 after it, which version 7 would read
// past (ADR 0024). Version 9 adds the losing score after that, which version 8 would read past (ADR 0027). Version 10
// holds the words of version 9 with the way of the lower hit losing the difference, which version 9 cannot read (ADR 0028).
private const val SHARED_RULESET_MARK = "HSR"
private const val SHARED_RULESET_VERSION = 10
private const val LOSING_SCORE_VERSION = 9
private const val BELOW_ZERO_VERSION = 8
private const val WARNING_LIMIT_ACROSS_BOUTS_VERSION = 7
private const val WARNING_LIMIT_VERSION = 6
private const val EACH_WARNING_COST_VERSION = 5
private const val WARNING_COST_VERSION = 4
private const val EXCHANGE_LIMIT_VERSION = 3

/**
 * The ruleset as a shared ruleset: a line naming it and HEMA Scorepad, then the ruleset on one line, starting with the
 * version mark. It holds the ruleset only, none of the referee's other settings. Each ruleset is written in the earliest
 * version that holds it, so the releases before a rule it does not use add it: version 1 without hit points, double rules
 * or an exchange limit, version 2 without an exchange limit, version 3 with one, on or kept at another value than 10, and
 * version 4 with a warning cost, on or kept at another warning than the 2nd, version 5 with costs of each warning that
 * version 4's words do not say, version 6 with a warning limit, on or kept at another count than 3 or disqualifying, and
 * version 7 with a warning limit across bouts, on or kept at another count than 3, version 8 with scores that go below
 * 0, version 9 with a losing score, on or kept at another value than −3, and version 10 with the lower hit losing the
 * difference. Up to version 3, a last-exchange time other than ten seconds keeps the version and is the
 * last word, after the double rules, so every release that reads the version adds the ruleset, calling the last exchange
 * at ten seconds (ADR 0019).
 */
fun Ruleset.sharedText(): String {
    val version = when {
        lowerLoses -> SHARED_RULESET_VERSION
        !plainLosingScore -> LOSING_SCORE_VERSION
        belowZero -> BELOW_ZERO_VERSION
        !plainWarningLimitAcrossBouts -> WARNING_LIMIT_ACROSS_BOUTS_VERSION
        !plainWarningLimit -> WARNING_LIMIT_VERSION
        !plainEachWarningCost -> EACH_WARNING_COST_VERSION
        !plainWarningCost -> WARNING_COST_VERSION
        !plainExchangeLimit -> EXCHANGE_LIMIT_VERSION
        plainDoubles && !hitPoints -> 1
        else -> 2
    }
    val rules = if (version >= WARNING_COST_VERSION) {
        // Version 4 is every word but the costs of each warning and the warning limits, which follow its last, version 5
        // every word but the warning limits, version 6 every word but the warning limit across bouts, version 7 every
        // word but whether scores go below 0, and version 8 every word but the losing score.
        val dropped = when (version) {
            WARNING_COST_VERSION -> EACH_WARNING_COST_WORDS + WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS + LOSING_SCORE_WORDS
            EACH_WARNING_COST_VERSION -> WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS + LOSING_SCORE_WORDS
            WARNING_LIMIT_VERSION -> WARNING_LIMIT_ACROSS_BOUTS_WORDS + BELOW_ZERO_WORDS + LOSING_SCORE_WORDS
            WARNING_LIMIT_ACROSS_BOUTS_VERSION -> BELOW_ZERO_WORDS + LOSING_SCORE_WORDS
            BELOW_ZERO_VERSION -> LOSING_SCORE_WORDS
            else -> 0
        }
        listOf(toWords().split(' ').dropLast(dropped).joinToString(" "))
    } else {
        listOfNotNull(
            toWordsBeforeDoubles(),
            doubleWords().takeIf { version > 1 || !plainLastExchange },
            exchangeLimitWords().takeIf { version == EXCHANGE_LIMIT_VERSION },
            lastExchangeWord().takeIf { !plainLastExchange },
        )
    }
    return "$label, a ruleset for HEMA Scorepad\n$SHARED_RULESET_MARK$version ${rules.joinToString(" ")}"
}

/**
 * What the ruleset scores, as Add shared ruleset shows it: "hits 4, 1, higher hit minus lower", "hits 3, 2, each hit
 * takes hit points" or "points entered directly".
 */
private val Ruleset.scoring: String get() = when {
    hits.isEmpty() -> "points entered directly"
    else -> "hits ${hits.joinToString(", ")}, " + when {
        hitPoints -> "each hit takes hit points"
        lowerLoses -> LOWER_LOSES_NAME.lowercase()
        eachHitCounts -> "each fencer's hit counts"
        else -> "higher hit minus lower"
    }
}

/** What the scoreboard makes of text pasted into Add shared ruleset, with the [line] it shows. */
sealed interface SharedRulesetReading {
    val line: String

    /** A ruleset Add shared ruleset adds once the referee confirms, under the name it gets on this device. */
    data class Adds(val ruleset: Ruleset) : SharedRulesetReading {
        override val line get() = "${isolatedName(ruleset.label)}: ${ruleset.scoring}"
    }

    /** A ruleset equal in name and rules to one on the device. */
    data class AlreadyOnDevice(val ruleset: Ruleset) : SharedRulesetReading {
        override val line get() = "${isolatedName(ruleset.label)} is already on the device"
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
    val words = markedWords(text, SHARED_RULESET_MARK) ?: return SharedRulesetReading.NotASharedRuleset
    val version = words[0].removePrefix(SHARED_RULESET_MARK).toIntOrNull()
    if (version != null && version > SHARED_RULESET_VERSION) return SharedRulesetReading.NeedsNewerRelease
    // Version 1 has no double rules, version 2 has them whole after the name, version 3 the exchange limit after them,
    // version 4 every word after the name, the last-exchange time and the warning cost too, so its last word is no number,
    // version 5 the costs of each warning after those, with a fixed count of words, version 6 the warning limit after them,
    // version 7 the warning limit across bouts after that, version 8 whether scores go below 0 after that, and version 9
    // the losing score after that, as version 10 has them too.
    val ruleWords = when (version) {
        1 -> 0
        2 -> DOUBLE_RULE_WORDS
        EXCHANGE_LIMIT_VERSION -> DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS
        WARNING_COST_VERSION -> DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS
        EACH_WARNING_COST_VERSION -> DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS + EACH_WARNING_COST_WORDS
        WARNING_LIMIT_VERSION -> DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS + EACH_WARNING_COST_WORDS + WARNING_LIMIT_WORDS
        WARNING_LIMIT_ACROSS_BOUTS_VERSION ->
            DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS + EACH_WARNING_COST_WORDS + WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS
        BELOW_ZERO_VERSION ->
            DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS + EACH_WARNING_COST_WORDS + WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS +
                BELOW_ZERO_WORDS
        LOSING_SCORE_VERSION, SHARED_RULESET_VERSION ->
            DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS + 1 + WARNING_COST_WORDS + EACH_WARNING_COST_WORDS + WARNING_LIMIT_WORDS + WARNING_LIMIT_ACROSS_BOUTS_WORDS +
                BELOW_ZERO_WORDS + LOSING_SCORE_WORDS
        else -> return SharedRulesetReading.NotASharedRuleset
    }
    val rules = words.drop(1)
    // A last-exchange time is a number after the true or false that ends versions 2 and 3. In version 1 it follows the double
    // rules at "0 3 false", the only ones version 1 holds, so a name ending in a number is not taken for them. From version
    // 4 on the time is among the words.
    val timeWords = (if (ruleWords == 0) DOUBLE_RULE_WORDS else ruleWords) + 1
    val timed = ruleWords <= DOUBLE_RULE_WORDS + EXCHANGE_LIMIT_WORDS &&
        rules.size >= RULESET_WORDS + timeWords &&
        rules.last().toIntOrNull() != null &&
        (ruleWords != 0 || rules.takeLast(timeWords).dropLast(1) == Ruleset("").doubleWords().split(' '))
    val tail = rules.takeLast(if (timed) timeWords else ruleWords)
    // The name's plain spaces are escaped, so a space left between its words was a non-breaking one, or a messenger's
    // change of one. Words after the name are therefore read into it: a form that adds words takes the next version, or,
    // as the last-exchange time does, a form every reader of its version can tell from a name.
    val name = rules.drop(RULESET_WORDS - 1).dropLast(tail.size).joinToString(Typography.nbsp.toString())
    // As stored: a time follows the double rules and the exchange limit, each at its default where the version has none.
    val defaults = Ruleset(name).let { "${it.doubleWords()} ${it.exchangeLimitWords()}" }.split(' ')
    val stored = if (timed) tail.dropLast(1).let { it + defaults.drop(it.size) } + tail.last() else tail
    val ruleset = readOrNull {
        require(rules.size >= RULESET_WORDS + tail.size)
        readRuleset(rules.take(RULESET_WORDS - 1) + name + stored)
    } ?: return SharedRulesetReading.NotASharedRuleset
    val named = numbered(ruleset.label, held, { it.label }) { ruleset.copy(label = it) }
    return if (named in held) SharedRulesetReading.AlreadyOnDevice(named) else SharedRulesetReading.Adds(named)
}

/**
 * The words of the line of [text] that starts with a shared text's [mark], or null when none does: the last such line, as
 * the naming line before it may start with a name that does. A messenger can double a space or make it a tab or a
 * non-breaking one.
 */
internal fun markedWords(text: String, mark: String): List<String>? {
    val line = text.lines().map { it.trim() }.lastOrNull { it.startsWith(mark) } ?: return null
    return line.split(' ', '\t', Typography.nbsp).filter { it.isNotEmpty() }
}

/**
 * What [named] makes of [name], or of it with " 2" or the next free number, cut where that would pass [LONGEST_NAME]
 * characters: the first whose name none of [held] has, or that is equal to one of them, so pasting the same text again
 * adds nothing.
 */
internal fun <T> numbered(name: String, held: List<T>, nameOf: (T) -> String, named: (String) -> T): T = generateSequence(1) { it + 1 }
    .map { n -> named(if (n == 1) name else "${cutName(name, LONGEST_NAME - " $n".length)} $n") }
    .first { made -> made in held || held.none { nameOf(it) == nameOf(made) } }

/**
 * The words of Add shared ruleset, of Add shared pool, of Add shared table order and of Paste names: the control's text and the dialog's [title], the
 * screen reader name of its [field], the [prompt] under an empty field, the screen reader names of its [cancel] and its
 * [add], and the text of the control [add] names, [confirm].
 */
data class PasteText(val title: String, val field: String, val prompt: String, val cancel: String, val add: String, val confirm: String = "Add")

internal fun addSharedText(what: String) =
    PasteText("Add shared $what", "The shared $what", "Paste the text of a shared $what", "Close without adding a $what", "Add the $what")

/** The words of Add shared ruleset, in the settings. */
val ADD_SHARED_RULESET = addSharedText("ruleset")

/** Add shared ruleset's screen reader name in the settings. */
const val ADD_SHARED_RULESET_NAME = "Add a ruleset shared from another device"

/** The settings' line once Share copied the shared ruleset, where the device has no share sheet. */
const val SHARED_RULESET_COPIED = "The shared ruleset is copied."

/** The words of Add shared pool, in the pool. */
val ADD_SHARED_POOL = addSharedText("pool")
