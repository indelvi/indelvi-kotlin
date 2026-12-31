package com.indelvi.androidtest

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.indelvi.observations.BehaviorFrequency
import com.indelvi.observations.IfKnown
import com.indelvi.observations.Measure
import com.indelvi.observations.Observation
import com.indelvi.observations.SpeechClarity
import kotlinx.serialization.Serializable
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
        val measures =
            """[{"type":3001,"id":100000003001,"uri":"https://example.org/name","level":"ordinal",""" +
                """"name":"Says their name","statement":"How clearly they say their name."}]"""
        val measure = Json.decodeFromString<List<Measure>>(measures).single()
        check(Json.encodeToString(listOf(measure)) == measures)

        val visit =
            Visit("Home", BehaviorFrequency.DEVELOPING, listOf(Observation.create(measure, SpeechClarity.CLEAR)))
        val json = Json.encodeToString(visit)
        check(json.startsWith("""{"place":"Home","waves":50,"observations":[{"d":3001,"i":"""))
        check(Json.decodeFromString<Visit>(json) == visit)

        val missing = Json.decodeFromString<Visit>("""{"place":"Home","waves":null,"observations":[]}""")
        check(missing.waves == null)
        val unknown = runCatching { Json.decodeFromString<Visit>(json.replace(":90}", ":91}")) }
        check(unknown.exceptionOrNull()?.message == "\"v\": expected the code of a speech clarity.")

        val list = """[{"d":102},${Json.encodeToString(visit.observations.single())}]"""
        val received = Json.decodeFromString<List<IfKnown<Observation>>>(list)
        check(received.map { it.value } == listOf(null) + visit.observations)
    }
}

@Serializable
private data class Visit(
    val place: String,
    val waves: BehaviorFrequency?,
    val observations: List<Observation>,
)
