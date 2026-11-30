package com.wanderwildwood.tana.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.radio_button.RadioButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.mudita.mmd.components.top_app_bar.TopAppBarMMD
import com.wanderwildwood.tana.R
import com.wanderwildwood.tana.work.SortBy
import com.wanderwildwood.tana.store.DavStore
import com.wanderwildwood.tana.store.Server
import com.wanderwildwood.tana.store.Stores
import com.wanderwildwood.tana.work.HomeAccount
import com.wanderwildwood.tana.work.HomeNextcloud
import com.wanderwildwood.tana.work.Kind
import com.wanderwildwood.tana.work.TRASH_DAYS
import com.wanderwildwood.tana.work.Volumes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

/** What another app is asking for, as the top bar says it. */
@Composable
internal fun pickTitle(p: com.wanderwildwood.tana.work.Picking): String = stringResource(
    when (p.ask) {
        com.wanderwildwood.tana.work.Ask.TREE -> R.string.pick_title_folder
        com.wanderwildwood.tana.work.Ask.SAVE -> R.string.pick_title_save
        com.wanderwildwood.tana.work.Ask.FILE -> if (p.several) R.string.pick_title_files else R.string.pick_title_file
    },
)

/**
 * The top bar's title while another app is asking: what it asks for stays in the first line,
 * and the second says who asks and, while choosing, how many are chosen ("2 selected · For
 * Messaging"), so the verb never disappears behind a count.
 */
@Composable
internal fun PickingTitle(p: com.wanderwildwood.tana.work.Picking, selected: Int = 0) {
    val who = if (p.caller.isBlank()) stringResource(R.string.pick_for_unknown) else stringResource(R.string.pick_for_app, p.caller)
    Column {
        TextMMD(text = pickTitle(p), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        TextMMD(
            text = if (selected > 0) pluralStringResource(R.plurals.selected, selected, selected) + " · " + who else who,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

/** The asking app's folder request: refused for storage's top and Download, otherwise confirmed by name. */
@Composable
internal fun FolderAskDialog(vm: BrowserViewModel) {
    val ask by vm.folderAsk.collectAsStateWithLifecycle()
    val shown = ask ?: return
    val who = vm.picking?.caller?.ifBlank { null } ?: stringResource(R.string.pick_unknown_app)
    EInkDialog(onDismiss = vm::folderDeclined) {
        when (shown) {
            is BrowserViewModel.FolderAsk.Refused -> {
                TextMMD(text = stringResource(R.string.pick_folder_root), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                OutlinedButtonMMD(onClick = vm::folderDeclined, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    TextMMD(text = stringResource(R.string.about_close), style = MaterialTheme.typography.bodySmall)
                }
            }
            is BrowserViewModel.FolderAsk.Confirm -> {
                TextMMD(text = stringResource(R.string.pick_folder_confirm, who, shown.folder.name), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                OutlinedButtonMMD(onClick = vm::folderConfirmed, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    TextMMD(text = stringResource(R.string.pick_folder_allow), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButtonMMD(onClick = vm::folderDeclined, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    TextMMD(text = stringResource(R.string.cancel), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Everything along the foot of a screen, in the order it stacks. */
@Composable
private fun Foot(state: UiState, work: com.wanderwildwood.tana.work.Work, vm: BrowserViewModel, inSearch: Boolean = false, onMore: () -> Unit) {
    val picking = vm.picking
    if (picking != null) {
        FolderAskDialog(vm)
        // Choosing for another app: nothing here copies, moves or deletes.
        when (picking.ask) {
            com.wanderwildwood.tana.work.Ask.FILE -> if (state.selecting) PickBar(state.selection.size, vm::pickSelected)
            com.wanderwildwood.tana.work.Ask.TREE -> if (!inSearch) FolderBar(state.folder?.store == com.wanderwildwood.tana.store.LocalStore.ID, vm::chooseFolder)
            com.wanderwildwood.tana.work.Ask.SAVE -> if (!inSearch) SaveBar(vm, state.folder?.store == com.wanderwildwood.tana.store.LocalStore.ID)
        }
    } else if (state.selecting) {
        SelectionBar(
            count = state.selection.size,
            readOnly = if (inSearch) state.selected().any { Stores.isReadOnly(it.loc.store) } else state.readOnly,
            delete = vm.deleteKind(state.selected()),
            onCopy = { vm.pickUp(com.wanderwildwood.tana.work.Mode.COPY) },
            onMove = { vm.pickUp(com.wanderwildwood.tana.work.Mode.MOVE) },
            onDelete = vm::delete,
            onMore = onMore,
        )
    } else if (!inSearch) {
        state.carry?.let { CarryStrip(it, canPaste = state.folder != null && !state.readOnly, onPaste = vm::paste, onCancel = vm::putDown) }
    }
    WorkStrip(work)
    when (val n = state.notice) {
        null, is Notice.Problem -> Unit
        Notice.Busy -> NoticeStrip(stringResource(R.string.notice_busy), vm::noticeSeen)
        Notice.FileGone -> NoticeStrip(stringResource(R.string.notice_file_gone), vm::noticeSeen)
        Notice.NothingOpens -> NoticeStrip(stringResource(R.string.notice_nothing_opens), vm::noticeSeen)
        Notice.NothingPrints -> NoticeStrip(stringResource(R.string.notice_nothing_prints), vm::noticeSeen)
        Notice.FoldersNotShared -> NoticeStrip(stringResource(R.string.notice_folders_not_shared), vm::noticeSeen)
    }
}

/**
 * Where the app opens: the places worth going to, rather than the top of a tree. What is on
 * the phone, what the reader pinned, and the servers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState,
    work: com.wanderwildwood.tana.work.Work,
    vm: BrowserViewModel,
    onAddServer: () -> Unit,
    onEditServer: (Server) -> Unit,
    onHomeSignedOut: () -> Unit,
    onAddOther: () -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val opener = rememberOpener()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { vm.picking?.let { PickingTitle(it) } ?: TextMMD(text = stringResource(R.string.app_name)) },
                actions = {
                    BarButton(Icons.Search, stringResource(R.string.cd_search), vm::openSearch)
                    BarButton(Icons.Info, stringResource(R.string.cd_info), onAbout)
                },
            )
        },
        bottomBar = { Column { Foot(state, work, vm) {} } },
    ) { padding ->
        PagedColumn(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.surface), showCutRow = true) {
            item { PlaceRow(stringResource(R.string.home_recent), stringResource(R.string.home_recent_note), { vm.go(Place.Recent) }) }
            item { PlaceRow(stringResource(R.string.home_downloads), null, { vm.go(Place.Folder(Volumes.downloads())) }) }
            // Not while choosing for another app: that errand is a file from here, not from elsewhere.
            if (vm.picking == null) item { PlaceRow(stringResource(R.string.home_nearby), stringResource(R.string.home_nearby_note), { vm.openNearby() }) }
            if (vm.picking == null) item { PlaceRow(stringResource(R.string.home_trash), pluralStringResource(R.plurals.home_trash_note, TRASH_DAYS, TRASH_DAYS), { vm.openTrash() }) }

            item { Heading(stringResource(R.string.home_section_phone)) }
            items(state.volumes, key = { "v:" + it.loc.path }) { volume ->
                PlaceRow(
                    volume.label,
                    if (volume.total > 0) stringResource(R.string.home_free_of, size(context, volume.free), size(context, volume.total)) else null,
                    { vm.go(Place.Folder(volume.loc)) },
                )
            }

            // A folder or a new file can only be on the phone; the servers and other apps' folders wait for a file.
            val phoneOnly = vm.picking?.let { it.ask != com.wanderwildwood.tana.work.Ask.FILE } == true
            val pins = if (phoneOnly) state.pins.filter { it.loc.store == com.wanderwildwood.tana.store.LocalStore.ID } else state.pins
            if (pins.isNotEmpty()) {
                item { Heading(stringResource(R.string.home_section_pinned)) }
                items(pins, key = { "p:" + it.loc.store + it.loc.path }) { pin ->
                    // A long press arms it; a tap while armed unpins; any other touch or Back disarms it.
                    var armed by rememberArmedFlag(pin)
                    val server = state.servers.firstOrNull { it.storeId == pin.loc.store }
                    PlaceRow(
                        if (armed) stringResource(R.string.home_unpin_armed) else pin.label,
                        server?.name ?: vm.rootOf(pin.loc).second,
                        onPress = { if (armed) vm.unpin(pin) else vm.go(Place.Folder(pin.loc)) },
                        onLongPress = { armed = true },
                    )
                }
            }

            if (!phoneOnly) item { Heading(stringResource(R.string.home_section_servers)) }
            items(if (phoneOnly) emptyList() else state.servers, key = { "s:" + it.id }) { server ->
                val home = state.home?.takeIf { server.id == HomeNextcloud.ID }
                PlaceRow(
                    server.name,
                    when {
                        home != null -> stringResource(R.string.home_account_in_use, home.user, home.server)
                        server.isDav -> DavStore.shown(server.host)
                        else -> "${server.host} / ${server.share}"
                    },
                    onPress = { vm.go(Place.Folder(com.wanderwildwood.tana.store.Loc(server.storeId, ""))) },
                    onLongPress = { onEditServer(server) },
                )
            }
            // Home's account while Home is signed out: the place stays, closed, and says why.
            state.home?.takeIf { !phoneOnly && state.servers.none { it.id == HomeNextcloud.ID } }?.let { home ->
                item(key = "s:" + HomeNextcloud.ID) {
                    PlaceRow(
                        home.server,
                        stringResource(R.string.home_account_signed_out, stringResource(R.string.home_account_kept)),
                        onPress = onHomeSignedOut,
                        onLongPress = onHomeSignedOut,
                    )
                }
            }
            if (!phoneOnly) item { PlaceRow(stringResource(R.string.home_add_server), null, onAddServer) }

            // Folders other apps offer through Android's picker, which no path reaches.
            if (!phoneOnly) item { Heading(stringResource(R.string.home_section_other_apps)) }
            items(if (phoneOnly) emptyList() else state.others, key = { "o:" + it.id }) { root ->
                val (armed, press) = rememberArmed(root.id) { vm.removeOther(root) }
                PlaceRow(
                    if (armed) stringResource(R.string.home_remove_armed) else root.label,
                    root.note,
                    onPress = { if (armed) press() else vm.go(Place.Folder(com.wanderwildwood.tana.store.Loc(root.storeId, ""))) },
                    onLongPress = { if (!armed) press() },
                )
            }
            if (!phoneOnly) item { PlaceRow(stringResource(R.string.home_add_other), null, onAddOther) }

            // Last, and quiet once it says Files: whether this is the app that answers.
            if (vm.picking == null && opener != null) item(key = "opens") { OpensRow(opener) }
        }
    }
}

/** A folder, on the phone or on a server — or the list of recent files, which reads the same. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(
    state: UiState,
    work: com.wanderwildwood.tana.work.Work,
    vm: BrowserViewModel,
    onChooseAgain: (com.wanderwildwood.tana.store.SafRoot) -> Unit = {},
    onBringIn: () -> Unit = {},
) {
    val context = LocalContext.current
    var more by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<com.wanderwildwood.tana.store.Entry?>(null) }

    val folder = state.folder
    val (root, rootLabel) = folder?.let { vm.rootOf(it) } ?: (null to "")
    val title = when {
        vm.picking != null -> ""
        state.selecting -> pluralStringResource(R.plurals.selected, state.selection.size, state.selection.size)
        state.place == Place.Recent -> stringResource(R.string.home_recent)
        folder != null && root != null && folder.path == root.path -> rootLabel
        else -> folder?.name.orEmpty()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = {
                    val p = vm.picking
                    if (p != null) PickingTitle(p, if (state.selecting) state.selection.size else 0)
                    else TextMMD(text = title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    if (state.selecting) {
                        BarButton(Icons.Close, stringResource(R.string.cd_clear_selection), vm::clearSelection)
                    } else {
                        BarButton(Icons.Back, stringResource(R.string.cd_back)) { vm.back() }
                    }
                },
                actions = {
                    if (state.selecting) {
                        TextMMD(
                            text = stringResource(R.string.select_all),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.clickable(onClick = vm::selectAll).padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    } else {
                        BarButton(Icons.Search, stringResource(R.string.cd_search), vm::openSearch)
                        if (folder != null && !state.readOnly) BarButton(Icons.NewFolder, stringResource(R.string.cd_new_folder)) {
                            // Choosing for another app has nothing to bring in: straight to the name.
                            if (vm.picking != null) naming = true else adding = true
                        }
                        if (state.place != Place.Recent) BarButton(Icons.Sort, stringResource(R.string.cd_sort)) { sorting = true }
                    }
                },
            )
        },
        bottomBar = { Column { Foot(state, work, vm) { more = true } } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Not at the root itself, where it would only say the title again.
            if (folder != null && root != null && folder.path != root.path) PathLine(root, rootLabel, folder, onJump = { vm.go(Place.Folder(it)) })
            // What a swipe down set going, in words: on a server, that it is asking and then that
            // the folder is up to date; anywhere, what went wrong. A folder on the phone reads
            // again too quickly to need saying.
            val onServer = folder != null && com.wanderwildwood.tana.store.Stores.server(folder.store) != null
            val pulled = state.pulled
            LaunchedEffect(pulled) { if (pulled == Pulled.Done) { NextPress.await(); vm.clearPulled() } }
            val pullLine = when (pulled) {
                Pulled.Asking -> if (onServer) stringResource(R.string.folder_pull_asking) else null
                Pulled.Done -> if (onServer) stringResource(R.string.folder_pull_done) else null
                is Pulled.Failed -> describe(context, pulled.problem)
                null -> null
            }
            if (pullLine != null) {
                TextMMD(
                    text = pullLine,
                    style = MaterialTheme.typography.labelSmall,
                    // Two, so what went wrong is read whole: "… cannot be reached. Away from home,
                    // check that Tailscale is on." does not fit one.
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Box(Modifier.weight(1f)) {
                when {
                    state.reading == Reading.FAILED -> Column(Modifier.padding(16.dp)) {
                        val lost = state.lostOther
                        TextMMD(
                            text = if (lost != null) stringResource(R.string.other_lost, lost.label) else describe(context, state.failure ?: Exception()),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(14.dp))
                        if (lost != null) {
                            OutlinedButtonMMD(onClick = { onChooseAgain(lost) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                TextMMD(text = stringResource(R.string.other_choose_again), style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        OutlinedButtonMMD(onClick = vm::refresh, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            TextMMD(text = stringResource(R.string.folder_try_again), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    // A word rather than a spinner: nothing on this panel animates. And a word
                    // rather than "empty", which during the second a server takes to answer
                    // would say the reader's files were gone.
                    state.reading == Reading.NOT_YET -> TextMMD(
                        text = stringResource(R.string.folder_reading),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(16.dp),
                    )
                    state.entries.isEmpty() -> TextMMD(
                        text = stringResource(R.string.folder_empty),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(16.dp),
                    )
                    else -> FolderList(state, vm) { shown, listState ->
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                        // The grid's rows are fitted to the page, so every page holds whole rows.
                        val rowHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                            gridRowPx(maxWidth.roundToPx(), maxHeight.roundToPx(), GRID_BAR.roundToPx()).toDp()
                        }
                        PagedColumn(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                            state = listState,
                            onPullAtTop = vm::pull,
                            // A list shows the row its foot cuts; the grid has none to show.
                            showCutRow = !state.grid,
                        ) {
                            if (state.grid) {
                                items(shown.chunked(GRID_COLUMNS), key = { it.first().loc.path }) { row ->
                                    GridRow(
                                        row = row,
                                        height = rowHeight,
                                        selecting = state.selecting,
                                        selection = state.selection,
                                        onPress = vm::press,
                                        onLongPress = vm::toggle,
                                    )
                                }
                            } else items(shown, key = { it.loc.path }) { entry ->
                                EntryRow(
                                    entry = entry,
                                    selecting = state.selecting,
                                    selected = entry.loc in state.selection,
                                    showFolder = if (state.place == Place.Recent) vm.folderLabel(entry.loc) else null,
                                    onPress = { vm.press(entry) },
                                    onLongPress = { vm.toggle(entry) },
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    if (more) {
        val chosen = state.selected()
        val one = chosen.singleOrNull()
        MoreDialog(
            chosen = chosen,
            readOnly = state.readOnly,
            onShare = { more = false; vm.share() },
            onSendNearby = { more = false; vm.openNearby(chosen) },
            onCompress = { more = false; vm.compress() },
            onExtract = { more = false; one?.let(vm::extractHere) },
            onOpenWith = { more = false; one?.let { vm.open(it, com.wanderwildwood.tana.work.Purpose.OPEN_WITH) }; vm.clearSelection() },
            onPrint = { more = false; one?.let { vm.open(it, com.wanderwildwood.tana.work.Purpose.PRINT) }; vm.clearSelection() },
            onRename = { more = false; renaming = one },
            onInfo = { more = false; one?.let(vm::info) },
            onPin = { more = false; one?.let(vm::pin) },
            onDismiss = { more = false },
        )
    }
    if (sorting) SortDialog(state.sort, state.showHidden, state.grid, vm::sortBy, vm::toggleHidden, vm::toggleGrid) { sorting = false }
    if (adding) {
        AddHereDialog(
            onNewFolder = { adding = false; naming = true },
            onBringIn = { adding = false; onBringIn() },
            onDismiss = { adding = false },
        )
    }
    if (naming) {
        NameDialog(stringResource(R.string.new_folder_title), stringResource(R.string.new_folder_confirm), "", vm::newFolder) { naming = false }
    }
    renaming?.let { entry ->
        NameDialog(stringResource(R.string.rename_title), stringResource(R.string.rename_confirm), entry.name, { vm.rename(entry, it) }) { renaming = null }
    }
}

/** A folder's entries, folders first in every order, in the order chosen. */
@Composable
private fun FolderList(state: UiState, vm: BrowserViewModel, list: @Composable (List<com.wanderwildwood.tana.store.Entry>, LazyListState) -> Unit) {
    val shown = vm.shown(state.entries)
    // Each folder opens at its top: one state shared by every folder kept the row number of the
    // last, and a folder opened from far down another came up already scrolled.
    // Kept by the view model, so a picture looked at and closed comes back to the same page.
    val listState = vm.listStateFor(state.place)
    val per = if (state.grid) GRID_COLUMNS else 1
    // Shown for a file another app asked to have revealed: paged to the page that holds it.
    val target = state.revealed
    LaunchedEffect(target, shown) {
        if (target == null) return@LaunchedEffect
        val index = shown.indexOfFirst { it.loc == target }
        if (index >= 0) {
            // The page that holds the file starts at it: whole rows, so no row is cut.
            listState.scrollToItem(index / per)
        }
        vm.revealShown()
    }
    list(shown, listState)
}

/**
 * Finding by name below where you were. The kinds are the ones a person looks for on a
 * phone; results arrive as they are found, a batch per folder, and a press opens one.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(search: SearchState, state: UiState, work: com.wanderwildwood.tana.work.Work, vm: BrowserViewModel) {
    var more by remember { mutableStateOf(false) }
    var words by remember { mutableStateOf(search.words) }
    var kind by remember { mutableStateOf(search.kind) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val resultsState = rememberLazyListState()
    LaunchedEffect(Unit) { if (!search.ran) focus.requestFocus() }
    val go = {
        focusManager.clearFocus()
        vm.searchFor(words, kind)
    }
    KeyboardFirst { if (state.selecting) vm.clearSelection() else vm.closeSearch() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            // Chosen results look and act as chosen files in a folder do.
            TopAppBarMMD(
                title = {
                    val p = vm.picking
                    if (p != null && state.selecting) PickingTitle(p, state.selection.size) else TextMMD(
                        text = if (state.selecting) pluralStringResource(R.plurals.selected, state.selection.size, state.selection.size) else search.within,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (state.selecting) BarButton(Icons.Close, stringResource(R.string.cd_clear_selection), vm::clearSelection)
                    else BarButton(Icons.Back, stringResource(R.string.cd_back), vm::closeSearch)
                },
                actions = {
                    if (state.selecting) {
                        TextMMD(
                            text = stringResource(R.string.select_all),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.clickable(onClick = vm::selectAll).padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                },
            )
        },
        bottomBar = { Column { Foot(state, work, vm, inSearch = true) { more = true } } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            TextFieldMMD(
                value = words,
                onValueChange = { words = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
                singleLine = true,
                placeholder = { TextMMD(text = stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyMedium) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { go() }),
            )
            // The kinds as a line of words that wraps; the chosen one in bold, like the rest
            // of this app says "chosen".
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                Kind.entries.forEach { k ->
                    TextMMD(
                        text = stringResource(kindLabel(k)),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (k == kind) FontWeight.Bold else null,
                        textDecoration = if (k == kind) androidx.compose.ui.text.style.TextDecoration.Underline else null,
                        modifier = Modifier.semantics { role = Role.RadioButton; selected = k == kind }.clickable {
                            kind = k
                            if (search.ran || words.isNotBlank() || k != Kind.ANY) vm.searchFor(words, k)
                        }.padding(horizontal = 6.dp, vertical = 8.dp),
                    )
                }
            }
            HorizontalDividerMMD()
            Box(Modifier.weight(1f)) {
                when {
                    search.results.isEmpty() && search.running -> Status(stringResource(R.string.search_running))
                    search.results.isEmpty() && search.ran -> Status(stringResource(R.string.search_none))
                    search.results.isEmpty() -> OutlinedButtonMMD(
                        onClick = go,
                        modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp),
                    ) { TextMMD(text = stringResource(R.string.search_go), style = MaterialTheme.typography.bodySmall) }
                    else -> PagedColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), state = resultsState, showCutRow = true) {
                        items(search.results, key = { it.loc.store + it.loc.path }) { entry ->
                            EntryRow(
                                entry = entry,
                                selecting = state.selecting,
                                selected = entry.loc in state.selection,
                                showFolder = vm.folderLabel(entry.loc),
                                onPress = { if (state.selecting) vm.toggle(entry) else vm.pressResult(entry) },
                                onLongPress = { vm.toggle(entry) },
                            )
                        }
                        if (search.running) item { Status(stringResource(R.string.search_running)) }
                    }
                }
            }
        }
    }

    if (more) {
        val chosen = state.selected()
        val one = chosen.singleOrNull()
        MoreDialog(
            chosen = chosen,
            readOnly = chosen.any { Stores.isReadOnly(it.loc.store) },
            onShare = { more = false; vm.share() },
            onSendNearby = { more = false; vm.openNearby(chosen) },
            onCompress = { more = false },
            onExtract = { more = false },
            onOpenWith = { more = false; one?.let { vm.open(it, com.wanderwildwood.tana.work.Purpose.OPEN_WITH) }; vm.clearSelection() },
            onPrint = { more = false; one?.let { vm.open(it, com.wanderwildwood.tana.work.Purpose.PRINT) }; vm.clearSelection() },
            onRename = { more = false },
            onInfo = { more = false; one?.let(vm::info) },
            onPin = { more = false; one?.let(vm::pin); vm.clearSelection() },
            onDismiss = { more = false },
            fromSearch = true,
        )
    }
}

/**
 * Back with the keyboard up puts the keyboard away, and does nothing else; otherwise it is
 * [onBack]. Without this, Back closed the whole screen and what had been typed went with it.
 *
 * Whether the keyboard is up is asked of the window at the moment Back is pressed. Compose's
 * own keyboard state is only kept current for an app drawn edge to edge, which this is not,
 * and read from there it stayed "up" for good after the first time, and Back stopped working.
 */
@Composable
private fun KeyboardFirst(onBack: () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.activity.compose.BackHandler {
        val up = androidx.core.view.ViewCompat.getRootWindowInsets(view)
            ?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true
        if (up) {
            keyboard?.hide()
            focusManager.clearFocus()
        } else {
            onBack()
        }
    }
}

@Composable
private fun Status(text: String) {
    TextMMD(text = text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(16.dp))
}

private fun kindLabel(k: Kind) = when (k) {
    Kind.ANY -> R.string.kind_any
    Kind.DOCUMENTS -> R.string.kind_documents
    Kind.IMAGES -> R.string.kind_images
    Kind.AUDIO -> R.string.kind_audio
    Kind.VIDEO -> R.string.kind_video
    Kind.ARCHIVES -> R.string.kind_archives
    Kind.APPS -> R.string.kind_apps
}

/**
 * Adding or changing a server. A screen rather than a dialog: five fields and a keyboard do
 * not fit in a dialog on a 480 by 800 panel, and a list is what this shop uses where a
 * dialog has outgrown the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(initial: Server, vm: BrowserViewModel, onOwn: () -> Unit, onDone: () -> Unit) {
    if (initial.id == HomeNextcloud.ID) {
        HomeServerScreen(vm, onOwn, onDone)
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // "Use the phone's Nextcloud account", offered only when Home has one for this app: asked
    // off the main thread each time the app is started with this screen open, and again on
    // each change notice from Home while it is started. Offered on a new server, and on one
    // of this app's own Nextcloud or WebDAV servers.
    val ui by vm.state.collectAsStateWithLifecycle()
    val offerHome = ui.home == null && (initial.id.isEmpty() || initial.isDav)
    var homeThere by remember { mutableStateOf(false) }
    if (offerHome) {
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val check = {
                scope.launch {
                    homeThere = withContext(Dispatchers.IO) { runCatching { HomeAccount.available(context) }.getOrDefault(false) }
                }
            }
            var stopWatching: (() -> Unit)? = null
            val watcher = androidx.lifecycle.LifecycleEventObserver { _, event ->
                when (event) {
                    androidx.lifecycle.Lifecycle.Event.ON_START -> {
                        stopWatching?.invoke()
                        stopWatching = HomeAccount.observe(context) { check() }
                        check()
                    }
                    androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                        stopWatching?.invoke()
                        stopWatching = null
                    }
                    else -> Unit
                }
            }
            // Added to a lifecycle already started, it is sent ON_START at once.
            lifecycleOwner.lifecycle.addObserver(watcher)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(watcher)
                stopWatching?.invoke()
            }
        }
    }
    var switching by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(initial.name) }
    var kind by remember { mutableStateOf(initial.kind) }
    val dav = kind == Server.DAV
    var host by remember { mutableStateOf(initial.host) }
    var share by remember { mutableStateOf(initial.share) }
    var user by remember { mutableStateOf(initial.user) }
    var password by remember { mutableStateOf(initial.password) }
    var checking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val editing = initial.id.isNotEmpty()
    // Not while Home's account is being taken in this server's place: Save would put it back.
    val ready = host.isNotBlank() && (dav || share.isNotBlank()) && !checking && !switching
    // Anything typed is asked about before it is thrown away: the first press of Close or Back
    // says so, the second leaves.
    val changed = name != initial.name || kind != initial.kind || host != initial.host ||
        share != initial.share || user != initial.user || password != initial.password
    // Back itself asks this one, so Back (through KeyboardFirst) answers it rather than disarming.
    val (discarding, pressLeave) = rememberArmed("discard", disarmOnBack = false, onConfirmed = onDone)
    val leave = { if (changed && !checking) pressLeave() else onDone() }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // The answer is at the top of the form; the form may be turned to a lower page.
    LaunchedEffect(problem, discarding) { if (problem != null || discarding) listState.scrollToItem(0) }
    KeyboardFirst(leave)
    // After KeyboardFirst, so that while Remove is armed its own Back handler comes first and
    // Back only disarms it.
    val (armed, pressRemove) = rememberArmed(initial.id) {
        vm.removeServer(initial)
        onDone()
    }

    val save = {
        if (ready) {
            checking = true
            problem = null
            scope.launch {
                val draft = initial.copy(
                    name = name.trim().ifEmpty { if (dav) host.trim().substringAfter("://").trimEnd('/') else "${host.trim()} / ${share.trim()}" },
                    host = host.trim(),
                    share = if (dav) "" else share.trim().trim('/', '\\'),
                    user = user.trim(),
                    password = if (dav) password.trim() else password,
                    kind = kind,
                )
                val failed = vm.saveServer(draft)
                checking = false
                if (failed == null) onDone() else problem = describe(context, failed)
            }
        }
    }

    val first = if (discarding) stringResource(R.string.server_discard_armed) else problem
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(if (editing) R.string.server_edit_title else R.string.server_add_title)) },
                navigationIcon = { BarButton(Icons.Close, stringResource(R.string.cancel), leave) },
                // In the bar, not at the foot of the form: with the keyboard up the foot of
                // the form is under it, and a button you cannot see is one you cannot press.
                actions = {
                    TextMMD(
                        text = stringResource(if (checking) R.string.server_checking_short else R.string.server_save),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (ready) FontWeight.Bold else null,
                        modifier = Modifier.clickable(enabled = ready, onClick = save).padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                },
            )
        },
    ) { padding ->
        PagedColumn(Modifier.fillMaxSize().padding(padding).imePadding().background(MaterialTheme.colorScheme.surface), state = listState, showCutRow = true) {
            // First, where it will be seen: the answer to Save is read from the top of the
            // screen, next to the word that was pressed.
            first?.let {
                item {
                    TextMMD(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                    HorizontalDividerMMD()
                }
            }
            if (offerHome && homeThere) {
                item {
                    PlaceRow(stringResource(R.string.home_account_use), null, {
                        if (!switching && !checking) {
                            switching = true
                            scope.launch {
                                val done = vm.useHome(if (initial.id.isEmpty()) null else initial)
                                switching = false
                                if (done) onDone() else homeThere = false
                            }
                        }
                    })
                }
            }
            // The kind is chosen once, when the server is added: a server's files are known by
            // it, and pins to them would not survive a change.
            if (!editing) {
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        TextMMD(text = stringResource(R.string.server_kind), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        ChoiceRow(stringResource(R.string.server_kind_smb), !dav) { kind = Server.SMB }
                        ChoiceRow(stringResource(R.string.server_kind_dav), dav) { kind = Server.DAV }
                    }
                }
            }
            item { Field(stringResource(R.string.server_name), stringResource(R.string.server_name_hint), name, { name = it }) }
            item {
                Field(
                    stringResource(R.string.server_host),
                    stringResource(if (dav) R.string.server_dav_host_hint else R.string.server_host_hint),
                    host, { host = it }, keyboard = KeyboardType.Uri,
                )
            }
            if (!dav) item { Field(stringResource(R.string.server_share), stringResource(R.string.server_share_hint), share, { share = it }) }
            item { Field(stringResource(R.string.server_user), stringResource(if (dav) R.string.server_dav_user_hint else R.string.server_user_hint), user, { user = it }) }
            item { Field(stringResource(if (dav) R.string.server_dav_password else R.string.server_password), "", password, { password = it }, secret = true) }
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    TextMMD(
                        text = stringResource(if (checking) R.string.server_checking else if (dav) R.string.server_dav_note else R.string.server_note),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    // Save is greyed out for want of something; say what.
                    if (!ready && !checking) {
                        Spacer(Modifier.height(8.dp))
                        TextMMD(
                            text = stringResource(if (host.isBlank()) R.string.server_need_address else R.string.server_need_share),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (editing) {
                item {
                    HorizontalDividerMMD(Modifier.padding(top = 10.dp))
                    PlaceRow(stringResource(if (armed) R.string.server_remove_armed else R.string.server_remove), null, pressRemove)
                }
            }
        }
    }
}

/**
 * The server that is Home's Nextcloud account: who on which server, or that Home is signed out,
 * and "Stop using it", which goes back to this app's own sign-in, empty ([onOwn]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeServerScreen(vm: BrowserViewModel, onOwn: () -> Unit, onDone: () -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val home = ui.home
    // Stopped from elsewhere (Home now holds another account): nothing left to show here.
    LaunchedEffect(home == null) { if (home == null) onDone() }
    KeyboardFirst(onDone)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.server_edit_title)) },
                navigationIcon = { BarButton(Icons.Close, stringResource(R.string.cancel), onDone) },
            )
        },
    ) { padding ->
        PagedColumn(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.surface), showCutRow = true) {
            if (home != null) {
                item {
                    TextMMD(
                        text = stringResource(R.string.home_account_in_use, home.user, home.server),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                    if (!home.signedIn) {
                        TextMMD(
                            text = stringResource(R.string.home_account_signed_out, stringResource(R.string.home_account_kept)),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        )
                    }
                    HorizontalDividerMMD()
                }
                item {
                    PlaceRow(stringResource(R.string.home_account_stop), null, {
                        vm.stopHome()
                        onOwn()
                    })
                }
            }
        }
    }
}

/** One of a few choices, pressed in place: MMD's radio button, the row taking the press. */
@Composable
private fun ChoiceRow(title: String, chosen: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton; selected = chosen }.clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButtonMMD(selected = chosen, onClick = null)
        Spacer(Modifier.width(8.dp))
        TextMMD(text = title, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Field(
    label: String,
    hint: String,
    value: String,
    onChange: (String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        TextMMD(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        TextFieldMMD(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = if (hint.isEmpty()) null else { { TextMMD(text = hint, style = MaterialTheme.typography.labelSmall) } },
            visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (secret) KeyboardType.Password else keyboard,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
            ),
        )
    }
}

/**
 * Before Android has been told this app may see storage. One page, one button, and a way to read
 * what the app is (the info button opens About: Privacy, Terms, Licences) and a way out.
 */
@Composable
fun AccessScreen(onOpen: () -> Unit, onAbout: () -> Unit, onLeave: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BarButton(Icons.Info, stringResource(R.string.access_about), onAbout)
        }
        Spacer(Modifier.height(24.dp))
        TextMMD(text = stringResource(R.string.access_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        TextMMD(text = stringResource(R.string.access_body), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(20.dp))
        OutlinedButtonMMD(onClick = onOpen, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            TextMMD(text = stringResource(R.string.access_open), style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButtonMMD(onClick = onLeave, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            TextMMD(text = stringResource(R.string.access_not_now), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * A picture tapped while choosing for another app: shown whole, so a name like IMG_2041.jpg
 * is not all there is to go on. Back returns to the folder, nothing chosen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(preview: Preview, chosen: Boolean, several: Boolean, vm: BrowserViewModel) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = preview.entry.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), vm::closePreview) },
            )
        },
        bottomBar = {
            Column {
                HorizontalDividerMMD()
                FootButton(
                    stringResource(
                        when {
                            !several -> R.string.preview_attach
                            chosen -> R.string.preview_unchoose
                            else -> R.string.preview_choose
                        },
                    ),
                    Modifier.fillMaxWidth().padding(10.dp),
                    vm::choosePreviewed,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = androidx.compose.ui.Alignment.Center) {
            val image = preview.image
            when {
                image != null -> androidx.compose.foundation.Image(
                    bitmap = remember(image) { image.asImageBitmap() },
                    contentDescription = preview.entry.name,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().keepColors(),
                )
                preview.failure != null -> TextMMD(
                    text = stringResource(R.string.preview_failed),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp),
                )
                else -> TextMMD(
                    text = stringResource(R.string.folder_reading),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}
