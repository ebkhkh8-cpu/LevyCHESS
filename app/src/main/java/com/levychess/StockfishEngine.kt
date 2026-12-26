package com.levychess

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Local UCI bridge for the official Stockfish Android ARM64 universal binary.
 * The build workflow places the official executable and its NNUE files in assets/engine.
 */
class StockfishEngine(private val context: Context) {
    suspend fun bestMove(fen: String, skill: Int, depth: Int): String? = withContext(Dispatchers.IO) {
        val engineDir = File(context.filesDir, "stockfish")
        if (!File(engineDir, "stockfish").exists()) {
            engineDir.deleteRecursively()
            engineDir.mkdirs()
            try {
                copyAssetTree("engine", engineDir)
            } catch (_: Exception) {
                return@withContext null
            }
        }
        val executable = File(engineDir, "stockfish")
        if (!executable.exists()) return@withContext null
        executable.setExecutable(true, true)

        val process = try {
            ProcessBuilder(executable.absolutePath)
                .directory(engineDir)
                .redirectErrorStream(true)
                .start()
        } catch (_: Exception) {
            return@withContext null
        }

        try {
            val input = process.outputStream.bufferedWriter()
            val output = process.inputStream.bufferedReader()
            fun send(command: String) {
                input.write(command)
                input.newLine()
                input.flush()
            }
            fun waitFor(prefix: String, timeoutMs: Long = 12000): String? {
                val deadline = System.currentTimeMillis() + timeoutMs
                while (System.currentTimeMillis() < deadline) {
                    if (output.ready()) {
                        val line = output.readLine() ?: return null
                        if (line.startsWith(prefix)) return line
                    } else {
                        Thread.sleep(15)
                    }
                    if (!process.isAlive) return null
                }
                return null
            }

            send("uci")
            if (waitFor("uciok") == null) return@withContext null
            send("setoption name Threads value 2")
            send("setoption name Hash value 128")
            send("setoption name UCI_LimitStrength value false")
            send("setoption name Skill Level value ${skill.coerceIn(0, 20)}")
            send("isready")
            if (waitFor("readyok") == null) return@withContext null
            send("position fen $fen")
            send("go depth ${depth.coerceIn(8, 24)}")
            val result = waitFor("bestmove", 60000) ?: return@withContext null
            result.split(' ').getOrNull(1)?.takeIf { it.matches(Regex("[a-h][1-8][a-h][1-8][qrbn]?")) }
        } catch (_: Exception) {
            null
        } finally {
            try {
                process.outputStream.bufferedWriter().apply { write("quit\n"); flush() }
                process.waitFor(400, TimeUnit.MILLISECONDS)
            } catch (_: Exception) { }
            if (process.isAlive) process.destroyForcibly()
        }
    }

    private fun copyAssetTree(assetPath: String, destination: File) {
        val children = context.assets.list(assetPath) ?: emptyArray()
        if (children.isEmpty()) {
            val target = File(destination, assetPath.substringAfterLast('/'))
            context.assets.open(assetPath).use { source -> target.outputStream().use { source.copyTo(it) } }
            return
        }
        destination.mkdirs()
        for (child in children) {
            val childAsset = "$assetPath/$child"
            val childTarget = File(destination, child)
            val nested = context.assets.list(childAsset) ?: emptyArray()
            if (nested.isNotEmpty()) copyAssetTree(childAsset, childTarget)
            else context.assets.open(childAsset).use { source -> childTarget.outputStream().use { source.copyTo(it) } }
        }
    }
}
