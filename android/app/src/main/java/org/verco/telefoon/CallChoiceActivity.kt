package org.verco.telefoon

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.core.content.ContextCompat

/**
 * Keuzeschermpje Zaak/Privé bij een uitgaand gesprek vanuit de contacten (modus "Altijd vragen").
 * Het mobiele gesprek is op dit moment al geannuleerd (zie VercoCallRedirectionService), dus dit schermpje
 * blijft staan tot de gebruiker kiest. "Privé" start het mobiele gesprek opnieuw.
 */
class CallChoiceActivity : ComponentActivity() {
    private var number = ""

    private val askCallPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        placeMobile(granted)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        number = intent.getStringExtra("number") ?: ""
        setContent {
            VercoTheme {
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("Bellen naar $number") },
                    text = { Text("Waarmee wil je bellen?") },
                    confirmButton = { TextButton(onClick = { zaak() }) { Text("Zaak (Verco)") } },
                    dismissButton = { TextButton(onClick = { prive() }) { Text("Privé (mobiel)") } },
                )
            }
        }
    }

    private fun zaak() {
        VercoCallRedirectionService.callViaVerco(this, number)
        finish()
    }

    private fun prive() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            placeMobile(true)
            finish()
        } else {
            askCallPermission.launch(Manifest.permission.CALL_PHONE)   // eenmalig; daarna belt Privé meteen door
        }
    }

    /** Mobiel bellen: rechtstreeks als het mag, anders het nummer klaarzetten in de telefoon-app. */
    @android.annotation.SuppressLint("MissingPermission")
    private fun placeMobile(direct: Boolean) {
        if (number.isEmpty()) return
        VercoCallRedirectionService.allowMobile(number)
        val uri = Uri.fromParts("tel", number, null)
        val ok = direct && runCatching {
            getSystemService(TelecomManager::class.java).placeCall(uri, Bundle())
        }.isSuccess
        if (!ok) runCatching { startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
