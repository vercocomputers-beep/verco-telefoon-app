package org.verco.telefoon

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.telecom.CallRedirectionService
import android.telecom.PhoneAccountHandle
import androidx.annotation.RequiresApi

/**
 * Vangt een uitgaand gesprek vanuit de telefoon-contacten op en kiest Zaak of Privé.
 * - Privé  -> het gesprek gaat ongewijzigd door over de mobiele (sim) lijn.
 * - Zaak   -> het mobiele gesprek wordt geannuleerd en Verco belt via de centrale (SIP).
 * - Vragen -> er verschijnt een keuzeschermpje (CallChoiceActivity).
 *
 * Werkt alleen als de gebruiker Verco de rol "gesprekken omleiden" heeft gegeven (Instellingen).
 */
@RequiresApi(Build.VERSION_CODES.Q)
class VercoCallRedirectionService : CallRedirectionService() {

    override fun onPlaceCall(
        handle: Uri,
        initialPhoneAccount: PhoneAccountHandle,
        allowInteractiveResponse: Boolean,
    ) {
        val number = handle.schemeSpecificPart?.filter { it in "0123456789*#+" } ?: ""
        if (number.isEmpty()) { placeCallUnmodified(); return }
        // De gebruiker koos zojuist "Privé (mobiel)" in het keuzeschermpje: dit gesprek gewoon doorlaten.
        if (number == bypassNumber && System.currentTimeMillis() < bypassUntil) {
            bypassUntil = 0
            placeCallUnmodified(); return
        }

        when (CallRouting.mode(this)) {
            CallMode.PRIVE -> placeCallUnmodified()
            CallMode.ZAAK -> { cancelCall(); callViaVerco(applicationContext, number) }
            CallMode.ASK -> {
                if (!allowInteractiveResponse) { placeCallUnmodified(); return }
                // Android geeft een omleidservice maar ~5 seconden; daarna belt hij vanzelf mobiel.
                // Daarom: het mobiele gesprek meteen annuleren en het keuzeschermpje zonder tijdslimiet tonen.
                // Kiest de gebruiker "Privé", dan start de app het mobiele gesprek opnieuw.
                val shown = runCatching {
                    startActivity(
                        Intent(this, CallChoiceActivity::class.java)
                            .putExtra("number", number)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.isSuccess
                if (shown) cancelCall() else placeCallUnmodified()   // lukt het schermpje niet: gewoon mobiel bellen
            }
        }
    }

    companion object {
        @Volatile private var bypassNumber: String = ""
        @Volatile private var bypassUntil: Long = 0

        /** Verco (centrale/SIP) laten bellen en het belscherm naar voren brengen. */
        fun callViaVerco(ctx: android.content.Context, number: String) {
            runCatching {
                (ctx.applicationContext as VercoApp).phone.call(number)
                ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }

        /** Het volgende uitgaande gesprek naar dit nummer niet opnieuw onderscheppen (keuze "Privé"). */
        fun allowMobile(number: String) {
            bypassNumber = number
            bypassUntil = System.currentTimeMillis() + 20_000
        }
    }
}
