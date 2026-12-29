package io.github.iirorantanen.hemascorepad.bout

// A shared table order (GLOSSARY.md) goes between releases and between the Android app, the desktop app and the browser
// version, so every later release reads the form of version 1: the words a device stores a table order in (ADR 0053). A
// table order with a key or a value this release does not know takes the next version, and every other one stays version 1.
private const val SHARED_TABLE_ORDER_MARK = "HST"
private const val SHARED_TABLE_ORDER_VERSION = 1

/**
 * The table order as a shared table order: a line naming it and HEMA Scorepad, then the table order on one line, starting
 * with the version mark.
 */
fun TableOrder.sharedText(): String = "$label, a table order for HEMA Scorepad\n$SHARED_TABLE_ORDER_MARK$SHARED_TABLE_ORDER_VERSION ${toWords()}"

/** What the scoreboard makes of text pasted into Add shared table order, with the [line] it shows. */
sealed interface SharedTableOrderReading {
    val line: String

    /** A table order Add shared table order adds once the referee confirms, under the name it gets on this device. */
    data class Adds(val order: TableOrder) : SharedTableOrderReading {
        override val line get() = "${isolatedName(order.label)}: win ${order.win}, tie ${order.tie}, loss ${order.loss}" +
            order.thenBy.filter { it != TableKey.NOTHING }.joinToString { it.label }.let { if (it.isEmpty()) "" else ", then $it" }
    }

    /** A table order equal in name and values to one on the device, Wins included. */
    data class AlreadyOnDevice(val order: TableOrder) : SharedTableOrderReading {
        override val line get() = "${isolatedName(order.label)} is already on the device"
    }

    data object NotASharedTableOrder : SharedTableOrderReading {
        override val line = "This is not a shared table order"
    }

    /** A form with a version mark newer than this release knows. */
    data object NeedsNewerRelease : SharedTableOrderReading {
        override val line = "This table order needs a newer release of HEMA Scorepad"
    }
}

/** Reads [text], the whole shared text or its table order line alone, for a device with the table orders [held]. */
internal fun readSharedTableOrder(text: String, held: List<TableOrder>): SharedTableOrderReading {
    val words = markedWords(text, SHARED_TABLE_ORDER_MARK) ?: return SharedTableOrderReading.NotASharedTableOrder
    val version = words[0].removePrefix(SHARED_TABLE_ORDER_MARK).toIntOrNull()
    if (version != null && version > SHARED_TABLE_ORDER_VERSION) return SharedTableOrderReading.NeedsNewerRelease
    val values = words.drop(1).take(TABLE_ORDER_WORDS - 1)
    // The name's plain spaces are escaped, so a space left between its words was a non-breaking one.
    val name = words.drop(1 + values.size)
    val order = readOrNull {
        require(version == SHARED_TABLE_ORDER_VERSION)
        // A key too many, not the first word of the name.
        require(name.size == 1 || TableKey.entries.none { it.name == name.first() })
        readTableOrder((values + name.joinToString(Typography.nbsp.toString())).joinToString(" "))
    } ?: return SharedTableOrderReading.NotASharedTableOrder
    val named = numbered(order.label, held, { it.label }) { order.copy(label = it) }
    return if (named in held) SharedTableOrderReading.AlreadyOnDevice(named) else SharedTableOrderReading.Adds(named)
}

/** The words of Add shared table order, in the pool. */
val ADD_SHARED_TABLE_ORDER = addSharedText("table order")

/** Add shared table order's screen reader name in the pool. */
const val ADD_SHARED_TABLE_ORDER_NAME = "Add a table order shared from another device"

/** The pool's line once Share copied the shared table order, where the device has no share sheet. */
const val SHARED_TABLE_ORDER_COPIED = "The shared table order is copied."

/** "Share the table order Club as text", as a screen reader names Share in the pool. */
fun TableOrder.shareDescription(): String = "Share the table order $label as text"
