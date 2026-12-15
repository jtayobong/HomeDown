package io.github.jtayobong.homedown.ui

import android.content.Context
import androidx.annotation.StringRes
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.automation.AutomationState
import io.github.jtayobong.homedown.automation.FailureReason

/** What the main screen says about a run. Null while there is nothing to say. */
class RunMessage(val title: String, val message: String)

fun AutomationState.toMessage(context: Context, presetName: String): RunMessage? = when (this) {
    AutomationState.Idle -> null
    is AutomationState.ApplyingParameters -> RunMessage(
        context.getString(R.string.run_running_title, presetName),
        context.getString(R.string.run_running_progress, done, total),
    )
    is AutomationState.Running -> RunMessage(
        context.getString(R.string.run_running_title, presetName),
        context.getString(R.string.run_running_message),
    )
    is AutomationState.Completed -> RunMessage(
        context.getString(R.string.run_done_title, presetName),
        context.getString(if (homeVibrationTurnedOff) R.string.run_done_vibration else R.string.run_done_message),
    )
    is AutomationState.Failed -> RunMessage(
        context.getString(R.string.run_failed_title, presetName),
        listOfNotNull(
            context.getString(reason.explanation()),
            if (partlyApplied) context.getString(R.string.run_partly_applied) else null,
            reason.detail()?.let { context.getString(R.string.run_failed_detail, it) },
        ).joinToString("\n\n"),
    )
}

@StringRes
private fun FailureReason.explanation(): Int = when (this) {
    FailureReason.ServiceNotRunning -> R.string.fail_service
    is FailureReason.Incompatible -> R.string.fail_incompatible
    FailureReason.HomeUpDidNotOpen -> R.string.fail_home_up_did_not_open
    FailureReason.HomeUpSwitchedOff -> R.string.fail_home_up_off
    FailureReason.GestureSettingsSwitchedOff -> R.string.fail_gestures_off
    FailureReason.LeftHomeUp -> R.string.fail_left
    is FailureReason.StepTimedOut, is FailureReason.ValueNotAccepted -> R.string.fail_home_up_unexpected
    FailureReason.FlowTimedOut -> R.string.fail_too_slow
    FailureReason.Interrupted -> R.string.fail_interrupted
    FailureReason.Unexpected -> R.string.fail_unknown
}

/** Something the user can quote in a bug report. */
private fun FailureReason.detail(): String? = when (this) {
    is FailureReason.StepTimedOut -> step
    is FailureReason.ValueNotAccepted -> item
    else -> null
}?.substringAfterLast(":id/")
