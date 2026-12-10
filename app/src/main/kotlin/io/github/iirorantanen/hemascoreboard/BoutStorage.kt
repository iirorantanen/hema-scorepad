package io.github.iirorantanen.hemascoreboard

import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.iirorantanen.hemascoreboard.bout.BoutStore

private const val BOUT = "bout"
private const val RESULTS = "results"
private const val POOL = "pool"
private const val TABLE_ORDERS = "table orders"

/** The Scoreboard's bout text, results text, pool text and table orders text, kept in this device's key-value storage. */
class BoutStorage(private val preferences: SharedPreferences) : BoutStore {
    override fun read(): String? = preferences.getString(BOUT, null)

    override fun write(text: String) = preferences.edit { putString(BOUT, text) }

    override fun readResults(): String? = preferences.getString(RESULTS, null)

    override fun writeResults(text: String) = preferences.edit { putString(RESULTS, text) }

    override fun readPool(): String? = preferences.getString(POOL, null)

    override fun writePool(text: String) = preferences.edit { putString(POOL, text) }

    override fun readTableOrders(): String? = preferences.getString(TABLE_ORDERS, null)

    override fun writeTableOrders(text: String) = preferences.edit { putString(TABLE_ORDERS, text) }
}
