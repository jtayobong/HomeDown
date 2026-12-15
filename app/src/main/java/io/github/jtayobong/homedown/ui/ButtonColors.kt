package io.github.jtayobong.homedown.ui

import android.graphics.Color
import androidx.appcompat.widget.AppCompatButton
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat

private const val MIN_CONTRAST = 3.0

/**
 * Primary buttons take their background from the device's color palette but always have white text,
 * which can't be read on a pale palette. Switches to black text when that happens.
 */
fun AppCompatButton.keepTextReadable() {
    val background = ViewCompat.getBackgroundTintList(this)?.defaultColor ?: return
    val opaque = ColorUtils.setAlphaComponent(background, 255)
    if (ColorUtils.calculateContrast(currentTextColor, opaque) < MIN_CONTRAST) setTextColor(Color.BLACK)
}
