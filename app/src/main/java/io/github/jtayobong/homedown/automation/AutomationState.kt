package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.compat.Compatibility

sealed interface AutomationState {
    data object Idle : AutomationState

    sealed interface Running : AutomationState
    data object LaunchingHomeUp : Running
    data object NavigatingToGestureSettings : Running
    data object SelectingTuningCategory : Running
    data object SelectingTuningMode : Running
    data class ApplyingParameters(val done: Int, val total: Int) : Running
    data object ReturningToApp : Running

    /**
     * @property homeVibrationTurnedOff Home Up switches Home gesture vibration off when Home gesture
     * tuning is turned on, and doesn't turn it back on. The user has to be told.
     */
    data class Completed(val homeVibrationTurnedOff: Boolean) : AutomationState

    /** @property partlyApplied Home Up may now hold a mix of old and new values. */
    data class Failed(val reason: FailureReason, val partlyApplied: Boolean) : AutomationState
}

sealed interface FailureReason {
    data object ServiceNotRunning : FailureReason
    data class Incompatible(val cause: Compatibility.Incompatible) : FailureReason
    data object HomeUpDidNotOpen : FailureReason
    data object HomeUpSwitchedOff : FailureReason
    data object GestureSettingsSwitchedOff : FailureReason

    /** The user went to the home screen, or another app came in front. */
    data object LeftHomeUp : FailureReason

    /** Home Up didn't respond, or its screens have changed. [step] is for bug reports. */
    data class StepTimedOut(val step: String) : FailureReason
    data object FlowTimedOut : FailureReason

    /** Home Up didn't accept a value. [item] is for bug reports. */
    data class ValueNotAccepted(val item: String) : FailureReason

    /** The user cancelled the run. */
    data object Interrupted : FailureReason
    data object Unexpected : FailureReason
}

class AutomationException(val reason: FailureReason) : Exception(reason.toString())
