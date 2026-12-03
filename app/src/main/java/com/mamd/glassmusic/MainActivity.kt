package com.mamd.glassmusic

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

data class Track(val uri: Uri, val name: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val player = ExoPlayer.Builder(this).build()
        setContent { GlassPlayer(player) }
    }
}

@Composable
fun GlassPlayer(player: ExoPlayer) {
    val context = LocalContext.current
    var tracks by remember { mutableStateOf(listOf<Track>()) }
    var current by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val added = uris.map { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            Track(uri, uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "آهنگ")
        }
        tracks = (tracks + added).distinctBy { it.uri }
        if (current == -1 && tracks.isNotEmpty()) current = 0
    }

    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.takeIf { it > 0 } ?: 0L
            playing = player.isPlaying
            delay(400)
        }
    }

    fun playTrack(index: Int) {
        if (index !in tracks.indices) return
        current = index
        player.setMediaItem(MediaItem.fromUri(tracks[index].uri))
        player.prepare()
        player.play()
        playing = true
    }

    val bg = Brush.linearGradient(listOf(Color(0xFF080D1C), Color(0xFF22204A), Color(0xFF101A32)))
    Box(Modifier.fillMaxSize().background(bg)) {
        Box(Modifier.offset(x = (-65).dp, y = 95.dp).size(190.dp).background(Color(0x554F46E5), CircleShape))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 55.dp, y = (-100).dp).size(220.dp).background(Color(0x5538BDF8), CircleShape))
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("MAMD", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                    Text("GLASS MUSIC", color = Color(0xFFB8C5E8), fontSize = 11.sp, letterSpacing = 2.sp)
                }
                Surface(color = Color(0x22FFFFFF), shape = CircleShape) {
                    IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Default.Add, contentDescription = "افزودن آهنگ", tint = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            GlassCard(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("اکنون در حال پخش", color = Color(0xFFB9C5E7), fontSize = 13.sp)
                    Spacer(Modifier.height(20.dp))
                    Box(
                        Modifier.size(205.dp).background(
                            Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF2563EB), Color(0xFF0EA5E9))),
                            RoundedCornerShape(30.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(92.dp))
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(
                        tracks.getOrNull(current)?.name ?: "هنوز آهنگی انتخاب نشده",
                        color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(if (current >= 0) "فایل محلی" else "برای شروع، آهنگ اضافه کن",
                        color = Color(0xFFB9C5E7), fontSize = 12.sp)
                    Spacer(Modifier.height(20.dp))
                    Slider(
                        value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                        onValueChange = { position = it.toLong() },
                        onValueChangeFinished = { player.seekTo(position) },
                        valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF9B8CFF), inactiveTrackColor = Color(0x55FFFFFF))
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(time(position), color = Color(0xFFB9C5E7), fontSize = 11.sp)
                        Text(time(duration), color = Color(0xFFB9C5E7), fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        IconButton(onClick = { if (tracks.isNotEmpty()) playTrack((current - 1).mod(tracks.size)) }) {
                            Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Surface(color = Color.White, shape = CircleShape) {
                            IconButton(onClick = {
                                if (current == -1 && tracks.isNotEmpty()) playTrack(0)
                                else if (player.isPlaying) player.pause() else player.play()
                            }, modifier = Modifier.size(62.dp)) {
                                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "پخش یا توقف", tint = Color(0xFF171A36), modifier = Modifier.size(34.dp))
                            }
                        }
                        IconButton(onClick = { if (tracks.isNotEmpty()) playTrack((current + 1) % tracks.size) }) {
                            Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("لیست آهنگ‌ها", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${tracks.size} آهنگ", color = Color(0xFFB9C5E7), fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            GlassCard(Modifier.fillMaxWidth().height(170.dp)) {
                if (tracks.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("با دکمه + آهنگ‌های گوشی را اضافه کن", color = Color(0xFFB9C5E7), fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(8.dp)) {
                        itemsIndexed(tracks) { index, track ->
                            Row(
                                Modifier.fillMaxWidth().clickable { playTrack(index) }.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MusicNote, null, tint = Color(0xFFB8A7FF))
                                Spacer(Modifier.width(10.dp))
                                Text(track.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (index == current) Icon(Icons.Default.GraphicEq, null, tint = Color(0xFFB8A7FF))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        color = Color(0x24FFFFFF),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
        content = content
    )
}

fun time(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
