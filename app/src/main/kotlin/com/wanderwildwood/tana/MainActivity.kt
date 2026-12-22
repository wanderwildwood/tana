package com.wanderwildwood.tana

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mudita.mmd.ThemeMMD
import com.wanderwildwood.tana.store.Server
import com.wanderwildwood.tana.ui.AboutDialog
import com.wanderwildwood.tana.ui.TrashScreen
import com.wanderwildwood.tana.ui.AccessScreen
import com.wanderwildwood.tana.ui.BrowserViewModel
import com.wanderwildwood.tana.ui.ClashDialog
import com.wanderwildwood.tana.ui.FolderScreen
import com.wanderwildwood.tana.ui.PreviewScreen
import com.wanderwildwood.tana.ui.HomeScreen
import com.wanderwildwood.tana.ui.InfoDialog
import com.wanderwildwood.tana.ui.NearbyScreen
import com.wanderwildwood.tana.ui.PdfScreen
import com.wanderwildwood.tana.ui.TextScreen
import com.wanderwildwood.tana.ui.houseTypography
import com.wanderwildwood.tana.work.Texts
import com.wanderwildwood.tana.ui.Notice
import com.wanderwildwood.tana.ui.Place
import com.wanderwildwood.tana.ui.SearchScreen
import com.wanderwildwood.tana.ui.ServerScreen
import com.wanderwildwood.tana.ui.SheetScreen
import com.wanderwildwood.tana.ui.TroubleDialog
import com.wanderwildwood.tana.ui.describe
import com.wanderwildwood.tana.ui.monochrome
import com.wanderwildwood.tana.work.Asked
import com.wanderwildwood.tana.work.HomeAccount
import com.wanderwildwood.tana.work.HomeNextcloud
import com.wanderwildwood.tana.work.ServerGate
import com.wanderwildwood.tana.work.PdfSource
import com.wanderwildwood.tana.work.Picking
import com.wanderwildwood.tana.work.Printer
import com.wanderwildwood.tana.work.TransferService
import com.wanderwildwood.tana.work.Transfers
import com.wanderwildwood.tana.work.UnsentSaves
import com.wanderwildwood.tana.work.Work
import com.wanderwildwood.tana.ui.ArmedScope
import com.wanderwildwood.tana.ui.DarkSelection

class MainActivity : ComponentActivity() {
    /** What the app was last opened with, so "show the downloads" can land in Downloads. */
    private var asked by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Only on a fresh start: turned round or brought back, the reader is wherever they
        // had got to, not wherever the app was first asked to open.
        if (savedInstanceState == null) asked = intent
        // Made now rather than with the first notification: from Android 13 on, an app built for
        // Android 12 is allowed none until it has a channel and is in front, when Android asks. An
        // unsent save is told of from the background, where the first one would be dropped.
        TransferService.channel(this)
        UnsentSaves.channel(this)
        setContent {
            ThemeMMD(colorScheme = monochrome, typography = houseTypography) { DarkSelection {
                ArmedScope {
                    // A steady cursor: a blinking one repaints the panel twice a second.
                    CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                        Files(this, asked, onAnswered = { asked = null })
                    }
                }
            } }
        }
    }

    // One of these runs at a time (singleTask), so a second "show the downloads" arrives
    // here rather than stacking a second copy of the app.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        asked = intent
    }
    // A notice stays until the next press; see NextPress.
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        com.wanderwildwood.tana.ui.NextPress.seen(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        com.wanderwildwood.tana.ui.NextPress.seen(event)
        return super.dispatchKeyEvent(event)
    }
}

@Composable
internal fun Files(
    activity: ComponentActivity,
    asked: Intent?,
    onAnswered: () -> Unit,
    picking: Picking? = null,
    onPicked: (List<java.io.File>) -> Unit = {},
) {
    // Asked again every time the app comes back, because the answer is given on another
    // app's page, and coming back from it is the moment it may have changed.
    var access by remember { mutableStateOf(Environment.isExternalStorageManager()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val watcher = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) access = Environment.isExternalStorageManager()
        }
        lifecycleOwner.lifecycle.addObserver(watcher)
        onDispose { lifecycleOwner.lifecycle.removeObserver(watcher) }
    }

    var aboutBeforeAccess by remember { mutableStateOf(false) }
    if (!access) {
        // Back leaves the app: there is nothing behind this page to go back to.
        BackHandler { activity.finish() }
        AccessScreen(
            onOpen = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + activity.packageName),
                )
                runCatching { activity.startActivity(intent) }
                    .onFailure { activity.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
            },
            onAbout = { aboutBeforeAccess = true },
            onLeave = { activity.finish() },
        )
        if (aboutBeforeAccess) AboutDialog(onDismiss = { aboutBeforeAccess = false })
        return
    }

    Browser(activity, asked, onAnswered, picking, onPicked)
}

@Composable
private fun Browser(
    activity: ComponentActivity,
    asked: Intent?,
    onAnswered: () -> Unit,
    picking: Picking?,
    onPicked: (List<java.io.File>) -> Unit,
    vm: BrowserViewModel = viewModel(),
) {
    // Before anything can be pressed: see BrowserViewModel.press.
    if (picking != null && vm.picking == null) vm.startPicking(picking)
    LaunchedEffect(vm) { vm.picked.collect { onPicked(it) } }
    LaunchedEffect(vm) { vm.printing.collect { if (!Printer.print(activity, it)) vm.cannotPrint() } }
    LaunchedEffect(asked) {
        if (asked != null) {
            val shown = Asked.reveal(asked)
            if (shown != null) vm.reveal(shown) else Asked.place(asked)?.let(vm::openAt)
            onAnswered()
        }
    }
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val work by Transfers.work.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Server?>(null) }
    // Android's own folder picker, which is how another app's storage is reached at all.
    // A folder chosen again, in place of one that could not be reached, comes back as that one.
    var replacingOther by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    val pickOther = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.addOther(uri, vm.state.value.others.firstOrNull { it.id == replacingOther })
        replacingOther = null
    }
    // Android's file picker, for files to copy into the open folder. One-time reads only:
    // nothing is kept past the copy.
    val bringIn = rememberLauncherForActivityResult(com.wanderwildwood.tana.work.Bringing.Pick()) { uris ->
        if (uris.isNotEmpty()) vm.bringIn(uris)
    }
    var about by remember { mutableStateOf(false) }

    // Coming back to the app is when a file may have arrived from elsewhere: a download, a
    // sync, a card put in. The folder on screen is read again.
    val lifecycleOwner = LocalLifecycleOwner.current
    // Home's Nextcloud account is asked about on every start and resume (each start is
    // followed by a resume), and on each change notice from Home while the app is started.
    // Coming to the front, the copy kept of it is not used again until Home has answered: the
    // first request to its server waits for that (ServerGate).
    DisposableEffect(lifecycleOwner) {
        var first = true
        var stopWatching: (() -> Unit)? = null
        val watcher = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    ServerGate.cameBack()
                    if (!first) vm.refresh()
                    first = false
                    stopWatching?.invoke()
                    stopWatching = HomeAccount.observe(context) { vm.checkHome() }
                }
                Lifecycle.Event.ON_RESUME -> vm.checkHome()
                Lifecycle.Event.ON_STOP -> {
                    stopWatching?.invoke()
                    stopWatching = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(watcher)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(watcher)
            stopWatching?.invoke()
        }
    }

    BackHandler {
        when {
            editing != null -> editing = null
            !vm.back() -> activity.finish()
        }
    }

    val server = editing
    val search = state.search
    val preview = state.preview
    val nearby = state.nearby
    val sheet = state.sheet
    val pdf = state.pdf
    val text = state.text
    when {
        server != null -> key(server.id) {
            ServerScreen(
                server, vm,
                // "Stop using it" on Home's account leaves the app's own sign-in, empty.
                onOwn = { editing = Server(id = "", name = "", host = "", share = "", kind = Server.DAV) },
            ) { editing = null }
        }
        state.trash != null -> TrashScreen(state.trash!!, vm)
        nearby != null -> NearbyScreen(nearby, vm)
        sheet != null -> SheetScreen(sheet, vm)
        pdf != null -> PdfScreen(pdf.file?.let(PdfSource::OfFile), pdf.entry.name, vm::closePdf, vm::handPdfOn)
        text != null -> TextScreen(
            text.file?.let(PdfSource::OfFile), text.entry.name, Texts.isMarkdown(text.entry.name), vm::closeText, vm::handTextOn,
        )
        preview != null -> PreviewScreen(preview, preview.entry.loc in state.selection, picking?.several == true, vm)
        search != null -> SearchScreen(search, state, work, vm)
        state.place == Place.Home -> HomeScreen(
            state = state,
            work = work,
            vm = vm,
            onAddServer = { editing = Server(id = "", name = "", host = "", share = "") },
            onEditServer = { editing = it },
            onHomeSignedOut = {
                state.home?.let { use ->
                    editing = Server(id = HomeNextcloud.ID, name = use.server, host = "", share = "", user = use.user, kind = Server.DAV)
                }
            },
            onAddOther = { runCatching { pickOther.launch(null) } },
            onAbout = { about = true },
        )
        else -> FolderScreen(state, work, vm, onChooseAgain = { lost ->
            replacingOther = lost.id
            runCatching { pickOther.launch(Uri.parse(lost.uri)) }.onFailure { replacingOther = null }
        }, onBringIn = { runCatching { bringIn.launch(Unit) } })
    }

    state.info?.let { InfoDialog(it, vm::hash, vm::closeInfo) }
    state.clashing?.let { ClashDialog(it, vm::answerClash) }
    (state.notice as? Notice.Problem)?.let { TroubleDialog(describe(context, it.problem), vm::noticeSeen) }
    (work as? Work.Failed)?.let { TroubleDialog(describe(context, it.problem), Transfers::seen) }
    if (about) AboutDialog { about = false }
}
