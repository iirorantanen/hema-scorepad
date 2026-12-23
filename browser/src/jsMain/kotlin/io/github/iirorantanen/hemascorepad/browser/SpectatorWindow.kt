package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.spectatorWindowTitle
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.dom.appendElement
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.MessageEvent
import org.w3c.dom.Window
import org.w3c.dom.asList

/**
 * The spectator window (`GLOSSARY.md`) of this tab: spectator-window.html in a window of its own, where [draw] draws this
 * tab's own bout on a copy of index.html's main, taken before main has a zone, or the tournament view in an element of its
 * own. [onClose] follows each closing.
 */
class SpectatorWindow(private val draw: (Document) -> Unit, private val onClose: () -> Unit) {
    // The referee's page alone announces a change to a screen reader.
    private val main = (document.querySelector("main")!!.cloneNode(true) as Element).also { main ->
        main.querySelectorAll("[aria-live]").asList().forEach { (it as Element).removeAttribute("aria-live") }
    }
    private var opened: Window? = null

    /** The window's page once it has asked for the bout, which it does anew after a reload of the window. */
    var page: Document? = null
        private set

    val isOpen: Boolean get() = opened != null

    /** Whether the window was closed by its own means. Read each frame: the event it gives, a reload of it gives too. */
    val closedByItself: Boolean get() = opened?.closed == true

    init {
        window.addEventListener("message", { event ->
            event as MessageEvent
            val from = opened
            if (from != null && event.asDynamic().source == from && event.origin == window.location.origin) {
                // shortcut: the window loads the style sheet of the release the browser keeps now, newer than this page's after
                // another tab switched release mid-bout; hand it this page's own once a release changes main and its styles together.
                page = from.document.also {
                    it.title = spectatorWindowTitle(document.title)
                    it.body!!.append(it.importNode(main, true))
                    it.body!!.appendElement("div") {
                        id = "tournament-view"
                        className = "tournament-view spectating"
                    }
                }
                // The tournament view takes the size that fits the window.
                from.addEventListener("resize", { drawBout() })
                keepScreenAwake(from)
                drawBout()
            }
        })
        // This tab reloaded or closed.
        window.addEventListener("pagehide", { close() })
    }

    /** Opens the window, and gives whether the browser did: it can block pop-ups. */
    fun open(): Boolean {
        // "popup" asks for a window, not a tab.
        opened = window.open("spectator-window.html", "_blank", "popup")
        return isOpen
    }

    fun close() {
        val closing = opened ?: return
        opened = null
        page = null
        closing.close()
        onClose()
    }

    fun drawBout() {
        page?.let(draw)
    }
}
