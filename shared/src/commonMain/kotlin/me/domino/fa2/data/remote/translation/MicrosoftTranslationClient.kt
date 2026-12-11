package me.domino.fa2.data.remote.translation

import io.ktor.http.ContentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal class MicrosoftTranslationClient(
    private val transport: TranslationHttpTransport,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : TranslationProviderClient {
  override suspend fun translate(request: TranslationRequest): String {
    val parameters = buildList {
      add("to" to mapTargetLanguage(request.targetLanguageCode))
      add("isEnterpriseClient" to "false")

      val source = request.sourceLanguageCode.trim()
      add("from" to if (source.equals("auto", ignoreCase = true)) "" else mapTargetLanguage(source))
    }

    val response =
        transport.post(
            url = microsoftTranslateEndpoint,
            request =
                TranslationHttpRequest(
                    parameters = parameters,
                    accept = ContentType.Application.Json,
                    contentType = ContentType.Application.Json,
                    body = buildJsonArray { add(JsonPrimitive(request.sourceText)) }.toString(),
                ),
        )
    ensureTranslationSuccess(response.statusCode, response.body, provider = "Microsoft")

    val root = json.parseToJsonElement(response.body).jsonArray
    val translated =
        root
            .firstOrNull()
            ?.jsonObject
            ?.get("translations")
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("text")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.trim()
            .orEmpty()

    return ensureTranslatedNonBlank(provider = "Microsoft", translated = translated)
  }

  private fun mapTargetLanguage(targetLanguageCode: String): String =
      when (targetLanguageCode.lowercase()) {
        "zh-cn" -> "zh-Hans"
        "zh-tw" -> "zh-Hant"
        else -> targetLanguageCode
      }

  private companion object {
    private const val microsoftTranslateEndpoint =
        "https://edge.microsoft.com/translate/translatetext"
  }
}
