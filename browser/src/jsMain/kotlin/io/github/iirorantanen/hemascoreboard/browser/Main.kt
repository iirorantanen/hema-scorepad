package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.Scoreboard

fun main() {
    lateinit var scoreboard: Scoreboard
    val signals = SignalPlayer({ scoreboard.bout.settings.flashOn }, { scoreboard.bout.settings.soundOn })
    scoreboard = Scoreboard(BoutStorage, announce = ::announce, giveSignal = signals::play)
    showScreen(scoreboard)
    keepScreenAwake()
}
