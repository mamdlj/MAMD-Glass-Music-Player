package com.mamd.glassmusic

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

private val Neon = Color(0xFF35F2A0)
private val Background = Color(0xFF070B12)
private val Muted = Color(0xFF9AA8B8)
private val Glass = Color(0xFF121C2A)

data class Track(val uri: Uri, val name: String, val artist: String)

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
    var scanMessage by remember { mutableStateOf("برای پیدا کردن آهنگ‌های گوشی، اجازه دسترسی بده") }

    fun scanLibrary() {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            scanMessage = "برای اسکن خودکار باید اجازه دسترسی به موسیقی را بدهی"
            return
        }
        val found = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        runCatching {
            context.contentResolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "آهنگ بدون نام"
                    val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "هنرمند ناشناس"
                    found.add(Track(Uri.withAppendedPath(collection, id.toString()), title, artist))
                }
            }
        }.onFailure { scanMessage = "اسکن موسیقی انجام نشد؛ دوباره تلاش کن" }
        tracks = found
        if (current !in tracks.indices) current = if (tracks.isNotEmpty()) 0 else -1
        scanMessage = if (found.isEmpty()) "هنوز آهنگی در حافظه گوشی پیدا نشد" else "${found.size} آهنگ از گوشی پیدا شد"
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanLibrary() else scanMessage = "بدون اجازه دسترسی، اسکن خودکار ممکن نیست"
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val imported = uris.map { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            Track(uri, uri.lastPathSegment?.substringAfterLast(':') ?: "آهنگ انتخاب‌شده", "فایل انتخاب‌شده")
        }
        tracks = (tracks + imported).distinctBy { it.uri }
        if (current < 0 && tracks.isNotEmpty()) current = 0
        scanMessage = "${tracks.size} آهنگ در کتابخانه"
    }

    LaunchedEffect(Unit) {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) scanLibrary()
        else permissionLauncher.launch(permission)
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = player.duration.takeIf { it > 0 } ?: 0L
            playing = player.isPlaying
            delay(300)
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
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101D2D), Background, Color(0xFF05070C))))
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("MAMD", color = Neon, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Text("Music player", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text("YOUR SOUND. YOUR SPACE.", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            Surface(shape = CircleShape, color = Color(0xFF1C2B3C), modifier = Modifier.border(1.dp, Neon.copy(.35f), CircleShape)) {
                IconButton(onClick = { scanLibrary() }) { Icon(Icons.Default.Refresh, "اسکن دوباره", tint = Neon) }
            }
        }

        Spacer(Modifier.height(20.dp))
        Box(
            Modifier.fillMaxWidth().height(270.dp).shadow(22.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1D8065), Color(0xFF173C59), Color(0xFF111827))))
                .border(1.dp, Color.White.copy(.18f), RoundedCornerShape(30.dp))
        ) {
            Box(Modifier.size(210.dp).offset(x = 205.dp, y = (-45).dp).clip(CircleShape).background(Neon.copy(.10f)))
            Box(Modifier.size(150.dp).offset(x = (-45).dp, y = 165.dp).clip(CircleShape).background(Color(0xFF60A5FA).copy(.13f)))
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(145.dp).graphicsLayer { rotationY = -17f; rotationX = 8f; shadowElevation = 28f }
                        .shadow(25.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFB8FFE0), Color(0xFF26C98A), Color(0xFF075A48))))
                        .border(1.dp, Color.White.copy(.5f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.GraphicEq, null, tint = Color(0xFF05291F), modifier = Modifier.size(86.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text("SOUND IN 3D", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Text("A PREMIUM LISTENING EXPERIENCE", color = Color.White.copy(.7f), fontSize = 8.sp, letterSpacing = 1.2.sp)
            }
            Surface(color = Color.Black.copy(.22f), shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.BottomStart).padding(15.dp)) {
                Text("MAMD • ORIGINAL", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), letterSpacing = 1.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        Surface(color = Glass.copy(.95f), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color.White.copy(.08f), RoundedCornerShape(24.dp))) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("NOW PLAYING", color = Neon, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(tracks.getOrNull(current)?.name ?: "هنوز آهنگی پخش نشده", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tracks.getOrNull(current)?.artist ?: "کتابخانه موسیقی گوشی", color = Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.Album, null, tint = Neon, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(10.dp))
                Slider(
                    value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
                    onValueChange = { position = it.toLong() },
                    onValueChangeFinished = { player.seekTo(position) },
                    valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Neon, inactiveTrackColor = Color(0xFF354355))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(time(position), color = Muted, fontSize = 10.sp)
                    Text(time(duration), color = Muted, fontSize = 10.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (tracks.isNotEmpty()) playTrack((current - 1).mod(tracks.size)) }) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                    Spacer(Modifier.width(22.dp))
                    Surface(shape = CircleShape, color = Neon, modifier = Modifier.shadow(12.dp, CircleShape)) {
                        IconButton(onClick = {
                            if (current < 0 && tracks.isNotEmpty()) playTrack(0)
                            else if (player.isPlaying) player.pause() else if (current >= 0) player.play()
                        }, modifier = Modifier.size(62.dp)) {
                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "پخش یا توقف", tint = Color(0xFF06251B), modifier = Modifier.size(36.dp))
                        }
                    }
                    Spacer(Modifier.width(22.dp))
                    IconButton(onClick = { if (tracks.isNotEmpty()) playTrack((current + 1) % tracks.size) }) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("کتابخانه موسیقی", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(scanMessage, color = Muted, fontSize = 11.sp)
            }
            Text("${tracks.size} TRACKS", color = Neon, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) { Icon(Icons.Default.FolderOpen, "انتخاب فایل", tint = Neon) }
        }
        Spacer(Modifier.height(8.dp))
        if (tracks.isEmpty()) {
            Surface(color = Glass, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LibraryMusic, null, tint = Neon, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("آهنگی پیدا نشد", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("اسکن دوباره را بزن یا فایل صوتی را دستی اضافه کن", color = Muted, fontSize = 11.sp)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                itemsIndexed(tracks, key = { _, track -> track.uri.toString() }) { index, track ->
                    Surface(
                        color = if (index == current) Color(0xFF153C34) else Glass,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().clickable { playTrack(index) }
                            .border(1.dp, if (index == current) Neon.copy(.35f) else Color.White.copy(.04f), RoundedCornerShape(16.dp))
                    ) {
                        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Neon, Color(0xFF087A67)))), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.MusicNote, null, tint = Color(0xFF05291F), modifier = Modifier.size(25.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(track.name, color = if (index == current) Neon else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (index == current) Icon(Icons.Default.GraphicEq, null, tint = Neon)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("MAMD MUSIC PLAYER  •  DESIGNED IN 3D", color = Color(0xFF637386), fontSize = 9.sp, letterSpacing = 1.2.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

fun time(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
