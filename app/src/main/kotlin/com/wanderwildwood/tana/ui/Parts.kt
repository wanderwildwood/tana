package com.wanderwildwood.tana.ui

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.mudita.mmd.components.text_field.TextFieldMMD
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.checkbox.CheckboxMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.tana.R
import com.wanderwildwood.tana.store.Entry
import com.wanderwildwood.tana.store.Loc
import com.wanderwildwood.tana.work.Job
import com.wanderwildwood.tana.work.Mode
import com.wanderwildwood.tana.work.TRASH_DAYS
import com.wanderwildwood.tana.work.Transfers
import com.wanderwildwood.tana.work.Work

@Composable
internal fun BarButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(48.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * A row that asks before it acts: the first press arms it and changes what it says, a second
 * press does it. It stays armed, with no timer, until the next other touch, Back or leaving
 * the screen (the shared [rememberArmedFlag]). [disarmOnBack] false is for a question Back
 * itself asks, which the screen's own Back then answers. Returns whether it is armed, and the
 * press to hand the row.
 */
@Composable
internal fun rememberArmed(key: Any?, disarmOnBack: Boolean = true, onConfirmed: () -> Unit): Pair<Boolean, () -> Unit> {
    var armed by rememberArmedFlag(key, disarmOnBack = disarmOnBack)
    return armed to {
        if (armed) {
            armed = false
            onConfirmed()
        } else {
            armed = true
        }
    }
}

/**
 * One file or folder. A press opens it, a long press starts choosing; while choosing, a
 * press adds or takes it away. The box stands in for the icon while choosing, so the row
 * does not shift sideways under the reader's thumb.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EntryRow(
    entry: Entry,
    selecting: Boolean,
    selected: Boolean,
    showFolder: String?,
    onPress: () -> Unit,
    onLongPress: () -> Unit,
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onPress, onLongClick = onLongPress)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (selecting) {
                CheckboxMMD(checked = selected, onCheckedChange = { onPress() })
            } else {
                Icon(
                    imageVector = if (entry.isFolder) Icons.Folder else Icons.File,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            TextMMD(
                text = entry.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val parts = listOfNotNull(
                showFolder,
                if (entry.isFolder) null else size(context, entry.size),
                date(context, entry.modified),
            )
            if (parts.isNotEmpty()) {
                TextMMD(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    DottedRule(start = 54.dp, end = 16.dp)
}

/**
 * The date in the phone's own form, with the year only when it is not this one. A store that
 * keeps no date reports zero, and "1 Jan 1970" is worse than saying nothing.
 */
internal fun date(context: android.content.Context, millis: Long): String? {
    if (millis <= 0) return null
    val thisYear = DateUtils.formatDateTime(context, System.currentTimeMillis(), DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_NO_MONTH_DAY)
    val itsYear = DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_NO_MONTH_DAY)
    var flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    flags = flags or if (thisYear == itsYear) DateUtils.FORMAT_NO_YEAR else DateUtils.FORMAT_SHOW_YEAR
    return DateUtils.formatDateTime(context, millis, flags)
}

@Composable
internal fun Heading(text: String) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 4.dp),
    )
    HorizontalDividerMMD()
}

/** A row on the start page: a name, and a line under it only when that line says something. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlaceRow(title: String, note: String?, onPress: () -> Unit, onLongPress: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onPress, onLongClick = onLongPress)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        TextMMD(text = title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (note != null) TextMMD(text = note, style = MaterialTheme.typography.labelSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
    DottedRule()
}

/**
 * Where this folder is, each step a press back to it: "SD card / Music / Albums". On a
 * phone with no breadcrumbs and a Back that only goes one way, this is how you get from
 * deep in a tree to half way up it in one press.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PathLine(root: Loc, rootLabel: String, here: Loc, onJump: (Loc) -> Unit) {
    val below = here.path.removePrefix(root.path).trim('/').split('/').filter { it.isNotEmpty() }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        var loc = root
        val steps = mutableListOf(root to rootLabel)
        below.forEach { name ->
            loc = loc.child(name)
            steps += loc to name
        }
        steps.forEachIndexed { i, (target, label) ->
            val last = i == steps.lastIndex
            TextMMD(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (last) FontWeight.Bold else null,
                modifier = if (last) Modifier.padding(vertical = 4.dp) else Modifier.clickable { onJump(target) }.padding(vertical = 4.dp),
            )
            if (!last) TextMMD(text = "  /  ", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 4.dp))
        }
    }
    HorizontalDividerMMD()
}

/** What a delete will do to what is chosen: go to the trash for a week, or be gone. */
internal enum class DeleteKind { TRASH, SERVER, FOREVER }

/** Four words along the foot while things are chosen. Delete asks in its own face. */
@Composable
internal fun SelectionBar(count: Int, readOnly: Boolean, delete: DeleteKind, onCopy: () -> Unit, onMove: () -> Unit, onDelete: () -> Unit, onMore: () -> Unit) {
    val (armed, pressDelete) = rememberArmed(count, onConfirmed = onDelete)
    HorizontalDividerMMD()
    if (armed) {
        // What the second tap will do, said plainly: where it goes, or that nothing can bring it back.
        TextMMD(
            text = when (delete) {
                DeleteKind.TRASH -> pluralStringResource(R.plurals.delete_note_trash, TRASH_DAYS, TRASH_DAYS)
                DeleteKind.SERVER -> stringResource(R.string.delete_note_server)
                DeleteKind.FOREVER -> stringResource(R.string.delete_note_forever)
            },
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        FootButton(
            stringResource(if (delete == DeleteKind.TRASH) R.string.action_delete_trash_armed else R.string.action_delete_armed),
            Modifier.fillMaxWidth().padding(10.dp),
            pressDelete,
        )
        return
    }
    // Inside a zip, nothing can be moved out of it or deleted from it; copying out is all.
    if (readOnly) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
            FootButton(stringResource(R.string.action_copy), Modifier.weight(1f), onCopy)
            Spacer(Modifier.width(6.dp))
            FootButton(stringResource(R.string.action_more), Modifier.weight(1f), onMore)
        }
        return
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
        FootButton(stringResource(R.string.action_copy), Modifier.weight(1f), onCopy)
        Spacer(Modifier.width(6.dp))
        FootButton(stringResource(R.string.action_move), Modifier.weight(1f), onMove)
        Spacer(Modifier.width(6.dp))
        FootButton(stringResource(R.string.action_delete), Modifier.weight(1f), pressDelete)
        Spacer(Modifier.width(6.dp))
        FootButton(stringResource(R.string.action_more), Modifier.weight(1f), onMore)
    }
}

/** While choosing for another app: the one thing to do with what is chosen. */
@Composable
internal fun PickBar(count: Int, onPick: () -> Unit) {
    HorizontalDividerMMD()
    FootButton(
        pluralStringResource(R.plurals.pick_attach, count, count),
        Modifier.fillMaxWidth().padding(10.dp),
        onPick,
    )
}

/** Choosing a folder for another app: the folder being looked at is the answer. */
@Composable
internal fun FolderBar(enabled: Boolean, onChoose: () -> Unit) {
    HorizontalDividerMMD()
    FootButton(stringResource(R.string.pick_use_folder), Modifier.fillMaxWidth().padding(10.dp), onChoose, enabled)
}

/**
 * Saving for another app: the name, the folder being looked at, and the button. A name already
 * taken there is not overwritten by the first press: it arms the button, which says so, and
 * the second press replaces. It stays armed until the next other touch, Back or leaving.
 */
@Composable
internal fun SaveBar(vm: BrowserViewModel, folderOnPhone: Boolean) {
    val name = vm.saveName
    val target = vm.saveTarget(name)
    val problem = when {
        name.isBlank() -> stringResource(R.string.name_needed)
        '/' in name || name.trim() == "." || name.trim() == ".." -> stringResource(R.string.name_invalid)
        !folderOnPhone -> stringResource(R.string.pick_save_not_here)
        target?.isDirectory == true -> stringResource(R.string.pick_save_is_folder)
        else -> null
    }
    val exists = target?.exists() == true
    val (armed, press) = rememberArmed(name to target) { vm.saveHere(name) }
    HorizontalDividerMMD()
    // Name and button side by side, and a line of words only when there is something to say:
    // the list above keeps its room (it had four rows left).
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextFieldMMD(
                value = vm.saveField,
                onValueChange = { vm.saveField = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { TextMMD(text = stringResource(R.string.pick_save_name), style = MaterialTheme.typography.labelSmall) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            Spacer(Modifier.width(8.dp))
            FootButton(
                stringResource(if (armed) R.string.pick_save_again else R.string.pick_save_here),
                Modifier.width(112.dp),
                { if (exists) press() else vm.saveHere(name) },
                enabled = problem == null,
            )
        }
        val line = when {
            armed -> stringResource(R.string.pick_save_replace, name.trim())
            problem != null && name.isNotBlank() -> problem
            else -> null
        }
        if (line != null) TextMMD(text = line, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
internal fun FootButton(label: String, modifier: Modifier, onClick: () -> Unit, enabled: Boolean = true) {
    OutlinedButtonMMD(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
    ) {
        TextMMD(text = label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** What was picked up, and where it can be put down. */
@Composable
internal fun CarryStrip(carry: Carry, canPaste: Boolean, onPaste: () -> Unit, onCancel: () -> Unit) {
    HorizontalDividerMMD()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        val n = carry.entries.size
        TextMMD(
            text = pluralStringResource(if (carry.mode == Mode.MOVE) R.plurals.carry_move else R.plurals.carry_copy, n, n) +
                if (canPaste) "" else " " + stringResource(R.string.carry_open_a_folder),
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            FootButton(stringResource(R.string.cancel), Modifier.weight(1f), onCancel)
            Spacer(Modifier.width(10.dp))
            FootButton(stringResource(R.string.carry_paste), Modifier.weight(1f), onPaste, enabled = canPaste)
        }
    }
}

/**
 * The copy, move or delete under way, or how the last one ended. Words and a percentage,
 * never a bar that crawls: every step of a moving bar is a repaint on this panel.
 */
@Composable
internal fun WorkStrip(work: Work) {
    val text: String = when (work) {
        is Work.Running -> {
            val p = work.progress
            if (p == null) {
                stringResource(R.string.work_starting)
            } else {
                val done = minOf(p.filesDone + 1, p.filesTotal)
                val head = when (val job = work.job) {
                    is Job.Paste -> stringResource(if (job.mode == Mode.MOVE) R.string.work_moving else R.string.work_copying, done, p.filesTotal)
                    is Job.Delete -> stringResource(R.string.work_deleting, p.filesDone, p.filesTotal)
                    is Job.Fetch -> stringResource(R.string.work_fetching)
                    is Job.Compress -> stringResource(R.string.work_compressing, done, p.filesTotal)
                    is Job.Extract -> stringResource(R.string.work_extracting, done, p.filesTotal)
                    is Job.Bring -> stringResource(R.string.work_bringing, done, p.filesTotal)
                }
                val percent = if (p.bytesTotal > 0) " · ${p.bytesDone * 100 / p.bytesTotal}%" else ""
                head + percent
            }
        }
        is Work.Finished -> when (val job = work.job) {
            is Job.Paste -> {
                val moved = work.outcome.done
                val first = pluralStringResource(if (job.mode == Mode.MOVE) R.plurals.work_moved else R.plurals.work_copied, moved, moved)
                val skipped = work.outcome.skipped
                if (skipped > 0) first + " " + pluralStringResource(R.plurals.work_skipped, skipped, skipped) else first
            }
            is Job.Delete -> pluralStringResource(R.plurals.work_deleted, work.outcome.done, work.outcome.done)
            is Job.Bring -> {
                val brought = work.outcome.done
                val first = pluralStringResource(R.plurals.work_brought, brought, brought)
                val failed = work.outcome.skipped
                if (failed > 0) first + " " + pluralStringResource(R.plurals.work_bring_failed, failed, failed) else first
            }
            is Job.Compress -> stringResource(R.string.work_compressed, job.name)
            is Job.Extract -> stringResource(R.string.work_extracted, job.archive.name)
            is Job.Fetch -> return
        }
        is Work.Stopped -> stringResource(R.string.work_stopped)
        else -> return
    }

    // A result stays until the next press, so it is read before it goes; a failure is a dialog instead.
    if (work is Work.Finished || work is Work.Stopped) {
        LaunchedEffect(work) {
            NextPress.await()
            Transfers.seen()
        }
    }

    HorizontalDividerMMD()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        TextMMD(text = text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        if (work is Work.Running) {
            Spacer(Modifier.width(10.dp))
            FootButton(stringResource(R.string.work_stop), Modifier.width(96.dp), Transfers::stop)
        }
    }
}

/** A short thing to say, along the foot, until the next press. */
@Composable
internal fun NoticeStrip(text: String, onSeen: () -> Unit) {
    LaunchedEffect(text) {
        NextPress.await()
        onSeen()
    }
    HorizontalDividerMMD()
    TextMMD(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSeen).padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
