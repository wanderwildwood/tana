package com.wanderwildwood.tana.work

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.result.contract.ActivityResultContract
import com.wanderwildwood.tana.store.Brought

/**
 * Bringing files in from another app: the reader picks them in Android's own file picker (the
 * only way to reach, say, the phone's bug reports) and they are copied into the folder that is
 * open. The copy itself is the app's ordinary one; see BroughtStore and Job.Bring. This is
 * what is left over: the names, the picker, and how the result is told.
 */
object Bringing {

    /** The name given to a file that came without one. */
    const val FALLBACK = "file"

    /** Longest name kept, in characters; the extension is kept whole. */
    const val MAX_NAME = 120

    /**
     * The name a picked file gets here: what its owner calls it ([display]), else the last
     * step of its address ([segment]). Never a path, never blank, never "." or "..".
     */
    fun cleanName(display: String?, segment: String?): String {
        val raw = display?.takeIf { it.isNotBlank() } ?: segment?.substringAfterLast(':').orEmpty()
        val step = raw.substringAfterLast('/').substringAfterLast('\\')
        val name = step.filterNot { it.isISOControl() }.trim()
        val valid = Names.valid(name) ?: return FALLBACK
        if (valid.length <= MAX_NAME) return valid
        val ext = Names.extension(valid)
        return if (ext.isNotEmpty() && ext.length <= 10) valid.take(MAX_NAME - ext.length - 1).trimEnd() + "." + ext else valid.take(MAX_NAME).trimEnd()
    }

    /** [cleaned] names made fit to sit in one folder; a name met again is numbered ("a (1).txt"). */
    fun eachUnique(cleaned: List<String>): List<String> = Names.eachUnique(cleaned)

    enum class Verdict { ALL, SOME, NONE }

    /** How it went, from the counts: everything came in, some did, or nothing did. */
    fun verdict(brought: Int, failed: Int): Verdict = when {
        failed == 0 -> Verdict.ALL
        brought > 0 -> Verdict.SOME
        else -> Verdict.NONE
    }

    /**
     * The picker to open: [candidates] are the (package, class) pairs that answer the request,
     * and this app's own is not wanted (it would show the same folders the reader is already
     * in). Prefers the system's own document picker. Null when nothing else answers.
     */
    fun pickerTarget(candidates: List<Pair<String, String>>, self: String): Pair<String, String>? {
        val others = candidates.filter { it.first != self }
        return others.firstOrNull { it.first.endsWith("documentsui") } ?: others.firstOrNull()
    }

    /** The picked addresses with their names, sizes and dates as their owners report them. Blocks; not for the main thread. */
    fun describe(resolver: ContentResolver, uris: List<Uri>): List<Brought> {
        val raw = uris.map { uri ->
            var display: String? = null
            var size = -1L
            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (n >= 0 && !c.isNull(n)) display = c.getString(n)
                        val s = c.getColumnIndex(OpenableColumns.SIZE)
                        if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
                    }
                }
            }
            var modified = 0L
            // Not every owner has this column, and some refuse the question: the date is a nicety.
            runCatching {
                resolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { c ->
                    if (c.moveToFirst() && !c.isNull(0)) modified = c.getLong(0)
                }
            }
            Triple(cleanName(display, uri.lastPathSegment), uri, size to modified)
        }
        val names = eachUnique(raw.map { it.first })
        return raw.zip(names).map { (r, name) -> Brought(name, r.second, r.third.first, r.third.second) }
    }

    /** Opens Android's file picker for any kind of file, several at once, and answers the addresses picked. */
    class Pick : ActivityResultContract<Unit, List<Uri>>() {
        override fun createIntent(context: Context, input: Unit): Intent {
            // Built from parts: written whole it would end a comment.
            val any = "*" + "/" + "*"
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(any)
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            // This app answers that request too; it is the other apps' pickers that are wanted.
            val found = context.packageManager
                .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .map { it.activityInfo.packageName to it.activityInfo.name }
            pickerTarget(found, context.packageName)?.let { intent.setClassName(it.first, it.second) }
            return intent
        }

        override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
            if (resultCode != android.app.Activity.RESULT_OK || intent == null) return emptyList()
            val out = LinkedHashSet<Uri>()
            intent.data?.let { out += it }
            val clip = intent.clipData
            if (clip != null) for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { out += it }
            return out.toList()
        }
    }
}
