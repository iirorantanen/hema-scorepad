package io.github.iirorantanen.hemascoreboard.browser

import kotlinx.browser.document
import kotlinx.browser.window

// The message sw.js answers by taking over from the release before it.
private const val TAKE_OVER = "take over"

/**
 * Has a waiting release take over and reloads the page onto it, silently, at a moment [safe] allows.
 * Returns that check, to call at each moment [safe] may have turned true. Each return to the foreground asks the browser
 * to look for a release; with no network connection, or no service worker, nothing comes of it.
 * Each tab decides on its own: one tab's switch leaves another tab on the release it loaded until its own next safe moment.
 */
fun switchReleaseWhen(safe: () -> Boolean): () -> Unit {
    val serviceWorker = window.navigator.asDynamic().serviceWorker ?: return {}
    var registration: dynamic = null
    // A newer release controls this page, taken over by this tab or another one. The page shows it only after a reload.
    var tookOver = false

    fun check() {
        if (!safe()) return
        if (tookOver) window.location.reload() else registration?.waiting?.postMessage(TAKE_OVER)
    }
    serviceWorker.addEventListener("controllerchange", {
        tookOver = true
        check()
    })
    serviceWorker.ready.then { ready: dynamic ->
        registration = ready
        fun checkOnceInstalled(worker: dynamic) = worker.addEventListener("statechange", { if (worker.state == "installed") check() })
        // A release may already be installing, its updatefound gone before this page listened.
        ready.installing?.let(::checkOnceInstalled)
        ready.addEventListener("updatefound", { checkOnceInstalled(ready.installing) })
        document.addEventListener("visibilitychange", {
            if (document.asDynamic().visibilityState == "visible") ready.update().catch { }
        })
        // A release fetched before this page opened may already be waiting.
        check()
    }
    return ::check
}
