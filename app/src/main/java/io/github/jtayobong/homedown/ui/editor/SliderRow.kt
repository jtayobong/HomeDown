package io.github.jtayobong.homedown.ui.editor

import androidx.annotation.StringRes
import androidx.appcompat.widget.SeslSeekBar
import androidx.core.view.isVisible
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.data.CubicBezier
import io.github.jtayobong.homedown.databinding.ItemSliderBinding
import java.util.Locale

/** A labelled slider with buttons for single steps, since long sliders are hard to set exactly. */
class SliderRow(
    private val binding: ItemSliderBinding,
    label: String,
    private val range: IntRange,
    private val hundredths: Boolean,
    @StringRes hint: Int? = null,
    private val onChange: (Int) -> Unit,
) {
    var value: Int = range.first
        set(value) {
            field = value
            val text = formatValue(value, hundredths)
            binding.value.text = text
            binding.seekBar.stateDescription = text
            if (binding.seekBar.progress != value) binding.seekBar.progress = value
            binding.minus.isEnabled = value > range.first
            binding.plus.isEnabled = value < range.last
        }

    init {
        val context = binding.root.context
        binding.label.text = label
        binding.hint.isVisible = hint != null
        hint?.let(binding.hint::setText)
        binding.seekBar.apply {
            // Every row uses the same view ids, so Android would restore one row's value into all.
            isSaveEnabled = false
            min = range.first
            max = range.last
            contentDescription = label
            setOnSeekBarChangeListener(object : SeslSeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeslSeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) change(progress)
                }

                override fun onStartTrackingTouch(seekBar: SeslSeekBar) = Unit
                override fun onStopTrackingTouch(seekBar: SeslSeekBar) = Unit
            })
        }
        binding.minus.contentDescription = context.getString(R.string.decrease, label)
        binding.plus.contentDescription = context.getString(R.string.increase, label)
        binding.minus.setOnClickListener { change(value - 1) }
        binding.plus.setOnClickListener { change(value + 1) }
        value = range.first
    }

    private fun change(to: Int) {
        val allowed = to.coerceIn(range)
        if (allowed == value) return
        value = allowed
        onChange(allowed)
    }
}

/** As Home Up shows it: most values are in hundredths. */
fun formatValue(value: Int, hundredths: Boolean): String =
    if (hundredths) String.format(Locale.getDefault(), "%.2f", value / 100f)
    else String.format(Locale.getDefault(), "%d", value)

fun CubicBezier.format(): String = listOf(x1, y1, x2, y2).joinToString("  ") { formatValue(it, hundredths = true) }
