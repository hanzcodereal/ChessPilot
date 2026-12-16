package com.hanzdev.chesspilot

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    const val REPO = "hanzcodereal/ChessPilot"

    sealed class Result {
        object UpToDate : Result()
        data class Available(val version: String, val url: String) : Result()
        data class Failed(val reason: String) : Result()
    }

    fun check(currentVersion: String, onResult: (Result) -> Unit) {
        Thread {
            onResult(fetch(currentVersion))
        }.start()
    }

    private fun fetch(currentVersion: String): Result {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL("https://api.github.com/repos/$REPO/releases/latest")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            when (val code = conn.responseCode) {
                200 -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val latest = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
                    if (latest.isEmpty()) return Result.Failed("No release found")
                    if (!isNewer(latest, currentVersion)) return Result.UpToDate
                    Result.Available(latest, downloadUrl(json))
                }
                404 -> Result.Failed("No release published yet")
                else -> Result.Failed("Server answered $code")
            }
        } catch (e: Exception) {
            Result.Failed(e.message ?: "No connection")
        } finally {
            conn?.disconnect()
        }
    }

    private fun downloadUrl(json: JSONObject): String {
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name")
                if (name.endsWith(".apk")) return a.optString("browser_download_url")
            }
        }
        return json.optString("html_url", "https://github.com/$REPO/releases/latest")
    }

    internal fun isNewer(latest: String, current: String): Boolean {
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun parts(v: String): List<Int> =
        v.split('.', '-').map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
}
