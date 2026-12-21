package ai.storage

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import ai.chat.ChatMessage

class PreferencesStorage(
    private val sharedPreferences: SharedPreferences
) {
    private val gson = Gson()
    private const val KEY_CONVERSATIONS = "conversations"
    private const val KEY_CURRENT_MODEL = "current_model"
    private val typeToken = TypeToken<List<ChatMessage>>() { }.type

    var currentModel: String
        get() = sharedPreferences.getString(KEY_CURRENT_MODEL, "")
        set(value) {
            sharedPreferences.edit().putString(KEY_CURRENT_MODEL, value).apply()
        }

    fun saveConversation(messages: List<ChatMessage>) {
        sharedPreferences.edit()
            .putString(KEY_CONVERSATIONS, gson.toJson(messages))
            .apply()
    }

    fun getConversations(): List<ChatMessage> {
        val json = sharedPreferences.getString(KEY_CONVERSATIONS, null)
        if (json != null) {
            return gson.fromJson(json, typeToken) ?: emptyList()
        }
        return emptyList()
    }

    fun clearConversations() {
        sharedPreferences.edit().remove(KEY_CONVERSATIONS).apply()
    }
}

object StorageFactory {
    fun create(context: Context): PreferencesStorage {
        val prefs = context.getSharedPreferences("nova_ai_prefs", Context.MODE_PRIVATE)
        return PreferencesStorage(prefs)
    }
}