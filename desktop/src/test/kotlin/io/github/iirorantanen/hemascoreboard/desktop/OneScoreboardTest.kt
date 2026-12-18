package io.github.iirorantanen.hemascoreboard.desktop

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OneScoreboardTest {
    private val folder = Files.createTempDirectory("hema-scorepad-test").toFile().resolve("io.github.iirorantanen.hemascoreboard")

    @Test
    fun `a folder is held by one scoreboard until it lets go`() {
        val open = OneScoreboard(folder)
        assertTrue(open.claim(), "No scoreboard is open at first")
        assertFalse(OneScoreboard(folder).claim(), "A second launch finds the open one")
        open.release()
        assertTrue(OneScoreboard(folder).claim(), "None is open once it has let go")
    }

    @Test
    fun `a second launch tells the open scoreboard and writes nothing`() {
        val open = OneScoreboard(folder)
        open.claim()
        val launched = CountDownLatch(1)
        open.listen { launched.countDown() }
        FileBoutStore(folder).write("the bout")
        val before = folder.listFiles()!!.associate { it.name to it.lastModified() }

        val second = OneScoreboard(folder)
        assertFalse(second.claim())
        second.knock()

        assertTrue(launched.await(5, TimeUnit.SECONDS), "The open scoreboard is told of the launch")
        assertEquals(before, folder.listFiles()!!.associate { it.name to it.lastModified() })
        assertEquals("the bout", FileBoutStore(folder).read())
    }

    @Test
    fun `a launch ends at once while the open scoreboard is still starting`() {
        OneScoreboard(folder).claim()
        val second = OneScoreboard(folder)
        assertFalse(second.claim())
        second.knock()
    }

    @Test
    fun `the scoreboard of another process holds the folder until it is killed`() {
        val java = File(System.getProperty("java.home"), "bin/java").path
        val open = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), "io.github.iirorantanen.hemascoreboard.desktop.OneScoreboardTestKt", folder.path).start()
        val lines = open.inputReader()
        val next = { CompletableFuture.supplyAsync { lines.readLine() }.get(30, TimeUnit.SECONDS) }
        try {
            assertEquals("open", next())
            val second = OneScoreboard(folder)
            assertFalse(second.claim(), "A second launch finds the scoreboard of the other process")
            second.knock()
            assertEquals("launched", next(), "The other process is told of the launch")
            // A kill -9 on Linux.
            open.destroyForcibly().waitFor()
            assertTrue(OneScoreboard(folder).claim(), "The next launch opens, with nothing stale to clear")
        } finally {
            open.destroyForcibly()
        }
    }
}

/** The open scoreboard over the folder [args] names, in a process of its own: says when it is open and each launch it is told of. */
fun main(args: Array<String>) {
    val one = OneScoreboard(File(args[0]))
    check(one.claim())
    one.listen { println("launched") }
    println("open")
    Thread.sleep(Long.MAX_VALUE)
}
