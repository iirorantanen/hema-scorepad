package io.github.iirorantanen.hemascorepad.bout

import kotlin.test.Test
import kotlin.test.assertEquals

private val club = TableOrder("Club", win = 3, tie = 1, loss = 0, thenBy = listOf(TableKey.HEAD_TO_HEAD, TableKey.DIFFERENCE, TableKey.NOTHING))

/** A scoreboard with each table order saved, then Wins chosen again. */
private fun withTableOrders(vararg orders: TableOrder, store: BoutStore = InMemoryBoutStore()): Scoreboard = Scoreboard(store) {}.apply {
    orders.forEach { saveTableOrder(it) }
    chooseTableOrder(TableOrder.WINS)
}

class SharedTableOrderTest {
    private fun read(text: String, vararg held: TableOrder) = withTableOrders(*held).sharedTableOrderReading(text)

    @Test
    fun `the shared text names the table order and HEMA Scorepad, then holds the table order on one line after the version mark`() {
        assertEquals(
            "Club order, a table order for HEMA Scorepad\nHST1 3 1 0 HEAD_TO_HEAD DIFFERENCE NOTHING Club%20order",
            club.copy(label = "Club order").sharedText(),
        )
        assertEquals(
            "Half 50% club, a table order for HEMA Scorepad\nHST1 3 1 0 HEAD_TO_HEAD DIFFERENCE NOTHING Half%2050%25%20club",
            club.copy(label = "Half 50% club").sharedText(),
        )
    }

    @Test
    fun `a shared table order reads back as an equal table order, from the whole text or its second line alone`() {
        listOf(club, club.copy(label = "Half 50% club"), club.copy(label = "HST1 club"), club.copy(label = "HST2")).forEach { order ->
            val text = order.sharedText()
            assertEquals(SharedTableOrderReading.Adds(order), read(text))
            assertEquals(SharedTableOrderReading.Adds(order), read(text.lines().last()))
            assertEquals(SharedTableOrderReading.Adds(order), read("  $text \n"))
        }
    }

    @Test
    fun `spaces a messenger doubled or changed still read, also in a name with a non-breaking space`() {
        val nbsp = Typography.nbsp.toString()
        listOf(club.copy(label = "Club order"), club.copy(label = "Club${nbsp}order")).forEach { order ->
            listOf("  ", "\t", nbsp).forEach { space ->
                val (naming, line) = order.sharedText().lines()
                assertEquals(SharedTableOrderReading.Adds(order), read("$naming\n${line.replace(" ", space).replace(nbsp, space)}"), "space <$space>")
            }
        }
    }

    @Test
    fun `the line says the name, the table points and each key but Nothing`() {
        assertEquals("${FSI}Club$PDI: win 3, tie 1, loss 0, then Head to head, Difference", read(club.sharedText()).line)
        val three = club.copy(thenBy = listOf(TableKey.WINS, TableKey.FEWEST_DOUBLES, TableKey.SCORED))
        assertEquals("${FSI}Club$PDI: win 3, tie 1, loss 0, then Wins, Fewest doubles, Points scored", read(three.sharedText()).line)
        val one = club.copy(thenBy = listOf(TableKey.NOTHING, TableKey.SCORED, TableKey.NOTHING))
        assertEquals("${FSI}Club$PDI: win 3, tie 1, loss 0, then Points scored", read(one.sharedText()).line)
        val none = club.copy(thenBy = List(THEN_BY_KEYS) { TableKey.NOTHING })
        assertEquals("${FSI}Club$PDI: win 3, tie 1, loss 0", read(none.sharedText()).line)
    }

    @Test
    fun `a table order already on the device adds nothing, Wins included`() {
        assertEquals(SharedTableOrderReading.AlreadyOnDevice(club), read(club.sharedText(), club))
        assertEquals("${FSI}Club$PDI is already on the device", read(club.sharedText(), club).line)
        assertEquals(SharedTableOrderReading.AlreadyOnDevice(TableOrder.WINS), read(TableOrder.WINS.sharedText()))

        val scoreboard = withTableOrders(club)
        scoreboard.addSharedTableOrder(club.sharedText())
        assertEquals(listOf(club), scoreboard.customTableOrders)
    }

    @Test
    fun `text that holds no table order is not a shared table order`() {
        val keys = "HEAD_TO_HEAD DIFFERENCE NOTHING"
        listOf(
            "",
            "Club",
            Ruleset("Club").sharedText(),
            Tournament.dealt(listOf("Anna", "Bertil", "Cecilia", "David", "Erik", "Frida"), 2, Settings()).copy(mark = "ABCDEF").sharedPoolText(0),
            "HST1",
            "HST 3 1 0 $keys Club",
            "HST0 3 1 0 $keys Club",
            "HSTORY 3 1 0 $keys Club",
            // Too few and too many table points, then keys, and no name.
            "HST1 3 1 $keys Club",
            "HST1 3 1 0 0 $keys Club",
            "HST1 3 1 0 HEAD_TO_HEAD DIFFERENCE Club",
            "HST1 3 1 0 $keys NOTHING Club",
            "HST1 3 1 0 $keys",
            // Values no table order has.
            "HST1 10 1 0 $keys Club",
            "HST1 3 -1 0 $keys Club",
            "HST1 3 1 0 HEAD_TO_HEAD MOST_DOUBLES NOTHING Club",
            "HST1 3 1 0 $keys A%20name%20of%20more%20than%2024%20characters",
        ).forEach { assertEquals(SharedTableOrderReading.NotASharedTableOrder, read(it), it) }
        assertEquals("This is not a shared table order", read("Club").line)

        val scoreboard = withTableOrders(club)
        scoreboard.addSharedTableOrder("Club")
        assertEquals(listOf(club), scoreboard.customTableOrders)
    }

    @Test
    fun `a newer version mark needs a newer release`() {
        val newer = club.sharedText().replace("HST1", "HST2")
        assertEquals(SharedTableOrderReading.NeedsNewerRelease, read(newer))
        assertEquals("This table order needs a newer release of HEMA Scorepad", read(newer).line)
    }

    @Test
    fun `a name on the device with other values gets the next free number, and the same text again adds nothing`() {
        val scoreboard = withTableOrders(club)
        val other = club.copy(win = 2)
        val third = club.copy(win = 1)
        assertEquals("${FSI}Club 2$PDI: win 2, tie 1, loss 0, then Head to head, Difference", scoreboard.sharedTableOrderReading(other.sharedText()).line)
        scoreboard.addSharedTableOrder(other.sharedText())
        assertEquals("${FSI}Club 2$PDI is already on the device", scoreboard.sharedTableOrderReading(other.sharedText()).line)
        scoreboard.addSharedTableOrder(other.sharedText())
        scoreboard.addSharedTableOrder(third.sharedText())
        assertEquals(listOf(club, other.copy(label = "Club 2"), third.copy(label = "Club 3")), scoreboard.customTableOrders)

        val long = club.copy(label = "A very long table order!")
        assertEquals(SharedTableOrderReading.Adds(long.copy(label = "A very long table orde 2", win = 2)), read(long.copy(win = 2).sharedText(), long))
        assertEquals(SharedTableOrderReading.Adds(club.copy(label = "Wins 2")), read(club.copy(label = "Wins").sharedText()))
    }

    @Test
    fun `an added table order is last, is not chosen, leaves the others as they were and is there at the next launch`() {
        val store = InMemoryBoutStore()
        val first = TableOrder("First", win = 2)
        val second = TableOrder("Second", win = 4)
        val scoreboard = withTableOrders(first, second, store = store)
        scoreboard.chooseTableOrder(first)

        scoreboard.addSharedTableOrder(club.sharedText())

        listOf(scoreboard, Scoreboard(store) {}).forEach {
            assertEquals(listOf(TableOrder.WINS, first, second, club), it.tableOrders)
            assertEquals(first, it.tableOrder)
        }
    }

    @Test
    fun `Share and Add shared table order name what they share and add`() {
        assertEquals("Share the table order Club as text", club.shareDescription())
        assertEquals("The shared table order is copied.", SHARED_TABLE_ORDER_COPIED)
        assertEquals("Add a table order shared from another device", ADD_SHARED_TABLE_ORDER_NAME)
        assertEquals(
            PasteText("Add shared table order", "The shared table order", "Paste the text of a shared table order", "Close without adding a table order", "Add the table order"),
            ADD_SHARED_TABLE_ORDER,
        )
    }
}
