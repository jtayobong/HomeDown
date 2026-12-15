package io.github.jtayobong.homedown.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.jtayobong.homedown.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {
    private val viewModel: SetupViewModel by viewModels { SetupViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rowAccess.setOnClickListener { openSetup() }
        binding.rowAccessibilitySettings.setOnClickListener {
            // Explain what the service does before the user turns it on.
            if (viewModel.status.value == SetupStatus.ServiceOff) openSetup() else openAccessibilitySettings()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Pointless when the phone can't run HomeDown.
                viewModel.status.collect { binding.serviceCard.isVisible = it !is SetupStatus.Unsupported }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun openSetup() = startActivity(Intent(this, SetupActivity::class.java))
}
