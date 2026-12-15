package io.github.jtayobong.homedown.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.oneuiproject.oneui.widget.CardItemView
import io.github.jtayobong.homedown.HomeDownApp
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.automation.AutomationState
import io.github.jtayobong.homedown.automation.OneUiTargets
import io.github.jtayobong.homedown.compat.Compatibility
import io.github.jtayobong.homedown.data.AppOpenTuning
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.Preset
import io.github.jtayobong.homedown.databinding.ActivityMainBinding
import io.github.jtayobong.homedown.ui.editor.EditorActivity
import io.github.jtayobong.homedown.ui.editor.EditorState
import io.github.jtayobong.homedown.ui.editor.TuningKind
import io.github.jtayobong.homedown.ui.editor.kind
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val viewModel: SetupViewModel by viewModels { SetupViewModel.Factory }
    private val presetsViewModel: PresetsViewModel by viewModels { PresetsViewModel.Factory }
    private val transferViewModel: TransferViewModel by viewModels { TransferViewModel.Factory }
    private lateinit var binding: ActivityMainBinding
    private var dialog: AlertDialog? = null

    private val exportFile = registerForActivityResult(ActivityResultContracts.CreateDocument("text/xml")) { uri ->
        val files = (application as HomeDownApp).container.presetFiles
        if (uri != null) transferViewModel.export { files.write(uri, it) }
    }
    private val importFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val files = (application as HomeDownApp).container.presetFiles
        if (uri != null) transferViewModel.import { files.read(uri) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.statusButton.keepTextReadable()

        binding.rowImport.setOnClickListener { pickImport() }
        binding.rowExport.setOnClickListener { pickExport(id = null, getString(R.string.export_file_name)) }
        binding.runOk.setOnClickListener { presetsViewModel.dismissResult() }
        binding.runStop.setOnClickListener { presetsViewModel.stopRun() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.status.collect(::show) }
                launch { presetsViewModel.presets.collect(::showPresets) }
                launch { presetsViewModel.run.collect(::showRun) }
                launch { transferViewModel.result.collect { if (it != null) showTransfer(it) } }
                launch { presetsViewModel.storageFailed.collect { if (it) showStorageFailure() } }
            }
        }
    }

    override fun onDestroy() {
        dialog?.dismiss()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != R.id.settings) return super.onOptionsItemSelected(item)
        startActivity(Intent(this, SettingsActivity::class.java))
        return true
    }

    private fun show(status: SetupStatus) {
        binding.statusCard.isVisible = status != SetupStatus.Ready
        val card = status.toCard() ?: return
        binding.statusTitle.setText(card.title)
        binding.statusMessage.setText(card.message)
        binding.statusButton.isVisible = card.action != null
        card.action?.let { action ->
            binding.statusButton.setText(action.label)
            binding.statusButton.setOnClickListener { action.run() }
        }
    }

    private fun showRun(state: AutomationState) {
        val message = state.toMessage(this, presetsViewModel.runName)
        binding.runCard.isVisible = message != null
        if (message == null) return
        binding.runTitle.text = message.title
        binding.runMessage.text = message.message
        binding.runStop.isVisible = state is AutomationState.Running
        binding.runOk.isVisible = state !is AutomationState.Running
    }

    private fun showStorageFailure() {
        Toast.makeText(this, R.string.storage_failed, Toast.LENGTH_LONG).show()
        presetsViewModel.storageFailureShown()
    }

    private fun pickExport(id: String?, name: String) {
        transferViewModel.prepareExport(id)
        pick { exportFile.launch("$name.xml") }
    }

    // Some apps hand out XML files without saying that they are XML.
    private fun pickImport() =
        pick { importFile.launch(arrayOf("text/xml", "application/xml", "application/octet-stream")) }

    private fun pick(open: () -> Unit) = try {
        open()
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.error_screen_not_found, Toast.LENGTH_LONG).show()
    }

    private fun showTransfer(result: TransferResult) {
        transferViewModel.resultShown()
        val message = result.toMessage(resources)
        if (result is TransferResult.Exported) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        } else {
            show(AlertDialog.Builder(this).setMessage(message).setPositiveButton(R.string.ok, null))
        }
    }

    private fun showPresets(saved: List<Preset>) {
        val rows = presetRows(saved) { getString(it.nameRes) }
        binding.rowExport.isVisible = rows.any { it.saved }
        val (homeGesture, appOpen) = rows.partition { it.tuning.kind == TuningKind.HOME_GESTURE }
        fill(binding.homeGestureCard, TuningKind.HOME_GESTURE, homeGesture)
        fill(binding.appOpenCard, TuningKind.APP_OPEN, appOpen)
    }

    private fun fill(card: LinearLayout, kind: TuningKind, rows: List<PresetRow>) {
        card.removeAllViews()
        rows.forEach { row -> card.addRow(row.name, row.summary()) { showActions(row) } }
        val accent = getColor(dev.oneuiproject.oneui.design.R.color.oui_des_enabled_disabled_primary_color_selector)
        val create = buildSpannedString { color(accent) { append(getString(R.string.create_preset)) } }
        card.addRow(create, summary = null) { EditorActivity.open(this, EditorState.new(kind, name = "")) }
    }

    private fun LinearLayout.addRow(title: CharSequence, summary: String?, onClick: () -> Unit) {
        val row = CardItemView(context)
        row.title = title
        row.summary = summary
        row.showTopDivider = isNotEmpty()
        row.setOnClickListener { onClick() }
        addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    private fun PresetRow.summary(): String {
        val type = when (tuning) {
            is HomeGestureTuning.Simple -> getString(R.string.summary_simple, tuning.speed)
            is HomeGestureTuning.Advanced, is AppOpenTuning.Advanced -> getString(R.string.mode_advanced)
        }
        return when {
            canReset -> getString(R.string.summary_built_in_edited, type)
            builtIn != null -> getString(R.string.summary_built_in, type)
            else -> type
        }
    }

    private fun showActions(row: PresetRow) {
        val actions = buildList {
            add(Action(R.string.apply) { confirmApply(row) })
            if (row.canEdit) {
                add(Action(R.string.edit) {
                    EditorActivity.open(this@MainActivity, EditorState.from(row.tuning, row.name, row.id))
                })
            }
            add(Action(R.string.make_copy) { copy(row) })
            if (row.saved) add(Action(R.string.export) { pickExport(row.id, row.name) })
            if (row.canReset) add(Action(R.string.reset) { confirmReset(row) })
            if (row.canDelete) add(Action(R.string.delete) { confirmDelete(row) })
        }
        show(
            AlertDialog.Builder(this)
                .setTitle(row.name)
                .setItems(actions.map { getString(it.label) }.toTypedArray()) { _, index -> actions[index].run() },
        )
    }

    private fun copy(row: PresetRow) =
        EditorActivity.open(this, EditorState.from(row.tuning, getString(R.string.copy_name, row.name)))

    private fun confirmApply(row: PresetRow) {
        when (viewModel.status.value) {
            SetupStatus.Ready -> Unit
            SetupStatus.ServiceOff -> return openSetup()
            // The status card says what to do.
            else -> return binding.scroll.smoothScrollTo(0, 0)
        }
        val message = buildString {
            append(getString(R.string.apply_message))
            if (row.tuning.kind == TuningKind.HOME_GESTURE) append("\n\n").append(getString(R.string.apply_vibration))
        }
        show(
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.apply_title, row.name))
                .setMessage(message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.apply) { _, _ ->
                    // Progress and the result are shown at the top.
                    binding.scroll.scrollTo(0, 0)
                    presetsViewModel.apply(row.name, row.tuning)
                },
        )
    }

    private fun confirmDelete(row: PresetRow) = show(
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_message, row.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> presetsViewModel.delete(row.id) },
    )

    /** Deleting the user's edit brings back the original. */
    private fun confirmReset(row: PresetRow) = show(
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.reset_message, row.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.reset_confirm) { _, _ -> presetsViewModel.delete(row.id) },
    )

    private fun show(builder: AlertDialog.Builder) {
        dialog?.dismiss()
        dialog = builder.show()
    }

    private fun openSetup() = startActivity(Intent(this, SetupActivity::class.java))

    private class StatusCard(@StringRes val title: Int, @StringRes val message: Int, val action: Action? = null)

    private class Action(@StringRes val label: Int, val run: () -> Unit)

    private fun SetupStatus.toCard(): StatusCard? = when (this) {
        SetupStatus.Ready -> null
        SetupStatus.ServiceOff -> StatusCard(
            R.string.status_off_title,
            R.string.status_off_message,
            Action(R.string.status_off_action, ::openSetup),
        )
        SetupStatus.ServiceStarting -> StatusCard(
            R.string.status_starting_title,
            R.string.status_starting_message,
            Action(R.string.open_accessibility_settings, ::openAccessibilitySettings),
        )
        is SetupStatus.Unsupported -> when (reason) {
            Compatibility.NotSamsung ->
                StatusCard(R.string.status_unsupported_title, R.string.status_not_samsung_message)
            is Compatibility.UnsupportedOneUi ->
                StatusCard(R.string.status_unsupported_title, R.string.status_old_one_ui_message)
            Compatibility.HomeUpNotInstalled -> StatusCard(
                R.string.status_no_home_up_title,
                R.string.status_no_home_up_message,
                Action(R.string.status_no_home_up_action, ::openHomeUpInStore),
            )
            Compatibility.HomeUpDisabled -> StatusCard(
                R.string.status_home_up_disabled_title,
                R.string.status_home_up_disabled_message,
                Action(R.string.status_home_up_disabled_action) { openAppInfo(OneUiTargets.HOME_UP_PACKAGE) },
            )
        }
    }
}
