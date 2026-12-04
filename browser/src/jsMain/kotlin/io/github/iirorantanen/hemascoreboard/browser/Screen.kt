package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.BoutState
import io.github.iirorantanen.hemascoreboard.bout.Fencer
import io.github.iirorantanen.hemascoreboard.bout.LONGEST_NAME
import io.github.iirorantanen.hemascoreboard.bout.LoggedPoint
import io.github.iirorantanen.hemascoreboard.bout.RefereeAction
import io.github.iirorantanen.hemascoreboard.bout.Ruleset
import io.github.iirorantanen.hemascoreboard.bout.Scoreboard
import io.github.iirorantanen.hemascoreboard.bout.Settings
import io.github.iirorantanen.hemascoreboard.bout.reading
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.dom.appendElement
import kotlinx.dom.clear
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.pointerevents.PointerEvent
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val Fencer.label get() = when (this) {
    Fencer.RED -> "Red"
    Fencer.BLUE -> "Blue"
}

private val Ruleset.label get() = when (this) {
    Ruleset.POINTS_ONLY -> "Points only"
    Ruleset.NORDIC_3_2 -> "Nordic 3–2"
}

/** The id of the fencer's half in index.html, and the class that gives the fencer's colour. */
private val Fencer.id get() = name.lowercase()

private fun element(id: String) = document.getElementById(id) as HTMLElement

/** The field in the settings where the referee enters the fencer's name. */
private fun nameField(fencer: Fencer) = element("${fencer.id}-name") as HTMLInputElement

// Android's default long-press time, so a hold feels the same in both versions.
private const val HOLD_MS = 400

/** Calls [onTap] for a tap on [element], and [onHold] instead for a touch or main mouse button held for [HOLD_MS]. */
private fun onTapAndHold(element: HTMLElement, onTap: () -> Unit, onHold: () -> Unit) {
    var holdTimer = 0
    var held = false
    element.addEventListener("pointerdown", {
        // A second finger starts the hold over, so two quick taps never leave a timer running.
        window.clearTimeout(holdTimer)
        held = false
        if ((it as PointerEvent).button == 0.toShort()) {
            holdTimer = window.setTimeout({
                held = true
                onHold()
            }, HOLD_MS)
        }
    })
    // Lifting, the mouse leaving or the browser taking the touch ends the hold before it fires.
    listOf("pointerup", "pointerleave", "pointercancel").forEach {
        element.addEventListener(it, { window.clearTimeout(holdTimer) })
    }
    // The click that ends a hold is not also a tap.
    element.onclick = { if (held) held = false else onTap() }
}

/** A dialog in index.html. A tap outside closes it. */
private fun dialog(id: String) = (element(id) as HTMLDialogElement).also { dialog ->
    // The dialog's content fills it, so a tap that lands on the dialog itself is a tap outside.
    dialog.onclick = { if (it.target == dialog) dialog.close() }
}

/**
 * Draws the bout the Scoreboard holds on the page in index.html, turns taps into referee actions, and passes on
 * elapsed time and the page becoming hidden. Holds no scoring rules.
 */
fun showScreen(scoreboard: Scoreboard) {
    // A reload loses only what a bout that has not begun leaves unstored: hits entered and an open dialog.
    val switchRelease = switchReleaseWhen {
        !scoreboard.bout.begun && scoreboard.bout.hits.isEmpty() && document.querySelector("dialog[open]") == null
    }
    fun handle(action: RefereeAction) {
        draw(scoreboard.handle(action))
        switchRelease()
    }
    Fencer.entries.forEach { fencer ->
        val half = element(fencer.id)
        // Under a ruleset with hits the bout rules award nothing for a tap on the score: the zones enter hits.
        onTapAndHold(
            half.firstElementChild as HTMLElement,
            onTap = { handle(RefereeAction.AwardPoint(fencer)) },
            onHold = { handle(RefereeAction.DeductPoint(fencer)) },
        )
        // A zone for every hit value of every ruleset; draw shows those of the bout's ruleset.
        Ruleset.entries.flatMap { it.hits }.distinct().forEach { hit ->
            val zone = half.lastElementChild!!.appendElement("button") { textContent = hit.toString() } as HTMLElement
            onTapAndHold(
                zone,
                onTap = { handle(RefereeAction.EnterHit(fencer, hit)) },
                onHold = { handle(RefereeAction.DeductPoint(fencer)) },
            )
        }
    }
    element("confirm-exchange").onclick = { handle(RefereeAction.ConfirmExchange) }
    element("double").onclick = { handle(RefereeAction.RecordDouble) }
    element("timer").onclick = { handle(RefereeAction.ToggleTimer) }
    element("undo").onclick = { handle(RefereeAction.Undo) }
    val pointLog = dialog("point-log")
    element("log").onclick = {
        drawPointLog(scoreboard.bout)
        pointLog.showModal()
    }
    element("swap").onclick = { handle(RefereeAction.SwapSides) }
    // Asks before a new bout clears the current one. Cancel, a tap outside and back send no referee action.
    val confirmation = dialog("new-bout-confirmation")
    element("new-bout").onclick = { confirmation.showModal() }
    element("confirm-new-bout").onclick = { handle(RefereeAction.NewBout) }
    val settings = dialog("settings-dialog")
    element("settings").onclick = { settings.showModal() }
    val licences = dialog("licences-dialog")
    element("licences").onclick = { licences.showModal() }
    val privacy = dialog("privacy-dialog")
    element("privacy").onclick = { privacy.showModal() }
    listOf(pointLog, confirmation, settings).forEach { it.addEventListener("close", { switchRelease() }) }
    // The bout rules stop a step below the lowest bout length and point cap, and set both to the defaults of a different ruleset.
    fun change(id: String, changed: Settings.() -> Settings) {
        element(id).onclick = { handle(RefereeAction.ChangeSettings(scoreboard.bout.nextSettings.changed())) }
    }
    Ruleset.entries.forEach { ruleset ->
        element("rulesets").appendElement("button") {
            id = "ruleset-${ruleset.name.lowercase()}"
            textContent = ruleset.label
            setAttribute("aria-label", "Choose the ruleset ${ruleset.label}")
        }
        change("ruleset-${ruleset.name.lowercase()}") { copy(ruleset = ruleset) }
    }
    change("bout-length-down") { copy(boutLength = boutLength - 30.seconds) }
    change("bout-length-up") { copy(boutLength = boutLength + 30.seconds) }
    change("bout-length-switch") { copy(timerOn = !timerOn) }
    change("point-cap-down") { copy(pointCap = pointCap - 1) }
    change("point-cap-up") { copy(pointCap = pointCap + 1) }
    change("point-cap-switch") { copy(pointCapOn = !pointCapOn) }
    change("flash-switch") { copy(flashOn = !flashOn) }
    change("sound-switch") { copy(soundOn = !soundOn) }
    change("doubles-switch") { copy(doublesOn = !doublesOn) }
    Fencer.entries.forEach { fencer ->
        val field = nameField(fencer)
        field.maxLength = LONGEST_NAME
        field.oninput = { handle(RefereeAction.NameFencer(fencer, field.value)) }
    }
    // A long press opens no browser menu, except in a name field, where it pastes.
    document.addEventListener("contextmenu", { if (it.target !is HTMLInputElement) it.preventDefault() })
    // A hidden page is no longer in front of the referee: another tab or app is, the browser is minimised or the phone is locked.
    // A hidden page also gets no frames, so the bout timer has to be paused here for the time away not to count.
    document.addEventListener("visibilitychange", {
        if (document.asDynamic().visibilityState == "hidden") draw(scoreboard.leaveForeground())
    })
    draw(scoreboard.bout)
    // Frame times are the clock: each frame tells the Scoreboard how long the last one took.
    var last = window.performance.now()
    fun frame(now: Double) {
        if (scoreboard.bout.timerRunning) drawTimer(scoreboard.elapse((now - last).milliseconds))
        last = now
        window.requestAnimationFrame(::frame)
    }
    window.requestAnimationFrame(::frame)
}

private fun draw(bout: BoutState) {
    val hits = bout.settings.ruleset.hits
    Fencer.entries.forEach { fencer ->
        val score = bout.score(fencer).toString()
        val name = bout.names[fencer]
        val half = element(fencer.id)
        val scoreButton = half.firstElementChild as HTMLElement
        val award = if (hits.isEmpty()) "award a point, " else ""
        val named = name?.let { "$it, " }.orEmpty()
        scoreButton.setAttribute("aria-label", "$named${fencer.label} $score, ${award}hold to deduct a point from ${fencer.label}")
        scoreButton.firstElementChild!!.textContent = score
        (scoreButton.lastElementChild as HTMLElement).apply {
            hidden = name == null
            textContent = name.orEmpty()
        }
        // The text as typed stays while the bout's name is it without the spaces at either end, which the bout drops.
        // A name changed elsewhere, as New bout clearing it, shows instead.
        val field = nameField(fencer)
        if (field.value.trim() != name.orEmpty()) field.value = name.orEmpty()
        // The style sheet sizes the digits to fit the score's part of the half.
        half.style.setProperty("--digits", score.length.toString())
        val zones = half.lastElementChild as HTMLElement
        zones.hidden = hits.isEmpty()
        (0 until zones.children.length).map { zones.children.item(it) as HTMLElement }.forEach { zone ->
            val hit = zone.textContent!!.toInt()
            val lit = bout.hits[fencer] == hit
            zone.hidden = hit !in hits
            zone.setAttribute("aria-pressed", lit.toString())
            val action = if (lit) "clear the hit" else "enter the hit"
            zone.setAttribute("aria-label", "${fencer.label} hit $hit, $action, hold to deduct a point from ${fencer.label}")
        }
    }
    val confirm = element("confirm-exchange")
    confirm.hidden = bout.hits.isEmpty()
    confirm.setAttribute("aria-label", "Confirm the exchange: ${bout.hits.text()}")
    val double = element("double")
    double.hidden = !bout.settings.doublesOn
    double.textContent = "Double ${bout.doubles}"
    double.setAttribute("aria-label", "Double ${bout.doubles}, record a double")
    // The halves are in the page in the order of the side arrangement, so a screen reader meets them left to right.
    val halves = element("halves")
    halves.classList.toggle("doubles", bout.settings.doublesOn)
    halves.classList.toggle("named", bout.names.isNotEmpty())
    val left = if (bout.sidesSwapped) Fencer.BLUE else Fencer.RED
    if (halves.firstElementChild!!.id != left.id) halves.insertBefore(element(left.id), halves.firstElementChild)
    drawTimer(bout)
    element("ruleset-value").textContent = bout.nextSettings.ruleset.label
    drawSetting("bout-length", bout.nextSettings.boutLength.reading(), bout.nextSettings.timerOn)
    drawSetting("point-cap", bout.nextSettings.pointCap.toString(), bout.nextSettings.pointCapOn)
    drawSetting("flash", "On", bout.nextSettings.flashOn)
    drawSetting("sound", "On", bout.nextSettings.soundOn)
    drawSetting("doubles", "On", bout.nextSettings.doublesOn)
}

/** One setting the referee has chosen, in the settings of index.html. */
private fun drawSetting(id: String, value: String, on: Boolean) {
    element("$id-value").textContent = if (on) value else "Off"
    // Hidden while off, where a step would change a value the referee cannot see. The flash, sound and doubles switches have no steps.
    listOf("down", "up").forEach { (document.getElementById("$id-$it") as HTMLElement?)?.hidden = !on }
    val switch = element("$id-switch")
    switch.textContent = if (on) "Switch off" else "Switch on"
    switch.setAttribute("aria-label", "Switch the ${id.replace('-', ' ')} ${if (on) "off" else "on"}")
}

private fun drawTimer(bout: BoutState) {
    val timer = element("timer")
    timer.hidden = !bout.settings.timerOn
    val reading = bout.timeRemaining.reading()
    val name = "Bout timer $reading" + (if (bout.inLastExchange) ", last exchange" else "") +
        if (bout.timerRunning) ", pause" else ", start"
    // The accessible name says everything the bout timer shows. A running bout timer is drawn every frame,
    // and only a changed name touches the page.
    if (timer.getAttribute("aria-label") == name) return
    timer.setAttribute("aria-label", name)
    timer.classList.toggle("running", bout.timerRunning)
    element("last-exchange").hidden = !bout.inLastExchange
    timer.lastElementChild!!.textContent = reading
    // Written only when it changes, so a screen reader says "Last exchange" once, as the Android app's live region does.
    val announcement = if (bout.inLastExchange) element("last-exchange").textContent else ""
    if (element("announcement").textContent != announcement) element("announcement").textContent = announcement
}

/** What an entry gave, as the point log shows it. An exchange adds its hits on a second line, so each line stays short. */
private fun LoggedPoint.label(): String {
    if (double) return "Double"
    val given = when (val fencer = fencer) {
        null -> "No points"
        else -> fencer.label + if (deduction) {
            " −1"
        } else if (hits.isNotEmpty()) {
            " +$points"
        } else {
            ""
        }
    }
    return if (hits.isEmpty()) given else "$given\nHits: ${hits.text()}"
}

/** Each fencer's hit, as the point log and the confirm control name them. */
private fun Map<Fencer, Int>.text() = Fencer.entries.joinToString(", ") { "${it.label} ${this[it] ?: "no hit"}" }

/** Every entry still standing, oldest first. */
private fun drawPointLog(bout: BoutState) {
    element("point-log-title").textContent = if (bout.log.isEmpty()) "No points yet" else "Point log"
    val points = element("points")
    points.clear()
    bout.log.forEach { point ->
        // Two short texts rather than one line, which would wrap on a narrow phone.
        points.appendElement("li") {
            appendElement("span") {
                className = point.fencer?.id ?: ""
                // With the bout timer off there is no reading to show.
                val reading = if (bout.settings.timerOn) "${point.timeRemaining.reading()}  " else ""
                textContent = reading + point.label()
            }
            appendElement("span") { textContent = "Red ${point.red} – Blue ${point.blue}" }
        }
    }
}
