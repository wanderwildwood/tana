package com.wanderwildwood.tana.nearby

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TurnTest {
    /** What is held, as the notification would say it; null when nothing is. */
    private var held: Int? = null
    private var releases = 0
    private val turn = Turn(take = { held = it }, release = { held = null; releases++ })

    @Test
    fun aTransferThatEndsLetsGo() {
        val a = turn.hold(1)
        assertEquals(1, held)
        turn.letGo(a)
        assertNull(held)
    }

    @Test
    fun aStoppedTransferEndingLateLeavesTheNextOneHeld() {
        val old = turn.hold(1)
        turn.letGoAnyway()
        val new = turn.hold(2)
        turn.letGo(old)
        assertEquals(2, held)
        turn.letGo(new)
        assertNull(held)
        assertEquals(2, releases)
    }

    @Test
    fun aTurnTakenOverIsNotLetGoByTheOneBefore() {
        val old = turn.hold(1)
        val new = turn.hold(2)
        turn.letGo(old)
        assertEquals(2, held)
        turn.letGo(new)
        assertNull(held)
    }

    @Test
    fun lettingGoTwiceReleasesOnce() {
        val a = turn.hold(1)
        turn.letGoAnyway()
        turn.letGo(a)
        turn.letGoAnyway()
        assertEquals(1, releases)
    }

    @Test
    fun onlyTheOneWhoseTurnItIsIsHeard() {
        val said = mutableListOf<String>()
        val old = turn.hold(1)
        turn.ifStill(old) { said += "old" }
        turn.letGoAnyway()
        turn.ifStill(old) { said += "old, stopped" }
        val new = turn.hold(2)
        turn.ifStill(old) { said += "old, late" }
        turn.ifStill(new) { said += "new" }
        assertEquals(listOf("old", "new"), said)
    }
}
