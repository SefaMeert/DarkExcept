package com.sefameert.darkexcept.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sefameert.darkexcept.R
import com.sefameert.darkexcept.UiState
import com.sefameert.darkexcept.data.AppEntry
import com.sefameert.darkexcept.logic.AppListFilter
import com.sefameert.darkexcept.ui.components.ScreenHeader

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsScreen(
    state: UiState,
    onBack: () -> Unit,
    onRetrySystemState: () -> Unit,
    onAppExcludedChange: (String, Boolean) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    var onlyExcluded by rememberSaveable { mutableStateOf(false) }
    var showAllApps by rememberSaveable { mutableStateOf(false) }

    val exclusionKnown = state.excludedPackages != null
    val excludedPackages = state.excludedPackages ?: emptySet()
    val apps = remember(state.apps, excludedPackages, query, showSystemApps, onlyExcluded, showAllApps) {
        AppListFilter.visible(
            apps = state.apps,
            excludedPackages = excludedPackages,
            query = query,
            showSystemApps = showSystemApps,
            onlyExcluded = onlyExcluded,
            showAllApps = showAllApps,
        )
    }
    val duplicatePackages = remember(state.apps) {
        AppListFilter.duplicatePackages(state.apps)
    }

    val listState = rememberLazyListState()
    val filterState = listOf(query, showSystemApps, onlyExcluded, showAllApps)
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
            item(key = "header") {
                ScreenHeader(
                    title = stringResource(R.string.apps_title),
                    onBack = onBack,
                )
            }

            stickyHeader(key = "app-search") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    SearchAndFilter(
                        query = query,
                        showSystemApps = showSystemApps,
                        onlyExcluded = onlyExcluded,
                        showAllApps = showAllApps,
                        excludedFilterEnabled = exclusionKnown,
                        onQueryChange = { query = it },
                        onShowSystemAppsChange = { showSystemApps = it },
                        onOnlyExcludedChange = { onlyExcluded = it },
                        onShowAllAppsChange = { showAllApps = it },
                    )
                }
            }

            if (!exclusionKnown || !state.canWrite) {
                item(key = "apps-status") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Text(
                            text = if (!exclusionKnown) {
                                stringResource(R.string.apps_state_unknown)
                            } else {
                                stringResource(R.string.apps_privilege_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!exclusionKnown && state.privilegeReady) {
                            TextButton(onClick = onRetrySystemState) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }
            }

            when {
                state.appsLoading -> item(key = "loading") { LoadingRow() }
                apps.isEmpty() -> item(key = "empty") {
                    Text(
                        text = stringResource(R.string.no_apps_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                }

                else -> itemsIndexed(
                    items = apps,
                    key = { _, app -> app.packageName },
                ) { index, app ->
                    AppRow(
                        app = app,
                        excluded = app.packageName in excludedPackages,
                        exclusionKnown = exclusionKnown,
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
    showAllApps: Boolean,
    excludedFilterEnabled: Boolean,
    onQueryChange: (String) -> Unit,
    onShowSystemAppsChange: (Boolean) -> Unit,
    onOnlyExcludedChange: (Boolean) -> Unit,
    onShowAllAppsChange: (Boolean) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val filterActive = onlyExcluded || showSystemApps || showAllApps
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
                    .background(
                        if (filterActive) colors.primaryContainer else colors.surfaceContainerHigh,
                    ),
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
                    onClick = {
                        onOnlyExcludedChange(false)
                        menuOpen = false
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.filter_excluded)) },
                    leadingIcon = { RadioButton(selected = onlyExcluded, onClick = null) },
                    enabled = excludedFilterEnabled,
                    onClick = {
                        onOnlyExcludedChange(true)
                        menuOpen = false
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.show_system_apps)) },
                    leadingIcon = { Checkbox(checked = showSystemApps, onCheckedChange = null) },
                    onClick = {
                        onShowSystemAppsChange(!showSystemApps)
                        menuOpen = false
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.show_all_apps)) },
                    leadingIcon = { Checkbox(checked = showAllApps, onCheckedChange = null) },
                    onClick = {
                        onShowAllAppsChange(!showAllApps)
                        menuOpen = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    excluded: Boolean,
    exclusionKnown: Boolean,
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
            .clip(
                RoundedCornerShape(
                    topStart = if (first) 20.dp else 6.dp,
                    topEnd = if (first) 20.dp else 6.dp,
                    bottomStart = if (last) 20.dp else 6.dp,
                    bottomEnd = if (last) 20.dp else 6.dp,
                ),
            )
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .heightIn(min = 60.dp)
            .toggleable(
                value = exclusionKnown && !excluded,
                enabled = exclusionKnown && enabled && !pending,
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
                    text = app.packageName.replace(".", ".\u200B"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (exclusionKnown && excluded) {
                Text(
                    text = stringResource(R.string.app_excluded),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (exclusionKnown) {
            Switch(
                checked = !excluded,
                onCheckedChange = null,
                enabled = enabled && !pending,
            )
        } else {
            Text(
                text = stringResource(R.string.unknown),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
