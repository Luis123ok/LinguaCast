package io.github.luis123ok.linguacast

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import io.github.luis123ok.linguacast.speech.AndroidSpeechInput
import io.github.luis123ok.linguacast.speech.AndroidTextToSpeaker

class MainActivity : ComponentActivity() {

    private var onMicResult: (Boolean) -> Unit = {}
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onMicResult(granted)
        onMicResult = {}
    }

    private fun hasMic(): Boolean = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val services = PlatformServices(
            speechInputFactory = { scope ->
                AndroidSpeechInput(applicationContext, scope) { micPermission.launch(Manifest.permission.RECORD_AUDIO) }
            },
            textToSpeakerFactory = { AndroidTextToSpeaker(applicationContext) },
            hasMicrophonePermission = ::hasMic,
            requestMicrophonePermission = { onResult ->
                if (hasMic()) {
                    onResult(true)
                } else {
                    onMicResult = onResult
                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
        )

        setContent {
            App(
                services = services,
                backHandler = { enabled, onBack -> BackHandler(enabled = enabled, onBack = onBack) },
            )
        }
    }
}
