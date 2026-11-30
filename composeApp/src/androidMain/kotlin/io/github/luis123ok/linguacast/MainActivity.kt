package io.github.luis123ok.linguacast

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import io.github.luis123ok.linguacast.speech.AndroidSpeechInput

class MainActivity : ComponentActivity() {

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val services = PlatformServices(
            speechInputFactory = {
                AndroidSpeechInput(applicationContext) { micPermission.launch(Manifest.permission.RECORD_AUDIO) }
            },
            liveHostFactory = null, // phones join a Desktop host
        )

        setContent {
            App(
                services = services,
                backHandler = { enabled, onBack -> BackHandler(enabled = enabled, onBack = onBack) },
            )
        }
    }
}
