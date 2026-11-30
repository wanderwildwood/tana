package com.wanderwildwood.tana.store

import android.content.ContentResolver
import android.net.Uri
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream

/** One file the reader picked in Android's file picker: its name here, where it is read from, and what it said about itself. */
data class Brought(
    val name: String,
    val uri: Uri,
    /** What the file's owner reported; negative when it did not say. */
    val size: Long,
    /** 0 when not known. */
    val modified: Long,
)

/**
 * The files picked in Android's file picker, for as long as they are being brought in, as a
 * store with one flat folder of them. That lets the ordinary copy (see Transfer) write them
 * wherever the folder is -- phone, card, another app's folder, a server -- with its temporary
 * name, size check, progress and numbered names, and nothing here to keep in step with it.
 *
 * Read-only, and a path is just the file's name. The grant on each address is the one-time
 * read the picker gave; nothing is kept past the copy.
 */
class BroughtStore(private val resolver: ContentResolver, private val files: List<Brought>) : Store {
    override val id: String = ID

    private fun find(path: String): Brought = files.firstOrNull { it.name == path }
        ?: throw StoreException(StoreException.Reason.GONE, path)

    private fun entry(file: Brought) = Entry(Loc(ID, file.name), false, file.size, file.modified)

    override fun list(path: String): List<Entry> =
        if (path.isEmpty()) files.map(::entry) else throw StoreException(StoreException.Reason.GONE, path)

    override fun stat(path: String): Entry? =
        if (path.isEmpty()) Entry(Loc(ID, ""), true, 0, 0) else files.firstOrNull { it.name == path }?.let(::entry)

    override fun openRead(path: String): InputStream {
        val file = find(path)
        return try {
            resolver.openInputStream(file.uri) ?: throw StoreException(StoreException.Reason.GONE, file.name)
        } catch (e: FileNotFoundException) {
            throw StoreException(StoreException.Reason.GONE, file.name, e)
        } catch (e: SecurityException) {
            throw StoreException(StoreException.Reason.NOT_ALLOWED, file.name, e)
        }
    }

    override fun openWrite(path: String): OutputStream = throw StoreException(StoreException.Reason.READ_ONLY, path)
    override fun makeFolder(path: String) { throw StoreException(StoreException.Reason.READ_ONLY, path) }
    override fun rename(from: String, to: String) { throw StoreException(StoreException.Reason.READ_ONLY, from) }
    override fun deleteFile(path: String) { throw StoreException(StoreException.Reason.READ_ONLY, path) }
    override fun deleteFolder(path: String) { throw StoreException(StoreException.Reason.READ_ONLY, path) }

    companion object {
        const val ID = "brought"
    }
}
