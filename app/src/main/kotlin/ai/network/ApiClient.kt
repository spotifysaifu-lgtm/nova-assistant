package ai.network

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.squareup.okhttp3.*
import java.io.IOException
import java.util.concurrent.Timeout

const val DEFAULT_BASE_URL = "https://api.anthropic.com/v1"
const val TIMEOUT_SECONDS = 60

data class ApiResponse(
    val id: String,
    val `type`: String,
    val role: String,
    val content: List<ContentBlock>,
    val model: String,
    val usage: Usage
)

data class ContentBlock(
    val type: String,
    val text: String
)

data class Usage(
    val inputTokens: Int,
    val outputTokens: Int
)

object ApiException(message: String, val statusCode: Int? = null) : Exception(message) {
    data class NetworkError(val cause: Throwable?) : ApiException("Network error") {
        this.cause?.run { fillInStackTrace() }
    }
}

class ApiClient(
    private val context: Context,
    private val baseUrl: String = DEFAULT_BASE_URL
) {
    private val gson = Gson()
    private val okHttpClient: OkHttpClient = buildOkHttpClient()

    private fun buildOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(LoggingInterceptor())
            .build()
    }

    fun sendMessage(
        apiKey: String,
        messages: List<ChatMessage>,
        model: String,
        onNext: (ChatMessage) -> Unit,
        onError: (ApiException) -> Unit
    ) {
        val requestBody = buildRequestBody(messages, model)
        val request = buildRequest(requestBody, apiKey)

        okHttpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onError(ApiException.NetworkError(e))
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: "Unknown error"
                    onError(ApiException(message = errorBody, statusCode = response.code()))
                    return
                }

                val responseBody = response.body?.string() ?: ""
                try {
                    val apiResponse = gson.fromJson<ApiResponse>(responseBody)
                    if (apiResponse.content.isNotEmpty()) {
                        val assistantMessage = ChatMessage(
                            id = apiResponse.id,
                            role = apiResponse.content[0].text,
                            content = apiResponse.content[0].text,
                            timestamp = System.currentTimeMillis(),
                            isUser = false
                        )
                        onNext(assistantMessage)
                    } else {
                        onError(ApiException(message = "Empty response content"))
                    }
                } catch (e: Exception) {
                    onError(ApiException(message = "Parse error: ${e.message}"))
                }
            }
        })
    }

    private fun buildRequestBody(messages: List<ChatMessage>, model: String): RequestBody {
        val payload = mapOf(
            "model" to model,
            "messages" to messages.map { mapOf("role" to it.role, "content" to it.content) },
            "stream" to true
        )
        val json = com.google.gson.Gson().toJson(payload)
        return RequestBody.create(json, MediaType.get("application/json"))
    }

    private fun buildRequest(requestBody: RequestBody, apiKey: String): Request {
        return Request.Builder()
            .url(baseUrl + "/messages")
            .post(requestBody)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .build()
    }

    private class LoggingInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val log = "OkHttp ${request.method()} ${request.url()}"
            Log.d("ApiClient", log)
            val body = request.body()?.string()
            Log.d("OkHttpRequestBody", body ?: "null")
            // Re-create request body for the chain as it's been consumed
            val requeuedRequest = chain.request().newBuilder()
                .body(RequestBody.create(body, MediaType.get("application/json")))
                .build()
            return chain.proceed(requeuedRequest)
        }
    }
}