package com.cs407.studytrace.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

class CanvasFeed {
    fun normalizeUrl(input:String):String?{
        val txt = input.trim().replaceFirst(Regex("^webcal://", RegexOption.IGNORE_CASE), "https://")
        val uri = runCatching { URI(txt) }.getOrNull()?:return null
        val path = uri.path.orEmpty()
        val looksGood = uri.scheme.equals("https",ignoreCase = true) &&  !uri.host.isNullOrBlank() && path.contains("/feeds/calenders/") && path.endsWith(".ics")
        return if(looksGood) uri.toString() else null
    }

    suspend fun download(url:String):String = withContext(Dispatchers.IO){
        val conn = URL(url).openConnection() as HttpURLConnection
        try{
            conn.connectTimeout = 10000
            conn.readTimeout = 20000
            conn.setRequestProperty("Accept", "text/calender")
            val status = conn.responseCode
            if(status!= HttpURLConnection.HTTP_OK) throw IOException("HTTP error $status")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (!body.contains("BEGIN:VCALENDAR")) throw IOException("Canvas did not return a calendar")
            body
        }finally {
            conn.disconnect()
        }
    }
}