package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.BoutState
import io.github.iirorantanen.hemascorepad.bout.LINK_BOUT
import io.github.iirorantanen.hemascorepad.bout.LINK_ON_DECK
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT_HEAD
import io.github.iirorantanen.hemascorepad.bout.LINK_TOURNAMENT_PARTS
import io.github.iirorantanen.hemascorepad.bout.READ_TEXT
import io.github.iirorantanen.hemascorepad.bout.Role
import io.github.iirorantanen.hemascorepad.bout.SentTournament
import io.github.iirorantanen.hemascorepad.bout.Settings
import io.github.iirorantanen.hemascorepad.bout.advertisedBytes
import io.github.iirorantanen.hemascorepad.bout.judgeText
import io.github.iirorantanen.hemascorepad.bout.waitingText
import kotlinx.browser.localStorage
import kotlinx.browser.window
import org.khronos.webgl.DataView
import org.khronos.webgl.Int8Array
import kotlin.js.Promise
import kotlin.js.json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import io.github.iirorantanen.hemascorepad.bout.Scoreboard as RefereesScoreboard

private fun view(bytes: ByteArray) = DataView(bytes.unsafeCast<Int8Array>().buffer)

/** Waits for the stand-in's answers to arrive. */
private fun settle() = Promise { resolve, _ -> window.setTimeout({ resolve(Unit) }, 100) }

/**
 * A stand-in for Web Bluetooth with a scoreboard 4821 with Judges and Spectators on, which takes every write and gives each
 * read of the bout as Chrome does: as a notification first, then as the read.
 */
private class Scoreboard {
    /** What a read of the bout answers. */
    var answer = ""

    /** What a read of the "On deck" line answers, or null for a scoreboard without it, as v1.9's. */
    var onDeck: String? = null

    /** What the reads of the tournament answer, or null for a scoreboard without it, as v1.9's. */
    var tournament: SentTournament? = null
    var begun = false
    var tournamentReads = 0
    var reads = 0
    private var listener: (dynamic) -> Unit = {}
    private val bout = json()

    init {
        bout["addEventListener"] = { _: String, listener: (dynamic) -> Unit -> this.listener = listener }
        bout["startNotifications"] = { Promise.resolve(bout) }
        bout["readValue"] = {
            reads++
            Promise { resolve, _ ->
                window.setTimeout({
                    val read = view(answer.encodeToByteArray())
                    bout["value"] = read
                    listener(json("target" to bout))
                    resolve(read)
                })
            }
        }
        val other = json(
            "readValue" to { Promise.resolve(view(advertisedBytes(0, 4821, judgesOn = true, spectatorsOn = true))) },
            "writeValueWithResponse" to { _: ByteArray -> Promise.resolve(Unit) },
            "writeValue" to { _: ByteArray -> Promise.resolve(Unit) },
        )
        val line = json("readValue" to { Promise.resolve(view(onDeck.orEmpty().encodeToByteArray())) })
        val service = json(
            "getCharacteristic" to { uuid: String ->
                when (uuid) {
                    LINK_BOUT -> Promise.resolve(bout)
                    LINK_ON_DECK -> if (onDeck == null) Promise.reject(Error("No characteristic")) else Promise.resolve(line)
                    LINK_TOURNAMENT_HEAD, in LINK_TOURNAMENT_PARTS -> {
                        tournamentReads++
                        tournament?.let { sent -> Promise.resolve(json("readValue" to { Promise.resolve(view(sent.read(uuid, begun))) })) } ?: Promise.reject(Error("No characteristic"))
                    }
                    else -> Promise.resolve(other)
                }
            },
        )
        val server = json("disconnect" to {}, "getPrimaryService" to { _: String -> Promise.resolve(service) })
        server["connect"] = { Promise.resolve(server) }
        val device = json("gatt" to server, "addEventListener" to { _: String, _: dynamic -> })
        val bluetooth = json("getAvailability" to { Promise.resolve(true) }, "requestDevice" to { _: dynamic -> Promise.resolve(device) })
        js("Object").defineProperty(window.navigator, "bluetooth", json("value" to bluetooth, "configurable" to true))
    }

    fun notify(text: String) {
        bout["value"] = view(text.encodeToByteArray())
        listener(json("target" to bout))
    }
}

/** A judge's page and a spectator's read the bout once they subscribed and when the scoreboard says to (ADR 0043). */
class ReadTheBoutTest {
    private val scoreboard = Scoreboard()

    @AfterTest
    fun noBluetooth() {
        js("delete navigator.bluetooth")
        localStorage.clear()
    }

    private fun tournament() = RefereesScoreboard(BoutStorage) {}.apply { startPool(List(8) { "Fencer ${it + 1}" }, 2, Role.TABLE) }.tournament

    @Test
    fun aJudgesOwnEmptyReadDropsNothingAndAnEmptyNotificationLetsThemGo(): Promise<Unit> {
        val link = JudgeLink({ "" }) {}
        link.choose()
        return settle().then {
            assertEquals(1, scoreboard.reads)
            assertNull(link.judging?.away)
            scoreboard.answer = waitingText(37)
            scoreboard.notify(READ_TEXT)
        }.then { settle() }.then {
            assertEquals(2, scoreboard.reads)
            assertEquals(37, link.judging?.code)

            scoreboard.notify("")

            assertEquals("Disconnected", link.judging?.away)
        }
    }

    @Test
    fun aSpectatorReadsTheBoutOnceSubscribedAndAnEmptyNotificationLetsThemGo(): Promise<Unit> {
        val spectator = Spectator {}
        scoreboard.answer = BoutState(Settings()).judgeText()
        spectator.choose()
        return settle().then {
            spectator.follow()
        }.then { settle() }.then {
            assertEquals(1, scoreboard.reads)
            assertNotNull(spectator.following?.bout)
            assertNull(spectator.following?.away)

            scoreboard.notify("")

            assertEquals("Disconnected", spectator.following?.away)
        }
    }

    @Test
    fun aSpectatorShowsTheOnDeckLineUntilItGoesAndKeepsTheLastOnceDisconnected(): Promise<Unit> {
        val spectator = Spectator {}
        scoreboard.answer = BoutState(Settings()).judgeText()
        scoreboard.onDeck = "On deck: Anna – Bertil"
        spectator.choose()
        return settle().then {
            spectator.follow()
        }.then { settle() }.then {
            assertEquals("On deck: Anna – Bertil", spectator.following?.onDeck)
            scoreboard.onDeck = ""
            scoreboard.notify(READ_TEXT)
        }.then { settle() }.then {
            assertNull(spectator.following?.onDeck)
            scoreboard.onDeck = "On deck: Bronze match"
            scoreboard.notify(READ_TEXT)
        }.then { settle() }.then {
            scoreboard.notify("")

            assertEquals("Disconnected", spectator.following?.away)
            assertEquals("On deck: Bronze match", spectator.following?.onDeck)
        }
    }

    @Test
    fun aSpectatorOfAScoreboardWithNoOnDeckLineFollowsTheBout(): Promise<Unit> {
        val spectator = Spectator {}
        scoreboard.answer = BoutState(Settings()).judgeText()
        spectator.choose()
        return settle().then {
            spectator.follow()
        }.then { settle() }.then {
            scoreboard.notify(READ_TEXT)
        }.then { settle() }.then {
            assertEquals(2, scoreboard.reads)
            assertNotNull(spectator.following?.bout)
            assertNull(spectator.following?.away)
            assertNull(spectator.following?.onDeck)
        }
    }

    @Test
    fun aSpectatorShowsTheTournamentUntilTheBoutBeginsAndTheBoutOnceJoinedAgain(): Promise<Unit> {
        val spectator = Spectator {}
        scoreboard.answer = BoutState(Settings()).judgeText()
        scoreboard.tournament = SentTournament(tournament(), "On deck: Fencer 2 – Fencer 3")
        spectator.choose()
        return settle().then {
            spectator.follow()
        }.then { settle() }.then {
            assertEquals(true, spectator.following?.showsTournamentView)
            assertEquals("On deck: Fencer 2 – Fencer 3", spectator.following?.tournament?.lines?.last())
            scoreboard.begun = true
            scoreboard.notify(READ_TEXT)
        }.then { settle() }.then {
            assertEquals(false, spectator.following?.showsTournamentView)
            scoreboard.begun = false
            scoreboard.notify(READ_TEXT)
        }.then { settle() }.then {
            scoreboard.notify("")

            assertEquals("Disconnected", spectator.following?.away)
            assertEquals(true, spectator.following?.showsTournamentView)
            // Joined again, the scoreboard has the tournament no more.
            scoreboard.tournament = null
            spectator.joinAgain()
        }.then { settle() }.then {
            assertNull(spectator.following?.away)
            assertEquals(false, spectator.following?.showsTournamentView)
        }
    }

    @Test
    fun aFilmingPageAsksForNoTournament(): Promise<Unit> {
        val spectator = Spectator {}
        scoreboard.answer = BoutState(Settings()).judgeText()
        scoreboard.tournament = SentTournament(tournament(), null)
        spectator.choose(filming = true)
        return settle().then {
            spectator.follow()
        }.then { settle() }.then {
            assertNotNull(spectator.following?.bout)
            assertEquals(0, scoreboard.tournamentReads)
        }
    }

    @Test
    fun aSpectatorsOwnEmptyReadDropsNothing(): Promise<Unit> {
        val spectator = Spectator {}
        spectator.choose()
        return settle().then {
            spectator.follow()
        }.then { settle() }.then {
            assertEquals(1, scoreboard.reads)
            assertNull(spectator.following?.away)
        }
    }
}
