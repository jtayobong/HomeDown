package io.github.jtayobong.homedown.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.automation.OneUiTargets
import io.github.jtayobong.homedown.compat.Compatibility
import io.github.jtayobong.homedown.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val viewModel: SetupViewModel by viewModels { SetupViewModel.Factory }
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rowAccess.setOnClickListener { openSetup() }
        binding.rowAccessibilitySettings.setOnClickListener { openAccessibilitySettings() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.status.collect(::show) }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun show(status: SetupStatus) {
        val card = status.toCard()
        binding.statusTitle.setText(card.title)
        binding.statusMessage.setText(card.message)
        binding.statusButton.isVisible = card.action != null
        card.action?.let { action ->
            binding.statusButton.setText(action.label)
            binding.statusButton.setOnClickListener { action.run() }
        }
        // Pointless when the phone can't run HomeDown, and the status card already leads there.
        binding.rowAccessibilitySettings.isVisible = status == SetupStatus.Ready
    }

    private fun openSetup() = startActivity(Intent(this, SetupActivity::class.java))

    private class StatusCard(@StringRes val title: Int, @StringRes val message: Int, val action: Action? = null)

    private class Action(@StringRes val label: Int, val run: () -> Unit)

    private fun SetupStatus.toCard(): StatusCard = when (this) {
        SetupStatus.Ready -> StatusCard(R.string.status_ready_title, R.string.status_ready_message)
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
