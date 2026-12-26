package com.example.picointerior.p83c4a91e.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

private val modelKeys = mapOf(
    Furniture.SOFA to "sofas",
    Furniture.LOVESEAT to "loveseats",
    Furniture.CHAIR to "chairs",
    Furniture.DESK to "desks",
    Furniture.COFFEE_TABLE to "coffee_tables",
)

internal data class InterpretedBrief(val intent: LayoutIntent, val source: LayoutSource)

internal suspend fun interpretBrief(brief: String): InterpretedBrief? {
    val model = withContext(Dispatchers.IO) { queryLocalModel(brief) }
    if (model != null) return InterpretedBrief(model, LayoutSource.LOCAL_AI)
    return offlineBrief(brief)?.let { InterpretedBrief(it, LayoutSource.OFFLINE) }
}

private fun queryLocalModel(brief: String): LayoutIntent? {
    val endpoint = URI("http://127.0.0.1:8765/v1/chat/completions").toURL()
    val connection = endpoint.openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 1_500
        connection.readTimeout = 25_000
        connection.instanceFollowRedirects = false
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(modelRequest(brief).toString()) }
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val text = JSONObject(body).getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
        parseModelBrief(text, brief)
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    } finally {
        connection.disconnect()
    }
}

private fun modelRequest(brief: String): JSONObject {
    val properties = JSONObject()
    modelKeys.values.forEach {
        properties.put(it, JSONObject().put("type", "integer").put("minimum", 0).put("maximum", MAX_SUGGESTED_PIECES))
    }
    properties.put(
        "desk_preference",
        JSONObject().put("type", "string").put("enum", JSONArray(listOf("any", "left", "right", "farther"))),
    )
    properties.put("open_center", JSONObject().put("type", "boolean"))
    val schema = JSONObject().put("type", "object")
        .put("properties", properties)
        .put("required", JSONArray(modelKeys.values.toList() + listOf("desk_preference", "open_center")))
        .put("additionalProperties", false)
    val instructions = """
        Interpret an interior-design brief using only this furniture catalog. Return JSON only.
        Give integer counts for sofas (3 seats), loveseats (2 seats), chairs (1 seat), desks,
        and coffee_tables. Include explicitly requested furniture and meet seating counts.
        For a use such as work or reading, select only the small number of pieces needed.
        Use at most six pieces in total. Use 0 for unused pieces. Set desk_preference to
        any, left, right, or farther; farther means the back of the planning area.
        Set open_center to true only if the brief asks for open space in the middle.
        Example: "Seat four and put a desk on the right" →
        {"sofas":1,"loveseats":0,"chairs":1,"desks":1,"coffee_tables":0,"desk_preference":"right","open_center":false}
    """.trimIndent()
    return JSONObject()
        .put("model", "layout-model")
        .put("temperature", 0)
        .put("max_tokens", 180)
        .put("messages", JSONArray()
            .put(JSONObject().put("role", "system").put("content", instructions))
            .put(JSONObject().put("role", "user").put("content", brief)))
        .put("response_format", JSONObject().put("type", "json_schema")
            .put("json_schema", JSONObject().put("name", "layout_brief").put("schema", schema)))
}

private fun parseModelBrief(text: String, brief: String): LayoutIntent? {
    val result = JSONObject(text)
    val items = modelKeys.flatMap { (item, key) ->
        val count = result.getInt(key)
        if (count !in 0..MAX_SUGGESTED_PIECES) return null
        List(count) { item }
    }
    val completed = completeFurniture(items, brief) ?: return null
    val side = DeskPreference.entries.firstOrNull { it.name.equals(result.getString("desk_preference"), ignoreCase = true) }
        ?: return null
    return LayoutIntent(completed, side, result.getBoolean("open_center"))
}
