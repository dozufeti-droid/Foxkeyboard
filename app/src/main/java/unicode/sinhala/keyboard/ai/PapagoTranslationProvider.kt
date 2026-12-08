package unicode.sinhala.keyboard.ai

import android.content.Context
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Official NAVER Cloud API. Only called for explicit Korean translation taps. */
internal object PapagoTranslationProvider {
    const val PREF_KEY = "fox_korean_use_official_papago"
    private const val ENDPOINT = "https://papago.apigw.ntruss.com/nmt/v1/translation"
    fun selected(context: Context): Boolean =
        context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getBoolean(PREF_KEY, false)

    fun translateEnglish(context: Context, text: String, honorific: Boolean): String {
        val store = ApiKeyStore(context)
        val id = store.load("Papago Client ID").orEmpty()
        val secret = store.load("Papago Client Secret").orEmpty()
        require(id.isNotBlank() && secret.isNotBlank()) { "Papago API key missing; check AI Settings" }
        require(text.isNotBlank() && text.length <= 5000) { "Papago source length exceeds API limit" }
        val body = JSONObject().put("source", "en").put("target", "ko")
            .put("text", text).put("honorific", honorific).toString().toByteArray(Charsets.UTF_8)
        val connection = URL(ENDPOINT).openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 8000
            connection.readTimeout = 12000
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("X-NCP-APIGW-API-KEY-ID", id)
            connection.setRequestProperty("X-NCP-APIGW-API-KEY", secret)
            connection.setFixedLengthStreamingMode(body.size)
            connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            if (status !in 200..299) throw PapagoHttpException(status)
            val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readBoundedResponse() }
            val translated = JSONObject(response).optJSONObject("message")?.optJSONObject("result")
                ?.optString("translatedText").orEmpty().trim()
            check(PapagoWire.validKorean(translated)) { "Invalid Korean response" }
            return translated
        } finally {
            connection.disconnect()
        }
    }
}
internal class PapagoHttpException(val status: Int) : IllegalStateException("Papago HTTP $status")
