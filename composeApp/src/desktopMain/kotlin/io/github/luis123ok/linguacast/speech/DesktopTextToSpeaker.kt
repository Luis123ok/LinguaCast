package io.github.luis123ok.linguacast.speech

import io.github.luis123ok.linguacast.model.Language
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/**
 * Reads translations aloud with the operating system's own voice:
 * Windows SAPI (through PowerShell), macOS `say` or Linux `espeak-ng`.
 * The text is passed through standard input, never as a command-line argument.
 */
class DesktopTextToSpeaker : TextToSpeaker {
    private val os = System.getProperty("os.name").orEmpty().lowercase()

    @Volatile
    private var process: Process? = null

    override suspend fun speak(text: String, language: Language) {
        if (text.isBlank()) return
        val command = commandFor(language) ?: return
        runInterruptible(Dispatchers.IO) {
            runCatching {
                val started = ProcessBuilder(command).redirectErrorStream(true).start()
                process = started
                started.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
                started.inputStream.readBytes() // drain output so the process can finish
                started.waitFor()
            }
            process = null
        }
    }

    override fun stop() {
        process?.destroy()
        process = null
    }

    private fun commandFor(language: Language): List<String>? = when {
        os.contains("win") -> listOf(
            "powershell",
            "-NoProfile",
            "-Command",
            // Pick an installed voice for the language when there is one; otherwise use the default voice.
            "\$OutputEncoding=[Console]::InputEncoding=[Text.Encoding]::UTF8;" +
                "Add-Type -AssemblyName System.Speech;" +
                "\$s=New-Object System.Speech.Synthesis.SpeechSynthesizer;" +
                "\$v=\$s.GetInstalledVoices()|Where-Object{\$_.VoiceInfo.Culture.Name -like '${language.code}*'}|Select-Object -First 1;" +
                "if(\$v){\$s.SelectVoice(\$v.VoiceInfo.Name)};" +
                "\$s.Speak([Console]::In.ReadToEnd())",
        )
        os.contains("mac") -> listOf("say")
        else -> listOf("espeak-ng", "-v", language.code, "--stdin")
    }
}
