package com.sefameert.darkexcept.ui

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sefameert.darkexcept.BuildConfig
import com.sefameert.darkexcept.R
import com.sefameert.darkexcept.RootStatus
import com.sefameert.darkexcept.UiState
import com.sefameert.darkexcept.logic.CompatibilityStatus
import com.sefameert.darkexcept.privilege.PrivilegeBackend
import com.sefameert.darkexcept.privilege.PrivilegeVisibilityPolicy
import com.sefameert.darkexcept.privilege.ShizukuStatus
import com.sefameert.darkexcept.ui.components.SectionCard

@Composable
fun HomeScreen(
    state: UiState,
    onOpenApps: () -> Unit,
    onRootAccess: () -> Unit,
    onShizukuAccess: () -> Unit,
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
                onRootAccess = onRootAccess,
                onShizukuAccess = onShizukuAccess,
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
    onRootAccess: () -> Unit,
    onShizukuAccess: () -> Unit,
) {
    var showTechnical by rememberSaveable { mutableStateOf(false) }
    val visibility = PrivilegeVisibilityPolicy.visibility(
        active = state.backend,
        rootAvailable = state.rootStatus == RootStatus.GRANTED,
        shizukuAvailable = state.shizukuStatus == ShizukuStatus.CONNECTED,
        rootBusy = state.rootChecking,
        shizukuBusy = state.shizukuStatus == ShizukuStatus.READY ||
            state.shizukuStatus == ShizukuStatus.CONNECTING,
    )

    HomeCard(title = stringResource(R.string.privilege_method)) {
        if (visibility.showRootRow) {
            PrivilegeMethodRow(
                name = stringResource(R.string.backend_root),
                status = rootStatusLabel(state),
                success = state.rootStatus == RootStatus.GRANTED,
                loading = state.rootChecking,
            )
        }
        if (visibility.showShizukuRow) {
            PrivilegeMethodRow(
                name = stringResource(R.string.backend_shizuku),
                status = shizukuStatusLabel(state.shizukuStatus),
                success = state.shizukuStatus == ShizukuStatus.CONNECTED,
                loading = state.shizukuStatus == ShizukuStatus.CONNECTING,
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        PrivilegeInfoRow(
            label = stringResource(R.string.rom_compatibility),
            value = romStatusLabel(state.compatibility),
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

        if (state.compatibility == CompatibilityStatus.UNSUPPORTED) {
            Text(
                text = stringResource(R.string.compat_unsupported_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (visibility.showGeneralError) {
            PrivilegeErrorBlock(
                onRootAccess = onRootAccess,
                onShizukuAccess = onShizukuAccess,
            )
        }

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
private fun PrivilegeMethodRow(
    name: String,
    status: String,
    success: Boolean,
    loading: Boolean,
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
                    imageVector = if (success) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.Warning
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PrivilegeErrorBlock(
    onRootAccess: () -> Unit,
    onShizukuAccess: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.privilege_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Text(
            text = stringResource(R.string.privilege_unavailable_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onRootAccess,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.root_access_action),
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = onShizukuAccess,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.shizuku_access_action),
                    textAlign = TextAlign.Center,
                )
            }
        }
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
private fun rootStatusLabel(state: UiState): String = when {
    state.rootChecking -> stringResource(R.string.root_checking)
    state.rootStatus == RootStatus.GRANTED -> stringResource(R.string.root_granted)
    state.rootStatus == RootStatus.NOT_CHECKED -> stringResource(R.string.unknown)
    else -> stringResource(R.string.root_unavailable)
}

@Composable
private fun romStatusLabel(compatibility: CompatibilityStatus): String = when (compatibility) {
    CompatibilityStatus.CHECKING -> stringResource(R.string.compat_checking)
    CompatibilityStatus.SUPPORTED -> stringResource(R.string.compat_supported)
    CompatibilityStatus.UNVERIFIED -> stringResource(R.string.compat_unverified)
    CompatibilityStatus.ACCESS_ERROR -> stringResource(R.string.compat_access_error)
    CompatibilityStatus.UNSUPPORTED -> stringResource(R.string.compat_unsupported)
}

@Composable
private fun accessLabel(available: Boolean?): String = when (available) {
    true -> stringResource(R.string.access_available)
    false -> stringResource(R.string.access_unavailable)
    null -> stringResource(R.string.unknown)
}

@Composable
private fun TechnicalInfoDialog(
    state: UiState,
    onDismiss: () -> Unit,
) {
    val maxContentHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).dp

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.technical_details)) },
        text = {
            Column {
                val scrollState = rememberScrollState()
                var viewportHeightPx by remember { mutableIntStateOf(0) }
                Row(modifier = Modifier.heightIn(max = maxContentHeight)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .onSizeChanged { viewportHeightPx = it.height }
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TechnicalItem(
                        label = stringResource(R.string.active_method),
                        value = when (state.backend) {
                            PrivilegeBackend.ROOT -> stringResource(R.string.backend_root)
                            PrivilegeBackend.SHIZUKU -> stringResource(R.string.backend_shizuku)
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TechnicalGroup(title = stringResource(R.string.system_section)) {
                        TechnicalItem(
                            label = stringResource(R.string.android_version),
                            value = android.os.Build.VERSION.RELEASE,
                        )
                        TechnicalItem(
                            label = stringResource(R.string.sdk_level),
                            value = android.os.Build.VERSION.SDK_INT.toString(),
                        )
                        TechnicalItem(
                            label = stringResource(R.string.dark_theme_access),
                            value = accessLabel(state.forceInvertEnabled),
                        )
                        TechnicalItem(
                            label = stringResource(R.string.exclusions_access),
                            value = accessLabel(state.excludedPackages != null),
                        )
                        TechnicalItem(
                            label = stringResource(R.string.rom_compatibility),
                            value = romStatusLabel(state.compatibility),
                        )
                        Text(
                            text = stringResource(R.string.compatibility_explanation),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TechnicalGroup(title = stringResource(R.string.backend_root)) {
                        TechnicalItem(
                            label = stringResource(R.string.connection_status),
                            value = rootStatusLabel(state),
                        )
                        if (!state.rootDetail.isNullOrBlank()) {
                            TechnicalErrorBlock(detail = state.rootDetail)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TechnicalGroup(title = stringResource(R.string.backend_shizuku)) {
                        TechnicalItem(
                            label = stringResource(R.string.connection_status),
                            value = shizukuStatusLabel(state.shizukuStatus),
                        )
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
                        if (state.userServiceUid == 0 || state.shizukuServerUid == 0) {
                            Text(
                                text = stringResource(R.string.shizuku_root_backed_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    }
                    if (scrollState.maxValue > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        ScrollIndicator(
                            scrollState = scrollState,
                            viewportHeightPx = viewportHeightPx,
                        )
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
private fun TechnicalGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

/**
 * Thin scrollbar for the technical dialog. The thumb length is the visible fraction of the
 * content and its position follows the real scroll offset. It is not drawn when the
 * content fits.
 */
@Composable
private fun ScrollIndicator(
    scrollState: ScrollState,
    viewportHeightPx: Int,
) {
    if (viewportHeightPx <= 0 || scrollState.maxValue <= 0) return

    val density = LocalDensity.current
    val totalPx = viewportHeightPx + scrollState.maxValue
    val minThumbPx = with(density) { 16.dp.toPx() }
    val thumbHeightPx = (viewportHeightPx.toFloat() * viewportHeightPx / totalPx)
        .coerceAtLeast(minThumbPx)
        .coerceAtMost(viewportHeightPx.toFloat())
    val maxOffsetPx = (viewportHeightPx - thumbHeightPx).coerceAtLeast(0f)
    val offsetPx = scrollState.value.toFloat() / scrollState.maxValue * maxOffsetPx

    Box(
        modifier = Modifier
            .width(3.dp)
            .fillMaxHeight(),
    ) {
        Box(
            modifier = Modifier
                .offset(y = with(density) { offsetPx.toDp() })
                .fillMaxWidth()
                .height(with(density) { thumbHeightPx.toDp() })
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline),
        )
    }
}

@Composable
private fun TechnicalErrorBlock(detail: String) {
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
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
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
