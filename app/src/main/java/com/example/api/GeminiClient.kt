package com.example.api

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null,
    val generationConfig: GenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val temperature: Float? = 0.3f
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content?
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun generateNutritionAdvice(prompt: String, lang: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val isDefaultOrEmpty = apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)

        if (isDefaultOrEmpty) {
            return getOfflineFallbackAdvice(prompt, lang)
        }

        val systemInstruction = """
            You are "Ana Anthu Nutrition Bot", an AI chatbot designed for caregivers and health workers in Malawi to prevent child malnutrition.
            Respond in simple, warm, clear language using English or Chichewa as requested by the user.
            Rely on Malawi Nutrition Guidelines, WHO growth standards, UNICEF recommendations, and Malawi's Expanded Program on Immunization (EPI).
            Always emphasize exclusive breastfeeding for 0-6 months, enriched complementary porridge (Likuni Phala) for 6+ months with peanuts, avocado, or eggs.
            If the query implies severe symptoms like persistent fever, diarrhea, severe wasting, or lethargy, immediately issue a red-flag warning instructing them to visit the nearest clinic (e.g. Kamuzu Central Hospital or Bwaila Hospital).
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        return try {
            val response = service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: getOfflineFallbackAdvice(prompt, lang)
        } catch (e: Exception) {
            getOfflineFallbackAdvice(prompt, lang)
        }
    }

    private fun getOfflineFallbackAdvice(prompt: String, lang: String): String {
        val q = prompt.lowercase()
        val isChichewa = lang.lowercase() == "chichewa" || q.contains("mwana") || q.contains("phala") || q.contains("mkaka")

        if (isChichewa) {
            return when {
                q.contains("fever") || q.contains("kutentha") || q.contains("kutsegula") || q.contains("diarrhea") || q.contains("vomit") || q.contains("asanza") -> {
                    "⚠️ CHENJEZO LABWINO LA CHIPATALA:\nMwana wanu ali ndi zizindikiro zomwe zikufuna chithandizo chamankhwala mwamsanga! Chonde pitani ku chipatala chapafupi monga Bwaila Hospital kapena Kamuzu Central Hospital nthawi yomweyo."
                }
                q.contains("mkaka") || q.contains("bere") || q.contains("breastfeed") -> {
                    "🍼 UPANGIRI WA KUDYETSA (0-6 Months):\nMayi azidyesa mwana mkaka wa m'bere wokha kwa miyezi 6 yoyambirira. Musamupatse mwana madzi kapena chakudya china chabwino chilichonse pakadali pano kuti mupewe matenda am'mimba."
                }
                q.contains("phala") || q.contains("porridge") || q.contains("wean") || q.contains("complementary") -> {
                    "🥣 UPANGIRI WA PHALA (6+ Months):\nMwana akafika miyezi 6, yambitsani kumudyetsa phala lokhuthala monga Likuni Phala. Kuti mwanayo akule bwino, sakanizani phala ndi ufa wa mtedza, mbatata yosenda, mazira kapena mafuta pang'ono."
                }
                q.contains("katemera") || q.contains("vaccine") || q.contains("remind") -> {
                    "💉 CHIDULE CHA KATEMERA (EPI Malawi):\nOnetsetsani kuti mwana wanu akulandira katemera onse pa nthawi yake:\n- Pakubadwa: BCG ndi OPV 0\n- Sabata 6, 10, ndi 14: Pentavalent, OPV, Rotavirus, ndi PCV\n- Miyezi 9: Katemera wa Chikuku (Measles)"
                }
                else -> {
                    "🌸 Moni kuchokera ku Ana Anthu Nutrition Bot! (Educational Fallback Mode)\nNdilipo kuti ndikuthandizeni ndi upangiri uliwonse wokhudza kadyetsedwe ka mwana, katemera, ndi kukulira bwino kwa ana anu m'boma la Malawi. Kodi ndikuthandizeni bwanji lero?"
                }
            }
        } else {
            return when {
                q.contains("fever") || q.contains("diarrhea") || q.contains("vomit") || q.contains("cough") || q.contains("sick") -> {
                    "⚠️ CLINIC REFERRAL ALERT:\nYour child exhibits warning symptoms that require immediate professional medical attention. Please take your child to the nearest health facility (e.g., Bwaila Hospital or Kamuzu Central Hospital) immediately."
                }
                q.contains("breastfeed") || q.contains("milk") || q.contains("baby") || q.contains("infant") -> {
                    "🍼 EXCLUSIVE BREASTFEEDING (0-6 Months):\nExclusively breastfeed your child for the first 6 months of life. Do not give water, infant formula, porridge, or any other liquids. This protects your baby from diarrheal infections and builds immunity."
                }
                q.contains("porridge") || q.contains("phala") || q.contains("complementary") || q.contains("food") -> {
                    "🥣 ENRICHED PORRIDGE (6+ Months):\nFrom 6 months onwards, introduce enriched porridge (Likuni Phala). Mix basic maize/soya porridge with groundnut powder, mashed avocado, well-cooked egg yolk, or red palm oil to provide dense vitamins and proteins."
                }
                q.contains("vaccine") || q.contains("immunization") || q.contains("schedule") || q.contains("epi") -> {
                    "💉 MALAWI EPI SCHEDULE REMINDERS:\nKeep track of your child's vaccination milestones:\n- At Birth: BCG (Tuberculosis) & OPV 0\n- Weeks 6, 10, & 14: Pentavalent, OPV, Rotavirus, PCV\n- 9 Months: Measles-Rubella 1 (MR 1)\nEnsure you visit the clinic for all immunization days."
                }
                else -> {
                    "🌸 Hello from Ana Anthu Nutrition Bot! (Educational Fallback Mode)\nI am here to guide you with trusted health and nutrition info based on WHO and Malawi Ministry of Health protocols. How can I assist you with your child's health today?"
                }
            }
        }
    }
}
