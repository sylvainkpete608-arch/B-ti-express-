package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MON_NUMERO
import com.example.data.MON_NUMERO_DIGITS
import com.example.ui.theme.WhatsAppGreen

val WHATSAPP_PHONE_E164: String = MON_NUMERO_DIGITS
const val WHATSAPP_PHONE_DISPLAY = MON_NUMERO
const val WHATSAPP_DEFAULT_MESSAGE =
    "Bonjour, je veux commander des matériaux de construction à Lomé"

/** Allows screens with sticky bottom bars to lift the floating WhatsApp button above them. */
val LocalWhatsAppFabBottomOffset = staticCompositionLocalOf<(Dp) -> Unit> { {} }

fun buildWhatsAppUri(
    phoneE164Digits: String = WHATSAPP_PHONE_E164,
    message: String = WHATSAPP_DEFAULT_MESSAGE
): Uri = Uri.parse("https://wa.me/$phoneE164Digits?text=${Uri.encode(message)}")

fun openWhatsApp(
    context: Context,
    phoneE164Digits: String = WHATSAPP_PHONE_E164,
    message: String = WHATSAPP_DEFAULT_MESSAGE,
    onUnavailable: () -> Unit = {}
) {
    val intent = Intent(Intent.ACTION_VIEW, buildWhatsAppUri(phoneE164Digits, message)).apply {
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

@Composable
fun WhatsAppFab(
    bottomOffset: Dp = 0.dp,
    onUnavailable: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    FloatingActionButton(
        onClick = { openWhatsApp(context = context, onUnavailable = onUnavailable) },
        shape = CircleShape,
        containerColor = WhatsAppGreen,
        contentColor = Color.White,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 10.dp
        ),
        modifier = modifier
            .padding(bottom = bottomOffset)
            .size(56.dp)
            .testTag("whatsapp_fab")
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_whatsapp),
            contentDescription = "Commander sur WhatsApp ($WHATSAPP_PHONE_DISPLAY)",
            tint = Color.White,
            modifier = Modifier.size(30.dp)
        )
    }
}
