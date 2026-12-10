package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.BoutStore
import kotlinx.browser.localStorage

// Every project site of the owner shares one origin and so one local storage: the key carries a prefix of its own (ADR 0004).
private const val BOUT = "hema-scorepad.bout"
private const val RESULTS = "hema-scorepad.results"
private const val POOL = "hema-scorepad.pool"
private const val TABLE_ORDERS = "hema-scorepad.table-orders"

/**
 * The Scoreboard's bout text, results text, pool text and table orders text, kept in this browser's local storage.
 * A browser can refuse local storage, with site data blocked for example. Scoring still works, and the bout lasts as long as the page.
 */
object BoutStorage : BoutStore {
    override fun read(): String? = runCatching { localStorage.getItem(BOUT) }.getOrNull()

    override fun write(text: String) {
        runCatching { localStorage.setItem(BOUT, text) }
    }

    override fun readResults(): String? = runCatching { localStorage.getItem(RESULTS) }.getOrNull()

    override fun writeResults(text: String) {
        runCatching { localStorage.setItem(RESULTS, text) }
    }

    override fun readPool(): String? = runCatching { localStorage.getItem(POOL) }.getOrNull()

    override fun writePool(text: String) {
        runCatching { localStorage.setItem(POOL, text) }
    }

    override fun readTableOrders(): String? = runCatching { localStorage.getItem(TABLE_ORDERS) }.getOrNull()

    override fun writeTableOrders(text: String) {
        runCatching { localStorage.setItem(TABLE_ORDERS, text) }
    }
}
