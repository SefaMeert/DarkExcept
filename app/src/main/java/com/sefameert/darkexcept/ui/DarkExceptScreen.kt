package com.sefameert.darkexcept.ui

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sefameert.darkexcept.DarkExceptViewModel
import com.sefameert.darkexcept.R
import com.sefameert.darkexcept.RootStatus
import com.sefameert.darkexcept.UiError
import com.sefameert.darkexcept.UiState
import com.sefameert.darkexcept.data.AppEntry
import com.sefameert.darkexcept.logic.CompatibilityStatus
import com.sefameert.darkexcept.logic.AppListFilter

@Composable
fun DarkExceptScreen(viewModel: DarkExceptViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    var onlyExcluded by rememberSaveable { mutableStateOf(false) }

    val apps = remember(state.apps, state.excludedPackages, query, showSystemApps, onlyExcluded) {
        AppListFilter.visible(state.apps, state.excludedPackages, query, showSystemApps, onlyExcluded)
    }
    val duplicateLabels = remember(state.apps) { AppListFilter.duplicatePackages(state.apps) }
    val excludedCount = remember(state.apps, state.excludedPackages) {
        state.apps.count { it.packageName in state.excludedPackages }
    }

    DarkExceptContent(
        state = state,
        apps = apps,
        duplicatePackages = duplicateLabels,
        excludedCount = excludedCount,
        query = query,
        showSystemApps = showSystemApps,
        onlyExcluded = onlyExcluded,
        onQueryChange = { query = it },
        onShowSystemAppsChange = { showSystemApps = it },
        onOnlyExcludedChange = { onlyExcluded = it },
        onRetry = viewModel::refreshSystem,
        onForceInvertChange = viewModel::setForceInvertEnabled,
        onAppExcludedChange = viewModel::setPackageExcluded,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DarkExceptContent(
    state: UiState,
    apps: List<AppEntry>,
    duplicatePackages: Set<String>,
    excludedCount: Int,
    query: String,
    showSystemApps: Boolean,
    onlyExcluded: Boolean,
    onQueryChange: (String) -> Unit,
    onShowSystemAppsChange: (Boolean) -> Unit,
    onOnlyExcludedChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onForceInvertChange: (Boolean) -> Unit,
    onAppExcludedChange: (String, Boolean) -> Unit,
) {
    val nightMode = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val listState = rememberLazyListState()

    // Reset a scrolled list to the search anchor when the user changes its filters,
    // without resetting the restored position on the first composition.
    val filterState = Triple(query, showSystemApps, onlyExcluded)
    var previousFilter by remember { mutableStateOf(filterState) }
    LaunchedEffect(filterState) {
        if (filterState != previousFilter) {
            previousFilter = filterState
            if (listState.firstVisibleItemIndex >= 2) listState.scrollToItem(2)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "overview") {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_header_moon),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    }
                    StatusSection(state.rootStatus, state.compatibility, onRetry)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MainControlCard(
                            checked = state.forceInvertEnabled,
                            enabled = state.canWrite,
                            busy = state.mainToggleBusy,
                            onCheckedChange = onForceInvertChange,
                        )
                        if (state.forceInvertEnabled && !nightMode) {
                            Text(
                                text = stringResource(R.string.expanded_requires_dark_theme),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        } else if (!state.forceInvertEnabled && state.canWrite) {
                            Text(
                                text = stringResource(R.string.preferences_preserved),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }

            item(key = "apps-heading") {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.apps_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        if (!state.appsLoading && state.canWrite) {
                            Text(
                                text = stringResource(R.string.excluded_count, excludedCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.apps_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            stickyHeader(key = "app-search") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    SearchAndFilter(
                        query, showSystemApps, onlyExcluded,
                        onQueryChange, onShowSystemAppsChange, onOnlyExcludedChange,
                    )
                    state.error?.let { error ->
                        Text(
                            text = stringResource(error.messageRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }

            when {
                state.appsLoading -> item { LoadingRow() }
                apps.isEmpty() -> item {
                    Text(
                        text = stringResource(R.string.no_apps_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                }

                else -> itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                    AppRow(
                        app = app,
                        excluded = app.packageName in state.excludedPackages,
                        showPackage = app.packageName in duplicatePackages,
                        first = index == 0,
                        last = index == apps.lastIndex,
                        enabled = state.canWrite,
                        pending = app.packageName in state.pendingPackages,
                        onExcludedChange = { excluded ->
                            onAppExcludedChange(app.packageName, excluded)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusSection(
    rootStatus: RootStatus,
    compatibility: CompatibilityStatus,
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val rootValue = when (rootStatus) {
        RootStatus.CHECKING -> stringResource(R.string.root_checking)
        RootStatus.GRANTED -> stringResource(R.string.root_granted)
        RootStatus.DENIED -> stringResource(R.string.root_denied)
    }
    val compatibilityValue = when (compatibility) {
        CompatibilityStatus.CHECKING -> stringResource(R.string.compat_checking)
        CompatibilityStatus.SUPPORTED -> stringResource(R.string.compat_supported)
        CompatibilityStatus.UNVERIFIED -> stringResource(R.string.compat_unverified)
        CompatibilityStatus.UNSUPPORTED -> stringResource(R.string.compat_unsupported)
    }
    val hint = when {
        rootStatus == RootStatus.DENIED -> stringResource(R.string.root_required_support)
        compatibility == CompatibilityStatus.UNVERIFIED ->
            stringResource(R.string.compat_unverified_support)
        compatibility == CompatibilityStatus.UNSUPPORTED ->
            stringResource(R.string.compat_sdk_support)
        else -> null
    }
    val canRetry = rootStatus == RootStatus.DENIED || compatibility == CompatibilityStatus.UNVERIFIED

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
    ) {
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            // Keep the status labels readable on narrow screens and at large font scales.
            val stacked = maxWidth < 260.dp || LocalDensity.current.fontScale >= 1.5f
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (stacked) {
                    StatusItem(
                        label = stringResource(R.string.root_access),
                        value = rootValue,
                        confirmed = rootStatus == RootStatus.GRANTED,
                    )
                    StatusItem(
                        label = stringResource(R.string.rom_compatibility),
                        value = compatibilityValue,
                        confirmed = compatibility == CompatibilityStatus.SUPPORTED,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        StatusItem(
                            label = stringResource(R.string.root_access),
                            value = rootValue,
                            confirmed = rootStatus == RootStatus.GRANTED,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(colors.outlineVariant.copy(alpha = 0.55f)),
                        )
                        StatusItem(
                            label = stringResource(R.string.rom_compatibility),
                            value = compatibilityValue,
                            confirmed = compatibility == CompatibilityStatus.SUPPORTED,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (hint != null) {
                    if (stacked) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        if (canRetry) {
                            TextButton(onClick = onRetry, modifier = Modifier.align(Alignment.End)) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (canRetry) {
                                TextButton(onClick = onRetry) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusItem(
    label: String,
    value: String,
    confirmed: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (confirmed) Icons.Default.Check else Icons.Default.Info,
                contentDescription = null,
                tint = if (confirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MainControlCard(
    checked: Boolean,
    enabled: Boolean,
    busy: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = checked,
                    enabled = enabled && !busy,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.expanded_dark_theme),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        when {
                            !enabled -> R.string.control_unavailable
                            busy -> R.string.control_applying
                            checked -> R.string.control_enabled
                            else -> R.string.control_disabled
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled && !busy,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.primary,
                    checkedThumbColor = colors.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun AppSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.search_apps)) },
        leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null)
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.clear_search),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@Composable
private fun SearchAndFilter(
    query: String,
    showSystemApps: Boolean,
    onlyExcluded: Boolean,
    onQueryChange: (String) -> Unit,
    onShowSystemAppsChange: (Boolean) -> Unit,
    onOnlyExcludedChange: (Boolean) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val filterActive = onlyExcluded || showSystemApps
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppSearchField(query, onQueryChange, Modifier.weight(1f))
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (filterActive) colors.primaryContainer else colors.surfaceContainerHigh),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_filter),
                    contentDescription = stringResource(
                        if (filterActive) R.string.filters_active else R.string.filters,
                    ),
                    tint = if (filterActive) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.filter_all)) },
                    leadingIcon = { RadioButton(selected = !onlyExcluded, onClick = null) },
                    onClick = { onOnlyExcludedChange(false); menuOpen = false },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.filter_excluded)) },
                    leadingIcon = { RadioButton(selected = onlyExcluded, onClick = null) },
                    onClick = { onOnlyExcludedChange(true); menuOpen = false },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.show_system_apps)) },
                    leadingIcon = { Checkbox(checked = showSystemApps, onCheckedChange = null) },
                    onClick = { onShowSystemAppsChange(!showSystemApps); menuOpen = false },
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    excluded: Boolean,
    showPackage: Boolean,
    first: Boolean,
    last: Boolean,
    enabled: Boolean,
    pending: Boolean,
    onExcludedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = if (last) 0.dp else 2.dp)
            .clip(RoundedCornerShape(
                topStart = if (first) 20.dp else 6.dp,
                topEnd = if (first) 20.dp else 6.dp,
                bottomStart = if (last) 20.dp else 6.dp,
                bottomEnd = if (last) 20.dp else 6.dp,
            ))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .heightIn(min = 60.dp)
            .toggleable(
                value = !excluded,
                enabled = enabled && !pending,
                role = Role.Switch,
                onValueChange = { checked -> onExcludedChange(!checked) },
            )
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon = app.icon, label = app.label)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (showPackage) {
                Text(
                    // Prefer breaks at package segment boundaries instead of splitting a word.
                    text = app.packageName.replace(".", ".\u200B"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (excluded) {
                Text(
                    text = stringResource(R.string.app_excluded),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = !excluded,
            onCheckedChange = null,
            enabled = enabled && !pending,
        )
    }
}

@Composable
private fun AppIcon(icon: ImageBitmap?, label: String) {
    val shape = RoundedCornerShape(12.dp)
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(shape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.loading_apps),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@StringRes
private fun UiError.messageRes(): Int = when (this) {
    UiError.ROOT_REQUIRED -> R.string.error_root_required
    UiError.NOT_COMPATIBLE -> R.string.error_not_compatible
    UiError.READ_FAILED -> R.string.error_read_failed
    UiError.WRITE_FAILED -> R.string.error_write_failed
    UiError.INVALID_PACKAGE -> R.string.error_invalid_package
    UiError.APPS_FAILED -> R.string.error_apps_failed
}
