package com.l0gic0l.chances.ui.components

import android.content.Context
import android.content.Intent

/** Hands [text] to an app that the user picks. */
fun Context.shareText(text: String) {
    // Android refuses to hand over much more than this at once.
    val some = if (text.length > 100_000) text.take(100_000).substringBeforeLast('\n') else text
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, some), null))
}
