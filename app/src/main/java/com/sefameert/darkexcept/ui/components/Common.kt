package com.sefameert.darkexcept.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.sefameert.darkexcept.AppError
import com.sefameert.darkexcept.AppErrorKind
import com.sefameert.darkexcept.R

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack == null) 8.dp else 0.dp),
        )
        actions()
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun StatusLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun AppErrorDialog(
    error: AppError,
    onDismiss: () -> Unit,
) {
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var copied by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val details = error.technicalDetails
        ?.replace("\r", "")
        ?.take(MAX_DETAILS_LENGTH)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(error.kind.titleRes())) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(error.kind.descriptionRes()),
                    style = MaterialTheme.typography.bodyMedium,
                )

                if (!details.isNullOrBlank()) {
                    TextButton(onClick = { showDetails = !showDetails }) {
                        Text(
                            stringResource(
                                if (showDetails) R.string.hide_details else R.string.show_details,
                            ),
                        )
                    }
                    if (showDetails) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                SelectionContainer {
                                    Text(
                                        text = details,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(details))
                                        copied = true
                                    },
                                ) {
                                    Text(
                                        stringResource(
                                            if (copied) R.string.details_copied else R.string.copy_details,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@StringRes
fun AppErrorKind.titleRes(): Int = when (this) {
    AppErrorKind.ROOT_UNAVAILABLE -> R.string.error_root_unavailable
    AppErrorKind.SHIZUKU_NOT_RUNNING -> R.string.error_shizuku_not_running
    AppErrorKind.SHIZUKU_PERMISSION_DENIED -> R.string.error_shizuku_permission
    AppErrorKind.SHIZUKU_CONNECTION_FAILED -> R.string.error_shizuku_connection
    AppErrorKind.ROM_UNVERIFIED -> R.string.error_rom_unverified
    AppErrorKind.SETTINGS_READ_FAILED -> R.string.error_read_failed
    AppErrorKind.SETTINGS_WRITE_FAILED -> R.string.error_write_failed
    AppErrorKind.INVALID_PACKAGE -> R.string.error_invalid_package
    AppErrorKind.APPS_LOAD_FAILED -> R.string.error_apps_failed
}

@StringRes
fun AppErrorKind.descriptionRes(): Int = when (this) {
    AppErrorKind.ROOT_UNAVAILABLE -> R.string.error_root_unavailable_desc
    AppErrorKind.SHIZUKU_NOT_RUNNING -> R.string.error_shizuku_not_running_desc
    AppErrorKind.SHIZUKU_PERMISSION_DENIED -> R.string.error_shizuku_permission_desc
    AppErrorKind.SHIZUKU_CONNECTION_FAILED -> R.string.error_shizuku_connection_desc
    AppErrorKind.ROM_UNVERIFIED -> R.string.error_rom_unverified_desc
    AppErrorKind.SETTINGS_READ_FAILED -> R.string.error_read_failed_desc
    AppErrorKind.SETTINGS_WRITE_FAILED -> R.string.error_write_failed_desc
    AppErrorKind.INVALID_PACKAGE -> R.string.error_invalid_package_desc
    AppErrorKind.APPS_LOAD_FAILED -> R.string.error_apps_failed_desc
}

private const val MAX_DETAILS_LENGTH = 2_000
