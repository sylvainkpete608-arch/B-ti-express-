package com.example.data

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Source unique du numéro officiel BÂTI EXPRESS dans toute l'application.
 * Ne jamais écrire un autre numéro de téléphone en dur dans le code.
 */
const val MON_NUMERO = "+228 71 01 54 59"

/** Chiffres E.164 dérivés directement de [MON_NUMERO]. */
val MON_NUMERO_DIGITS: String
    get() = MON_NUMERO.filter { it.isDigit() }

/** Numéro local sans indicatif pays, dérivé directement de [MON_NUMERO]. */
val MON_NUMERO_LOCAL: String
    get() = MON_NUMERO.removePrefix("+228").trim()

/** Construit l'URI d'appel téléphonique (`tel:`) à partir de [MON_NUMERO]. */
fun buildCallUri(phoneDisplay: String = MON_NUMERO): Uri =
    Uri.parse("tel:+${phoneDisplay.filter { it.isDigit() }}")

/** Ouvre l'application Téléphone Android pré-remplie avec [MON_NUMERO]. */
fun dialPhone(
    context: Context,
    phoneDisplay: String = MON_NUMERO,
    onUnavailable: () -> Unit = {}
) {
    val intent = Intent(Intent.ACTION_DIAL, buildCallUri(phoneDisplay)).apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onUnavailable()
    }
}
