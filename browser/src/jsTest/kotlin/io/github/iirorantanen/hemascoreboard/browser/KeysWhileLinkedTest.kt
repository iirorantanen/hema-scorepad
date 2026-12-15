package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.advertisedBytes
import kotlinx.browser.document
import kotlinx.browser.localStorage
import kotlinx.browser.window
import org.khronos.webgl.DataView
import org.khronos.webgl.Int8Array
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLIFrameElement
import kotlin.js.Promise
import kotlin.js.json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Which of the Clicker's keys the browser version as built takes, with its own Clicker on under Points only: on its own
 * bout, and while it judges or follows scoreboard 4821 over a stand-in for Web Bluetooth with Judges and Spectators on.
 */
class KeysWhileLinkedTest {
    // The timer keys by their place, then the scoring keys, as a clicker or keyboard sends them.
    private val keys = listOf("F5" to "F5", "Escape" to "Escape", "b" to "KeyB", "." to "Period") +
        listOf("PageUp", "PageDown", "ArrowLeft", "ArrowRight").map { it to it }

    /** The keys whose press [site]'s page prevents, pressing each in turn. */
    private fun taken(site: HTMLIFrameElement): List<String> {
        // The page's own KeyboardEvent: one of the test page's is no KeyboardEvent to the page's code.
        val keyboardEvent = site.contentWindow.asDynamic().KeyboardEvent
        fun press(type: String, key: String, code: String): Boolean =
            site.contentDocument!!.dispatchEvent(
                js("Reflect").construct(keyboardEvent, arrayOf(type, json("key" to key, "code" to code, "bubbles" to true, "cancelable" to true))),
            )
        return keys.filter { (key, code) -> !press("keydown", key, code).also { press("keyup", key, code) } }.map { it.second }
    }

    private fun until(done: () -> Boolean): Promise<Unit> = Promise { resolve, _ ->
        lateinit var check: () -> Unit
        check = { if (done()) resolve(Unit) else window.setTimeout(check, 10) }
        check()
    }

    /** The page with Simple mode off and the Clicker on, nothing else stored, and the stand-in for Web Bluetooth; then [linking] it. */
    private fun keysTaken(linking: (HTMLIFrameElement, joined: () -> Boolean) -> Promise<Unit>): Promise<List<String>> = Promise { resolve, reject ->
        localStorage.clear()
        val site = document.createElement("iframe") as HTMLIFrameElement
        site.onload = { withBluetoothStandIn(site, linking).then { resolve(taken(site).also { site.remove() }) }.catch(reject) }
        site.src = "site/index.html"
        document.body!!.appendChild(site)
    }

    private fun withBluetoothStandIn(site: HTMLIFrameElement, linking: (HTMLIFrameElement, joined: () -> Boolean) -> Promise<Unit>): Promise<Unit> {
        var joined = false
        val characteristic = json(
            "readValue" to { Promise.resolve(DataView(advertisedBytes(0, 4821, judgesOn = true, spectatorsOn = true).unsafeCast<Int8Array>().buffer)) },
            "writeValueWithResponse" to { _: dynamic ->
                joined = true
                Promise.resolve(Unit)
            },
            "writeValue" to { _: dynamic -> Promise.resolve(Unit) },
            "addEventListener" to { _: String, _: dynamic -> },
            // The scoreboard sends no bout: which keys the page takes is all this test reads.
            "startNotifications" to { Promise<Unit> { _, _ -> } },
        )
        val service = json("getCharacteristic" to { _: String -> Promise.resolve(characteristic) })
        val server = json("disconnect" to {}, "getPrimaryService" to { _: String -> Promise.resolve(service) })
        server["connect"] = { Promise.resolve(server) }
        val device = json("gatt" to server, "addEventListener" to { _: String, _: dynamic -> })
        val bluetooth = json("getAvailability" to { Promise.resolve(true) }, "requestDevice" to { _: dynamic -> Promise.resolve(device) })
        js("Object").defineProperty(site.contentWindow!!.navigator, "bluetooth", json("value" to bluetooth, "configurable" to true))
        // Simple mode, on with nothing stored, keeps the Clicker off.
        site.click("simple-mode-switch")
        site.click("clicker-switch")
        return linking(site) { joined }
    }

    private fun HTMLIFrameElement.click(id: String) = contentDocument!!.getElementById(id)!!.unsafeCast<HTMLElement>().click()

    @Test
    fun onItsOwnBoutThePageTakesTheTimerKeysAndTheScoringKeys() = keysTaken { _, _ -> Promise.resolve(Unit) }.then {
        assertEquals(keys.map { it.second }, it)
    }

    @Test
    fun judgingThePageTakesNoneOfTheKeys() = keysTaken { site, joined ->
        site.click("judge-a-bout")
        until(joined)
    }.then { assertEquals(emptyList(), it) }

    @Test
    fun followingThePageTakesNoneOfTheKeys() = keysTaken { site, _ ->
        site.click("follow-a-bout")
        val follow = site.contentDocument!!.getElementById("follow-scoreboard")!!.unsafeCast<HTMLElement>()
        until { !follow.hidden }.then { follow.click() }
    }.then { assertEquals(emptyList(), it) }
}
