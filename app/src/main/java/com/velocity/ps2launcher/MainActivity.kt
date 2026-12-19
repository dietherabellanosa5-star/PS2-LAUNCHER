package com.velocity.ps2launcher

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import android.widget.Toast
import kotlinx.coroutines.delay

private val bg = Color(0xFF090D1A)
private val panel = Color(0xFF17213A)
private val cyan = Color(0xFF69DFFF)
private data class Game(val uri: Uri, val name: String, val addedAt: Long = 0L)
private data class CatalogueGame(val title: String, val year: String, val genre: String, val studio: String)
private data class DownloadEntry(val id: Long, val title: String, val detail: String, val active: Boolean, val progress: Int?)

private val ps2Catalogue = listOf(
    CatalogueGame("Grand Theft Auto: San Andreas", "2004", "Open-world action", "Rockstar North"),
    CatalogueGame("God of War", "2005", "Action adventure", "Santa Monica Studio"),
    CatalogueGame("God of War II", "2007", "Action adventure", "Santa Monica Studio"),
    CatalogueGame("Gran Turismo 4", "2004", "Racing", "Polyphony Digital"),
    CatalogueGame("Shadow of the Colossus", "2005", "Action adventure", "Team Ico"),
    CatalogueGame("Ratchet & Clank: Up Your Arsenal", "2004", "Platform action", "Insomniac Games"),
    CatalogueGame("Jak 3", "2004", "Platform action", "Naughty Dog"),
    CatalogueGame("Tekken 5", "2004", "Fighting", "Namco"),
    CatalogueGame("Need for Speed: Most Wanted", "2005", "Street racing", "EA Black Box"),
    CatalogueGame("Tony Hawk's Underground 2", "2004", "Skateboarding", "Neversoft"),
    CatalogueGame("Burnout 3: Takedown", "2004", "Arcade racing", "Criterion Games"),
    CatalogueGame("Metal Gear Solid 3: Snake Eater", "2004", "Stealth action", "Konami"),
    CatalogueGame("Okami", "2006", "Action adventure", "Clover Studio"),
    CatalogueGame("Final Fantasy X", "2001", "Role-playing", "Square"),
    CatalogueGame("Kingdom Hearts II", "2005", "Action role-playing", "Square Enix"),
    CatalogueGame("Persona 4", "2008", "Role-playing", "Atlus"),
    CatalogueGame("Persona 3 FES", "2007", "Role-playing", "Atlus"),
    CatalogueGame("Dragon Quest VIII: Journey of the Cursed King", "2004", "Role-playing", "Level-5"),
    CatalogueGame("Disgaea: Hour of Darkness", "2003", "Tactical role-playing", "Nippon Ichi Software"),
    CatalogueGame("Devil May Cry 3: Dante's Awakening", "2005", "Action adventure", "Capcom"),
    CatalogueGame("Resident Evil 4", "2005", "Survival action", "Capcom"),
    CatalogueGame("Silent Hill 2", "2001", "Survival horror", "Team Silent"),
    CatalogueGame("Ratchet & Clank: Going Commando", "2003", "Platform action", "Insomniac Games"),
    CatalogueGame("Jak II", "2003", "Platform action", "Naughty Dog"),
    CatalogueGame("Sly 2: Band of Thieves", "2004", "Stealth platformer", "Sucker Punch Productions"),
    CatalogueGame("Prince of Persia: The Sands of Time", "2003", "Action adventure", "Ubisoft Montreal"),
    CatalogueGame("Prince of Persia: Warrior Within", "2004", "Action adventure", "Ubisoft Montreal"),
    CatalogueGame("Beyond Good & Evil", "2003", "Action adventure", "Ubisoft Montpellier"),
    CatalogueGame("SSX 3", "2003", "Snowboarding", "EA Canada"),
    CatalogueGame("Tony Hawk's American Wasteland", "2005", "Skateboarding", "Neversoft"),
    CatalogueGame("NBA Street Vol. 2", "2003", "Sports", "EA Canada"),
    CatalogueGame("Madden NFL 2005", "2004", "Sports", "EA Tiburon"),
    CatalogueGame("WWE SmackDown! Here Comes the Pain", "2003", "Wrestling", "Yuke's"),
    CatalogueGame("Virtua Fighter 4: Evolution", "2003", "Fighting", "Sega AM2"),
    CatalogueGame("Soulcalibur II", "2003", "Fighting", "Project Soul"),
    CatalogueGame("TimeSplitters 2", "2002", "First-person shooter", "Free Radical Design"),
    CatalogueGame("SOCOM II: U.S. Navy SEALs", "2003", "Tactical shooter", "Zipper Interactive"),
    CatalogueGame("Ace Combat 5: The Unsung War", "2004", "Flight combat", "Project Aces"),
    CatalogueGame("SSX Tricky", "2001", "Snowboarding", "EA Canada"),
    CatalogueGame("Ico", "2001", "Puzzle adventure", "Team Ico")
)


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Screen() }
    }
}

@Composable
fun Screen() {
    val ctx = LocalContext.current
    val dm = remember { ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager }
    val prefs = remember { ctx.getSharedPreferences("ps2_library", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf("HOME") }
    var games by remember { mutableStateOf(listOf<Game>()) }
    var search by remember { mutableStateOf("") }
    var librarySearch by remember { mutableStateOf("") }
    var librarySortByName by remember { mutableStateOf(true) }
    var downloadFilter by remember { mutableStateOf("ALL") }
    var downloadSearch by remember { mutableStateOf("") }
    var catalogueSearch by remember { mutableStateOf("") }
    var selectedCatalogueGame by remember { mutableStateOf<CatalogueGame?>(null) }
    var gamePendingRemoval by remember { mutableStateOf<Game?>(null) }
    var selectedLibraryGame by remember { mutableStateOf<Game?>(null) }
    var catalogueGenre by remember { mutableStateOf("ALL") }
    var catalogueSortByYear by remember { mutableStateOf(false) }
    var showDownload by remember { mutableStateOf(false) }
    var downloadUrl by remember { mutableStateOf("") }
    var downloadName by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Downloads are checked when you open or refresh this screen.") }

    fun refreshDownloads() {
        val saved = prefs.getStringSet("imported_games", emptySet()) ?: emptySet()
        val imported = saved.mapNotNull { item ->
            val parts = item.split("|", limit = 3)
            if (parts.size < 2 || parts[0].isBlank()) null else runCatching {
                val timestamp = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                val name = if (parts.size >= 3) parts[2] else parts[1]
                Game(Uri.parse(parts[0]), name, timestamp)
            }.getOrNull()
        }
        val ids = prefs.getStringSet("download_ids", emptySet()) ?: emptySet()
        val found = mutableListOf<Game>()
        ids.forEach { raw ->
            val id = raw.toLongOrNull() ?: return@forEach
            val cursor = dm.query(DownloadManager.Query().setFilterById(id))
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    val state = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val title = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)) ?: "Downloaded PS2 game"
                    if (state == DownloadManager.STATUS_SUCCESSFUL) {
                        val modifiedIndex = c.getColumnIndex(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP)
                        val addedAt = if (modifiedIndex >= 0) c.getLong(modifiedIndex) else 0L
                        dm.getUriForDownloadedFile(id)?.let { found.add(Game(it, "Downloaded: " + title, addedAt)) }
                    } else if (state == DownloadManager.STATUS_FAILED) {
                        status = "A download failed. Check the URL and try again."
                    } else {
                        val downloaded = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        status = if (total > 0L) {
                            val percent = ((downloaded * 100L) / total).coerceIn(0L, 100L)
                            "Downloading $title • $percent%"
                        } else {
                            "Downloading $title • ${if (downloaded > 0L) String.format(java.util.Locale.US, "%.1f MB", downloaded / (1024.0 * 1024.0)) else "starting"}"
                        }
                    }
                }
            }
        }
        val hidden = prefs.getStringSet("hidden_games", emptySet()) ?: emptySet()
        games = (imported + found).distinctBy { it.uri }.filterNot { it.uri.toString() in hidden }
    }

    fun removeGame(game: Game) {
        games = games.filterNot { it.uri == game.uri }
        val imported = (prefs.getStringSet("imported_games", emptySet()) ?: emptySet()).toMutableSet()
        imported.removeAll { it.substringBefore("|") == game.uri.toString() }
        val hidden = (prefs.getStringSet("hidden_games", emptySet()) ?: emptySet()).toMutableSet()
        hidden.add(game.uri.toString())
        prefs.edit().putStringSet("imported_games", imported).putStringSet("hidden_games", hidden).apply()
        status = "Removed from My Library. The original file was not deleted."
    }

    LaunchedEffect(tab) {
        if (tab == "LIBRARY" || tab == "DOWNLOADS") {
            while (true) {
                refreshDownloads()
                delay(1500)
            }
        }
    }

    LaunchedEffect(Unit) {
        val saved = prefs.getStringSet("imported_games", emptySet()) ?: emptySet()
        val restored = saved.mapNotNull { item ->
            val parts = item.split("|", limit = 3)
            if (parts.size < 2 || parts[0].isBlank()) null else runCatching {
                val timestamp = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                val name = if (parts.size >= 3) parts[2] else parts[1]
                Game(Uri.parse(parts[0]), name, timestamp)
            }.getOrNull()
        }
        games = restored
        refreshDownloads()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val ix = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && ix >= 0) c.getString(ix) else null
            } ?: "PS2 game"
            if (games.none { it.uri == uri }) {
                games = games + Game(uri, name)
                val saved = (prefs.getStringSet("imported_games", emptySet()) ?: emptySet()).toMutableSet()
                saved.add(uri.toString() + "|" + System.currentTimeMillis() + "|" + name)
                val hidden = (prefs.getStringSet("hidden_games", emptySet()) ?: emptySet()).toMutableSet()
                hidden.remove(uri.toString())
                prefs.edit().putStringSet("imported_games", saved).putStringSet("hidden_games", hidden).apply()
            }
        }
    }

    fun queueDownload() {
        val url = downloadUrl.trim()
        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        if (parsed == null || parsed.scheme !in listOf("https", "http") || parsed.host.isNullOrBlank()) {
            status = "Enter a valid direct HTTPS or HTTP file URL."
            return
        }
        val requestedName = downloadName.trim().ifBlank { "PS2 homebrew game" }
        val urlExtension = parsed.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val knownGameExtensions = setOf("iso", "chd", "cso", "zso")
        val name = if (requestedName.substringAfterLast('.', "").isBlank() && urlExtension in knownGameExtensions) {
            "$requestedName.$urlExtension"
        } else requestedName
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "PS2_download" }
        runCatching {
            val request = DownloadManager.Request(parsed)
                .setTitle(name)
                .setDescription("PS2 Launcher authorized file download")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "PS2Launcher/" + safeName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
            val id = dm.enqueue(request)
            val ids = (prefs.getStringSet("download_ids", emptySet()) ?: emptySet()).toMutableSet()
            ids.add(id.toString())
            prefs.edit().putStringSet("download_ids", ids).apply()
            status = "Download queued: $name"
            showDownload = false
            downloadUrl = ""
            downloadName = ""
            tab = "LIBRARY"
        }.onFailure { status = "Could not start download: ${it.message ?: "unknown error"}" }
    }

    val apps = remember {
        val pm = ctx.packageManager
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo }.filter { it.packageName != ctx.packageName }.distinctBy { it.packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
    }

    MaterialTheme {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF15264B), bg, Color(0xFF080A12))))) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("PS2", color = Color.White, fontSize = 35.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
                        Text("LIVING ROOM SYSTEM", color = cyan, fontSize = 9.sp, letterSpacing = 3.sp)
                    }
                    Text("ANDROID EDITION", color = cyan, fontSize = 9.sp)
                }
                Spacer(Modifier.height(17.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("HOME", "DISCOVER", "LIBRARY", "DOWNLOADS", "APPS", "SETTINGS").forEach { t ->
                        Surface(color = if (tab == t) cyan else panel, shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.width(72.dp).clickable { tab = t }) {
                            Text(t, color = if (tab == t) bg else Color.LightGray, fontSize = 8.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
                Spacer(Modifier.height(17.dp))
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                ) {
                when (tab) {
                    "HOME" -> {
                        Surface(color = panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp)) {
                                Text("YOUR PS2 HUB", color = cyan, fontSize = 10.sp, letterSpacing = 2.sp)
                                Text("Discover.\nCollect. Play.", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
                                Text("A console-style home for your legally obtained PS2 games.", color = Color.LightGray, fontSize = 12.sp)
                                Spacer(Modifier.height(13.dp))
                                Button(onClick = { tab = "DISCOVER" }, colors = ButtonDefaults.buttonColors(containerColor = cyan, contentColor = bg)) {
                                    Text("EXPLORE HOMEbrew")
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tile("MY LIBRARY", "${games.size} games", Modifier.weight(1f)) { tab = "LIBRARY" }
                            Tile("ANDROID APPS", "${apps.size} apps", Modifier.weight(1f)) { tab = "APPS" }
                        }
                        Spacer(Modifier.height(13.dp))
                        Text("Downloads and imported files appear in My Library. A compatible PS2 emulator is required to play them.", color = Color.Gray, fontSize = 11.sp)
                    }
                    "DISCOVER" -> {
                        Text("DISCOVER GAMES", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("A safe home for independent PS2 homebrew and demos.", color = Color.LightGray, fontSize = 11.sp)
                        Spacer(Modifier.height(12.dp))
                        Surface(color = panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("PS2 HOMEBREW", color = cyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Community-made games, demos and open projects. Only download files that the creator explicitly makes available for distribution.", color = Color.LightGray, fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { showDownload = true }, colors = ButtonDefaults.buttonColors(containerColor = cyan, contentColor = bg)) {
                                    Icon(Icons.Default.Download, null); Spacer(Modifier.width(6.dp)); Text("ADD OFFICIAL DOWNLOAD")
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Surface(color = panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text("PS2 GAME CATALOGUE", color = cyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Browse classic PlayStation 2 releases. These are catalogue details only; no commercial game files are hosted or distributed.", color = Color.LightGray, fontSize = 11.sp)
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = catalogueSearch,
                                    onValueChange = { catalogueSearch = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Search title, genre or studio") },
                                    singleLine = true
                                )
                                val categories = listOf("ALL", "ACTION", "RACING", "SPORTS", "RPG", "FIGHTING")
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    categories.forEach { category ->
                                        val active = catalogueGenre == category
                                        Surface(
                                            color = if (active) cyan else Color(0xFF25314A),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.clickable { catalogueGenre = category }
                                        ) {
                                            Text(category, color = if (active) bg else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (catalogueSortByYear) "SORT: OLDEST FIRST" else "SORT: TITLE A-Z", color = Color.LightGray, fontSize = 9.sp)
                                    TextButton(onClick = { catalogueSortByYear = !catalogueSortByYear }) { Text("CHANGE SORT", color = cyan, fontSize = 9.sp) }
                                }
                                val listedGames = ps2Catalogue.filter { game ->
                                    val matchesSearch = game.title.contains(catalogueSearch, true) ||
                                        game.genre.contains(catalogueSearch, true) ||
                                        game.studio.contains(catalogueSearch, true) ||
                                        game.year.contains(catalogueSearch, true)
                                    val matchesCategory = when (catalogueGenre) {
                                        "ACTION" -> game.genre.contains("action", true) || game.genre.contains("stealth", true)
                                        "RACING" -> game.genre.contains("racing", true)
                                        "SPORTS" -> game.genre.contains("sports", true) || game.genre.contains("skateboarding", true) || game.genre.contains("snowboarding", true) || game.genre.contains("wrestling", true)
                                        "RPG" -> game.genre.contains("role-playing", true)
                                        "FIGHTING" -> game.genre.contains("fighting", true)
                                        else -> true
                                    }
                                    matchesSearch && matchesCategory
                                }.let { filtered ->
                                    if (catalogueSortByYear) filtered.sortedBy { it.year.toIntOrNull() ?: 0 }
                                    else filtered.sortedBy { it.title.lowercase() }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("${listedGames.size} TITLES", color = cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                listedGames.forEach { game ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { selectedCatalogueGame = game },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.SportsEsports, null, tint = cyan, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.width(9.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(game.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                            Text("${game.year} • ${game.genre}", color = Color.LightGray, fontSize = 10.sp)
                                            Text(game.studio, color = Color.Gray, fontSize = 9.sp)
                                        }
                                        Text("PS2", color = cyan, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                    }
                                    Divider(color = Color(0xFF293650))
                                }
                                if (listedGames.isEmpty()) {
                                    Text("NO MATCHING TITLES", color = Color.Gray, fontSize = 11.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Surface(color = panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("SKATEBOARDING GAMES", color = cyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("SKATE 3", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("NOT AVAILABLE FOR PS2 • Skate 3 was released for PlayStation 3 and Xbox 360. There is no official PS2 edition to download or launch.", color = Color(0xFFFFC66D), fontSize = 11.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("PS2 ALTERNATIVES", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("Tony Hawk's Underground 2  •  PS2", color = Color.LightGray, fontSize = 12.sp)
                                Text("Tony Hawk's American Wasteland  •  PS2", color = Color.LightGray, fontSize = 12.sp)
                                Spacer(Modifier.height(5.dp))
                                Text("These are catalogue entries only. Import a legally obtained game file into My Library; the launcher does not provide commercial game downloads.", color = Color.Gray, fontSize = 10.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(status, color = cyan, fontSize = 10.sp)
                    }
                    "LIBRARY" -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("MY GAME LIBRARY", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Row {
                                IconButton(onClick = { refreshDownloads() }) { Icon(Icons.Default.Refresh, null, tint = cyan) }
                                IconButton(onClick = { picker.launch(arrayOf("*/*")) }) { Icon(Icons.Default.Add, null, tint = cyan) }
                            }
                        }
                        Text("Imported files and completed authorized downloads. Supported formats depend on your emulator.", color = Color.LightGray, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(status, color = cyan, fontSize = 10.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = librarySearch,
                            onValueChange = { librarySearch = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search your library") },
                            singleLine = true
                        )
                        val visibleGames = games.filter { it.name.contains(librarySearch, true) }
                            .let { filtered -> if (librarySortByName) filtered.sortedBy { it.name.lowercase() } else filtered.sortedByDescending { it.addedAt } }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${visibleGames.size} FILES", color = cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { librarySortByName = !librarySortByName }) {
                                Text(if (librarySortByName) "SORT: A-Z" else "SORT: RECENT", color = cyan, fontSize = 9.sp)
                            }
                        }
                        if (games.isEmpty()) Empty("LIBRARY EMPTY", "Import a game file or add an authorized download from Discover.")
                        else if (visibleGames.isEmpty()) Empty("NO MATCHES", "Try another file name.")
                        else visibleGames.chunked(2).forEach { gameRow ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                gameRow.forEach { game ->
                                    val fileInfo = remember(game.uri) {
                                        val extension = game.name.substringAfterLast('.', "").lowercase()
                                        val format = when (extension) {
                                            "iso" -> "ISO image"
                                            "chd" -> "CHD image"
                                            "cso" -> "Compressed ISO"
                                            "zso" -> "ZSO image"
                                            "bin" -> "BIN file"
                                            "cue" -> "CUE track sheet"
                                            else -> if (extension.isBlank()) "No extension" else extension.uppercase() + " file"
                                        }
                                        val mime = runCatching { ctx.contentResolver.getType(game.uri) }.getOrNull() ?: "Unknown MIME type"
                                        val bytes = runCatching {
                                            ctx.contentResolver.query(game.uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                                                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                                                if (cursor.moveToFirst() && index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else -1L
                                            } ?: -1L
                                        }.getOrDefault(-1L)
                                        val size = if (bytes < 0) "Size unavailable" else if (bytes >= 1024L * 1024L * 1024L) String.format(java.util.Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0)) else String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
                                        format + " • " + size
                                    }
                                    Surface(color = panel, shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier.weight(1f).clickable {
                                            val extension = game.name.substringAfterLast('.', "").lowercase()
                                            val supported = extension in setOf("iso", "chd", "cso", "zso")
                                            if (!supported) {
                                                Toast.makeText(ctx, "This file extension may not be supported by your PS2 emulator.", Toast.LENGTH_LONG).show()
                                            }
                                            val i = Intent(Intent.ACTION_VIEW)
                                                .setDataAndType(game.uri, "application/octet-stream")
                                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            val handlers = ctx.packageManager.queryIntentActivities(i, 0)
                                            if (handlers.isEmpty()) {
                                                Toast.makeText(ctx, "No compatible app found. Install a PS2 emulator and try again.", Toast.LENGTH_LONG).show()
                                            } else {
                                                runCatching { ctx.startActivity(Intent.createChooser(i, "Open with PS2 emulator")) }
                                            }
                                        }) {
                                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            CoverArt(game.name, Modifier.fillMaxWidth().height(118.dp))
                                            Spacer(Modifier.height(8.dp))
                                            Text(game.name, color = Color.White, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text(fileInfo, color = Color.LightGray, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("OPEN", color = cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                IconButton(onClick = { selectedLibraryGame = game }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Default.Info, contentDescription = "Game file details", tint = cyan, modifier = Modifier.size(17.dp))
                                                }
                                                IconButton(onClick = { gamePendingRemoval = game }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove from library", tint = Color(0xFFFF8A8A), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                if (gameRow.size == 1) Spacer(Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(9.dp))
                        }
                    }
                    "DOWNLOADS" -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("DOWNLOAD MANAGER", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { refreshDownloads() }) { Icon(Icons.Default.Refresh, null, tint = cyan) }
                        }
                        Text("Track files queued by PS2 Launcher. Cancelling a transfer does not remove files already saved.", color = Color.LightGray, fontSize = 11.sp)
                        Spacer(Modifier.height(10.dp))
                        val downloadIds = (prefs.getStringSet("download_ids", emptySet()) ?: emptySet()).toList().mapNotNull { it.toLongOrNull() }
                        val entries = downloadIds.mapNotNull { id ->
                            runCatching {
                                dm.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                                    if (!cursor.moveToFirst()) null else {
                                        val titleIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                                        val stateIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                                        val bytesIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                                        val totalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                                        val title = if (titleIndex >= 0) cursor.getString(titleIndex) ?: "PS2 download" else "PS2 download"
                                        val state = if (stateIndex >= 0) cursor.getInt(stateIndex) else DownloadManager.STATUS_FAILED
                                        val downloaded = if (bytesIndex >= 0) cursor.getLong(bytesIndex) else 0L
                                        val total = if (totalIndex >= 0) cursor.getLong(totalIndex) else -1L
                                        val detail = when (state) {
                                            DownloadManager.STATUS_PENDING -> "Waiting for network"
                                            DownloadManager.STATUS_RUNNING -> if (total > 0L) "Downloading • ${(downloaded * 100L / total).coerceIn(0L, 100L)}%" else "Downloading"
                                            DownloadManager.STATUS_PAUSED -> "Paused • waiting to resume"
                                            DownloadManager.STATUS_SUCCESSFUL -> "Completed • available in My Library"
                                            DownloadManager.STATUS_FAILED -> "Failed • check the source URL"
                                            else -> "Status unavailable"
                                        }
                                        DownloadEntry(id, title, detail, state == DownloadManager.STATUS_PENDING || state == DownloadManager.STATUS_RUNNING || state == DownloadManager.STATUS_PAUSED, if (total > 0L && state == DownloadManager.STATUS_RUNNING) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else null)
                                    }
                                }
                            }.getOrNull()
                        }.sortedByDescending { it.id }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("DOWNLOAD ACTIVITY", color = cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                val finished = entries.filterNot { it.active }.map { it.id }.toSet()
                                val updated = (prefs.getStringSet("download_ids", emptySet()) ?: emptySet()).toMutableSet()
                                updated.removeAll { it.toLongOrNull() in finished }
                                prefs.edit().putStringSet("download_ids", updated).apply()
                                refreshDownloads()
                            }, enabled = entries.any { !it.active }) {
                                Text("CLEAR FINISHED", color = if (entries.any { !it.active }) cyan else Color.Gray, fontSize = 9.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("ALL", "ACTIVE", "COMPLETED", "FAILED").forEach { filter ->
                                val count = when (filter) {
                                    "ACTIVE" -> entries.count { it.active }
                                    "COMPLETED" -> entries.count { it.detail.startsWith("Completed") }
                                    "FAILED" -> entries.count { it.detail.startsWith("Failed") }
                                    else -> entries.size
                                }
                                TextButton(onClick = { downloadFilter = filter }, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)) {
                                    Text("$filter $count", color = if (downloadFilter == filter) cyan else Color.LightGray, fontSize = 9.sp, fontWeight = if (downloadFilter == filter) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = downloadSearch,
                            onValueChange = { downloadSearch = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search downloads") },
                            singleLine = true
                        )
                        Spacer(Modifier.height(6.dp))
                        val visibleEntries = entries.filter { entry ->
                            entry.title.contains(downloadSearch, true) && when (downloadFilter) {
                                "ACTIVE" -> entry.active
                                "COMPLETED" -> entry.detail.startsWith("Completed")
                                "FAILED" -> entry.detail.startsWith("Failed")
                                else -> true
                            }
                        }
                        if (visibleEntries.isEmpty()) {
                            Empty("NO DOWNLOADS", "Nothing matches this download filter.")
                        } else {
                            visibleEntries.forEach { entry ->
                                Surface(color = panel, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Download, null, tint = cyan, modifier = Modifier.size(25.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(entry.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                            Text(entry.detail, color = Color.LightGray, fontSize = 10.sp)
                                            entry.progress?.let { value ->
                                                Spacer(Modifier.height(5.dp))
                                                LinearProgressIndicator(progress = value / 100f, modifier = Modifier.fillMaxWidth(), color = cyan, trackColor = Color(0xFF34415B))
                                            }
                                        }
                                        TextButton(onClick = {
                                            if (entry.active) dm.remove(entry.id)
                                            val updated = (prefs.getStringSet("download_ids", emptySet()) ?: emptySet()).toMutableSet()
                                            updated.remove(entry.id.toString())
                                            prefs.edit().putStringSet("download_ids", updated).apply()
                                            refreshDownloads()
                                        }) {
                                            Text(if (entry.active) "CANCEL" else "DISMISS", color = if (entry.active) Color(0xFFFF8A8A) else cyan, fontSize = 9.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "APPS" -> {
                        Text("ANDROID APPLICATIONS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search apps") }, singleLine = true)
                        val visibleApps = apps.filter {
                            it.loadLabel(ctx.packageManager).toString().contains(search, true)
                        }
                        visibleApps.chunked(3).forEach { appRow ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                appRow.forEach { app ->
                                    Surface(
                                        color = panel,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).clickable {
                                            ctx.packageManager.getLaunchIntentForPackage(app.packageName)?.let(ctx::startActivity)
                                        }
                                    ) {
                                        Column(
                                            Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            AndroidView(
                                                factory = { viewContext ->
                                                    ImageView(viewContext).apply {
                                                        scaleType = ImageView.ScaleType.CENTER_INSIDE
                                                        setImageDrawable(app.loadIcon(ctx.packageManager))
                                                    }
                                                },
                                                update = { imageView -> imageView.setImageDrawable(app.loadIcon(ctx.packageManager)) },
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Text(
                                                app.loadLabel(ctx.packageManager).toString(),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                repeat(3 - appRow.size) { Spacer(Modifier.weight(1f)) }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        if (visibleApps.isEmpty()) {
                            Text("NO MATCHING APPS", color = Color.Gray, fontSize = 11.sp)
                        }
                    }
                    else -> {
                        Text("SYSTEM SETTINGS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Surface(color = panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("DEFAULT HOME APP", color = cyan, fontWeight = FontWeight.Bold)
                                Text("Android Settings → Apps → Default apps → Home app → PS2 Launcher", color = Color.LightGray, fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("Version 1.1 • Original PS2-inspired design • Not affiliated with Sony.", color = Color.Gray, fontSize = 10.sp)
                            }
                        }
                    }
                }
                }
            }
        }
    }

    gamePendingRemoval?.let { game ->
        AlertDialog(
            onDismissRequest = { gamePendingRemoval = null },
            title = { Text("Remove from My Library?") },
            text = {
                Text("Remove ${game.name} from the launcher library? The original file will remain on your device.")
            },
            confirmButton = {
                TextButton(onClick = {
                    removeGame(game)
                    gamePendingRemoval = null
                }) { Text("REMOVE", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = {
                TextButton(onClick = { gamePendingRemoval = null }) { Text("KEEP FILE") }
            }
        )
    }

    selectedLibraryGame?.let { game ->
        val extension = game.name.substringAfterLast('.', "").lowercase()
        val format = when (extension) {
            "iso" -> "ISO disc image"
            "chd" -> "CHD compressed image"
            "cso" -> "Compressed ISO image"
            "zso" -> "ZSO compressed image"
            "bin" -> "BIN data file"
            "cue" -> "CUE track sheet"
            else -> if (extension.isBlank()) "Unknown format" else extension.uppercase() + " file"
        }
        val mime = runCatching { ctx.contentResolver.getType(game.uri) }.getOrNull() ?: "Not provided"
        val size = runCatching {
            ctx.contentResolver.query(game.uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst() && index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
        val sizeLabel = if (size < 0L) "Unavailable" else if (size >= 1024L * 1024L * 1024L) String.format(java.util.Locale.US, "%.2f GB", size / (1024.0 * 1024.0 * 1024.0)) else String.format(java.util.Locale.US, "%.1f MB", size / (1024.0 * 1024.0))
        AlertDialog(
            onDismissRequest = { selectedLibraryGame = null },
            title = { Text("Game file details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(game.name, color = cyan, fontWeight = FontWeight.Bold)
                    Text("Detected format: " + format)
                    Text("File size: " + sizeLabel)
                    Text("MIME type: " + mime)
                    Text("Storage provider: " + (game.uri.authority ?: "Unavailable"))
                    Text("Compatibility depends on the installed emulator and the actual file. These details do not verify that the game image is valid.", color = Color.Gray, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { selectedLibraryGame = null }) { Text("CLOSE") } },
            dismissButton = {
                TextButton(onClick = {
                    selectedLibraryGame = null
                    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(game.uri, "application/octet-stream").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    val handlers = ctx.packageManager.queryIntentActivities(intent, 0)
                    if (handlers.isEmpty()) Toast.makeText(ctx, "No compatible app found. Install a PS2 emulator and try again.", Toast.LENGTH_LONG).show()
                    else runCatching { ctx.startActivity(Intent.createChooser(intent, "Open with PS2 emulator")) }
                }) { Text("OPEN FILE") }
            }
        )
    }

    selectedCatalogueGame?.let { game ->
        AlertDialog(
            onDismissRequest = { selectedCatalogueGame = null },
            title = { Text(game.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("PLAYSTATION 2 CATALOGUE ENTRY", color = cyan, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text("Release year: " + game.year)
                    Text("Genre: " + game.genre)
                    Text("Developer: " + game.studio)
                    Text("Platform: PlayStation 2")
                    Text("This entry provides reference information only. It does not include a game download.", color = Color.Gray, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { selectedCatalogueGame = null }) { Text("CLOSE") } }
        )
    }

    if (showDownload) {
        AlertDialog(
            onDismissRequest = { showDownload = false },
            title = { Text("Authorized game download") },
            text = {
                Column {
                    Text("Paste a direct file URL supplied by the game's creator or an authorized distributor.", fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(downloadName, { downloadName = it }, label = { Text("Game name") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(downloadUrl, { downloadUrl = it }, label = { Text("Direct download URL") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = { queueDownload() }) { Text("DOWNLOAD") } },
            dismissButton = { TextButton(onClick = { showDownload = false }) { Text("CANCEL") } }
        )
    }
}


@Composable
private fun CoverArt(title: String, modifier: Modifier = Modifier) {
    val palettes = listOf(
        listOf(Color(0xFF164B66), Color(0xFF11172E)),
        listOf(Color(0xFF58305F), Color(0xFF17152E)),
        listOf(Color(0xFF76502A), Color(0xFF1D1B2D)),
        listOf(Color(0xFF245B4B), Color(0xFF111C2B)),
        listOf(Color(0xFF3B477D), Color(0xFF17182C))
    )
    val palette = palettes[(title.hashCode().ushr(1) % palettes.size)]
    val mark = title.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.toString() }.joinToString("").uppercase()
    Surface(shape = RoundedCornerShape(9.dp), modifier = modifier) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(palette)).padding(6.dp)) {
            Text("PS2", color = Color.White.copy(alpha = 0.7f), fontSize = 8.sp, fontWeight = FontWeight.Black)
            Text(mark.ifBlank { "PS" }, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center))
            Text("GAME FILE", color = Color.White.copy(alpha = 0.7f), fontSize = 6.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun Tile(title: String, detail: String, modifier: Modifier, action: () -> Unit) {
    Surface(color = panel, shape = RoundedCornerShape(13.dp), modifier = modifier.clickable(onClick = action)) {
        Column(Modifier.padding(13.dp)) {
            Text(title, color = cyan, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            Text(detail, color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Empty(title: String, detail: String) {
    Surface(color = panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.SportsEsports, null, tint = cyan, modifier = Modifier.size(35.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(detail, color = Color.LightGray, fontSize = 11.sp)
        }
    }
}
