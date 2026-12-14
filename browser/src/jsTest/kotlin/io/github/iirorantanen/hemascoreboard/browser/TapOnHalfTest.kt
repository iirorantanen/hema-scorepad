package io.github.iirorantanen.hemascoreboard.browser

import kotlinx.browser.document
import kotlinx.browser.localStorage
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLIFrameElement
import kotlin.js.Promise
import kotlin.test.Test
import kotlin.test.assertEquals

/** The browser version as built, in a frame of the test page: the build serves it beside the tests (build.gradle.kts). */
class TapOnHalfTest {
    @Test
    fun aTapOnTheRedHalfUnderPointsOnlyMakesRedsScore1() =
        Promise { resolve, reject ->
            // The frame shares the test page's local storage. With nothing stored the page opens on the defaults, whatever an
            // earlier run left: a bout that has not begun, under Points only.
            localStorage.clear()
            val site = document.createElement("iframe") as HTMLIFrameElement
            site.onload = {
                runCatching {
                    // An element of the frame is no HTMLElement of the test page, so "as" would fail.
                    val score = site.contentDocument!!.querySelector("#red .score")!!.unsafeCast<HTMLElement>()
                    score.click()
                    assertEquals("1", score.firstElementChild!!.textContent)
                }.fold(resolve, reject)
            }
            site.src = "site/index.html"
            document.body!!.appendChild(site)
        }
}
