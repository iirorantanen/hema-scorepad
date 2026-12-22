package io.github.iirorantanen.hemascorepad.browser

import io.github.iirorantanen.hemascorepad.bout.Scoreboard

fun main() {
    lateinit var scoreboard: Scoreboard
    val signals = SignalPlayer({ scoreboard.bout.settings.flashOn }, { scoreboard.bout.settings.soundOn })
    scoreboard = Scoreboard(BoutStorage, announce = ::announce, giveSignal = signals::play)
    showScreen(scoreboard)
    keepScreenAwake()
}
