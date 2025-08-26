package com.varun.mediahouse

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.varun.mediahouse.playback.PlayerService
import androidx.core.net.toUri
import com.varun.mediahouse.ui.theme.MediaHouseTheme
import kotlinx.coroutines.guava.await

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MediaHouseTheme { PlayerScreen() }
        }
    }
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen() {
    val context = LocalContext.current
    rememberCoroutineScope()

    var controller by remember { mutableStateOf<MediaController?>(null) }
    LaunchedEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, PlayerService::class.java))
        controller = MediaController.Builder(context, token).buildAsync().await()
    }


    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var title by remember { mutableStateOf("Nothing Playing") }
    var artist by remember { mutableStateOf("") }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onEvents(player: Player, events: Player.Events) {
                durationMs = player.duration.coerceAtLeast(0L)
                positionMs = player.currentPosition.coerceAtLeast(0L)
                val md = player.mediaMetadata
                title = md.title?.toString() ?: title
                artist = md.artist?.toString() ?: artist
            }
        }
        controller?.addListener(listener)
        onDispose { controller?.removeListener(listener) }
    }

    val onPlayLocal: () -> Unit = {
        controller?.let { c ->
            val item = MediaItem.Builder()
                .setUri("android.resource://${context.packageName}/${R.raw.butterfly_dance}".toUri())
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle("Butterfly Dance").setArtist("cryogeneye").build()
                ).build()
            c.setMediaItem(item); c.prepare(); c.play()
        }
    }
    val onPlayRemote: () -> Unit = {
        controller?.let { c ->
            val url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
            val item = MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle("Remote MP3 (Sample)").setArtist("Test Artist").build()
                ).build()
            c.setMediaItem(item); c.prepare(); c.play()
        }
    }

    Scaffold(

        snackbarHost = { SnackbarHost(remember { SnackbarHostState() }) }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onPlayLocal,
                    modifier = Modifier.weight(1f)
                ) { Text("Play Local") }

                OutlinedButton(
                    onClick = onPlayRemote,
                    modifier = Modifier.weight(1f)
                ) { Text("Play Remote") }
            }

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    if (artist.isNotBlank()) {
                        Text(artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Column {
                        val sliderPos by remember(positionMs, durationMs) {
                            mutableFloatStateOf(if (durationMs > 0) positionMs / durationMs.toFloat() else 0f)
                        }
                        Slider(
                            value = sliderPos,
                            onValueChange = { fraction ->
                            },
                            onValueChangeFinished = {
                                controller?.let { c ->
                                    if (durationMs > 0) {
                                        val newPos = (sliderPos * durationMs).toLong()
                                        c.seekTo(newPos)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "Scrub playback position" }
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatTime(positionMs), style = MaterialTheme.typography.labelSmall)
                            Text(formatTime(durationMs), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Playback controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { controller?.seekBack() },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "Back 10s")
                        }
                        FilledIconButton(
                            onClick = {
                                val c = controller ?: return@FilledIconButton
                                if (c.isPlaying) c.pause() else c.play()
                            },
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play"
                            )
                        }
                        IconButton(
                            onClick = { controller?.seekForward() },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "Forward 10s")
                        }
                    }

                    // Speed menu
                    var open by remember { mutableStateOf(false) }
                    var speed by remember { mutableFloatStateOf(1.0f) }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Speed", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick = { open = true }) { Text("${speed}x") }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("${s}x") },
                                    onClick = {
                                        speed = s
                                        controller?.setPlaybackSpeed(s)
                                        open = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
