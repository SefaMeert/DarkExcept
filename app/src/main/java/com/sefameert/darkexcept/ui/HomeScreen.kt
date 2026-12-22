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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.sefameert.darkexcept.ui.components.StatusLine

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
    HomeCard(title = stringResource(R.string.privilege_method)) {
        BackendSelector(
            backend = state.backend,
            onSelect = onSelectBackend,
        )

        when (state.backend) {
            PrivilegeBackend.ROOT -> RootStatusContent(
                state = state,
                onRetry = onRetryPrivilege,
            )

            PrivilegeBackend.SHIZUKU -> ShizukuStatusContent(
                state = state,
                onRetry = onRetryPrivilege,
                onRequestPermission = onRequestPermission,
            )
        }

        if (state.compatibility == CompatibilityStatus.UNSUPPORTED) {            Text(
                text = stringResource(R.string.compat_unsupported_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (state.compatibility == CompatibilityStatus.UNVERIFIED) {
            Text(
                text = stringResource(R.string.compat_unverified_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        TechnicalSection(state = state)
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
            .clip(RoundedCornerShape(16.dp))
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
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun RootStatusContent(
    state: UiState,
    onRetry: () -> Unit,
) {
    StatusRow(
        text = when {
            state.rootChecking -> stringResource(R.string.root_checking)
            state.rootStatus == RootStatus.GRANTED -> stringResource(R.string.root_granted)
            else -> stringResource(R.string.root_unavailable)
        },
        success = state.rootStatus == RootStatus.GRANTED,
        loading = state.rootChecking,
    )

    if (!state.rootChecking && state.rootStatus != RootStatus.GRANTED) {
        Text(
            text = stringResource(R.string.root_unavailable_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun ShizukuStatusContent(
    state: UiState,
    onRetry: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val loading = state.shizukuStatus == ShizukuStatus.CONNECTING
    StatusRow(
        text = shizukuStatusLabel(state.shizukuStatus),
        success = state.shizukuStatus == ShizukuStatus.CONNECTED,
        loading = loading,
    )

    when (state.shizukuStatus) {
        ShizukuStatus.NOT_RUNNING -> {
            Text(
                text = stringResource(R.string.shizuku_not_running_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }

        ShizukuStatus.PERMISSION_REQUIRED,
        ShizukuStatus.PERMISSION_DENIED,
        -> {
            Text(
                text = stringResource(R.string.shizuku_permission_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onRequestPermission) {
                Text(stringResource(R.string.request_permission))
            }
        }

        ShizukuStatus.ERROR -> {
            Text(
                text = stringResource(R.string.shizuku_error_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }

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

@Composable
private fun StatusRow(
    text: String,
    success: Boolean,
    loading: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            loading -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )

            success -> Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )

            else -> Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun TechnicalSection(state: UiState) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    TextButton(onClick = { expanded = !expanded }) {
        Icon(
            imageVector = if (expanded) {
                Icons.Default.KeyboardArrowUp
            } else {
                Icons.Default.KeyboardArrowDown
            },
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            stringResource(
                if (expanded) R.string.hide_technical else R.string.show_technical,
            ),
        )
    }

    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            state.shizukuServerUid?.let {
                TechnicalLine(
                    label = stringResource(R.string.shizuku_server_uid),
                    value = it.toString(),
                )
            }
            state.userServiceUid?.let {
                TechnicalLine(
                    label = stringResource(R.string.user_service_uid),
                    value = it.toString(),
                )
            }
            TechnicalLine(
                label = stringResource(R.string.rom_compatibility),
                value = when (state.compatibility) {
                    CompatibilityStatus.CHECKING -> stringResource(R.string.compat_checking)
                    CompatibilityStatus.SUPPORTED -> stringResource(R.string.compat_supported)
                    CompatibilityStatus.UNVERIFIED -> stringResource(R.string.compat_unverified)
                    CompatibilityStatus.UNSUPPORTED -> stringResource(R.string.compat_unsupported)
                },
            )
        }
    }
}

@Composable
private fun TechnicalLine(label: String, value: String) {
    StatusLine(label = label, value = value)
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
