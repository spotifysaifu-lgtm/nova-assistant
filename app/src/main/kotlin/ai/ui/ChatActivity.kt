package ai.ui

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import ai.chat.ChatMessage
import ai.network.ApiClient
import ai.network.ApiException
import ai.storage.PreferencesStorage
import ai.voice.VoiceManager
import kotlin.coroutines.resumeWithException

class ChatActivity : ComponentActivity() {

    private lateinit var apiClient: ApiClient
    private lateinit var storage: PreferencesStorage
    private lateinit var textToSpeech: TextToSpeech
    private var isTtsAvailable = false

    // UI components
    private var scrollView: ScrollView? = null
    private var messageContainer: LinearLayout? = null
    private var inputArea: LinearLayout? = null
    private var messageInput: EditText? = null
    private var sendButton: Button? = null
    private var voiceButton: Button? = null
    private var statusTextView: TextView? = null
    private var modelSpinner: Spinner? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize components
        apiClient = ApiClient(this)
        storage = ai.storage.StorageFactory.create(this)

        // TextToSpeech initialization
        textToSpeech = TextToSpeech(this) { status ->
            isTtsAvailable = status == TextToSpeech.SUCCESS
            if (isTtsAvailable) {
                textToSpeech.setLanguage(java.util.Locale.US)
            }
        }

        // Setup UI - all Views created programmatically
        setupUi()

        // Load current model
        val currentModel = storage.currentModel ?: "claude-3-5-sonnet"
        modelSpinner?.setSelection(getModelIndex(currentModel))

        // Observe conversation from storage
        loadConversation()

        // Setup send button
        setupSendButton()

        // Setup voice input
        setupVoiceButton()

        // Setup input field listener
        setupInputListener()
    }

    private fun setupUi() {
        // Create main layout programmatically - no XML
        val mainLayout = LinearLayout(this)
        mainLayout.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        mainLayout.orientation = LinearLayout.VERTICAL
        mainLayout.backgroundColor = Color.parseColor("#000000")

        // Status bar
        statusTextView = TextView(this)
        statusTextView?.text = "Online"
        statusTextView?.textColor = Color.parseColor("#00FF00")
        statusTextView?.textSize = 12f
        statusTextView?.gravity = Gravity.CENTER_HORIZONTAL
        mainLayout.addView(statusTextView!!, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        // Scroll view for messages
        scrollView = ScrollView(this)
        scrollView?.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0 // Will be weighted
        )
        scrollView?.fillViewport = true

        // Message container (vertical LinearLayout)
        messageContainer = LinearLayout(this)
        messageContainer?.orientation = LinearLayout.VERTICAL
        messageContainer?.setPadding(20, 20, 20, 20)
        messageContainer?.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        // Add item decoration divider
        messageContainer?.viewTreeObserver?.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                messageContainer?.viewTreeObserver?.removeOnGlobalLayoutListener(this)
                // Add subtle divider lines between messages
            }
        })

        scrollView?.addView(messageContainer!!)
        mainLayout.addView(scrollView!!, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0 // weighted later
        ))

        // Set main content view
        setContentView(mainLayout,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // Input area at bottom
        inputArea = LinearLayout(this)
        inputArea?.orientation = LinearLayout.HORIZONTAL
        inputArea?.setBackgroundColor(Color.parseColor("#1A1A2E"))
        inputArea?.setPadding(20, 10, 20, 10)

        // Message input field
        messageInput = EditText(this)
        messageInput?.layoutParams = ViewGroup.LayoutParams(
            0f, // Will be weighted
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        messageInput?.hint = "Enter message..."
        messageInput?.textColor = Color.WHITE
        messageInput?.background = ContextCompat.getDrawable(this, R.drawable.message_input_bg)
        messageInput?.textColorHint = Color.parseColor("#666666")
        messageInput?.padding = android.graphics.Rect(16, 12, 16, 12).let {
            it.apply {
                messageInput?.setPadding(left@it.left, top@it.top, right@it.right, bottom@it.bottom)
            }
        }
        messageInput?.maxLines = 3
        messageInput?.minLines = 1

        // Send button
        sendButton = Button(this)
        sendButton?.layoutParams = ViewGroup.LayoutParams(
            wrapContent(), ViewGroup.LayoutParams.WRAP_CONTENT
        )
        sendButton?.text = "Send"
        sendButton?.textColor = Color.WHITE
        sendButton?.background = ContextCompat.getDrawable(this, R.drawable.send_button_bg)
        sendButton?.setAllCaps(false)

        // Voice input button
        voiceButton = Button(this)
        voiceButton?.layoutParams = ViewGroup.LayoutParams(
            wrapContent(), ViewGroup.LayoutParams.WRAP_CONTENT
        )
        voiceButton?.text = "🎤"
        voiceButton?.textColor = Color.WHITE
        voiceButton?.background = ContextCompat.getDrawable(this, R.drawable.voice_button_bg)
        voiceButton?.setAllCaps(false)

        inputArea?.addView(messageInput!!, ViewGroup.LayoutParams(
            0f, weight = 1f, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        inputArea?.addView(sendButton!!, ViewGroup.LayoutParams(
            wrapContent(), ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        inputArea?.addView(voiceButton!!, ViewGroup.LayoutParams(
            wrapContent(), ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        // Add input area with weight at bottom
        mainLayout.addView(inputArea!!, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        // Set up layout weights
        mainLayout.height = resources.configuration.screenWidthDp // simplified
    }

    private fun wrapContent(): Int = android.view.ViewGroup.LayoutParams.WRAP_CONTENT

    private fun setupSendButton() {
        sendButton?.setOnClickListener {
            sendMessage()
        }
    }

    private fun setupVoiceButton() {
        voiceButton?.setOnClickListener {
            val voiceManager = VoiceManager(this) { result ->
                if (result?.isNotEmpty() == true) {
                    messageInput?.text = result
                    sendMessage()
                }
            } { error ->
                statusTextView?.text = "Error: $error"
            }
            voiceManager.startListening()
        }
    }

    private fun setupInputListener() {
        messageInput?.setOnKeyListener { view, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN) {
                if (!event.isCanceled() && messageInput?.text?.isNotEmpty() == true) {
                    sendMessage()
                    true
                } else false
            } else false
        }
    }

    private fun sendMessage() {
        val text = messageInput?.text?.toString().trim()
        if (text.isNotEmpty()) {
            // Display user message immediately
            addMessage(text, true, isUser = true)
            messageInput?.text = ""

            // Get model selection
            val model = modelSpinner?.selectedItem?.toString() ?: "claude-3-5-sonnet"

            // Save message to storage
            storage.saveConversation(getAllMessages())

            // Send to API with streaming
            apiClient.sendMessage(
                apiKey = getApiKeyFromStorage(),
                messages = getMessagesForApi(),
                model = model,
                onNext = { assistantMessage ->
                    runOnUiThread {
                        addMessage(assistantMessage.content, false, isUser = false)
                        // Speak the response
                        speakText(assistantMessage.content)
                    }
                },
                onError = { exception ->
                    runOnUiThread {
                        statusTextView?.text = "Error"
                        addMessage("Error: ${exception.message}", false, isUser = false)
                    }
                }
            )
        }
    }

    private fun addMessage(text: String, isUser: Boolean, isStreaming: Boolean = false) {
        val messageView = TextView(this)
        messageView.text = text
        messageView.textSize = 16f
        messageView.textColor = if (isUser) Color.WHITE else Color.parseColor("#00BFFF")
        messageView.typeface = null
        messageView.setPadding(16, 12, 16, 12)
        messageView.background = if (isUser) {
            ContextCompat.getDrawable(this, R.drawable.message_user_bg) ?
        } else {
            ContextCompat.getDrawable(this, R.drawable.message_assistant_bg) ?
        }
        messageView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        )
        messageView.setMaxWidth(resources.configuration.screenWidthDp - 40)
        messageView.setMaxLines(if (isStreaming) 1 else Integer.MAX_VALUE)

        // Add typing indicator for streaming
        if (!isUser && isStreaming) {
            val typingView = TextView(this)
            typingView.text = "NOVA is typing..."
            typingView.textSize = 14f
            typingView.textColor = Color.parseColor("#666666")
            typingView.gravity = Gravity.CENTER_HORIZONTAL
            typingView.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                wrapContent()
            )
            messageContainer?.addView(typingView)
        }

        messageContainer?.addView(messageView)
        scrollToBottom()
    }

    private fun scrollToBottom() {
        scrollView?.post {
            scrollView?.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    private fun speakText(text: String) {
        if (isTtsAvailable) {
            textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nova_speak")
        }
    }

    private fun loadConversation() {
        val messages = storage.getConversations()
        messages.forEach { msg ->
            addMessage(msg.content, msg.isUser, isStreaming = false)
        }
    }

    private fun getAllMessages(): List<ChatMessage> {
        return storage.getConversations()
    }

    private fun getMessagesForApi(): List<ai.chat.ChatMessage> {
        return storage.getConversations()
            .filter { it.isUser }
            .map { ai.chat.ChatMessage(it.id, it.role, it.content, it.timestamp, it.isUser) }
    }

    private fun getApiKeyFromStorage(): String {
        // In production, use Android Keystore
        return "" // Placeholder - user will provide via settings
    }

    private fun getModelIndex(model: Int): Int = when (model) {
        "claude-3-5-sonnet" -> 0
        "claude-3-opus" -> 1
        "gpt-4" -> 2
        else -> 0
    }

    override fun onDestroy() {
        super.onDestroy()
        textToSpeech.shutdown()
    }
}