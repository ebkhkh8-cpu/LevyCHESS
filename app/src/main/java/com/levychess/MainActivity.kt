package com.levychess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Bot(val name: String, val subtitle: String, val rating: String, val avatar: String, val chaos: Boolean = false)
private val roster = listOf(
    Bot("Levy", "Gotham-style commentator", "Profile", "🎙️"),
    Bot("Magnus", "Positional and endgame style", "Profile", "♟️"),
    Bot("Hikaru", "Fast tactical style", "Profile", "⚡"),
    Bot("LARPER", "Intentionally beginner-level", "Low Elo", "🫠"),
    Bot("Vitti Elian", "Community personality", "Profile", "🧠"),
    Bot("Mittens", "Chaotic cat challenge", "∞ Elo", "🐈", true),
    Bot("CHIP", "Configurable practice opponent", "Custom Elo", "🤖")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LevyChessApp() }
    }
}

@Composable
private fun LevyChessApp() {
    var selected by remember { mutableStateOf(roster.first()) }
    var chipElo by remember { mutableFloatStateOf(900f) }
    var chaos by remember { mutableStateOf(false) }
    var showMods by remember { mutableStateOf(false) }
    var levyTaps by remember { mutableIntStateOf(0) }
    var catTaps by remember { mutableIntStateOf(0) }
    var gameStarted by remember { mutableStateOf(false) }
    var board by remember { mutableStateOf(startBoard()) }
    var picked by remember { mutableIntStateOf(-1) }
    var status by remember { mutableStateOf("Choose an opponent") }
    val dark = Color(0xFF15171C)
    val panel = Color(0xFF242832)
    val lime = Color(0xFFB8F36B)

    MaterialTheme(colorScheme = darkColorScheme(
        background = dark, surface = panel, primary = lime,
        onBackground = Color(0xFFF4F4F4), onSurface = Color(0xFFF4F4F4)
    )) {
        Surface(Modifier.fillMaxSize(), color = dark) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("♞", fontSize = 36.sp, color = lime)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("LevyCHESS", fontSize = 28.sp, fontWeight = FontWeight.Black)
                            Text("PICK YOUR OPPONENT", fontSize = 10.sp, color = lime, letterSpacing = 2.sp)
                        }
                    }
                }
                item { Text("CHESS PERSONALITIES", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                items(roster) { bot ->
                    val secret = (bot.name == "Levy" && levyTaps >= 10) || (bot.name == "Mittens" && catTaps >= 10)
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            selected = bot
                            if (bot.name == "Levy") levyTaps++
                            if (bot.name == "Mittens") catTaps++
                            status = "${bot.name} selected"
                        },
                        colors = CardDefaults.cardColors(containerColor = if (selected == bot) Color(0xFF35402B) else panel),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (secret && bot.name == "Levy") "🧔🏻" else if (secret && bot.name == "Mittens") "😼" else bot.avatar,
                                fontSize = 30.sp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (secret) "${bot.name} · SECRET AVATAR" else bot.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text(bot.subtitle, color = Color.LightGray, fontSize = 12.sp)
                            }
                            Text(if (bot.name == "CHIP") "${chipElo.toInt()} Elo" else bot.rating, color = lime, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("CHIP · SKILL", fontWeight = FontWeight.Bold)
                            Text("${chipElo.toInt()} Elo", color = lime, fontSize = 22.sp)
                            Slider(value = chipElo, onValueChange = { chipElo = it }, valueRange = 100f..3000f)
                            Text("Set CHIP's target strength from beginner to advanced.", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("CHAOS MODE", fontWeight = FontWeight.Bold)
                                    Text("Optional fantasy rules for special matches.", color = Color.LightGray, fontSize = 11.sp)
                                }
                                Switch(checked = chaos, onCheckedChange = { chaos = it })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("MODS", fontWeight = FontWeight.Bold)
                                    Text("Optional game modifiers.", color = Color.LightGray, fontSize = 11.sp)
                                }
                                TextButton(onClick = { showMods = !showMods }) { Text(if (showMods) "HIDE" else "OPEN") }
                            }
                            if (showMods) Text("Mod support is planned. This first build does not load external mod packages yet.", fontSize = 12.sp, color = Color.LightGray)
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            gameStarted = true
                            board = startBoard()
                            picked = -1
                            status = "Playing against ${selected.name}" + if (chaos || selected.chaos) " · CHAOS RULES" else ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("START GAME  →", modifier = Modifier.padding(5.dp), fontWeight = FontWeight.Bold) }
                }
                if (gameStarted) {
                    item { Text(status, color = lime, fontSize = 12.sp) }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (r in 0..7) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (c in 0..7) {
                                        val index = r * 8 + c
                                        val square = if ((r + c) % 2 == 0) Color(0xFFE7D8B8) else Color(0xFF71845F)
                                        Box(
                                            Modifier.weight(1f).aspectRatio(1f)
                                                .background(if (picked == index) lime else square)
                                                .clickable {
                                                    if (picked == -1) picked = index
                                                    else {
                                                        val next = board.toMutableList()
                                                        next[index] = next[picked]
                                                        next[picked] = ""
                                                        board = next
                                                        picked = -1
                                                        status = if (chaos || selected.chaos) "Chaos move accepted · special match" else "Move preview recorded · legal chess validation is not enabled yet"
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) { Text(board[index], fontSize = 24.sp, color = Color(0xFF171717)) }
                                    }
                                }
                            }
                        }
                    }
                    item { OutlinedButton(onClick = { board = startBoard(); picked = -1; status = "Board reset" }) { Text("RESET BOARD") } }
                }
                item { Text("Early prototype · full chess rules and engine are not connected yet.", color = Color.Gray, fontSize = 10.sp) }
            }
        }
    }
}

private fun startBoard(): List<String> = listOf(
    "♜","♞","♝","♛","♚","♝","♞","♜",
    "♟","♟","♟","♟","♟","♟","♟","♟",
    "","","","","","","","",
    "","","","","","","","",
    "","","","","","","","",
    "","","","","","","","",
    "♙","♙","♙","♙","♙","♙","♙","♙",
    "♖","♘","♗","♕","♔","♗","♘","♖"
)
