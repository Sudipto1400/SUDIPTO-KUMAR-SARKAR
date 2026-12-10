package com.example.data

import java.util.UUID
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

object VaultUtils {
  private val titleRegex = Regex("<title[^>]*>([^<]*)", RegexOption.IGNORE_CASE)
  private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

  fun newAppId(): String =
    "a" +
      System.currentTimeMillis().toString(36) +
      UUID.randomUUID().toString().replace("-", "").take(4)

  fun hueForId(id: String): Float {
    var h = 7
    for (ch in id) {
      h = (h * 31 + ch.code)
    }
    val positive = if (h == Int.MIN_VALUE) 0 else abs(h)
    return (positive % 360).toFloat()
  }

  fun guessTitleFromHtml(code: String): String =
    titleRegex.find(code)?.groupValues?.getOrNull(1)?.trim().orEmpty()

  fun toBengaliNumber(value: Int): String =
    value.toString().map { ch -> if (ch in '0'..'9') bengaliDigits[ch - '0'] else ch }.joinToString("")

  val sampleStopwatchHtml: String =
    """
    <!doctype html>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>স্টপওয়াচ</title>
    <style>
      body{margin:0;min-height:100vh;display:grid;place-items:center;background:#0f172a;color:#fff;font-family:system-ui,sans-serif}
      main{text-align:center}
      h1{font-size:64px;font-weight:200;font-variant-numeric:tabular-nums;margin:0 0 20px}
      button{border:0;border-radius:99px;padding:12px 26px;margin:4px;font-size:16px;background:#7bdcb5;color:#06231b;font-weight:600;cursor:pointer}
      button+button{background:#334155;color:#fff}
    </style>
    <main>
      <h1 id="t">00:00.0</h1>
      <button onclick="s()">শুরু / থামুন</button>
      <button onclick="r()">রিসেট</button>
    </main>
    <script>
      let v=0,i=0;const t=document.getElementById('t');
      function f(){const m=Math.floor(v/600),s=((v%600)/10).toFixed(1);t.textContent=String(m).padStart(2,'0')+':'+s.padStart(4,'0')}
      function s(){i?(clearInterval(i),i=0):i=setInterval(()=>{v++;f()},100)}
      function r(){clearInterval(i);i=0;v=0;f()}
    </script>
    """.trimIndent()
}

object VaultBackupCodec {
  fun exportJson(apps: List<VaultAppEntity>): String {
    val array = JSONArray()
    for (app in apps) {
      array.put(
        JSONObject().apply {
          put("id", app.id)
          put("title", app.title)
          put("icon", app.icon)
          put("desc", app.description)
          put("code", app.code)
          put("storage", app.allowStorage)
          put("fav", app.isFavorite)
          put("created", app.createdAt)
          put("updated", app.updatedAt)
          put("opened", app.openedAt)
        }
      )
    }
    return JSONObject().apply {
      put("v", 1)
      put("apps", array)
    }.toString(2)
  }

  fun importJson(raw: String): Result<List<VaultAppEntity>> = runCatching {
    val trimmed = raw.trim()
    val array =
      if (trimmed.startsWith("[")) {
        JSONArray(trimmed)
      } else {
        val root = JSONObject(trimmed)
        if (!root.has("apps")) throw IllegalArgumentException("Missing apps array")
        root.getJSONArray("apps")
      }

    val now = System.currentTimeMillis()
    buildList {
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        if (!obj.has("code")) continue
        val code = obj.opt("code") as? String ?: continue
        val rawId = obj.optString("id", "").trim()
        add(
          VaultAppEntity(
            id = rawId.ifEmpty { VaultUtils.newAppId() },
            title = obj.optString("title", "").trim().ifEmpty { "নামহীন অ্যাপ" },
            icon = obj.optString("icon", "").trim().ifEmpty { "🧩" },
            description = obj.optString("desc", ""),
            code = code,
            allowStorage = obj.optBoolean("storage", false),
            isFavorite = obj.optBoolean("fav", false),
            createdAt = obj.optLong("created", now),
            updatedAt = now,
            openedAt = obj.optLong("opened", 0L),
          )
        )
      }
    }
  }
}
