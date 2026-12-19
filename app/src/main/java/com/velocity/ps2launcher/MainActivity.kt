package com.velocity.ps2launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.pm.PackageManager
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

private val bg = Color(0xFF090D1A)
private val panel = Color(0xFF17213A)
private val cyan = Color(0xFF69DFFF)
private data class Game(val uri: Uri, val name: String)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { Screen() } }
}

@Composable fun Screen() {
 val ctx = LocalContext.current
 var tab by remember { mutableStateOf("HOME") }
 var games by remember { mutableStateOf(listOf<Game>()) }
 var search by remember { mutableStateOf("") }
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
  if (uri != null) {
   runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
   val name = ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
    val ix = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
    if (c.moveToFirst() && ix >= 0) c.getString(ix) else null
   } ?: "PS2 game"
   games = games + Game(uri, name)
  }
 }
 val apps = remember {
  val pm = ctx.packageManager
  @Suppress("DEPRECATION")
  pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), PackageManager.MATCH_ALL)
   .map { it.activityInfo }.filter { it.packageName != ctx.packageName }.distinctBy { it.packageName }
   .sortedBy { it.loadLabel(pm).toString().lowercase() }
 }
 MaterialTheme {
  Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF15264B), bg, Color(0xFF080A12))))) {
   Column(Modifier.fillMaxSize().padding(17.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
     Column { Text("PS2", color=Color.White, fontSize=36.sp, fontWeight=FontWeight.Black, letterSpacing=5.sp); Text("LIVING ROOM SYSTEM", color=cyan, fontSize=9.sp, letterSpacing=3.sp) }
     Text("● ONLINE", color=cyan, fontSize=10.sp)
    }
    Spacer(Modifier.height(20.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
     listOf("HOME","GAMES","APPS","SETTINGS").forEach { t ->
      Surface(color=if(tab==t) cyan else panel, shape=RoundedCornerShape(9.dp), modifier=Modifier.weight(1f).clickable { tab=t }) {
       Text(t, color=if(tab==t) bg else Color.LightGray, fontSize=9.sp, fontWeight=FontWeight.Bold, modifier=Modifier.padding(vertical=13.dp), textAlign=androidx.compose.ui.text.style.TextAlign.Center)
      }
     }
    }
    Spacer(Modifier.height(20.dp))
    when(tab) {
     "HOME" -> {
      Surface(color=panel, shape=RoundedCornerShape(20.dp), modifier=Modifier.fillMaxWidth()) {
       Column(Modifier.padding(20.dp)) {
        Text("WELCOME BACK", color=cyan, fontSize=10.sp, letterSpacing=2.sp)
        Text("Your console.\nYour collection.", color=Color.White, fontSize=27.sp, fontWeight=FontWeight.Bold, lineHeight=32.sp)
        Text("A console-inspired Android home screen.", color=Color.LightGray, fontSize=12.sp)
        Spacer(Modifier.height(14.dp))
        Button(onClick={tab="GAMES"}, colors=ButtonDefaults.buttonColors(containerColor=cyan, contentColor=bg)) { Text("OPEN GAME LIBRARY") }
       }
      }
      Spacer(Modifier.height(15.dp))
      Text("QUICK ACCESS", color=Color.White, fontWeight=FontWeight.Bold, letterSpacing=2.sp)
      Spacer(Modifier.height(9.dp))
      Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
       Tile("GAME LIBRARY", games.size.toString()+" imported", Modifier.weight(1f)) { tab="GAMES" }
       Tile("ANDROID APPS", apps.size.toString()+" detected", Modifier.weight(1f)) { tab="APPS" }
      }
      Spacer(Modifier.height(14.dp))
      Text("Set PS2 Launcher as your default Home app in Android settings to use it as your actual launcher.", color=Color.Gray, fontSize=11.sp)
     }
     "GAMES" -> {
      Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
       Text("GAME LIBRARY", color=Color.White, fontSize=18.sp, fontWeight=FontWeight.Bold)
       Button(onClick={picker.launch(arrayOf("*/*"))}, colors=ButtonDefaults.buttonColors(containerColor=cyan, contentColor=bg)) { Icon(Icons.Default.Add, null); Text(" IMPORT") }
      }
      Text("Import game files you own (.iso, .chd, .cso). A compatible PS2 emulator is required.", color=Color.LightGray, fontSize=11.sp)
      Spacer(Modifier.height(12.dp))
      if(games.isEmpty()) Empty("NO GAMES YET","Tap IMPORT to add a game file from your device.")
      else games.forEach { game ->
       Surface(color=panel, shape=RoundedCornerShape(12.dp), modifier=Modifier.fillMaxWidth().padding(vertical=4.dp).clickable {
        val i=Intent(Intent.ACTION_VIEW).setDataAndType(game.uri,"*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { ctx.startActivity(Intent.createChooser(i,"Open with PS2 emulator")) }
       }) {
        Row(Modifier.padding(14.dp), verticalAlignment=Alignment.CenterVertically) {
         Icon(Icons.Default.SportsEsports,null,tint=cyan); Spacer(Modifier.width(12.dp))
         Text(game.name,color=Color.White,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
         Icon(Icons.Default.PlayArrow,null,tint=cyan)
        }
       }
      }
     }
     "APPS" -> {
      Text("ANDROID APPLICATIONS", color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
      OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth(),placeholder={Text("Search apps")},singleLine=true)
      LazyVerticalGrid(columns=GridCells.Adaptive(90.dp), verticalArrangement=Arrangement.spacedBy(8.dp), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
       items(apps.filter { it.loadLabel(ctx.packageManager).toString().contains(search,true) }) { app ->
        Surface(color=panel,shape=RoundedCornerShape(12.dp),modifier=Modifier.clickable { ctx.packageManager.getLaunchIntentForPackage(app.packageName)?.let(ctx::startActivity) }) {
         Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
          Image(app.loadIcon(ctx.packageManager),null,modifier=Modifier.size(34.dp))
          Text(app.loadLabel(ctx.packageManager).toString(),color=Color.White,fontSize=10.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
         }
        }
       }
      }
     }
     else -> {
      Text("SYSTEM SETTINGS",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
      Spacer(Modifier.height(12.dp))
      Surface(color=panel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
       Column(Modifier.padding(16.dp)) {
        Text("DEFAULT HOME APP",color=cyan,fontWeight=FontWeight.Bold)
        Text("Android Settings → Apps → Default apps → Home app → PS2 Launcher",color=Color.LightGray,fontSize=12.sp)
        Spacer(Modifier.height(12.dp))
        Text("Version 1.0 • Original PS2-inspired design • Not affiliated with Sony.",color=Color.Gray,fontSize=10.sp)
       }
      }
     }
    }
   }
  }
 }
}

@Composable private fun Tile(title:String, detail:String, modifier:Modifier, action:()->Unit) {
 Surface(color=panel,shape=RoundedCornerShape(13.dp),modifier=modifier.clickable(onClick=action)) {
  Column(Modifier.padding(13.dp)) { Text(title,color=cyan,fontWeight=FontWeight.Bold,fontSize=10.sp); Text(detail,color=Color.White,fontSize=12.sp) }
 }
}
@Composable private fun Empty(title:String, detail:String) {
 Surface(color=panel,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
  Column(Modifier.padding(25.dp),horizontalAlignment=Alignment.CenterHorizontally) {
   Icon(Icons.Default.SportsEsports,null,tint=cyan,modifier=Modifier.size(35.dp))
   Text(title,color=Color.White,fontWeight=FontWeight.Bold)
   Text(detail,color=Color.LightGray,fontSize=11.sp)
  }
 }
}
