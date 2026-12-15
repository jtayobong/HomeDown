package io.github.jtayobong.homedown.ui

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.jtayobong.homedown.databinding.ActivitySetupBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Explains what the accessibility service does, then guides the user through turning it on.
 * Once the service is on, it only shows the explanation.
 */
class SetupActivity : AppCompatActivity() {
    private val viewModel: SetupViewModel by viewModels { SetupViewModel.Factory }
    private lateinit var binding: ActivitySetupBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        listOf(binding.continueButton, binding.settingsButton).forEach { it.keepTextReadable() }

        binding.continueButton.setOnClickListener { viewModel.acceptDisclosure() }
        binding.settingsButton.setOnClickListener { openAccessibilitySettings() }
        binding.appInfoButton.setOnClickListener { openAppInfo(packageName) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.status, viewModel.disclosureAccepted, ::Pair)
                    .collect { (status, accepted) -> show(status, accepted) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun show(status: SetupStatus, accepted: Boolean) {
        val needsService = status == SetupStatus.ServiceOff || status == SetupStatus.ServiceStarting
        if (accepted && status == SetupStatus.Ready) {
            // The service was turned on from here, so setup is done.
            finish()
            return
        }
        binding.continueButton.isVisible = needsService && !accepted
        binding.steps.isVisible = needsService && accepted
    }
}
