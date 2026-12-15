package io.github.jtayobong.homedown

import android.app.Application
import android.content.Context
import io.github.jtayobong.homedown.automation.AutomationController
import io.github.jtayobong.homedown.compat.CompatibilityChecker
import io.github.jtayobong.homedown.data.PresetFiles
import io.github.jtayobong.homedown.data.PresetRepository
import io.github.jtayobong.homedown.service.ServiceSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class HomeDownApp : Application() {
    val container by lazy { AppContainer(this) }
}

/** Manual dependency injection: one instance of each shared object. */
class AppContainer(context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val compatibilityChecker = CompatibilityChecker(context)
    val serviceSettings = ServiceSettings(context)
    val presetRepository by lazy { PresetRepository.create(context) }
    val presetFiles by lazy { PresetFiles(context) }
    val automationController = AutomationController(applicationScope, compatibilityChecker::check)
}
