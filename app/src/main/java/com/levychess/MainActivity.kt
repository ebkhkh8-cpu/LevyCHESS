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
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.move.Move

private data class Bot(val name: String, val subtitle: String, val rating: String, val avatar: String, val chaos: Boolean = false)
private data class BoardTheme(val name: String, val light: Color, val dark: Color)
private val roster = listOf(
    Bot("Levy", "Gotham-style commentator", "Personality", "🎙️"),
    Bot("Magnus", "Carlsen-inspired positional profile", "Personality", "♟️"),
    Bot("Hikaru", "Fast tactical profile", "Personality", "⚡"),
    Bot("LARPER", "Intentionally weak practice bot", "Beginner", "🫠"),
    Bot("Vitti Elian", "Community personality profile", "Personality", "🧠"),
    Bot("Mittens", "Chaotic cat challenge", "∞ Elo", "🐈", true),
    Bot("CHIP", "Configurable practice opponent", "Custom Elo", "🤖")
)
private val boardThemes = listOf(
    BoardTheme("Classic", Color(0xFFEADCC0), Color(0xFF78916A)),
    BoardTheme("Neon", Color(0xFFD8F3FF), Color(0xFF315B82)),
    BoardTheme("Violet", Color(0xFFE9DDF7), Color(0xFF72558F))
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
    var fen by remember { mutableStateOf(Board().fen) }
    var picked by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Choose an opponent") }
    var themeIndex by remember { mutableIntStateOf(0) }
    var soundEffects by remember { mutableStateOf(true) }
    val dark = Color(0xFF15171C)
    val panel = Color(0xFF242832)
    val lime = Color(0xFFB8F36B)
    val theme = boardThemes[themeIndex]

    val board = remember(fen) { Board().apply { loadFromFen(fen) } }
    val legalMoves = remember(fen) { board.legalMoves() }
    val isGameOver = board.isMated || board.isStaleMate || board.isDraw

    fun resetGame() {
        fen = Board().fen
        picked = null
        gameStarted = true
        status = "Game started against ${selected.name}"
    }

    fun playBotMove() {
        val current = Board().apply { loadFromFen(fen) }
        val moves = current.legalMoves()
        if (moves.isEmpty()) {
            status = when {
                current.isMated -> "Checkmate! You win."
                current.isStaleMate -> "Draw by stalemate."
                else -> "Game over — draw."
            }
            return
        }
        // Personality profiles influence move preference; this is a lightweight demo bot, not a grandmaster-strength engine.
        val ranked = moves.sortedByDescending { move ->
            val target = current.getPiece(move.to)
            val capture = if (target == Piece.NONE) 0 else pieceValue(target)
            val promotion = if (move.promotion != Piece.NONE) 8 else 0
            val style = when (selected.name) {
                "Magnus" -> if (capture > 0) capture + 2 else 1
                "Hikaru" -> capture * 3 + promotion
                "Levy" -> capture * 2 + promotion
                "LARPER" -> -capture + (move.to.ordinal % 3)
                "CHIP" -> capture * (chipElo / 500f).toInt().coerceAtLeast(1) + promotion
                else -> capture + promotion
            }
            style + (0..3).random()
        }
        val chosen = if (selected.name == "LARPER" && ranked.size > 2) ranked.last() else ranked.first()
        current.doMove(chosen, true)
        fen = current.fen
        picked = null
        status = when {
            current.isMated -> "${selected.name} wins by checkmate."
            current.isKingAttacked -> "${selected.name} gives check!"
            current.isStaleMate -> "Draw by stalemate."
            current.isDraw -> "Draw."
            else -> "${selected.name} played ${chosen}"
        }
    }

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
                            Text("${chipElo.toInt()} Elo target", color = lime, fontSize = 22.sp)
                            Slider(value = chipElo, onValueChange = { chipElo = it }, valueRange = 100f..3000f)
                            Text("A target setting for the prototype bot; it is not calibrated to official Elo.", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("CHAOS CHALLENGE", fontWeight = FontWeight.Bold)
                                    Text("Fantasy match labels and special bot profiles.", color = Color.LightGray, fontSize = 11.sp)
                                }
                                Switch(checked = chaos, onCheckedChange = { chaos = it })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("MODS & THEMES", fontWeight = FontWeight.Bold)
                                    Text("Built-in visual mods for this prototype.", color = Color.LightGray, fontSize = 11.sp)
                                }
                                TextButton(onClick = { showMods = !showMods }) { Text(if (showMods) "HIDE" else "OPEN") }
                            }
                            if (showMods) {
                                Text("BOARD THEMES", color = lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                boardThemes.forEachIndexed { index, item ->
                                    Row(Modifier.fillMaxWidth().clickable { themeIndex = index }, verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(20.dp).background(item.light, RoundedCornerShape(4.dp)))
                                        Spacer(Modifier.width(6.dp))
                                        Box(Modifier.size(20.dp).background(item.dark, RoundedCornerShape(4.dp)))
                                        Text(item.name, Modifier.weight(1f).padding(start = 10.dp))
                                        RadioButton(selected = themeIndex == index, onClick = { themeIndex = index })
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Sound effects", Modifier.weight(1f))
                                    Switch(checked = soundEffects, onCheckedChange = { soundEffects = it })
                                }
                                Text("External mod-package loading is not implemented yet; these built-in themes are selectable now.", color = Color.LightGray, fontSize = 10.sp)
                            }
                        }
                    }
                }
                item {
                    Button(onClick = { resetGame() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("START / NEW GAME  →", modifier = Modifier.padding(5.dp), fontWeight = FontWeight.Bold)
                    }
                }
                if (gameStarted) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(status, color = lime, fontSize = 12.sp)
                                Text(if (board.isKingAttacked) "CHECK" else if (isGameOver) "GAME OVER" else "WHITE TO MOVE".takeIf { board.sideToMove.toString() == "WHITE" } ?: "BLACK TO MOVE", fontWeight = FontWeight.Bold)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (row in 7 downTo 0) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (col in 0..7) {
                                                val squareName = "${'a' + col}${row + 1}"
                                                val square = Square.valueOf(squareName.uppercase())
                                                val piece = board.getPiece(square)
                                                val pieceText = if (piece == Piece.NONE) "" else piece.fanSymbol
                                                val isSelected = picked == squareName
                                                val isTarget = picked != null && legalMoves.any { it.from.toString().lowercase() == picked && it.to.toString().lowercase() == squareName }
                                                Box(
                                                    Modifier.weight(1f).aspectRatio(1f)
                                                        .background(when { isSelected -> lime; isTarget -> Color(0xFFB5C98B); (row + col) % 2 == 0 -> theme.light; else -> theme.dark })
                                                        .clickable {
                                                            if (isGameOver) return@clickable
                                                            if (picked == null) {
                                                                val isWhitePiece = piece != Piece.NONE && piece.fenSymbol.toString().firstOrNull()?.isUpperCase() == true
                                                                if (piece != Piece.NONE && (board.sideToMove.toString() == "WHITE") == isWhitePiece) picked = squareName
                                                            } else {
                                                                val move = legalMoves.firstOrNull {
                                                                    it.from.toString().lowercase() == picked && it.to.toString().lowercase() == squareName &&
                                                                        (it.promotion == Piece.WHITE_QUEEN || it.promotion == Piece.BLACK_QUEEN || it.promotion == Piece.NONE)
                                                                }
                                                                if (move != null) {
                                                                    val next = Board().apply { loadFromFen(fen) }
                                                                    if (next.doMove(move, true)) {
                                                                        fen = next.fen
                                                                        picked = null
                                                                        status = if (next.isKingAttacked) "Check!" else "Your move played."
                                                                        if (!next.isMated && !next.isStaleMate && !next.isDraw) playBotMove()
                                                                    } else {
                                                                        picked = null
                                                                        status = "That move is not legal."
                                                                    }
                                                                } else {
                                                                    val selectedPiece = board.getPiece(square)
                                                                    if (selectedPiece != Piece.NONE) picked = squareName else picked = null
                                                                }
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(pieceText, fontSize = 25.sp, color = Color(0xFF161616))
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { resetGame() }, modifier = Modifier.weight(1f)) { Text("NEW GAME") }
                                    OutlinedButton(onClick = { picked = null; status = "Selection cleared" }, modifier = Modifier.weight(1f)) { Text("CLEAR") }
                                }
                                Text("Legal chess rules enabled · check, checkmate, stalemate, castling, en passant and promotion are handled by Chesslib.", color = Color.LightGray, fontSize = 10.sp)
                            }
                        }
                    }
                }
                item { Text("Bot personalities are prototypes, not official replicas or verified grandmaster-strength engines.", color = Color.Gray, fontSize = 10.sp) }
            }
        }
    }
}

private fun pieceValue(piece: Piece): Int = when {
    piece.toString().contains("QUEEN") -> 9
    piece.toString().contains("ROOK") -> 5
    piece.toString().contains("BISHOP") || piece.toString().contains("KNIGHT") -> 3
    piece.toString().contains("PAWN") -> 1
    else -> 0
}
