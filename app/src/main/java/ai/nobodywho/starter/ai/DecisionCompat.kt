package ai.nobodywho.starter.ai

import ai.nobodywho.DecisionAnswer
import ai.nobodywho.DecisionQuestion
import ai.nobodywho.DecisionResponse
import ai.nobodywho.DecisionUsage
import org.json.JSONArray
import org.json.JSONObject
import uniffi.nobodywho.RustDecision
import uniffi.nobodywho.loadModel
import java.io.Closeable

/**
 * Drop-in replacement for [ai.nobodywho.Decision] on Android.
 *
 * Workaround for nobodywho-android 6.0.0 and 7.0.0: `Decision.decide()` crashes on Android with
 * `NoSuchMethodError: JSONStringer.array()`, because the Kotlin wrapper is compiled against
 * the desktop `org.json` library while Android ships its own, incompatible, `org.json`.
 * This class calls the same native API and (de)serializes JSON with Android's `org.json`.
 *
 * Once fixed upstream, replace it with `ai.nobodywho.Decision` (same `fromPath` and `decide`).
 */
class DecisionCompat private constructor(private val inner: RustDecision) : Closeable {

    companion object {
        suspend fun fromPath(
            modelPath: String,
            useGpu: Boolean = true,
            contextSize: UInt? = null,
        ): DecisionCompat {
            val model = loadModel(modelPath, useGpu, null, null, null)
            return DecisionCompat(RustDecision(model, contextSize))
        }
    }

    /** Runs the [questions] over [state], which may be text, a map, or a list. */
    suspend fun decide(state: Any, questions: Map<String, DecisionQuestion>): DecisionResponse {
        val questionsJson = JSONObject()
        questions.forEach { (name, question) -> questionsJson.put(name, question.toJson()) }

        val response = JSONObject(
            inner.decide(stateJson = jsonString(state), questionsJson = questionsJson.toString())
        )
        return parseResponse(response)
    }

    override fun close() = inner.destroy()

    // Android's JSONObject keeps insertion order, so criteria stay in the order given.
    private fun toJson(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().apply { value.forEach { (k, v) -> put(k.toString(), toJson(v)) } }
        is Iterable<*> -> JSONArray().apply { value.forEach { put(toJson(it)) } }
        is Array<*> -> toJson(value.asList())
        else -> value
    }

    /** Serializes any JSON value, including a bare string or number, to JSON text. */
    private fun jsonString(value: Any?): String {
        val wrapped = JSONArray().put(toJson(value)).toString()
        return wrapped.substring(1, wrapped.length - 1)
    }

    private fun DecisionQuestion.toJson(): JSONObject = when (this) {
        is DecisionQuestion.Choice -> JSONObject()
            .put("type", "choice")
            .put("instructions", toJson(instructions))
            .put("criteria", toJson(criteria))
        is DecisionQuestion.Score -> JSONObject()
            .put("type", "score")
            .put("instructions", toJson(instructions))
            .put("criteria", toJson(criteria))
        is DecisionQuestion.Noul -> JSONObject()
            .put("type", "noul")
            .put("instructions", toJson(instructions))
            .apply { criteria?.let { put("criteria", toJson(it)) } }
    }

    private fun parseResponse(response: JSONObject): DecisionResponse {
        val answers = response.getJSONObject("answers")
        val usage = response.getJSONObject("usage")
        return DecisionResponse(
            answers = answers.keys().asSequence().associateWith { name ->
                val answer = answers.getJSONObject(name)
                when (answer.getString("type")) {
                    "choice" -> DecisionAnswer.Choice(
                        choice = answer.getString("choice"),
                        probabilities = probabilities(answer.getJSONObject("probabilities")),
                        confidence = answer.getDouble("confidence"),
                    )
                    "score" -> DecisionAnswer.Score(
                        score = answer.getDouble("score"),
                        legend = answer.getJSONObject("legend").let { legend ->
                            legend.keys().asSequence().associateWith { key ->
                                legend.opt(key).takeUnless { it == JSONObject.NULL }
                            }
                        },
                        probabilities = probabilities(answer.getJSONObject("probabilities")),
                        confidence = answer.getDouble("confidence"),
                    )
                    else -> DecisionAnswer.Noul(answer.getDouble("noul"))
                }
            },
            usage = DecisionUsage(
                inputTokens = usage.getInt("input_tokens"),
                outputTokens = usage.getInt("output_tokens"),
            ),
        )
    }

    private fun probabilities(json: JSONObject): Map<String, Double> =
        json.keys().asSequence().associateWith { json.getDouble(it) }
}
