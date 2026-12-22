package com.wanderwildwood.tana.nearby

/**
 * Whose turn it is to keep the phone awake and the app running. A transfer that was stopped can
 * end long after, held up in a slow read from a server, and by then another may be under way:
 * only the one whose turn it still is may let go, or say how it is going.
 *
 * [take] is called for every turn, [release] once nothing holds any more. Both are called with
 * this object locked, so that a letting go and the next turn cannot cross.
 */
internal class Turn(private val take: (words: Int) -> Unit, private val release: () -> Unit) {
    /** One transfer's hold. Known only by being the same object. */
    class Owner internal constructor()

    private var current: Owner? = null

    /** A new turn, taken over from whoever had the last one. */
    @Synchronized
    fun hold(words: Int): Owner {
        val owner = Owner()
        current = owner
        take(words)
        return owner
    }

    /** Lets go, if it is still [owner]'s turn. */
    @Synchronized
    fun letGo(owner: Owner) {
        if (current === owner) letGoAnyway()
    }

    /** Lets go, whoever's turn it is: for a stop, which ends whatever is under way. */
    @Synchronized
    fun letGoAnyway() {
        if (current == null) return
        current = null
        release()
    }

    /** Runs [block] only if it is [owner]'s turn, and stays so until the block is done. */
    @Synchronized
    fun ifStill(owner: Owner, block: () -> Unit) {
        if (current === owner) block()
    }
}
