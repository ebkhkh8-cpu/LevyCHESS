package com.levychess

import android.os.Bundle
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
    var highlightMoves by remember { mutableStateOf(true) }
    val context = LocalContext.current
    var flipBoard by remember { mutableStateOf(false) }
    var pieceSet by remember { mutableStateOf(ModStore.loadSet(context)) }
    var customSkill by remember { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val engine = remember { StockfishEngine(context) }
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

    fun playBotMove(positionFen: String) {
        scope.launch {
            val current = Board().apply { loadFromFen(positionFen) }
            val moves = current.legalMoves()
            if (moves.isEmpty()) {
                status = if (current.isMated) "Checkmate! You win." else "Game over — draw."
                return@launch
            }
            val skill = if (customSkill >= 0) customSkill else when (selected.name) {
                "Magnus" -> 18
                "Hikaru" -> 20
                "Levy" -> 11
                "LARPER" -> 1
                "Vitti Elian" -> 8
                "Mittens" -> 20
                "CHIP" -> ((chipElo - 100f) / 145f).toInt().coerceIn(0, 20)
                else -> 10
            }
            val depth = if (selected.name == "LARPER") 5 else if (selected.name == "CHIP") 7 + (chipElo / 300f).toInt().coerceIn(0, 7) else 12
            val carlsenBookMove = if (selected.name == "Magnus") MagnusBook.moveFor(context, positionFen) else null
            val uci = carlsenBookMove ?: engine.bestMove(positionFen, skill, depth)
            val chosen = uci?.let { token -> moves.firstOrNull { move ->
                val base = move.from.toString().lowercase() + move.to.toString().lowercase()
                val promo = when (move.promotion) {
                    Piece.WHITE_QUEEN, Piece.BLACK_QUEEN -> "q"
                    Piece.WHITE_ROOK, Piece.BLACK_ROOK -> "r"
                    Piece.WHITE_BISHOP, Piece.BLACK_BISHOP -> "b"
                    Piece.WHITE_KNIGHT, Piece.BLACK_KNIGHT -> "n"
                    else -> ""
                }
                token == base + promo
            } } ?: moves.random()
            current.doMove(chosen, true)
            fen = current.fen
            picked = null
            status = when { carlsenBookMove != null -> "Magnus · Carlsen game-book move " + chosen; uci != null -> selected.name + " · Stockfish played " + chosen; else -> selected.name + " · fallback move (engine unavailable)" }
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
                            BotAvatar(bot = bot, secret = secret)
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Legal-move hints", Modifier.weight(1f))
                                    Switch(checked = highlightMoves, onCheckedChange = { highlightMoves = it })
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Flip board", Modifier.weight(1f))
                                    Switch(checked = flipBoard, onCheckedChange = { flipBoard = it })
                                }
                                ModStudio(
                                    onPieceSetChanged = { pieceSet = it },
                                    onStartMode = { mode ->
                                        chipElo = (100f + mode.skill * 145f).coerceIn(100f, 3000f)
                                        customSkill = mode.skill
                                        fen = mode.fen
                                        picked = null
                                        gameStarted = true
                                        status = "Custom mode: " + mode.name
                                    }
                                )
                                Text("Custom modes use standard chess movement with a custom starting position.", color = Color.LightGray, fontSize = 10.sp)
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
                                    for (displayRow in 0..7) {
                                        val row = if (flipBoard) displayRow else 7 - displayRow
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (displayCol in 0..7) {
                                                val col = if (flipBoard) 7 - displayCol else displayCol
                                                val squareName = "${'a' + col}${row + 1}"
                                                val square = Square.valueOf(squareName.uppercase())
                                                val piece = board.getPiece(square)
                                                val pieceText = if (piece == Piece.NONE) "" else if (pieceSet.enabled) pieceSet.symbol(piece) else piece.fanSymbol
                                                val isSelected = picked == squareName
                                                val isTarget = highlightMoves && picked != null && legalMoves.any { it.from.toString().lowercase() == picked && it.to.toString().lowercase() == squareName }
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
                                                                        if (!next.isMated && !next.isStaleMate && !next.isDraw) playBotMove(next.fen)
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
                item { Text("Stockfish 19 powers the opponent when its official Android binary is bundled. Player profiles are not trained copies of the named players.", color = Color.Gray, fontSize = 10.sp) }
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

@Composable
private fun BotAvatar(bot: Bot, secret: Boolean) {
    val context = LocalContext.current
    val asset = when {
        secret && bot.name == "Levy" -> "avatars/levy_secret.webp"
        secret && bot.name == "Mittens" -> "avatars/mittens_secret.webp"
        else -> null
    }
    val bitmap = remember(asset) {
        asset?.let { path ->
            runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it).asImageBitmap() } }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = bot.name + " secret avatar", modifier = Modifier.size(54.dp), contentScale = ContentScale.Crop)
    } else {
        Text(bot.avatar, fontSize = 30.sp)
    }
}
