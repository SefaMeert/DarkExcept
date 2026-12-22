package com.sefameert.darkexcept.ui

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sefameert.darkexcept.BuildConfig
import com.sefameert.darkexcept.R
import com.sefameert.darkexcept.RootStatus
import com.sefameert.darkexcept.UiState
import com.sefameert.darkexcept.logic.CompatibilityStatus
import com.sefameert.darkexcept.privilege.PrivilegeBackend
import com.sefameert.darkexcept.privilege.ShizukuStatus
import com.sefameert.darkexcept.ui.components.SectionCard

@Composable
fun HomeScreen(
    state: UiState,
    onOpenApps: () -> Unit,
    onSelectBackend: (PrivilegeBackend) -> Unit,
    onRetryPrivilege: () -> Unit,
    onRequestPermission: () -> Unit,
    onForceInvertChange: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HomeHeader() }
        item {
            PrivilegeCard(
                state = state,
                onSelectBackend = onSelectBackend,
                onRetryPrivilege = onRetryPrivilege,
                onRequestPermission = onRequestPermission,
            )
        }
        item {
            ExpandedDarkThemeCard(
                state = state,
                onForceInvertChange = onForceInvertChange,
            )
        }
        item {
            AppsEntryCard(state = state, onOpenApps = onOpenApps)
        }
        item {
            AboutCard()
        }
    }
}

@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_header_moon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

/**
 * Shared card layout for the home screen: same corners, padding, title size, and
 * description style everywhere.
 */
@Composable
private fun HomeCard(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    SectionCard(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing?.invoke()
        }
        content()
    }
}

@Composable
private fun PrivilegeCard(
    state: UiState,
    onSelectBackend: (PrivilegeBackend) -> Unit,
    onRetryPrivilege: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    var showTechnical by rememberSaveable { mutableStateOf(false) }

    HomeCard(title = stringResource(R.string.privilege_method)) {
        BackendSelector(
            backend = state.backend,
            onSelect = onSelectBackend,
        )

        PrivilegeStatusContent(
            state = state,
            onRetry = onRetryPrivilege,
            onRequestPermission = onRequestPermission,
        )

        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showTechnical = true }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.technical_details),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showTechnical) {
        TechnicalInfoDialog(
            state = state,
            onDismiss = { showTechnical = false },
        )
    }
}

@Composable
private fun BackendSelector(
    backend: PrivilegeBackend,
    onSelect: (PrivilegeBackend) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BackendOption(
            label = stringResource(R.string.backend_root),
            selected = backend == PrivilegeBackend.ROOT,
            onClick = { onSelect(PrivilegeBackend.ROOT) },
            modifier = Modifier.weight(1f),
        )
        BackendOption(
            label = stringResource(R.string.backend_shizuku),
            selected = backend == PrivilegeBackend.SHIZUKU,
            onClick = { onSelect(PrivilegeBackend.SHIZUKU) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BackendOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun PrivilegeStatusContent(
    state: UiState,
    onRetry: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val accessLoading = when (state.backend) {
        PrivilegeBackend.ROOT -> state.rootChecking
        PrivilegeBackend.SHIZUKU -> state.shizukuStatus == ShizukuStatus.CONNECTING
    }
    val accessGranted = when (state.backend) {
        PrivilegeBackend.ROOT -> state.rootStatus == RootStatus.GRANTED
        PrivilegeBackend.SHIZUKU -> state.shizukuStatus == ShizukuStatus.CONNECTED
    }
    val accessText = when (state.backend) {
        PrivilegeBackend.ROOT -> when {
            state.rootChecking -> stringResource(R.string.root_checking)
            state.rootStatus == RootStatus.GRANTED -> stringResource(R.string.root_granted)
            else -> stringResource(R.string.root_unavailable)
        }

        PrivilegeBackend.SHIZUKU -> shizukuStatusLabel(state.shizukuStatus)
    }

    PrivilegeInfoRow(
        label = stringResource(R.string.access_status),
        value = accessText,
        icon = if (accessGranted) Icons.Outlined.CheckCircle else Icons.Outlined.Warning,
        loading = accessLoading,
        iconTint = if (accessGranted) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.error
        },
    )

    PrivilegeInfoRow(
        label = stringResource(R.string.rom_compatibility),
        value = when (state.compatibility) {
            CompatibilityStatus.CHECKING -> stringResource(R.string.compat_checking)
            CompatibilityStatus.SUPPORTED -> stringResource(R.string.compat_supported)
            CompatibilityStatus.UNVERIFIED -> stringResource(R.string.compat_unverified)
            CompatibilityStatus.UNSUPPORTED -> stringResource(R.string.compat_unsupported)
        },
        icon = if (state.compatibility == CompatibilityStatus.SUPPORTED) {
            Icons.Outlined.CheckCircle
        } else {
            Icons.Outlined.Warning
        },
        loading = state.compatibility == CompatibilityStatus.CHECKING,
        iconTint = if (state.compatibility == CompatibilityStatus.UNSUPPORTED) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )

    when (state.backend) {
        PrivilegeBackend.ROOT -> {
            if (!state.rootChecking && state.rootStatus != RootStatus.GRANTED) {
                PrivilegeHelp(
                    text = stringResource(R.string.root_unavailable_help),
                    actionLabel = stringResource(R.string.retry),
                    actionIcon = Icons.Outlined.Refresh,
                    onAction = onRetry,
                )
            }
        }

        PrivilegeBackend.SHIZUKU -> when (state.shizukuStatus) {
            ShizukuStatus.NOT_RUNNING -> PrivilegeHelp(
                text = stringResource(R.string.shizuku_not_running_help),
                actionLabel = stringResource(R.string.retry),
                actionIcon = Icons.Outlined.Refresh,
                onAction = onRetry,
            )

            ShizukuStatus.PERMISSION_REQUIRED,
            ShizukuStatus.PERMISSION_DENIED,
            -> PrivilegeHelp(
                text = stringResource(R.string.shizuku_permission_help),
                actionLabel = stringResource(R.string.request_permission),
                actionIcon = Icons.Outlined.Lock,
                onAction = onRequestPermission,
            )

            ShizukuStatus.ERROR -> PrivilegeHelp(
                text = stringResource(R.string.shizuku_error_help),
                actionLabel = stringResource(R.string.retry),
                actionIcon = Icons.Outlined.Refresh,
                onAction = onRetry,
            )

            ShizukuStatus.READY -> Text(
                text = stringResource(R.string.shizuku_ready_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ShizukuStatus.CONNECTED -> {
                if (state.userServiceUid == 0 || state.shizukuServerUid == 0) {
                    Text(
                        text = stringResource(R.string.shizuku_root_backed_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            ShizukuStatus.CONNECTING -> Unit
        }
    }

    if (state.compatibility == CompatibilityStatus.UNSUPPORTED) {
        Text(
            text = stringResource(R.string.compat_unsupported_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrivilegeInfoRow(
    label: String,
    value: String,
    icon: ImageVector,
    loading: Boolean,
    iconTint: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun PrivilegeHelp(
    text: String,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (actionLabel != null && onAction != null) {
        PrivilegeActionButton(
            label = actionLabel,
            icon = actionIcon,
            onClick = onAction,
        )
    }
}

@Composable
private fun PrivilegeActionButton(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(label)
    }
}

@Composable
private fun TechnicalInfoDialog(
    state: UiState,
    onDismiss: () -> Unit,
) {
    val maxContentHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).dp
    val technicalError = if (state.backend == PrivilegeBackend.ROOT) {
        state.rootDetail
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.technical_details)) },
        text = {
            Column {
                Column(
                    modifier = Modifier
                        .heightIn(max = maxContentHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TechnicalItem(
                        label = stringResource(R.string.privilege_method),
                        value = when (state.backend) {
                            PrivilegeBackend.ROOT -> stringResource(R.string.backend_root)
                            PrivilegeBackend.SHIZUKU -> stringResource(R.string.backend_shizuku)
                        },
                    )
                    TechnicalItem(
                        label = stringResource(R.string.connection_status),
                        value = when (state.backend) {
                            PrivilegeBackend.ROOT -> when {
                                state.rootChecking -> stringResource(R.string.root_checking)
                                state.rootStatus == RootStatus.GRANTED ->
                                    stringResource(R.string.root_granted)

                                else -> stringResource(R.string.root_unavailable)
                            }

                            PrivilegeBackend.SHIZUKU -> shizukuStatusLabel(state.shizukuStatus)
                        },
                    )
                    if (state.backend == PrivilegeBackend.SHIZUKU) {
                        TechnicalItem(
                            label = stringResource(R.string.shizuku_server_uid),
                            value = state.shizukuServerUid?.toString()
                                ?: stringResource(R.string.unknown),
                        )
                        TechnicalItem(
                            label = stringResource(R.string.user_service_uid),
                            value = state.userServiceUid?.toString()
                                ?: stringResource(R.string.unknown),
                        )
                    }
                    if (!technicalError.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.technical_error),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = technicalError,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun TechnicalItem(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ExpandedDarkThemeCard(
    state: UiState,
    onForceInvertChange: (Boolean) -> Unit,
) {
    val nightMode = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val value = state.forceInvertEnabled

    HomeCard(title = stringResource(R.string.expanded_dark_theme)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = value == true,
                    enabled = value != null && state.canWrite && !state.mainToggleBusy,
                    role = Role.Switch,
                    onValueChange = onForceInvertChange,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.expanded_dark_theme_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            when {
                value == null && state.refreshing -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                )

                value == null -> Text(
                    text = stringResource(R.string.unknown),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                else -> Switch(
                    checked = value,
                    onCheckedChange = null,
                    enabled = state.canWrite && !state.mainToggleBusy,
                )
            }
        }

        if (value == true && !nightMode) {
            Text(
                text = stringResource(R.string.expanded_requires_dark_theme),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (value == false && state.canWrite) {
            Text(
                text = stringResource(R.string.preferences_are_preserved),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppsEntryCard(
    state: UiState,
    onOpenApps: () -> Unit,
) {
    val count = state.excludedPackages?.size

    HomeCard(
        title = stringResource(R.string.apps_title),
        description = stringResource(R.string.home_apps_description),
        onClick = onOpenApps,
        trailing = {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Text(
            text = if (count == null) {
                stringResource(R.string.exclusions_unknown)
            } else {
                stringResource(R.string.excluded_count, count)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutCard() {
    val context = LocalContext.current

    fun open(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    HomeCard(title = stringResource(R.string.about_title)) {
        AboutRow(
            icon = Icons.Default.Person,
            label = stringResource(R.string.about_developer),
            value = "SefaMeert",
            onClick = { open("https://github.com/SefaMeert") },
        )
        AboutRow(
            icon = Icons.Default.Build,
            label = stringResource(R.string.about_source),
            value = "GitHub",
            onClick = { open("https://github.com/SefaMeert/DarkExcept") },
        )
        AboutRow(
            icon = Icons.Default.Warning,
            label = stringResource(R.string.about_issue),
            value = "GitHub Issues",
            onClick = { open("https://github.com/SefaMeert/DarkExcept/issues") },
        )
        AboutRow(
            icon = Icons.Default.Info,
            label = stringResource(R.string.about_version),
            value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        )
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun shizukuStatusLabel(status: ShizukuStatus): String = when (status) {
    ShizukuStatus.NOT_RUNNING -> stringResource(R.string.status_not_running)
    ShizukuStatus.READY -> stringResource(R.string.status_ready)
    ShizukuStatus.PERMISSION_REQUIRED -> stringResource(R.string.status_permission_required)
    ShizukuStatus.PERMISSION_DENIED -> stringResource(R.string.status_permission_denied)
    ShizukuStatus.CONNECTING -> stringResource(R.string.status_connecting)
    ShizukuStatus.CONNECTED -> stringResource(R.string.status_connected)
    ShizukuStatus.ERROR -> stringResource(R.string.status_error)
}
