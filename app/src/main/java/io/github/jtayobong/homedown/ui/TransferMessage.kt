package io.github.jtayobong.homedown.ui

import android.content.res.Resources
import io.github.jtayobong.homedown.R

fun TransferResult.toMessage(resources: Resources): String = when (this) {
    is TransferResult.Exported -> resources.getQuantityString(R.plurals.exported, count, count)
    TransferResult.ExportFailed -> resources.getString(R.string.export_failed)
    is TransferResult.Imported -> listOf(
        R.plurals.imported to added,
        R.plurals.import_already_saved to alreadySaved,
        R.plurals.import_unreadable to unreadable,
    )
        .filter { (_, count) -> count > 0 }
        .joinToString("\n") { (text, count) -> resources.getQuantityString(text, count, count) }
        .ifEmpty { resources.getString(R.string.import_empty) }
    TransferResult.ImportFailed -> resources.getString(R.string.import_failed)
    TransferResult.NotAPresetFile -> resources.getString(R.string.import_not_presets)
    TransferResult.NewerVersion -> resources.getString(R.string.import_newer)
}
