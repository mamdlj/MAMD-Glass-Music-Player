package com.mamd.glassmusic

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

private val Green = Color(0xFF1ED760)
private val Black = Color(0xFF080808)
private val Panel = Color(0xFF181818)
private val Muted = Color(0xFFB3B3B3)

data class Track(val uri: Uri, val name: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val player = ExoPlayer.Builder(this).build()
        setContent { MAMDPlayer(player) }
    }
}

@Composable
fun MAMDPlayer(player: ExoPlayer) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tracks by remember { mutableStateOf(listOf<Track>()) }
    var current by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var liked by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.map { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val raw = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
            Track(uri, raw?.takeIf { it.isNotBlank() } ?: "آهنگ بدون نام")
        }
        tracks = (tracks + added).distinctBy { it.uri }
        if (current == -1 && tracks.isNotEmpty()) current = 0
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.takeIf { it > 0 } ?: 0L
            playing = player.isPlaying
            delay(350)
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
    Column(
        Modifier.fillMaxSize().background(Black).verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("MAMD", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Text("Music player", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            }
            Surface(color = Color(0xFF242424), shape = CircleShape) {
                IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Default.Add, "افزودن آهنگ", tint = Color.White)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Surface(color = Green, shape = RoundedCornerShape(20.dp)) {
                Text("همه", color = Color.Black, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp))
            }
            Surface(color = Color(0xFF242424), shape = RoundedCornerShape(20.dp)) {
                Text("آهنگ‌های من", color = Color.White, modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp))
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("پیشنهاد امروز", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF245B3A), Color(0xFF102A1C), Color(0xFF161616)))),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(174.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Green, Color(0xFF087A3A), Color(0xFF06351E)))),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, null, tint = Color.Black, modifier = Modifier.size(92.dp))
                }
                Spacer(Modifier.height(15.dp))
                Text("YOUR MUSIC. YOUR MOMENT.", color = Color.White, fontSize = 12.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
            Text("MAMD • ORIGINAL", color = Color.White.copy(alpha = .8f), fontSize = 10.sp,
                modifier = Modifier.align(Alignment.BottomStart).padding(14.dp), letterSpacing = 1.5.sp)
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("در حال پخش", color = Muted, fontSize = 12.sp)
                Text(tracks.getOrNull(current)?.name ?: "انتخاب یک آهنگ", color = Color.White,
                    fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (current >= 0) "از کتابخانه گوشی" else "برای شروع، آهنگ اضافه کن", color = Muted, fontSize = 12.sp)
            }
            IconButton(onClick = { liked = !liked }) {
                Icon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "پسندیدن",
                    tint = if (liked) Green else Muted)
            }
        }
        Slider(
            value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
            onValueChange = { position = it.toLong() },
            onValueChangeFinished = { player.seekTo(position) },
            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Green, inactiveTrackColor = Color(0xFF535353))
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(time(position), color = Muted, fontSize = 10.sp)
            Text(time(duration), color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (tracks.isNotEmpty()) playTrack((current - 1).mod(tracks.size)) }) {
                Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(22.dp))
            Surface(color = Green, shape = CircleShape) {
                IconButton(onClick = {
                    if (current == -1 && tracks.isNotEmpty()) playTrack(0)
                    else if (player.isPlaying) player.pause() else if (current >= 0) player.play()
                }, modifier = Modifier.size(64.dp)) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "پخش یا توقف",
                        tint = Color.Black, modifier = Modifier.size(38.dp))
                }
            }
            Spacer(Modifier.width(22.dp))
            IconButton(onClick = { if (tracks.isNotEmpty()) playTrack((current + 1) % tracks.size) }) {
                Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("کتابخانه شما", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${tracks.size} آهنگ", color = Muted, fontSize = 12.sp)
            IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) { Icon(Icons.Default.AddCircle, null, tint = Green) }
        }
        if (tracks.isEmpty()) {
            Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LibraryMusic, null, tint = Muted, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("هنوز آهنگی اضافه نکردی", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("از دکمه + فایل‌های صوتی گوشی را انتخاب کن", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            tracks.forEachIndexed { index, track ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { playTrack(index) }
                    .padding(vertical = 9.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(7.dp))
                        .background(Brush.linearGradient(listOf(Green, Color(0xFF14532D)))),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MusicNote, null, tint = Color.Black, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.name, color = if (index == current) Green else Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("فایل صوتی محلی", color = Muted, fontSize = 11.sp)
                    }
                    if (index == current) Icon(Icons.Default.GraphicEq, null, tint = Green)
                    else Icon(Icons.Default.MoreHoriz, null, tint = Muted)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("MAMD Music player  •  نسخه 2", color = Color(0xFF777777), fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

fun time(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
