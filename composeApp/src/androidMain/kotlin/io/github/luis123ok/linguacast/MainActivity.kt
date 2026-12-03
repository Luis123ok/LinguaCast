package io.github.luis123ok.linguacast

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import io.github.luis123ok.linguacast.speech.AndroidSpeechInput
import io.github.luis123ok.linguacast.speech.AndroidTextToSpeaker

class MainActivity : ComponentActivity() {

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val services = PlatformServices(
            speechInputFactory = { scope ->
                AndroidSpeechInput(applicationContext, scope) { micPermission.launch(Manifest.permission.RECORD_AUDIO) }
            },
            textToSpeakerFactory = { AndroidTextToSpeaker(applicationContext) },
        )

        setContent {
            App(
                services = services,
                backHandler = { enabled, onBack -> BackHandler(enabled = enabled, onBack = onBack) },
            )
        }
    }
}
