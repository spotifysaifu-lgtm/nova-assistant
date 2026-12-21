package ai.voice

import android.content.Context
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

class VoiceManager(
    private val context: Context,
    private val onResult: (String?) -> Unit,
    private val onError: (String?) -> Unit
) {
    private val speechRecognizer: SpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val recognitionIntent = RecognizerIntent.createSpeechRecognizerIntent()

    init {
        recognitionIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        recognitionIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onBeginningOfSpeech() {
                Log.d("VoiceManager", "onBeginningOfSpeech")
            }

            override fun onBufferReceived(buffer: Int) {
                Log.d("VoiceManager", "onBufferReceived, buffer size: $buffer")
            }

            override fun onEndOfSpeech() {
                Log.d("VoiceManager", "onEndOfSpeech")
            }

            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INVITE -> "Invite error"
                    else -> "Speech error $error"
                }
                onError(errorMessage)
            }

            override fun onResults(results: Bundle) {
                val resultsList = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val bestResult = resultsList?.firstOrNull()
                onResult(bestResult)
            }

            override fun onRmsChanged(rms: Float) {
                // Not used
            }

            override fun onPartialResults(results: Bundle) {
                val resultsList = results.getStringArrayList(SpeechRecognizer.PARTIAL_RESULTS)
                resultsList?.forEach { Log.d("VoiceManager", "Partial: $it") }
            }
        })
    }

    fun startListening() {
        val params = speechRecognizer.createSpeechRecognizerIntent()
        speechRecognizer.startListening(recognitionIntent)
    }

    fun stopListening() {
        speechRecognizer.stopListening()
    }
}