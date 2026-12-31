package de.foxobd.lizenz

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Lizenzabfrage. PUB ist der öffentliche Code aus „Fox Lizenz“ (nicht geheim). */
object Lizenz {
    private const val PUB = "FOXPAkwAxcOHGduYhIfpRkC88DR-xl2gCBl4zrsb3Kb2oVU8"
    private const val APP = "obd"

    private fun datei(c: Context) = File(c.noBackupFilesDir, "fox-lizenz.txt")

    /** Gerätenummer oder null, wenn sich nichts speichern lässt (dann bleibt die App offen). */
    fun geraet(c: Context): String? = try {
        val f = File(c.noBackupFilesDir, "fox-geraet.txt")
        if (!f.exists()) f.writeText("android-" + UUID.randomUUID())
        FoxKey.device(f.readText().trim())
    } catch (e: Exception) {
        null
    }

    fun frei(c: Context): Boolean {
        val dev = geraet(c) ?: return true
        val key = try { datei(c).takeIf { it.exists() }?.readText() } catch (e: Exception) { null }
        return FoxKey.verify(PUB, APP, dev, key)
    }

    /** Schlüssel oder Fox-Passwort prüfen und merken. Null heißt freigeschaltet, sonst der Grund. */
    fun freischalten(c: Context, eingabe: String): String? {
        val dev = geraet(c) ?: return null
        return try {
            var key = eingabe.filterNot { it.isWhitespace() }
            if (!key.startsWith("FOXL")) {
                val d = FoxKey.derive(eingabe.trim())
                key = if (FoxKey.pub(d) == PUB) FoxKey.sign(d, APP, dev) else ""
            }
            if (!FoxKey.verify(PUB, APP, dev, key)) return "Das passt nicht. Ist in Fox Lizenz „Fox OBD“ ausgewählt und stimmt die Gerätenummer?"
            datei(c).writeText(key)
            null
        } catch (e: OutOfMemoryError) {
            "Zu wenig Arbeitsspeicher. Bitte nimm den Lizenzschlüssel statt des Passworts."
        } catch (e: Exception) {
            "Das hat nicht geklappt: ${e.message}"
        }
    }
}

@Composable
fun LizenzSperre(inhalt: @Composable () -> Unit) {
    val c = LocalContext.current.applicationContext
    var frei by remember { mutableStateOf(Lizenz.frei(c)) }
    if (frei) {
        inhalt()
        return
    }
    val dev = remember { Lizenz.geraet(c).orEmpty() }
    val ablage = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var meldung by remember { mutableStateOf("") }
    var laeuft by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Fox OBD freischalten", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 24.dp))
            Text("Deine Gerätenummer")
            SelectionContainer { Text(dev, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Monospace) }
            OutlinedButton(onClick = { ablage.setText(AnnotatedString(dev)); meldung = "Nummer kopiert." }) { Text("Nummer kopieren") }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Lizenzschlüssel oder Fox-Passwort") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = !laeuft && text.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    laeuft = true
                    meldung = ""
                    scope.launch {
                        val grund = withContext(Dispatchers.Default) { Lizenz.freischalten(c, text) }
                        laeuft = false
                        if (grund == null) frei = true else meldung = grund
                    }
                },
            ) { Text(if (laeuft) "Prüfe …" else "Freischalten") }
            Text(meldung, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        }
    }
}
