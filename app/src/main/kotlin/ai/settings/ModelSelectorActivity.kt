package ai.settings

import android.os.Bundle
import android.view.ViewGroup
import android.widget.*
import androidx.ComponentActivity
import ai.storage.PreferencesStorage
import ai.storage.StorageFactory

class ModelSelectorActivity : ComponentActivity() {

    private lateinit var storage: PreferencesStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set up theme - use our custom theme
        val mainLayout = LinearLayout(this)
        mainLayout.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        mainLayout.orientation = LinearLayout.VERTICAL
        mainLayout.backgroundColor = Color.parseColor("#000000")

        // Title
        val title = TextView(this)
        title.text = "Select Model"
        title.textColor = Color.WHITE
        title.textSize = 24f
        title.gravity = Gravity.CENTER_HORIZONTAL
        mainLayout.addView(title, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            80
        ))

        // Model selector
        val modelLabel = TextView(this)
        modelLabel.text = "Choose AI Model"
        modelLabel.textColor = Color.WHITE
        modelLabel.textSize = 16f
        mainLayout.addView(modelLabel, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        val modelSpinner = Spinner(this)
        val modelArray = arrayOf(
            "claude-3-5-sonnet-20240620",
            "claude-3-opus-20240229",
            "gpt-4o",
            "gpt-4",
            "gpt-3.5-turbo"
        )
        val modelAdapter = ArrayAdapter.createFromResource(
            this, android.R.layout.simple_spinner_item, modelArray
        )
        modelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        modelSpinner.adapter = modelAdapter

        // Load currently selected model
        storage = ai.storage.StorageFactory.create(this)
        val currentModel = storage.currentModel ?: "claude-3-5-sonnet-20240620"
        modelSpinner.setSelection(getModelIndex(currentModel))

        modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: Any?, position: Int, id: Long) {
                val selectedModel = modelArray[position]
                storage.currentModel = selectedModel
                // Return result to parent activity
                val resultIntent = Intent()
                resultIntent.putExtra("selected_model", selectedModel)
                setResult(RESULT_OK, resultIntent)
                finish()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // Do nothing, keep current selection
            }
        }

        mainLayout.addView(modelSpinner, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0, weight = 1f
        ))

        // Buttons row
        val buttonLayout = LinearLayout(this)
        buttonLayout.orientation = LinearLayout.HORIZONTAL
        buttonLayout.setPadding(40, 40, 40, 40)

        val cancelButton = Button(this)
        cancelButton.text = "Cancel"
        cancelButton.textColor = Color.WHITE
        cancelButton.background = ContextCompat.getDrawable(this, R.drawable.send_button_bg)
        cancelButton.setOnClickListener { finish() }

        val confirmButton = Button(this)
        confirmButton.text = "Select"
        confirmButton.textColor = Color.WHITE
        confirmButton.background = ContextCompat.getDrawable(this, R.drawable.send_button_bg)
        confirmButton.setOnClickListener {
            storage.currentModel = modelSpinner.selectedItem?.toString() ?: "claude-3-5-sonnet-20240620"
            val resultIntent = Intent()
            resultIntent.putExtra("selected_model", storage.currentModel)
            setResult(RESULT_OK, resultIntent)
            finish()
        }

        buttonLayout.addView(cancelButton, ViewGroup.LayoutParams(
            0f, weight = 1f, wrapContent()
        ))
        buttonLayout.addView(confirmButton, ViewGroup.LayoutParams(
            0f, weight = 1f, wrapContent()
        ))

        mainLayout.addView(buttonLayout, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            wrapContent()
        ))

        setContentView(mainLayout,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun wrapContent(): Int = android.view.ViewGroup.LayoutParams.WRAP_CONTENT
}