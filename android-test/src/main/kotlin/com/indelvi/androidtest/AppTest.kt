package com.indelvi.androidtest

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.indelvi.observations.BehaviorFrequency
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Uses the libraries as an app does. R8 shrinks the release build, and a class that it wrongly removes fails here. */
class AppTest : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val problem = runCatching { useObservations() }.exceptionOrNull()
        val result = Bundle().apply { putString("result", problem?.stackTraceToString() ?: "passed") }
        finish(if (problem == null) Activity.RESULT_OK else Activity.RESULT_CANCELED, result)
    }

    private fun useObservations() {
        val json = """{"behavior":"Waves","rating":50}"""
        val observation = Json.decodeFromString<Observation>(json)
        check(observation.rating == BehaviorFrequency.DEVELOPING)
        check(Json.encodeToString(observation) == json)
        check(Json.decodeFromString<Observation>("""{"behavior":"Waves","rating":null}""").rating == null)

        val unknown = runCatching { Json.decodeFromString<Observation>("""{"behavior":"Waves","rating":7}""") }
        check(unknown.exceptionOrNull() is SerializationException)
    }
}

@Serializable
private data class Observation(
    val behavior: String,
    val rating: BehaviorFrequency?,
)
