package com.ezpnix.writeon.presentation.screens.settings.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.ezpnix.writeon.BuildConfig
import com.ezpnix.writeon.R
import com.ezpnix.writeon.presentation.navigation.NavRoutes
import com.ezpnix.writeon.presentation.screens.settings.SettingsScaffold
import com.ezpnix.writeon.presentation.screens.settings.model.SettingsViewModel
import com.ezpnix.writeon.presentation.screens.settings.widgets.ActionType
import com.ezpnix.writeon.presentation.screens.settings.widgets.SettingsBox

@Composable
fun ToolsScreen(navController: NavController, settingsViewModel: SettingsViewModel) {
    LaunchedEffect(Unit) { settingsViewModel.refreshNotes() }
    var showSortByDialog by remember { mutableStateOf(false) }

    if (showSortByDialog) {
        val currentSortBy = settingsViewModel.settings.value.sortBy
        AlertDialog(
            onDismissRequest = { showSortByDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.sort_by_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column {
                    val options = listOf(
                        0 to stringResource(id = R.string.sort_by_created),
                        1 to stringResource(id = R.string.sort_by_updated),
                        2 to stringResource(id = R.string.sort_by_name)
                    )
                    options.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    settingsViewModel.update(
                                        settingsViewModel.settings.value.copy(sortBy = value)
                                    )
                                    showSortByDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (currentSortBy == value),
                                onClick = {
                                    settingsViewModel.update(
                                        settingsViewModel.settings.value.copy(sortBy = value)
                                    )
                                    showSortByDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortByDialog = false }) {
                    Text(stringResource(id = R.string.cancel))
                }
            }
        )
    }

    SettingsScaffold(
        settingsViewModel = settingsViewModel,
        title = stringResource(id = R.string.tools),
        onBackNavClicked = { navController.navigateUp() }
    ) {
        LazyColumn {
            item {
                val currentSortLabel = when (settingsViewModel.settings.value.sortBy) {
                    1 -> stringResource(id = R.string.sort_by_updated)
                    2 -> stringResource(id = R.string.sort_by_name)
                    else -> stringResource(id = R.string.sort_by_created)
                }
                SettingsBox(
                    title = stringResource(id = R.string.sort_by_title),
                    description = currentSortLabel,
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    radius = shapeManager(
                        radius = settingsViewModel.settings.value.cornerRadius,
                        isFirst = true
                    ),
                    actionType = ActionType.LINK,
                    linkClicked = {
                        showSortByDialog = true
                    }
                )
                SettingsBox(
                    title = if (settingsViewModel.settings.value.sortDescending) stringResource(id = R.string.sort_descending) else stringResource(
                        id = R.string.sort_ascending
                    ),
                    description = stringResource(id = R.string.sort_description),
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    radius = shapeManager(
                        radius = settingsViewModel.settings.value.cornerRadius,
                        isLast = true
                    ),
                    actionType = ActionType.SWITCH,
                    variable = settingsViewModel.settings.value.sortDescending,
                    switchEnabled = {
                        settingsViewModel.update(
                            settingsViewModel.settings.value.copy(
                                sortDescending = it
                            )
                        )
                    }
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
            item {
                // The old Behaviour page was merged here. The four switches are one segmented
                // card instead of four separate rounded rectangles: first/middle/last corners keep
                // the block visually attached, and the 18 dp gap separates it from the tools above.
                val settings = settingsViewModel.settings.value
                SettingsBox(
                    title = stringResource(id = R.string.markdown),
                    description = stringResource(id = R.string.markdown_description),
                    icon = Icons.Rounded.Style,
                    actionType = ActionType.SWITCH,
                    radius = shapeManager(radius = settings.cornerRadius, isFirst = true),
                    variable = settings.isMarkdownEnabled,
                    switchEnabled = {
                        settingsViewModel.update(
                            settingsViewModel.settings.value.copy(isMarkdownEnabled = it)
                        )
                    }
                )
                SettingsBox(
                    title = stringResource(id = R.string.latex_rendering),
                    description = stringResource(id = R.string.latex_rendering_description),
                    icon = Icons.Rounded.Calculate,
                    actionType = ActionType.SWITCH,
                    radius = shapeManager(radius = settings.cornerRadius),
                    variable = settings.renderLatex,
                    switchEnabled = {
                        settingsViewModel.update(
                            settingsViewModel.settings.value.copy(renderLatex = it)
                        )
                    }
                )
                if (BuildConfig.FEATURE_ATTACHMENT_LIVE_RENDER) {
                    SettingsBox(
                        title = stringResource(id = R.string.live_attachment_preview),
                        description = stringResource(id = R.string.live_attachment_preview_description),
                        icon = Icons.Rounded.Image,
                        actionType = ActionType.SWITCH,
                        radius = shapeManager(radius = settings.cornerRadius),
                        variable = settings.liveAttachmentPreview,
                        switchEnabled = {
                            settingsViewModel.update(
                                settingsViewModel.settings.value.copy(liveAttachmentPreview = it)
                            )
                        }
                    )
                }
                SettingsBox(
                    title = stringResource(id = R.string.show_only_title),
                    description = stringResource(id = R.string.show_only_title_description),
                    icon = Icons.Rounded.Title,
                    actionType = ActionType.SWITCH,
                    radius = shapeManager(radius = settings.cornerRadius, isLast = true),
                    variable = settings.showOnlyTitle,
                    switchEnabled = {
                        settingsViewModel.update(
                            settingsViewModel.settings.value.copy(showOnlyTitle = it)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
            item {
                SettingsBox(
                    isBig = true,
                    title = stringResource(id = R.string.homepage),
                    icon = Icons.Rounded.Home,
                    actionType = ActionType.CUSTOM,
                    radius = shapeManager(
                        isBoth = true,
                        radius = settingsViewModel.settings.value.cornerRadius
                    ),
                    customAction = {
                        navController.popBackStack(NavRoutes.Home.route, inclusive = false)
                    }
                )
            }
        }
    }
}