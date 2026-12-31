package com.indelvi.androidtest

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.indelvi.observations.BehaviorFrequency
import com.indelvi.observations.IfKnown
import com.indelvi.observations.Measure
import com.indelvi.observations.Observation
import com.indelvi.observations.SpeechClarity
import com.indelvi.observations.SpeechSound
import com.indelvi.observations.WordId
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
            listOf(3001, 3011, 3012).joinToString(",", "[", "]") {
                """{"type":$it,"id":10000000$it,"uri":"https://example.org/$it","level":"ordinal",""" +
                    """"name":"Speaks clearly","statement":"How clearly they speak."}"""
            }
        val (measure, soundMeasure, wordMeasure) = Json.decodeFromString<List<Measure>>(measures)
        check(Json.encodeToString(listOf(measure, soundMeasure, wordMeasure)) == measures)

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

        val sound = checkNotNull(SpeechSound.fromText("c\u0327"))
        check(sound.text == "\u00E7")
        for ((about, parameter) in listOf(soundMeasure to sound, wordMeasure to WordId(819_665_079_228))) {
            val observation = Observation.create(about, SpeechClarity.CLEAR, parameter)
            check(Json.decodeFromString<Observation>(Json.encodeToString(observation)) == observation)
        }
        val notice = "META-INF/com.indelvi/indelvi-observations/THIRD-PARTY-NOTICES.txt"
        check(checkNotNull(javaClass.classLoader).getResource(notice) != null) { "The app has no notice." }
    }
}

@Serializable
private data class Visit(
    val place: String,
    val waves: BehaviorFrequency?,
    val observations: List<Observation>,
)
