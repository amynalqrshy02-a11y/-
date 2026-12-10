package com.example.ai

import android.util.Log
import com.example.data.SampleCatalog
import com.example.model.CurrencyConfig
import com.example.model.CurrencyType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class AiAssistantResponse(
    val message: String,
    val productIds: List<String>
)

class AiAssistantRepository {
    companion object {
        private const val TAG = "AiAssistantRepo"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private fun buildDiscountedProductsJson(currency: CurrencyType): String {
        val array = JSONArray()
        SampleCatalog.products
            .filter { it.discountPercent > 0 }
            .forEach { product ->
                val obj = JSONObject().apply {
                    put("id", product.id)
                    put("nameAr", product.nameAr)
                    put("category", product.category)
                    put("subCategory", product.subCategory)
                    put("store", product.store)
                    put("originalPriceSar", product.priceSar)
                    put("discountedPriceSar", product.discountedPriceSar)
                    put("displayPrice", CurrencyConfig.format(product.discountedPriceSar, currency))
                    put("discountPercent", product.discountPercent)
                    put("description", product.description)
                }
                array.put(obj)
            }
        return array.toString()
    }

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "message" to Schema.string(
                description = "رد المساعد الذكي باللغة العربية الفصحى المبسطة والودودة"
            ),
            "productIds" to Schema.array(
                items = Schema.string(),
                description = "معرّفات المنتجات المخفضة المقترحة من قائمة JSON فقط، أو مصفوفة فارغة إذا كنت تطرح أسئلة توضيحية أو لم تجد مطابقاً"
            )
        )
    )

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        currency: CurrencyType
    ): GenerativeModel {
        val discountedJson = buildDiscountedProductsJson(currency)
        val instructionText = """
أنت "مساعد الدبعي الذكي"، مستشار التسوق الرسمي لمتجر "أمين الدبعي".
تحدث دائماً باللغة العربية فقط بأسلوب ودود ومختصر وواضح.

القواعد الصارمة:
1. يُمنع منعاً باتاً ترشيح أي منتج غير موجود في قائمة المنتجات المخفضة التالية (JSON)، حيث إن جميع المنتجات المسموح بترشيحها يجب أن يكون لديها خصم فعّال (discountPercent > 0).
2. لا تخترع أي أسماء منتجات أو أسعار أو نسب خصم من عندك.
3. قبل تقديم ترشيحات محددة، اسأل العميل من 1 إلى 3 أسئلة قصيرة (عن الميزانية، الفئة المطلوبة، ولمن الهدية أو المناسبة) إذا لم يكن قد حدد احتياجه بشكل واضح بعد. أما إذا طلب العميل مباشرةً مثل "أفضل العروض اليوم" أو حدد فئة وميزانية واضحة (مثل "ميزانيتي أقل من 50")، يمكنك ترشيح المنتجات المناسبة فوراً أو سؤاله سؤالاً سريعاً مع عرض الأنسب.
4. إذا لم يوجد منتج مخفض يناسب طلب العميل (مثلاً ميزانية منخفضة جداً أو منتج غير متوفر في العروض)، اعتذر بلطف باللغة العربية واقترح عليه تصفح صفحة "العروض".
5. أرجع دائماً كائن JSON مطابقاً للمخطط يحتوي على:
   - message: نص الرد العربي.
   - productIds: مصفوفة بمعرّفات (id) المنتجات المرشحة من القائمة أدناه فقط (أو مصفوفة فارغة [] عند طرح الأسئلة أو عدم وجود مطابقة).

قائمة المنتجات المخفضة المتاحة (العملة الأساسية ر.س والعملة المختارة حالياً ${currency.arabicName}):
$discountedJson
        """.trimIndent()

        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@AiAssistantRepository.responseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(instructionText) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun askAssistant(
        history: List<Content>,
        userMessage: String,
        currency: CurrencyType
    ): Result<AiAssistantResponse> {
        return try {
            val primary by lazy {
                createModel("gemini-4-hydrogen", ThinkingLevel.LOW, currency)
            }
            val fallback by lazy {
                createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, currency)
            }

            val jsonString = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = history)
                val buffer = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("لم يُرجع المساعد استجابة. يرجى المحاولة مجدداً."))
            }

            val validDiscountedIds = SampleCatalog.products
                .filter { it.discountPercent > 0 }
                .map { it.id }
                .toSet()

            val json = JSONObject(jsonString)
            val message = json.optString("message", "").ifBlank {
                "مرحباً بك في متجر أمين الدبعي! كيف يمكنني مساعدتك اليوم؟"
            }
            val idsArray = json.optJSONArray("productIds") ?: JSONArray()
            val productIds = (0 until idsArray.length())
                .mapNotNull { idx -> idsArray.optString(idx) }
                .filter { it in validDiscountedIds }
                .distinct()

            Result.success(AiAssistantResponse(message = message, productIds = productIds))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI assistant request timed out", e)
            Result.failure(Exception("انتهت مهلة الاتصال بالمساعد الذكي. يرجى المحاولة مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI assistant request failed", e)
            Result.failure(
                Exception(e.localizedMessage ?: "تعذّر الاتصال بالمساعد الذكي. تحقق من الشبكة وحاول مجدداً.")
            )
        }
    }
}
