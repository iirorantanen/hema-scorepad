package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.advertisedBytes
import kotlinx.browser.window
import org.khronos.webgl.DataView
import org.khronos.webgl.Int8Array
import kotlin.js.Promise
import kotlin.js.json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a judge's page writes to join a scoreboard, at the join and at Join again, over a stand-in for Web Bluetooth: a
 * scoreboard 4821 with Judges on and no judges, which takes every write.
 */
class JudgeJoinTest {
    /** The texts the page writes joining with [myName] and then joining again with [laterName], with the identifier it joined with. */
    private fun joined(myName: String, laterName: String = myName): Promise<Pair<String, List<String>>> = Promise { resolve, reject ->
        val written = mutableListOf<String>()
        var name = myName
        lateinit var link: JudgeLink
        val characteristic = json(
            "readValue" to { Promise.resolve(DataView(advertisedBytes(0, 4821, judgesOn = true, spectatorsOn = false).unsafeCast<Int8Array>().buffer)) },
            "writeValueWithResponse" to { value: ByteArray ->
                written += value.decodeToString()
                if (written.size == 1) {
                    name = laterName
                    window.setTimeout({ link.joinAgain() })
                } else {
                    runCatching { checkNotNull(link.judging).id to written.toList() }.fold(resolve, reject)
                    link.leave()
                }
                Promise.resolve(Unit)
            },
            "addEventListener" to { _: String, _: dynamic -> },
            // The scoreboard sends no bout: the join is all this test reads.
            "startNotifications" to { Promise<Unit> { _, _ -> } },
        )
        val service = json("getCharacteristic" to { _: String -> Promise.resolve(characteristic) })
        val server = json("disconnect" to {}, "getPrimaryService" to { _: String -> Promise.resolve(service) })
        server["connect"] = { Promise.resolve(server) }
        val device = json("gatt" to server, "addEventListener" to { _: String, _: dynamic -> })
        val bluetooth = json("getAvailability" to { Promise.resolve(true) }, "requestDevice" to { _: dynamic -> Promise.resolve(device) })
        js("Object").defineProperty(window.navigator, "bluetooth", json("value" to bluetooth, "configurable" to true))
        link = JudgeLink({ name }) {}
        link.choose()
    }.then { joined ->
        js("delete navigator.bluetooth")
        joined
    }

    @Test
    fun aJudgeWithANameSendsItWithTheIdentifierAtTheJoinAndAtJoinAgain() = joined("Anna").then { (id, written) ->
        assertEquals(listOf("$id\nAnna", "$id\nAnna"), written)
    }

    @Test
    fun joinAgainSendsTheNameAsItIsThen() = joined("Anna", laterName = "Ben").then { (id, written) ->
        assertEquals(listOf("$id\nAnna", "$id\nBen"), written)
    }

    @Test
    fun aJudgeWithNoNameSendsTheIdentifierAlone() = joined("").then { (id, written) ->
        assertEquals(listOf(id, id), written)
    }
}
