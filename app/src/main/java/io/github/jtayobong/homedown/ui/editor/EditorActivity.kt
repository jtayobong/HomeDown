package io.github.jtayobong.homedown.ui.editor

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.oneuiproject.oneui.widget.CardItemView
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.HomeMotion
import io.github.jtayobong.homedown.databinding.ActivityEditorBinding
import io.github.jtayobong.homedown.databinding.ItemEditorSectionBinding
import io.github.jtayobong.homedown.databinding.ItemMotionBinding
import io.github.jtayobong.homedown.databinding.ItemSliderBinding
import kotlinx.coroutines.launch

class EditorActivity : AppCompatActivity() {
    private val viewModel: EditorViewModel by viewModels { EditorViewModel.Factory }
    private lateinit var binding: ActivityEditorBinding

    /** Each one updates one control from the state. */
    private val renderers = mutableListOf<(EditorState) -> Unit>()
    private var discardDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val initial = viewModel.state.value
        binding.toolbarLayout.setTitle(
            getString(if (initial.kind == TuningKind.HOME_GESTURE) R.string.home_gesture else R.string.app_open),
        )
        setUpName(initial)
        setUpMode(initial)
        editorSections(initial.kind).forEach(::addSection)

        supportFragmentManager.setFragmentResultListener(CurveDialog.RESULT, this) { _, result ->
            val (key, curve) = CurveDialog.readResult(result)
            viewModel.update { it.withCurve(key, curve) }
        }
        onBackPressedDispatcher.addCallback(this) { if (viewModel.hasChanges) confirmDiscard() else finish() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { state -> renderers.forEach { it(state) } } }
                launch { viewModel.saveStatus.collect(::onSaveStatus) }
            }
        }
    }

    override fun onDestroy() {
        discardDialog?.dismiss()
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.editor, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != R.id.save) return super.onOptionsItemSelected(item)
        if (viewModel.state.value.canSave) {
            viewModel.save()
        } else {
            binding.name.error = getString(R.string.name_required)
            binding.name.requestFocus()
        }
        return true
    }

    private fun onSaveStatus(status: EditorViewModel.SaveStatus) {
        when (status) {
            EditorViewModel.SaveStatus.SAVED -> finish()
            EditorViewModel.SaveStatus.FAILED -> {
                Toast.makeText(this, R.string.save_failed, Toast.LENGTH_LONG).show()
                viewModel.failureShown()
            }
            EditorViewModel.SaveStatus.EDITING, EditorViewModel.SaveStatus.SAVING -> Unit
        }
    }

    private fun confirmDiscard() {
        discardDialog = AlertDialog.Builder(this)
            .setMessage(R.string.discard_message)
            .setNegativeButton(R.string.keep_editing, null)
            .setPositiveButton(R.string.discard) { _, _ -> finish() }
            .show()
    }

    private fun setUpName(initial: EditorState) {
        binding.name.isSaveEnabled = false
        binding.name.setText(initial.name)
        binding.name.doAfterTextChanged { text -> viewModel.update { it.copy(name = text.toString()) } }
    }

    /** Only Home gesture has a choice: App open's speed dial isn't supported (D-005). */
    private fun setUpMode(initial: EditorState) {
        binding.modeCard.isVisible = initial.kind == TuningKind.HOME_GESTURE
        val speed = SliderRow(
            ItemSliderBinding.inflate(layoutInflater, binding.speedContainer, true),
            getString(R.string.slider_speed),
            HomeGestureTuning.Simple.SPEED_RANGE,
            hundredths = false,
            hint = R.string.hint_speed,
        ) { value -> viewModel.update { it.copy(speed = value) } }
        binding.modeSimple.isSaveEnabled = false
        binding.modeAdvanced.isSaveEnabled = false
        binding.modeSimple.setOnClickListener { viewModel.update { it.copy(simple = true) } }
        binding.modeAdvanced.setOnClickListener { viewModel.update { it.copy(simple = false) } }
        renderers += { state ->
            binding.modeSimple.isChecked = state.simple
            binding.modeAdvanced.isChecked = !state.simple
            binding.speedContainer.isVisible = state.simple
            binding.sections.isVisible = !state.simple
            speed.value = state.speed
        }
    }

    private fun addSection(section: EditorSection) {
        val sectionBinding = ItemEditorSectionBinding.inflate(layoutInflater, binding.sections, true)
        sectionBinding.title.setText(section.title)
        val card = sectionBinding.card
        if (section.hasMotion) addMotion(card)
        section.sliders.forEach { spec ->
            val row = addSlider(card, spec.label, spec.range, spec.hundredths, spec.hint) { value ->
                viewModel.update { it.withSlider(spec.key, value) }
            }
            renderers += { row.value = it.sliders.getValue(spec.key) }
        }
        section.curve?.let { key -> addCurve(card, key, section.title) }
    }

    private fun addMotion(card: LinearLayout) {
        val motion = ItemMotionBinding.inflate(layoutInflater, card, true)
        motion.scale.isSaveEnabled = false
        motion.verticalMove.isSaveEnabled = false
        motion.scale.setOnClickListener { viewModel.update { it.copy(useScale = true) } }
        motion.verticalMove.setOnClickListener { viewModel.update { it.copy(useScale = false) } }
        val scale = addSlider(card, R.string.slider_scale, HomeMotion.Scale.RANGE) { value ->
            viewModel.update { it.copy(scale = value) }
        }
        val move = addSlider(card, R.string.vertical_move, HomeMotion.VerticalMove.RANGE, hundredths = false) { value ->
            viewModel.update { it.copy(verticalMove = value) }
        }
        val scaleView = card.getChildAt(card.childCount - 2)
        val moveView = card.getChildAt(card.childCount - 1)
        renderers += { state ->
            motion.scale.isChecked = state.useScale
            motion.verticalMove.isChecked = !state.useScale
            scaleView.isVisible = state.useScale
            moveView.isVisible = !state.useScale
            scale.value = state.scale
            move.value = state.verticalMove
        }
    }

    private fun addSlider(
        card: LinearLayout,
        label: Int,
        range: IntRange,
        hundredths: Boolean = true,
        hint: Int? = null,
        onChange: (Int) -> Unit,
    ) = SliderRow(
        ItemSliderBinding.inflate(layoutInflater, card, true), getString(label), range, hundredths, hint, onChange,
    )

    private fun addCurve(card: LinearLayout, key: String, title: Int) {
        val row = CardItemView(this).apply {
            this.title = getString(R.string.interpolator)
            showTopDivider = card.isNotEmpty()
            setOnClickListener {
                // A quick double tap would otherwise open two.
                if (supportFragmentManager.findFragmentByTag(CurveDialog.RESULT) == null) {
                    CurveDialog.create(key, title, viewModel.state.value.curves.getValue(key))
                        .showNow(supportFragmentManager, CurveDialog.RESULT)
                }
            }
        }
        card.addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        renderers += { row.summary = it.curves.getValue(key).format() }
    }

    companion object {
        fun open(from: Activity, draft: EditorState) = from.startActivity(
            Intent(from, EditorActivity::class.java).putExtra(EditorViewModel.EXTRA_DRAFT, draft.toJson()),
        )
    }
}
