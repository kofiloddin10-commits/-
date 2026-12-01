package com.example.data

import android.util.Log
import com.example.model.BangladeshLocations
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.RetrievalConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "MapsGroundingService"

data class MapsSourceLink(
    val title: String,
    val uri: String,
    val placeId: String?
)

data class MapsGroundingResponse(
    val answerText: String,
    val sources: List<MapsSourceLink>
)

class MapsGroundingService {

    private fun buildModel(district: String) = run {
        val coords = BangladeshLocations.districtCoordinates[district] ?: (23.8103 to 90.4125)
        val retrievalConfig = RetrievalConfig.builder()
            .setLatLng(LatLng(coords.first, coords.second))
            .setLanguageCode("bn")
            .build()
        val toolConfig = ToolConfig(retrievalConfig = retrievalConfig)
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-4-hydrogen",
            toolConfig = toolConfig,
            tools = listOf(Tool.googleMaps())
        )
    }

    // Default lazy model for general Dhaka-centered lookups
    private val defaultModel by lazy {
        buildModel("ঢাকা")
    }

    suspend fun lookupDeliveryAreaInfo(
        district: String,
        upazila: String,
        area: String,
        customQuery: String? = null
    ): Result<MapsGroundingResponse> {
        return try {
            val model = if (district == "ঢাকা") defaultModel else buildModel(district)
            val prompt = if (!customQuery.isNullOrBlank()) {
                "বাংলাদেশের $district জেলার $upazila উপজেলার $area এলাকা সম্পর্কে Google Maps তথ্যের ভিত্তিতে সংক্ষেপে বাংলায় উত্তর দিন: $customQuery"
            } else {
                "বাংলাদেশের $district জেলার $upazila উপজেলার $area এলাকার প্রধান ল্যান্ডমার্ক, সড়ক যোগাযোগ ও কাছাকাছি চা/রেস্তোরাঁ বা ডেলিভারি পয়েন্ট সম্পর্কে Google Maps তথ্যের ভিত্তিতে ৩-৪ লাইনে সংক্ষিপ্ত ও নির্ভুল তথ্য দিন।"
            }

            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }

            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Google Maps থেকে তথ্য পাওয়া যায়নি।"))
            }

            val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
            val sources = groundingMetadata?.groundingChunks
                ?.mapNotNull { chunk ->
                    val maps = chunk.maps ?: return@mapNotNull null
                    val title = maps.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val uri = maps.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    MapsSourceLink(
                        title = title,
                        uri = uri,
                        placeId = maps.placeId
                    )
                }
                ?.distinctBy { it.uri }
                ?: emptyList()

            Result.success(MapsGroundingResponse(answerText = text, sources = sources))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Maps grounding timed out", e)
            Result.failure(Exception("Google Maps তথ্য লোড হতে সময় বেশি লেগেছে। অনুগ্রহ করে আবার চেষ্টা করুন।", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Maps grounding failed", e)
            Result.failure(e)
        }
    }
}
