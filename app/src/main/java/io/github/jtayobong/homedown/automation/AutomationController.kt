package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.compat.Compatibility
import io.github.jtayobong.homedown.data.Tuning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Runs one tuning at a time, and turns every way it can end into an [AutomationState]. */
class AutomationController(
    private val scope: CoroutineScope,
    private val checkCompatibility: () -> Compatibility,
) {
    private val _state = MutableStateFlow<AutomationState>(AutomationState.Idle)
    val state: StateFlow<AutomationState> = _state.asStateFlow()

    private val _connected = MutableStateFlow(false)

    /** Whether the accessibility service is running. */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /** Name of the preset that [state] is about. Kept here so that it lasts as long as the result. */
    @Volatile
    var presetName: String = ""
        private set

    private val lock = Any()
    private var driver: HomeUpDriver? = null
    private var job: Job? = null

    @Volatile
    private var stopReason: FailureReason = FailureReason.Interrupted

    fun attach(driver: HomeUpDriver): Unit = synchronized(lock) {
        this.driver = driver
        _connected.value = true
    }

    /** Ignores a driver that has already been replaced by a newer one. */
    fun detach(driver: HomeUpDriver): Unit = synchronized(lock) {
        if (this.driver !== driver) return
        this.driver = null
        _connected.value = false
        stop(FailureReason.ServiceNotRunning)
    }

    /** Does nothing while another run is in progress. */
    fun start(tuning: Tuning, presetName: String = ""): Unit = synchronized(lock) {
        if (job?.isCompleted == false) return
        this.presetName = presetName
        val blocker = (checkCompatibility() as? Compatibility.Incompatible)?.let(FailureReason::Incompatible)
        val driver = driver
        if (blocker != null || driver == null) {
            _state.value =
                AutomationState.Failed(blocker ?: FailureReason.ServiceNotRunning, partlyApplied = false)
            return
        }
        stopReason = FailureReason.Interrupted
        _state.value = AutomationState.LaunchingHomeUp
        val newJob = scope.launch { run(driver, tuning) }
        job = newJob
        newJob.invokeOnCompletion {
            // Covers a run that was stopped before it got going.
            if (_state.value is AutomationState.Running) {
                _state.value = AutomationState.Failed(stopReason, partlyApplied = false)
            }
        }
    }

    /** Stops the current run, if any. */
    fun stop(reason: FailureReason = FailureReason.Interrupted): Unit = synchronized(lock) {
        val running = job?.takeIf { it.isActive } ?: return
        stopReason = reason
        running.cancel()
    }

    /** Returns to idle once the user has seen the result. */
    fun dismissResult(): Unit = synchronized(lock) {
        if (_state.value !is AutomationState.Running) _state.value = AutomationState.Idle
    }

    private suspend fun run(driver: HomeUpDriver, tuning: Tuning) {
        val applier = TuningApplier(driver) { _state.value = it }
        fun failed(reason: FailureReason) = AutomationState.Failed(reason, applier.changedAnything)

        val result = try {
            withTimeoutOrNull(FLOW_TIMEOUT_MS) { applier.apply(tuning) } ?: failed(FailureReason.FlowTimedOut)
        } catch (e: AutomationException) {
            failed(e.reason)
        } catch (e: CancellationException) {
            _state.value = failed(stopReason)
            throw e
        } catch (_: RuntimeException) {
            // Accessibility calls can throw if Home Up or the service goes away mid-call.
            failed(FailureReason.Unexpected)
        }
        // If the user took over, leave them where they are.
        val interrupted = (result as? AutomationState.Failed)?.reason == FailureReason.Interrupted
        if (!interrupted) driver.returnToApp()
        _state.value = result
    }

    companion object {
        /** Per feature. Applying every value is estimated to take 25 to 30 seconds. */
        const val FLOW_TIMEOUT_MS = 60_000L
    }
}
