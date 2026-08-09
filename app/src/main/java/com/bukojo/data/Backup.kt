package com.bukojo.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun toJson(entries: List<Entry>): String {
    val arr = JSONArray()
    entries.forEach { e ->
        arr.put(JSONObject().apply {
            put("text", e.text)
            put("type", e.type.name)
            put("state", e.state.name)
            put("date", e.date)
            put("collection", e.collection ?: JSONObject.NULL)
            put("signifier", e.signifier ?: JSONObject.NULL)
            put("indent", e.indent)
        })
    }
    return JSONObject().put("version", 3).put("entries", arr).toString(2)
}

// ids are not exported: import always inserts fresh rows, so a restore can never
// clobber existing data — worst case is duplicates, never loss
fun fromJson(json: String): List<Entry> {
    val arr = JSONObject(json).getJSONArray("entries")
    return (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        Entry(
            text = o.getString("text"),
            type = BulletType.valueOf(o.getString("type")),
            state = BulletState.valueOf(o.getString("state")),
            date = o.getLong("date"),
            collection = if (o.isNull("collection")) null else o.getString("collection"),
            signifier = if (o.isNull("signifier")) null else o.getString("signifier"),
            indent = o.optInt("indent"),
        )
    }
}

private val mdDate = DateTimeFormatter.ofPattern("EEEE · MMM d, yyyy")

fun toMarkdown(entries: List<Entry>): String = buildString {
    appendLine("# bukojo")
    val (collected, journal) = entries.partition { it.collection != null }
    journal.groupBy { LocalDate.ofEpochDay(it.date) }.toSortedMap().forEach { (date, list) ->
        appendLine()
        appendLine("## ${date.format(mdDate)}")
        list.forEach { appendLine(it.toMarkdownLine()) }
    }
    collected.groupBy { it.collection!! }.toSortedMap().forEach { (name, list) ->
        appendLine()
        appendLine("## $name")
        list.forEach { appendLine(it.toMarkdownLine()) }
    }
}

private fun Entry.toMarkdownLine(): String {
    val glyph = when (state) {
        BulletState.DONE -> "✕"
        BulletState.MIGRATED -> ">"
        BulletState.SCHEDULED -> "<"
        else -> when (type) { BulletType.TASK -> "•"; BulletType.EVENT -> "○"; BulletType.NOTE -> "–" }
    }
    val body = if (state == BulletState.STRUCK) "~~$text~~" else text
    return "${"  ".repeat(indent)}- ${signifier?.plus(" ") ?: ""}$glyph $body"
}
