package com.boldblot.backgammonplyground.ui.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.BuildConfig
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.data.sync.AppSyncHost
import com.boldblot.backgammonplyground.data.sync.CapChoice
import com.boldblot.backgammonplyground.data.sync.PhoneConnect
import com.boldblot.backgammonplyground.data.sync.SyncException
import com.boldblot.backgammonplyground.data.sync.SyncLink
import com.boldblot.backgammonplyground.data.sync.SyncSession
import com.boldblot.backgammonplyground.data.sync.SyncStore
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

private sealed interface Step {
    data object Idle : Step
    data class Working(val text: String) : Step
    data class Done(val result: SyncSession.Result) : Step
    data class Failed(val message: String) : Step
}

private fun onVpn(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    manager.getNetworkCapabilities(manager.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
}.getOrDefault(false)

/** Sync with desktop: scan the code the desktop app shows, then bring both up to date over the local network. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(app: PlyGroundApp, onBack: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableStateOf<Step>(Step.Idle) }
    var link by remember { mutableStateOf<SyncLink?>(null) }
    var cap by remember { mutableStateOf<Pair<Pair<Int, Int>, CompletableDeferred<CapChoice>>?>(null) }
    val connection = remember { AtomicReference<PhoneConnect?>(null) }

    fun take(text: String) {
        val parsed = SyncLink.parse(text)
        if (parsed == null) step = Step.Failed("That isn't a PlyGround sync code. On the computer choose File → Sync with phone and scan the code it shows.")
        else link = parsed
    }

    // A link opened from outside (the camera app).
    val pending by app.pendingSync.collectAsState()
    LaunchedEffect(pending) {
        pending?.takeIf { it.isNotEmpty() }?.let {
            app.pendingSync.value = null
            take(it)
        }
    }

    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val text = result.contents
        when {
            text != null -> take(text)
            result.originalIntent?.hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION) == true ->
                step = Step.Failed("Scanning needs the camera. Allow it in the phone's settings for PlyGround, or scan the code with the phone's camera app.")
        }
    }

    fun scan() {
        step = Step.Idle
        scanner.launch(
            ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setOrientationLocked(false)
                .setPrompt("Point the camera at the code on the computer"),
        )
    }

    // The screen stays on while a sync runs, and leaving stops it.
    val view = LocalView.current
    DisposableEffect(step is Step.Working) {
        view.keepScreenOn = step is Step.Working
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(Unit) { onDispose { connection.get()?.close() } }

    LaunchedEffect(link) {
        val to = link ?: return@LaunchedEffect
        step = Step.Working("Connecting to ${to.name}…")
        val host = AppSyncHost(
            app.repository, app.positions, app.settings,
            deviceName = Build.MODEL, appVersion = BuildConfig.VERSION_NAME,
            ask = { total, max ->
                val answer = CompletableDeferred<CapChoice>()
                cap = (total to max) to answer
                answer.await().also { cap = null }
            },
            onStage = { step = Step.Working(it) },
            onLog = AppLog::i,
        )
        step = try {
            // Matches still waiting for an undo are deleted now, so that the other device hears of it.
            app.deletions.finishAll()
            PhoneConnect(to, SyncSession(SyncStore(app.database.sync()), host), AppLog::i).use { c ->
                connection.set(c)
                Step.Done(
                    c.run(
                        onWaiting = { ips ->
                            step = Step.Working(
                                "Trying the other way: waiting for the computer. If nothing happens, on the computer choose " +
                                    "\"The phone can't connect?\" and type ${ips.firstOrNull() ?: "this phone's address"}.",
                            )
                        },
                        onPeer = { step = Step.Working("Connected to $it") },
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.error("Sync failed", e)
            val reason = (e as? SyncException)?.reason
            val vpn = if (reason == SyncException.Reason.UNREACHABLE && onVpn(context)) "\n\nThis phone is on a VPN: turn it off and try again." else ""
            Step.Failed((reason?.message ?: "The sync didn't work: ${e.message}") + vpn)
        }
        connection.set(null)
        link = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sync with desktop") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val now = step) {
                Step.Idle -> {
                    Text(
                        "Brings the Match Library, errors, My positions, sets, labels and board designs on this phone and on " +
                            "PlyGround desktop up to date with each other. Changes and deletions go both ways.",
                    )
                    Text(
                        "The two talk directly over your Wi-Fi, encrypted. Nothing goes over the internet.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("On the computer, choose File → Sync with phone, then scan the code it shows.")
                    Button(onClick = ::scan, modifier = Modifier.fillMaxWidth()) { Text("Scan the code") }
                    Text(
                        "Don't have the desktop app yet?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    TextButton(
                        onClick = {
                            AppLog.i("Sync: opened desktop download link")
                            runCatching {
                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://boldblot.com/plyground/desktop/")))
                            }.onFailure { AppLog.error("Sync: failed to open desktop link", it) }
                        },
                    ) { Text("boldblot.com/plyground/desktop") }
                }
                is Step.Working -> {
                    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    Text(now.text)
                }
                is Step.Done -> {
                    Text("Sync finished", style = MaterialTheme.typography.titleMedium)
                    Text("On this phone", style = MaterialTheme.typography.titleSmall)
                    now.result.summary.lines().forEach { Text(it) }
                    Text("On ${now.result.peer}", style = MaterialTheme.typography.titleSmall)
                    now.result.theirs.lines().forEach { Text(it) }
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Done") }
                }
                is Step.Failed -> {
                    Text(now.message)
                    Button(onClick = ::scan, modifier = Modifier.fillMaxWidth()) { Text("Scan again") }
                }
            }
        }
    }

    cap?.let { (numbers, answer) ->
        val (total, max) = numbers
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Match Library limit") },
            text = { Text("After this sync the Match Library here would hold $total matches, and it keeps $max.") },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { answer.complete(CapChoice.RAISE_LIMIT) }) { Text("Keep all (limit $total)") }
                    TextButton(onClick = { answer.complete(CapChoice.DELETE_OLDEST) }) { Text("Delete the oldest ${total - max} here") }
                    TextButton(onClick = { answer.complete(CapChoice.CANCEL) }) { Text("Cancel: change nothing here") }
                }
            },
        )
    }
}
