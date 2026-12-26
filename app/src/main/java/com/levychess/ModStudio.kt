package com.levychess

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece

data class PieceSet(
    val name: String = "Classic Unicode",
    val king: String = "♚", val queen: String = "♛", val rook: String = "♜",
    val bishop: String = "♝", val knight: String = "♞", val pawn: String = "♟",
    val enabled: Boolean = true
) {
    fun symbol(piece: Piece): String = when (piece) {
        Piece.WHITE_KING, Piece.BLACK_KING -> king
        Piece.WHITE_QUEEN, Piece.BLACK_QUEEN -> queen
        Piece.WHITE_ROOK, Piece.BLACK_ROOK -> rook
        Piece.WHITE_BISHOP, Piece.BLACK_BISHOP -> bishop
        Piece.WHITE_KNIGHT, Piece.BLACK_KNIGHT -> knight
        Piece.WHITE_PAWN, Piece.BLACK_PAWN -> pawn
        else -> ""
    }
    fun toJson() = JSONObject().put("type", "piece-set").put("name", name)
        .put("king", king).put("queen", queen).put("rook", rook)
        .put("bishop", bishop).put("knight", knight).put("pawn", pawn).toString()
    companion object {
        fun fromJson(o: JSONObject) = PieceSet(
            o.optString("name", "Imported set"), o.optString("king", "♚"),
            o.optString("queen", "♛"), o.optString("rook", "♜"),
            o.optString("bishop", "♝"), o.optString("knight", "♞"),
            o.optString("pawn", "♟")
        )
    }
}

data class CustomMode(val name: String, val fen: String, val skill: Int)

object ModStore {
    private const val PREFS = "levychess_user_content"
    fun saveSet(context: Context, set: PieceSet) {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val sets = loadSets(context).filterNot { it.name.equals(set.name, true) }.toMutableList()
        sets.add(set)
        val array = org.json.JSONArray()
        sets.forEach { array.put(JSONObject(it.toJson())) }
        prefs.edit().putString("piece_sets", array.toString()).putString("piece_set", set.toJson()).apply()
    }
    fun loadSets(context: Context): List<PieceSet> = runCatching {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val raw = prefs.getString("piece_sets", null)
            ?: prefs.getString("piece_set", null)?.let { "[$it]" }
            ?: return emptyList()
        val array = org.json.JSONArray(raw)
        (0 until array.length()).map { PieceSet.fromJson(array.getJSONObject(it)) }
    }.getOrDefault(emptyList())
    fun loadSet(context: Context): PieceSet = runCatching {
        PieceSet.fromJson(JSONObject(context.getSharedPreferences(PREFS, 0).getString("piece_set", "{}")))
    }.getOrDefault(PieceSet())
    fun saveMode(context: Context, mode: CustomMode) {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val modes = loadModes(context).filterNot { it.name.equals(mode.name, true) }.toMutableList()
        modes.add(mode)
        val array = org.json.JSONArray()
        modes.forEach { array.put(JSONObject().put("name", it.name).put("fen", it.fen).put("skill", it.skill)) }
        prefs.edit().putString("game_modes", array.toString()).apply()
    }
    fun loadModes(context: Context): List<CustomMode> = runCatching {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val raw = prefs.getString("game_modes", null)
            ?: prefs.getString("game_mode", null)?.let { "[$it]" }
            ?: return emptyList()
        val array = org.json.JSONArray(raw)
        (0 until array.length()).map { index ->
            val o = array.getJSONObject(index)
            CustomMode(o.optString("name", "Custom mode"), o.optString("fen", Board().fen), o.optInt("skill", 10).coerceIn(0, 20))
        }
    }.getOrDefault(emptyList())
}

@Composable
fun ModStudio(onPieceSetChanged: (PieceSet) -> Unit, onStartMode: (CustomMode) -> Unit) {
    val context = LocalContext.current
    var pieceSet by remember { mutableStateOf(ModStore.loadSet(context)) }
    var savedSets by remember { mutableStateOf(ModStore.loadSets(context)) }
    var setName by remember { mutableStateOf(pieceSet.name) }
    var king by remember { mutableStateOf(pieceSet.king) }
    var queen by remember { mutableStateOf(pieceSet.queen) }
    var rook by remember { mutableStateOf(pieceSet.rook) }
    var bishop by remember { mutableStateOf(pieceSet.bishop) }
    var knight by remember { mutableStateOf(pieceSet.knight) }
    var pawn by remember { mutableStateOf(pieceSet.pawn) }
    var modeName by remember { mutableStateOf("My variant") }
    var modeFen by remember { mutableStateOf(Board().fen) }
    var skill by remember { mutableFloatStateOf(10f) }
    var importText by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(pieceSet.enabled) }
    var savedModes by remember { mutableStateOf(ModStore.loadModes(context)) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("MOD WORKSHOP", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        Text("Create and save a visual piece mod. Use emoji or Unicode symbols.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(setName, { setName = it }, label = { Text("Piece set name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(king, { king = it }, label = { Text("King symbol") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(queen, { queen = it }, label = { Text("Queen symbol") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(rook, { rook = it }, label = { Text("Rook symbol") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(bishop, { bishop = it }, label = { Text("Bishop symbol") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(knight, { knight = it }, label = { Text("Knight symbol") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(pawn, { pawn = it }, label = { Text("Pawn symbol") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Enable this piece mod", Modifier.weight(1f))
            Switch(active, { active = it })
        }
        Button(onClick = {
            val next = PieceSet(setName.ifBlank { "My pieces" }, king.ifBlank { "♚" }, queen.ifBlank { "♛" },
                rook.ifBlank { "♜" }, bishop.ifBlank { "♝" }, knight.ifBlank { "♞" }, pawn.ifBlank { "♟" }, active)
            pieceSet = next
            ModStore.saveSet(context, next)
            savedSets = ModStore.loadSets(context)
            onPieceSetChanged(next)
            Toast.makeText(context, "Piece mod saved", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("SAVE & APPLY PIECE MOD") }

        savedSets.forEach { saved ->
            OutlinedButton(onClick = {
                pieceSet = saved
                setName = saved.name
                king = saved.king; queen = saved.queen; rook = saved.rook
                bishop = saved.bishop; knight = saved.knight; pawn = saved.pawn
                active = saved.enabled
                ModStore.saveSet(context, saved)
                onPieceSetChanged(saved)
            }, modifier = Modifier.fillMaxWidth()) { Text("APPLY PIECE MOD: " + saved.name) }
        }

        HorizontalDivider()
        Text("CUSTOM GAME MODE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(modeName, { modeName = it }, label = { Text("Mode name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(modeFen, { modeFen = it }, label = { Text("Starting position (FEN)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Text("Bot strength: ${skill.toInt()} / 20")
        Slider(value = skill, onValueChange = { skill = it }, valueRange = 0f..20f, steps = 19)
        Button(onClick = {
            try {
                val board = Board()
                board.loadFromFen(modeFen.trim())
                val mode = CustomMode(modeName.ifBlank { "Custom mode" }, board.fen, skill.toInt())
                ModStore.saveMode(context, mode)
                savedModes = ModStore.loadModes(context)
                Toast.makeText(context, "Mode saved", Toast.LENGTH_SHORT).show()
                onStartMode(mode)
            } catch (_: Exception) {
                Toast.makeText(context, "Invalid FEN. Check the starting position.", Toast.LENGTH_LONG).show()
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("SAVE & START CUSTOM MODE") }
        savedModes.forEach { saved ->
            OutlinedButton(onClick = { onStartMode(saved) }, modifier = Modifier.fillMaxWidth()) {
                Text("LOAD MODE: " + saved.name + " · skill " + saved.skill + "/20")
            }
        }

        HorizontalDivider()
        Text("MOD IMPORT / EXPORT", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        Text("Portable JSON format: export copies the current piece set; paste a compatible JSON mod to import it.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("LevyCHESS mod", pieceSet.toJson()))
            Toast.makeText(context, "Mod JSON copied", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("EXPORT PIECE MOD JSON") }
        OutlinedTextField(importText, { importText = it }, label = { Text("Paste mod JSON here") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        Button(onClick = {
            runCatching {
                val obj = JSONObject(importText)
                require(obj.optString("type") == "piece-set")
                val imported = PieceSet.fromJson(obj)
                pieceSet = imported
                setName = imported.name
                king = imported.king; queen = imported.queen; rook = imported.rook
                bishop = imported.bishop; knight = imported.knight; pawn = imported.pawn
                active = true
                ModStore.saveSet(context, imported)
                savedSets = ModStore.loadSets(context)
                onPieceSetChanged(imported)
                Toast.makeText(context, "Mod imported and applied", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Invalid or unsupported mod JSON", Toast.LENGTH_LONG).show()
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("IMPORT & APPLY MOD") }
        Text("Custom modes use valid chess FEN positions and standard chess movement. Custom piece symbols are visual skins, not new movement rules.", style = MaterialTheme.typography.bodySmall)
    }
}
