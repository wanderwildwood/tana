package com.wanderwildwood.tana.store

/**
 * Every store the app knows, by id: the phone, one per server, one per folder added from
 * another app, and a zip archive for as long as one is open.
 *
 * Shared between the screens and the copy service, so a server's connection is opened once
 * and used by both rather than each keeping its own.
 */
object Stores {
    val phone = LocalStore()

    private val servers = mutableMapOf<String, ServerStore>()
    private val others = mutableMapOf<String, SafStore>()
    private val zips = mutableMapOf<String, Pair<Long, ZipStore>>()

    @Synchronized
    fun setOthers(list: List<SafRoot>, resolver: android.content.ContentResolver) {
        val wanted = list.associateBy { it.storeId }
        others.keys.retainAll(wanted.keys)
        wanted.forEach { (id, root) ->
            if (others[id]?.root != root) others[id] = SafStore(root, resolver)
        }
    }

    /**
     * A zip, opened on first use and again whenever the archive has changed on disk since, so
     * one rewritten underneath is never read from a stale index.
     */
    @Synchronized
    fun zip(archive: java.io.File): ZipStore {
        val id = ZipStore.idFor(archive)
        val stamp = archive.lastModified()
        zips[id]?.let { (seen, store) -> if (seen == stamp) return store else store.close() }
        return ZipStore(archive, id).also { zips[id] = stamp to it }
    }

    fun isReadOnly(id: String) = id.startsWith(ZipStore.PREFIX)

    @Volatile
    private var brought: BroughtStore? = null

    /** The files being brought in from Android's picker, while they are; null when none are. */
    fun setBrought(store: BroughtStore?) {
        brought = store
    }

    @Synchronized
    fun setServers(list: List<Server>) {
        val wanted = list.associateBy { it.storeId }
        // A server whose details changed gets a fresh store; the old connection was made
        // with the old address or the old password and must not be reused.
        servers.entries.removeAll { (id, store) ->
            val keep = wanted[id] == store.server
            if (!keep) store.close()
            !keep
        }
        wanted.forEach { (id, server) -> servers.getOrPut(id) { open(server) } }
    }

    /** A store for [server], of its kind. [spool] is where a WebDAV upload is held until it is whole. */
    fun open(server: Server): ServerStore =
        if (server.isDav) DavStore(server, spool ?: java.io.File(System.getProperty("java.io.tmpdir") ?: "/tmp")) else SmbStore(server)

    /** Set once at start by whoever knows the app's cache folder. */
    @Volatile
    var spool: java.io.File? = null

    /**
     * Called with a server's store id before that server's store is handed out, on the thread
     * asking for it and outside this object's lock, so whatever must be settled before the
     * first request (Home asked whether its account still holds) is settled first. Set once at
     * start, like [spool].
     */
    @Volatile
    var beforeServer: ((String) -> Unit)? = null

    fun get(id: String): Store {
        if (id.startsWith(Server.DAV_PREFIX) || id.startsWith(Server.PREFIX)) beforeServer?.invoke(id)
        return find(id)
    }

    @Synchronized
    private fun find(id: String): Store = when {
        id == LocalStore.ID -> phone
        id == BroughtStore.ID -> brought
        id.startsWith(ZipStore.PREFIX) -> zip(java.io.File(id.removePrefix(ZipStore.PREFIX)))
        else -> servers[id] ?: others[id]
    } ?: throw StoreException(StoreException.Reason.GONE, id)

    @Synchronized
    fun server(id: String): Server? = servers[id]?.server
}
