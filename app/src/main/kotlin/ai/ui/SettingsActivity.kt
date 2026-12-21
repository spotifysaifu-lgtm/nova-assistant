package ai.ui

import android.os.Bundle
import android.widget.*
import ai.storage.PreferencesStorage
import ai.storage.StorageFactory

class SettingsActivity : ComponentActivity() {

    private lateinit var storage: PreferencesStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set up theme-styled layout programmatically
        val mainLayout = LinearLayout(this)
        mainLayout.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        mainLayout.orientation = LinearLayout.VERTICAL
        mainLayout.backgroundColor = Color.parseColor("#000000")

        // Title
        val title = TextView(this)
        title.text = "NOVA Settings"
        title.textColor = Color.WHITE
        title.textSize = 24f
        title.gravity = Gravity.CENTER_HORIZONTAL
        title.typeface = title.typeface?.apply { setBold(true) }
        mainLayout.addView(title, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            80
        ))

        // API Key section
        val apiLabel = TextView(this)
        apiLabel.text = "API Key"
        apiLabel.textColor = Color.WHITE
        apiLabel.textSize = 16f
        mainLayout.addView(apiLabel, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        val apiKeyEdit = EditText(this)
        apiKeyEdit.hint = "Enter your API key"
        apiKeyEdit.textColor = Color.WHITE
        apiKeyEdit.background = ContextCompat.getDrawable(this, R.drawable.message_input_bg)
        apiKeyEdit.textColorHint = Color.parseColor("#666666")
        apiKeyEdit.maxLines = 1
        apiKeyEdit.inputType = android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType VariablePassword
        apiKeyEdit.padding = android.graphics.Rect(16, 12, 16, 12).apply {
            apiKeyEdit.setPadding(left@it.left, top@it.top, right@it.right, bottom@it.bottom)
        }
        // Load saved key
        storage = ai.storage.StorageFactory.create(this)
        val savedKey = storage.currentModel // Re-using storage placeholder
        // We'll store API key differently - use a simple shared pref
        val prefs = this.getSharedPreferences("nova_settings", MODE_PRIVATE)
        val savedApiKey = prefs.getString("api_key", "")
        apiKeyEdit.text = savedApiKey

        mainLayout.addView(apiKeyEdit, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0, weight = 1f
        ))

        // Model selector section
        val modelLabel = TextView(this)
        modelLabel.text = "Model Selector"
        modelLabel.textColor = Color.WHITE
        modelLabel.textSize = 16f
        mainLayout.addView(modelLabel, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        val modelSpinner = Spinner(this)
        val modelArray = arrayOf("claude-3-5-sonnet", "claude-3-opus", "gpt-4")
        val modelAdapter = ArrayAdapter.createFromResource(
            this, android.R.layout.simple_spinner_item, modelArray
        )
        modelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        modelSpinner.adapter = modelAdapter
        // Select current model
        val currentModel = prefs.getString("current_model", "claude-3-5-sonnet")
        modelSpinner.setSelection(getModelIndex(currentModel))

        modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: Any?, position: Int, id: Long) {
                val selectedModel = modelArray[position]
                prefs.edit().putString("current_model", selectedModel).apply()
                // TODO: Recreate activity or update API client with new model
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // Do nothing
            }
        }

        mainLayout.addView(modelSpinner, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        // Clear conversation button
        val clearButton = Button(this)
        clearButton.text = "Clear Conversation"
        clearButton.textColor = Color.WHITE
        clearButton.background = ContextCompat.getDrawable(this, R.drawable.send_button_bg)
        clearButton.setOnClickListener {
            storage.clearConversations()
            // Refresh UI - finish and restart
            finish()
            startActivity(intent)
        }

        mainLayout.addView(clearButton, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        // Voice settings
        val voiceLabel = TextView(this)
        voiceLabel.text = "Voice Input"
        voiceLabel.textColor = Color.WHITE
        voiceLabel.textSize = 16f
        mainLayout.addView(voiceLabel, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        val toggleVoice = CheckBox(this)
        toggleVoice.text = "Enable Text-to-Speech"
        toggleVoice.isChecked = true
        toggleVoice.textColor = Color.WHITE
        mainLayout.addView(toggleVoice, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        // Set content view
        setContentView(mainLayout,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun wrapContent(): Int = android.view.ViewGroup.LayoutParams.WRAP_CONTENT

    private fun getModelIndex(model: String): Int = when (model) {
        "claude-3-5-sonnet" -> 0
        "claude-3-opus" -> 1
        "gpt-4" -> 2
        else -> 0
    }

    override fun onPause() {
        super.onPause()
        // Save API key
        val prefs = this.getSharedPreferences("nova_settings", MODE_PRIVATE)
        val apiKeyEdit = findViewById<EditText>(android.R.id.text1).apply {
            prefs.edit().putString("api_key", text).apply()
        }
        // Save model
        prefs.edit().putString("current_model", modelSpinner?.selectedItem?.toString() ?: "claude-3-5-sonnet").apply()
    }

    override fun onStop() {
        super.onStop()
        storage.saveConversation(emptyList())
    }
}