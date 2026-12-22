package com.wanderwildwood.tana.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CompletableFuture

class HeldSavesTest {

    private val held = HeldSaves()
    private var finished = 0
    private fun start() = held.started { finished++ }

    @Test fun theJobLastsUntilTheLastSaveIsDone() {
        val a = CompletableFuture<Unit>()
        val b = CompletableFuture<Unit>()
        assertTrue(held.add(a))
        assertTrue(start())
        assertFalse("one job is enough", held.add(b))
        a.complete(Unit)
        assertEquals(0, finished)
        b.complete(Unit)
        assertEquals(1, finished)
    }

    @Test fun aJobThatComesAfterTheSaveIsDoneHasNothingToDo() {
        val save = CompletableFuture<Unit>()
        assertTrue(held.add(save))
        save.complete(Unit)
        assertFalse(start())
        assertEquals(0, finished)
    }

    @Test fun aStoppedJobIsAskedForAgainWhileASaveIsLeft() {
        val save = CompletableFuture<Unit>()
        held.add(save)
        start()
        assertTrue(held.stopped())
        assertTrue("closing the file asks for a new one", held.add(save))
        assertTrue(start())
        save.complete(Unit)
        assertEquals(1, finished)
        assertFalse(held.stopped())
    }

    @Test fun aSaveDoneAlreadyNeedsNoJob() {
        assertFalse(held.add(CompletableFuture.completedFuture(Unit)))
        assertFalse(start())
    }

    @Test fun theNextSaveGetsAJobOfItsOwn() {
        val first = CompletableFuture<Unit>()
        held.add(first)
        start()
        first.complete(Unit)
        assertTrue(held.add(CompletableFuture<Unit>()))
        assertTrue(start())
        assertEquals(1, finished)
    }
}
