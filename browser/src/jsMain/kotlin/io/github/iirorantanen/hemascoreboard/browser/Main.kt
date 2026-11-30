package io.github.iirorantanen.hemascoreboard.browser

import io.github.iirorantanen.hemascoreboard.bout.Scoreboard

fun main() {
    lateinit var scoreboard: Scoreboard
    scoreboard = Scoreboard(BoutStorage) { play(it) { scoreboard.bout.settings.flashOn } }
    showScreen(scoreboard)
    keepScreenAwake()
}
