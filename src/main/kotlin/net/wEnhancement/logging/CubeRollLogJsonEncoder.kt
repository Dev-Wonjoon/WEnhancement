package net.wEnhancement.logging

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import java.time.Instant

class CubeRollLogJsonEncoder {
    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(
            Instant::class.java,
            JsonSerializer<Instant> { src, _, _ ->
                JsonPrimitive(src.toString())
            }
        )
        .create()

    fun encode(event: CubeRollLogEvent): String {
        return gson.toJson(event)
    }

}