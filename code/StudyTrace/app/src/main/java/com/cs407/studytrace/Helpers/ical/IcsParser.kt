package com.cs407.studytrace.Helpers.ical

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException


// Holds one VEVENT from the feed in plain Kotlin types.
data class IcsEvent(
    val uid: String,
    val summary: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String,
    val description: String,
    val url: String,
)


class IcsParser {

    private val DATE= DateTimeFormatter.BASIC_ISO_DATE
    private val TIME= DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private class Prop(val name: String, val params: Map<String, String>, val value: String)

    // Walks unfolded lines, collects each VEVENT's top-level properties, and skips nested blocks like VALARM.
    fun parser(text:String,defaultZone: ZoneId=ZoneId.systemDefault()): List<IcsEvent> {
        val events = mutableListOf<IcsEvent>()
        var currentEvent: MutableMap<String,Prop>? = null
        var nest =0

        for(line in unfold(text)){
            val prop = currentEvent
            when{
                line == "BEGIN:VEVENT" -> {
                    currentEvent = mutableMapOf()
                    nest=0
                }
                prop == null -> Unit
                line == "END:VEVENT" -> {
                    toEvent(prop,defaultZone)?.let{
                        events.add(it)
                    }
                    currentEvent = null
                }line.startsWith("BEGIN:") -> nest++
                line.startsWith("END:") -> nest--
                nest == 0 -> parseLine(line)?.let { prop[it.name] = it }
            }
        }
        return events
    }

    //splits "NAME;PARAM=val:VALUE into name params,value at the first colon"
    private fun parseLine(line: String): Prop? {
        val colon = line.indexOf(':')
        if (colon <= 0) return null
        val head = line.substring(0, colon).split(';')
        val params = head.drop(1).mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) null else part.substring(0, eq).uppercase() to part.substring(eq + 1).trim('"')
        }.toMap()
        return Prop(head[0].uppercase(), params, line.substring(colon + 1))
    }

    //builds the events and drop them if uid or DTSTART is missing
    private fun toEvent(props: Map<String, Prop>, zone: ZoneId): IcsEvent? {
        val uidProp = props["UID"]
        val startProp = props["DTSTART"]
        if (uidProp == null || startProp == null) {
            return null
        }
        val startMillis = toMillis(startProp, zone)
        if (startMillis == null) {
            return null
        }
        var endMillis = startMillis
        val endProp = props["DTEND"]
        if (endProp != null) {
            val parsedEnd = toMillis(endProp, zone)
            if (parsedEnd != null) {
                endMillis = parsedEnd
            }
        }
        val allDay = startProp.value.trim().length == 8
        var url = ""
        val urlProp = props["URL"]
        if (urlProp != null) {
            url = urlProp.value
        }
        return IcsEvent(
            uid = uidProp.value,
            summary = readText(props, "SUMMARY"),
            startMillis = startMillis,
            endMillis = endMillis,
            allDay = allDay,
            location = readText(props, "LOCATION"),
            description = readText(props, "DESCRIPTION"),
            url = url,
        )
    }
//returns a props unescaped test or ""
    private fun readText(props: Map<String, Prop>, name: String): String {
        val prop = props[name]
        if (prop == null) {
            return ""
        }
        return unescape(prop.value)
    }


    private fun unescape(text: String): String {
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                val next = text[i + 1]
                out.append(if (next == 'n' || next == 'N') '\n' else next)
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
    private fun toMillis(prop: Prop, defaultZone: ZoneId): Long? = try {
        val value = prop.value.trim()
        when {
            value.length == 8 ->
                LocalDate.parse(value, DATE).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            value.endsWith("Z") ->
                LocalDateTime.parse(value.dropLast(1), TIME).toInstant(ZoneOffset.UTC).toEpochMilli()
            else -> {
                val zone = prop.params["TZID"]?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: defaultZone
                LocalDateTime.parse(value, TIME).atZone(zone).toInstant().toEpochMilli()
            }
        }
    } catch (_: DateTimeParseException) {
        null
    }

    //CITE: used Claude to construct this function.
    //converts "\r\n" in the string to \n, so that a space or tab does not break the link
    private fun unfold(text: String): List<String> {
        val lines = mutableListOf<StringBuilder>()
        for (rawLines in text.replace("\r\n", "\n").split("\n")) {
            val continues = rawLines.startsWith(" ") || rawLines.startsWith("\t")
            if (continues && lines.isNotEmpty()) {
                lines.last().append(rawLines.substring(1))
            } else {
                lines.add(StringBuilder(rawLines))
            }
        }
        return lines.map { it.toString()}.filter { it.isNotEmpty() }
    }


}

