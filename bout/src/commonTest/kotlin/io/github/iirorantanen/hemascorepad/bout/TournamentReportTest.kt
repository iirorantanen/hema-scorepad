package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals

class TournamentReportTest {
    // Pool A, of 3: Anna, David, Eva. Pool B, of 4: Bertil, Cecilia, Frida, Gustav.
    private val names = listOf("Anna", "Bertil", "Cecilia", "David", "Eva", "Frida", "Gustav")

    private val date = "2026-12-15"

    private val head = "Tournament, HEMA Scorepad\nExported $date\n\n"

    private fun Scoreboard.award(fencer: Fencer, points: Int) = repeat(points) { handle(RefereeAction.AwardPoint(fencer)) }

    // Fences the pool bout of [red] and [blue] in the open tournament to their scores and records it.
    private fun Scoreboard.fence(red: String, blue: String, redScore: Int, blueScore: Int) {
        val pool = pools.indexOfFirst { red in it.names }
        val order = pools[pool].order
        val place = order.indices.single { order[it].values.toSet() == setOf(red, blue) }
        openPoolBout(place, pool)
        val first = order[place].getValue(Fencer.RED) == red
        award(Fencer.RED, if (first) redScore else blueScore)
        award(Fencer.BLUE, if (first) blueScore else redScore)
        recordScore()
    }

    private fun tournament(order: TableOrder? = null, names: List<String> = this.names, pools: Int = 2, ruleset: Ruleset? = null) = Scoreboard(InMemoryBoutStore()) {}.apply {
        order?.let(::saveTableOrder)
        ruleset?.let {
            handle(RefereeAction.SaveRuleset(it))
            handle(RefereeAction.ChangeSettings(bout.nextSettings.copy(ruleset = it, warningsOn = true, simpleModeOn = false)))
        }
        startPool(names, pools)
    }

    // Anna and David tie 3–3 in Pool A. In Pool B Bertil wins two bouts and loses one to Cecilia, who fenced one.
    private fun Scoreboard.fenceAcrossSizes() {
        fence("Anna", "David", 3, 3)
        fence("Bertil", "Gustav", 5, 1)
        fence("Bertil", "Frida", 5, 1)
        fence("Bertil", "Cecilia", 0, 5)
    }

    private val Scoreboard.report get() = tournament!!.reportText(date)

    // Six fencers in two pools, Pool A: Anna, David, Eva; Pool B: Bertil, Cecilia, Frida; every pool bout recorded.
    private fun fencedPools(ruleset: Ruleset? = null) = tournament(names = names.take(6), ruleset = ruleset).apply {
        fence("Anna", "David", 2, 2)
        fence("David", "Eva", 1, 0)
        fence("Anna", "Eva", 0, 3)
        fence("Bertil", "Cecilia", 5, 4)
        fence("Cecilia", "Frida", 1, 1)
        fence("Bertil", "Frida", 0, 1)
        handle(RefereeAction.NewBout)
    }

    // The ranking of [fencedPools], under Wins.
    private val fencedRanking = "Ranking\nTable order: Wins\n" +
        "1. Eva, Pool A: B 2, W 1, T 0, L 1, + 3, − 1, ± +2\n" +
        "2. David, Pool A: B 2, W 1, T 1, L 0, + 3, − 2, ± +1\n" +
        "3. Frida, Pool B: B 2, W 1, T 1, L 0, + 2, − 1, ± +1\n" +
        "4. Bertil, Pool B: B 2, W 1, T 0, L 1, + 5, − 5, ± 0\n" +
        "5. Cecilia, Pool B: B 2, W 0, T 1, L 1, + 5, − 6, ± −1\n" +
        "6. Anna, Pool A: B 2, W 0, T 1, L 1, + 2, − 5, ± −3\n"

    // The pool bouts of [fencedPools].
    private val fencedBouts = "\nPool A\nAnna – David 2–2\nDavid – Eva 1–0\nAnna – Eva 0–3\n" +
        "\nPool B\nBertil – Cecilia 5–4\nCecilia – Frida 1–1\nBertil – Frida 0–1\n"

    // Opens the elimination bout at [place], fences it to its scores and records it.
    private fun Scoreboard.fenceEliminationBout(place: Int, red: Int, blue: Int) {
        openEliminationBout(place)
        award(Fencer.RED, red)
        award(Fencer.BLUE, blue)
        recordScore()
    }

    // Records each elimination bout that opens, won 1–0 on Red, until the placings show.
    private fun Scoreboard.fenceElimination() {
        while (tournament!!.placings == null) {
            val elimination = tournament!!.elimination!!
            fenceEliminationBout(elimination.places.first { elimination.opens(it) && it !in elimination.scores }, 1, 0)
        }
    }

    @Test
    fun `the report of a tournament just started has no placings and every count 0, in the order entered`() {
        val zero = "B 0, W 0, T 0, L 0, + 0, − 0, ± 0"
        assertEquals(
            head + "Ranking\nTable order: Wins\n" +
                "1. Anna, Pool A: $zero\n2. Bertil, Pool B: $zero\n3. Cecilia, Pool B: $zero\n4. David, Pool A: $zero\n" +
                "5. Eva, Pool A: $zero\n6. Frida, Pool B: $zero\n7. Gustav, Pool B: $zero\n" +
                "\nPool A\nAnna – David, not recorded\nDavid – Eva, not recorded\nAnna – Eva, not recorded\n" +
                "\nPool B\nBertil – Gustav, not recorded\nCecilia – Frida, not recorded\nBertil – Frida, not recorded\n" +
                "Cecilia – Gustav, not recorded\nFrida – Gustav, not recorded\nBertil – Cecilia, not recorded\n",
            tournament().report,
        )
    }

    @Test
    fun `the report mid-pools under Wins gives the ranking from the bouts recorded so far`() {
        val scoreboard = tournament().apply { fenceAcrossSizes() }
        val before = Triple(scoreboard.tournament, scoreboard.bout, scoreboard.results)
        assertEquals(
            head + "Ranking\nTable order: Wins\n" +
                "1. Cecilia, Pool B: B 1, W 1, T 0, L 0, + 5, − 0, ± +5\n" +
                "2. Bertil, Pool B: B 3, W 2, T 0, L 1, + 10, − 7, ± +3\n" +
                "3. Anna, Pool A: B 1, W 0, T 1, L 0, + 3, − 3, ± 0\n" +
                "4. David, Pool A: B 1, W 0, T 1, L 0, + 3, − 3, ± 0\n" +
                "5. Eva, Pool A: B 0, W 0, T 0, L 0, + 0, − 0, ± 0\n" +
                "6. Frida, Pool B: B 1, W 0, T 0, L 1, + 1, − 5, ± −4\n" +
                "7. Gustav, Pool B: B 1, W 0, T 0, L 1, + 1, − 5, ± −4\n" +
                "\nPool A\nAnna – David 3–3\nDavid – Eva, not recorded\nAnna – Eva, not recorded\n" +
                "\nPool B\nBertil – Gustav 5–1\nCecilia – Frida, not recorded\nBertil – Frida 5–1\n" +
                "Cecilia – Gustav, not recorded\nFrida – Gustav, not recorded\nBertil – Cecilia 0–5\n",
            scoreboard.report,
        )
        // Exporting changes nothing in the tournament, the bout on the scoreboard or the kept results.
        assertEquals(before, Triple(scoreboard.tournament, scoreboard.bout, scoreboard.results))
    }

    @Test
    fun `under a custom table order the report names it and gives TP after B`() {
        val tiesCount = TableOrder("Ties count", win = 1, tie = 1, loss = 0, thenBy = listOf(TableKey.SCORED, TableKey.NOTHING, TableKey.NOTHING))
        val report = tournament(tiesCount).apply { fenceAcrossSizes() }.report
        assertEquals(
            listOf(
                "Ranking",
                "Table order: Ties count",
                "1. Cecilia, Pool B: B 1, TP 1, W 1, T 0, L 0, + 5, − 0, ± +5",
                "2. Anna, Pool A: B 1, TP 1, W 0, T 1, L 0, + 3, − 3, ± 0",
                "3. David, Pool A: B 1, TP 1, W 0, T 1, L 0, + 3, − 3, ± 0",
                "4. Bertil, Pool B: B 3, TP 2, W 2, T 0, L 1, + 10, − 7, ± +3",
            ),
            report.removePrefix(head).lines().take(6),
        )
    }

    @Test
    fun `a withdrawn fencer whose bouts do not count reads withdrawn, bouts not counted`() {
        val report = tournament().apply {
            fenceAcrossSizes()
            withdraw("Anna")
        }.report
        assertEquals("7. Anna, Pool A, withdrawn: bouts not counted", report.substringBefore("\n\nPool A\n").lines().last())
    }

    @Test
    fun `each pool with another scoreboard has a line, in pool order`() {
        val scoreboard = tournament(names = names + listOf("Hilda", "Ivan"), pools = 3)
        scoreboard.handOver(2)
        scoreboard.handOver(1)
        assertEquals(
            listOf("Ranking", "Table order: Wins", "Pool B is with another scoreboard", "Pool C is with another scoreboard"),
            scoreboard.report.removePrefix(head).lines().take(4),
        )
    }

    @Test
    fun `a pool with another scoreboard says so over its bouts as they stand here, and handed back has the scores it came with`() {
        val scoreboard = tournament(names = names.take(6)).apply { fence("Cecilia", "Frida", 2, 0) }
        val other = Scoreboard(InMemoryBoutStore()) {}.apply {
            addSharedPool(scoreboard.handOver(1)!!)
            openPoolBout(0)
            award(Fencer.BLUE, 4)
            recordScore()
        }
        val poolA = "\n\nPool A\nAnna – David, not recorded\nDavid – Eva, not recorded\nAnna – Eva, not recorded\n"
        fun boutsOfB() = scoreboard.report.substringAfter("$poolA\nPool B\n")
        assertEquals("With another scoreboard\nBertil – Cecilia, not recorded\nCecilia – Frida 2–0\nBertil – Frida, not recorded\n", boutsOfB())

        // Over the link the scores come back while the pool stays with the other scoreboard.
        scoreboard.takeReturned(1, other.handBack()!!)
        assertEquals("With another scoreboard\nBertil – Cecilia 0–4\nCecilia – Frida 2–0\nBertil – Frida, not recorded\n", boutsOfB())

        scoreboard.addSharedPool(other.handBack()!!)
        assertEquals("Bertil – Cecilia 0–4\nCecilia – Frida 2–0\nBertil – Frida, not recorded\n", boutsOfB())
    }

    @Test
    fun `once a single elimination's placings show the report gives them before the ranking`() {
        val scoreboard = fencedPools().apply {
            startElimination(4)
            fenceElimination()
        }
        // Seeds Eva, David, Frida, Bertil: each bout won on Red, by the higher seed.
        assertEquals(
            head + "Placings\n1. Eva\n2. David\n3. Frida\n4. Bertil\n5. Cecilia\n6. Anna\n\n" + fencedRanking + fencedBouts +
                "\nSemifinals\nEva – Bertil 1–0\nDavid – Frida 1–0\n\nBronze match\nFrida – Bertil 1–0\n\nFinal\nEva – David 1–0\n",
            scoreboard.report,
        )
    }

    @Test
    fun `an elimination part way leaves out each bout with a fencer not yet known, and a round with no other bout`() {
        // Every pool bout won 1–0 on Red seeds the eight in the order entered.
        val scoreboard = tournament(names = names + "Hilda").apply {
            pools.forEachIndexed { index, pool ->
                pool.order.indices.forEach { place ->
                    openPoolBout(place, index)
                    award(Fencer.RED, 1)
                    recordScore()
                }
            }
            handle(RefereeAction.NewBout)
        }
        assertEquals("Frida – Gustav 1–0\nBertil – Cecilia 1–0\n", scoreboard.report.substringAfter("Cecilia – Gustav 1–0\n"))
        scoreboard.startElimination(8)
        fun rounds() = scoreboard.report.substringAfter("Bertil – Cecilia 1–0\n")
        assertEquals("\nQuarterfinals\nAnna – Hilda, not recorded\nDavid – Eva, not recorded\nCecilia – Frida, not recorded\nBertil – Gustav, not recorded\n", rounds())

        scoreboard.fenceEliminationBout(0, 4, 2)
        scoreboard.fenceEliminationBout(1, 0, 3)
        // Points of the bout on the scoreboard with no recorded score are not in the report.
        scoreboard.openEliminationBout(2)
        scoreboard.award(Fencer.RED, 2)
        assertEquals(
            "\nQuarterfinals\nAnna – Hilda 4–2\nDavid – Eva 0–3\nCecilia – Frida, not recorded\nBertil – Gustav, not recorded\n" +
                "\nSemifinals\nAnna – Eva, not recorded\n",
            rounds(),
        )
    }

    @Test
    fun `an elimination bout lost at the warning limit says who lost it, and undone below the limit and recorded again its score alone`() {
        val limit = Ruleset("Two", warningLimit = 2, warningLimitOn = true)
        listOf(limit to "lost by Bertil", limit.copy(warningLimitDisqualifies = true) to "Bertil disqualified").forEach { (ruleset, lost) ->
            val scoreboard = fencedPools(ruleset).apply {
                startElimination(4)
                openEliminationBout(0)
                award(Fencer.RED, 1)
                award(Fencer.BLUE, 3)
                repeat(2) { handle(RefereeAction.RecordWarning(Fencer.BLUE)) }
                recordScore()
            }
            assertEquals("Eva – Bertil 1–3, $lost\nDavid – Frida, not recorded\n", scoreboard.report.substringAfter("\n\nSemifinals\n"))
            scoreboard.handle(RefereeAction.Undo)
            scoreboard.recordScore()
            assertEquals("Eva – Bertil 1–3\nDavid – Frida, not recorded\n", scoreboard.report.substringAfter("\n\nSemifinals\n"))
        }
    }

    @Test
    fun `once a double elimination's placings show the report gives them before the ranking, and the final's second bout only while it is needed`() {
        val scoreboard = fencedPools().apply {
            startElimination(4, double = true)
            fenceElimination()
        }
        val beforeFinal = "\nSemifinals\nEva – Bertil 1–0\nDavid – Frida 1–0\n\nUnbeaten final\nEva – David 1–0\n" +
            "\nSecond chance 1\nFrida – Bertil 1–0\n\nSecond chance final\nDavid – Frida 1–0\n"
        assertEquals(
            head + "Placings\n" + scoreboard.tournament!!.placings!!.mapIndexed { index, name -> placingText(index + 1, name) + "\n" }.joinToString("") + "\n" + fencedRanking +
                fencedBouts + beforeFinal + "\nFinal\nEva – David 1–0\n",
            scoreboard.report,
        )

        // David, from the second chance, wins the final.
        val final = scoreboard.tournament!!.elimination!!.rounds.last().places.single()
        scoreboard.fenceEliminationBout(final, 0, 2)
        assertEquals(beforeFinal + "\nFinal\nEva – David 0–2\n\nFinal, second bout\nEva – David, not recorded\n", scoreboard.report.substringAfter(fencedBouts))
        scoreboard.fenceEliminationBout(final + 1, 3, 1)
        assertEquals(beforeFinal + "\nFinal\nEva – David 0–2\n\nFinal, second bout\nEva – David 3–1\n", scoreboard.report.substringAfter(fencedBouts))
    }

    @Test
    fun `the report's suggested file name carries the date of export`() {
        assertEquals("hema-scorepad-tournament-2026-12-15.txt", reportFileName(date, tournament = true))
    }
}
