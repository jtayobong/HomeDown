package io.github.jtayobong.homedown.ui.editor

import android.app.Dialog
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.data.CubicBezier
import io.github.jtayobong.homedown.databinding.DialogCurveBinding
import io.github.jtayobong.homedown.databinding.ItemSliderBinding

/** Edits one curve and, on Done, sends it back as the fragment result [RESULT]. */
class CurveDialog : DialogFragment() {
    private lateinit var curve: CubicBezier

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val arguments = requireArguments()
        curve = checkNotNull((savedInstanceState ?: arguments).getIntArray(KEY_CURVE)).toCurve()

        val binding = DialogCurveBinding.inflate(layoutInflater)
        binding.preview.curve = curve
        fun row(
            rowBinding: ItemSliderBinding,
            @StringRes label: Int,
            start: Int,
            change: CubicBezier.(Int) -> CubicBezier,
        ) {
            SliderRow(rowBinding, getString(label), CubicBezier.RANGE, hundredths = true) {
                curve = curve.change(it)
                binding.preview.curve = curve
            }.value = start
        }
        row(binding.x1, R.string.curve_x1, curve.x1) { copy(x1 = it) }
        row(binding.y1, R.string.curve_y1, curve.y1) { copy(y1 = it) }
        row(binding.x2, R.string.curve_x2, curve.x2) { copy(x2 = it) }
        row(binding.y2, R.string.curve_y2, curve.y2) { copy(y2 = it) }

        return AlertDialog.Builder(requireContext())
            .setTitle(arguments.getInt(KEY_TITLE))
            .setView(binding.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.done) { _, _ ->
                val key = arguments.getString(KEY_KEY)
                setFragmentResult(RESULT, bundleOf(KEY_KEY to key, KEY_CURVE to curve.toArray()))
            }
            .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray(KEY_CURVE, curve.toArray())
    }

    companion object {
        const val RESULT = "curve"
        private const val KEY_KEY = "key"
        private const val KEY_TITLE = "title"
        private const val KEY_CURVE = "curve"

        fun create(key: String, @StringRes title: Int, curve: CubicBezier) = CurveDialog().apply {
            arguments = bundleOf(KEY_KEY to key, KEY_TITLE to title, KEY_CURVE to curve.toArray())
        }

        /** The curve's key and new value. */
        fun readResult(result: Bundle): Pair<String, CubicBezier> =
            checkNotNull(result.getString(KEY_KEY)) to checkNotNull(result.getIntArray(KEY_CURVE)).toCurve()

        private fun CubicBezier.toArray() = intArrayOf(x1, y1, x2, y2)
        private fun IntArray.toCurve() = CubicBezier(this[0], this[1], this[2], this[3])
    }
}
