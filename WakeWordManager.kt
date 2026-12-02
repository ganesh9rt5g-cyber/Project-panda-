package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ListeningMode {
    SLEEP_OFF,
    WAKE_WORD_WATCH,
    ACTIVE_COMMAND
}

class WakeWordManager(
    private val context: Context,
    private val onWakeWordTriggered: () -> Unit,
    private val onCommandRecognized: (String) -> Unit,
    private val onSleepTimeout: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private val _mode = MutableStateFlow(ListeningMode.SLEEP_OFF)
    val mode: StateFlow<ListeningMode> = _mode.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private var wakePhrases: List<String> = listOf("hey pandu", "suno pandu")
    private var wakeWordLoopEnabled = false

    private val sleepTimeoutRunnable = Runnable {
        if (_mode.value == ListeningMode.ACTIVE_COMMAND) {
            _partialText.value = ""
            onSleepTimeout()
            if (wakeWordLoopEnabled) {
                _mode.value = ListeningMode.WAKE_WORD_WATCH
                restartListeningSoon(500L)
            } else {
                stopAll()
            }
        }
    }

    fun updateWakePhrases(phrases: List<String>, enabled: Boolean) {
        wakePhrases = phrases.map { it.lowercase().trim() }.filter { it.isNotEmpty() }
        wakeWordLoopEnabled = enabled
        if (enabled && _mode.value == ListeningMode.SLEEP_OFF) {
            startWakeWordWatch()
        } else if (!enabled && _mode.value == ListeningMode.WAKE_WORD_WATCH) {
            stopAll()
        }
    }

    fun startWakeWordWatch() {
        if (!hasMicPermission()) return
        wakeWordLoopEnabled = true
        _mode.value = ListeningMode.WAKE_WORD_WATCH
        mainHandler.post { startRecognizerInternal() }
    }

    fun startActiveCommandListening() {
        if (!hasMicPermission()) return
        _mode.value = ListeningMode.ACTIVE_COMMAND
        _partialText.value = ""
        reset10SecSleepTimer()
        mainHandler.post { startRecognizerInternal() }
    }

    fun stopAll() {
        wakeWordLoopEnabled = false
        mainHandler.removeCallbacks(sleepTimeoutRunnable)
        _mode.value = ListeningMode.SLEEP_OFF
        _partialText.value = ""
        mainHandler.post {
            try {
                recognizer?.stopListening()
                recognizer?.destroy()
            } catch (_: Exception) {
            }
            recognizer = null
        }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun reset10SecSleepTimer() {
        mainHandler.removeCallbacks(sleepTimeoutRunnable)
        mainHandler.postDelayed(sleepTimeoutRunnable, 10_000L)
    }

    private fun restartListeningSoon(delayMs: Long) {
        mainHandler.postDelayed({
            if (_mode.value != ListeningMode.SLEEP_OFF) {
                startRecognizerInternal()
            }
        }, delayMs)
    }

    private fun startRecognizerInternal() {
        if (!SpeechRecognizer.isRecognitionAvailable(context) || !hasMicPermission()) return
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() {
                        if (_mode.value == ListeningMode.ACTIVE_COMMAND) {
                            reset10SecSleepTimer()
                        }
                    }

                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit

                    override fun onError(error: Int) {
                        if (_mode.value == ListeningMode.WAKE_WORD_WATCH && wakeWordLoopEnabled) {
                            restartListeningSoon(700L)
                        } else if (_mode.value == ListeningMode.ACTIVE_COMMAND) {
                            // Keep waiting until 10s sleep timer expires
                            restartListeningSoon(500L)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val spoken = matches?.firstOrNull()?.trim().orEmpty()
                        handleSpokenText(spoken, isFinal = true)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val spoken = matches?.firstOrNull()?.trim().orEmpty()
                        if (spoken.isNotEmpty()) {
                            handleSpokenText(spoken, isFinal = false)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            if (wakeWordLoopEnabled) restartListeningSoon(1200L)
        }
    }

    private fun handleSpokenText(spoken: String, isFinal: Boolean) {
        if (spoken.isBlank()) return
        val low = spoken.lowercase()

        if (_mode.value == ListeningMode.WAKE_WORD_WATCH) {
            val matchedWake = wakePhrases.firstOrNull { low.contains(it) }
            if (matchedWake != null) {
                val trailingCommand = low.substringAfter(matchedWake).trim()
                if (isFinal && trailingCommand.length > 3) {
                    mainHandler.removeCallbacks(sleepTimeoutRunnable)
                    _mode.value = if (wakeWordLoopEnabled) ListeningMode.WAKE_WORD_WATCH else ListeningMode.SLEEP_OFF
                    onWakeWordTriggered()
                    onCommandRecognized(trailingCommand)
                    if (wakeWordLoopEnabled) restartListeningSoon(900L)
                } else {
                    onWakeWordTriggered()
                    startActiveCommandListening()
                }
            } else if (isFinal && wakeWordLoopEnabled) {
                restartListeningSoon(500L)
            }
        } else if (_mode.value == ListeningMode.ACTIVE_COMMAND) {
            _partialText.value = spoken
            if (isFinal) {
                mainHandler.removeCallbacks(sleepTimeoutRunnable)
                _partialText.value = ""
                onCommandRecognized(spoken)
                if (wakeWordLoopEnabled) {
                    _mode.value = ListeningMode.WAKE_WORD_WATCH
                    restartListeningSoon(900L)
                } else {
                    _mode.value = ListeningMode.SLEEP_OFF
                }
            }
        }
    }
}
