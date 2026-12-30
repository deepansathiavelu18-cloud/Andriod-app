package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.TextScaleMode
import com.example.data.model.ThemeMode
import com.example.data.model.UseType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectUseType: (UseType) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectTextScaleMode: (TextScaleMode) -> Unit,
    onReplayTutorial: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Language (English & Tamil ONLY)
                SettingsCard(
                    icon = Icons.Rounded.Translate,
                    title = stringResource(R.string.settings_section_language),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectableChipButton(
                            label = stringResource(R.string.language_english_label),
                            selected = preferences.language == AppLanguage.ENGLISH,
                            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                            testTag = "settings_lang_en",
                        )
                        SelectableChipButton(
                            label = stringResource(R.string.language_tamil_label),
                            selected = preferences.language == AppLanguage.TAMIL,
                            onClick = { onSelectLanguage(AppLanguage.TAMIL) },
                            testTag = "settings_lang_ta",
                        )
                    }
                }

                // Use Type
                SettingsCard(
                    icon = Icons.Rounded.Storefront,
                    title = stringResource(R.string.settings_section_use_type),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectableChipButton(
                            label = stringResource(R.string.use_type_shop_title),
                            icon = Icons.Rounded.Storefront,
                            selected = preferences.useType == UseType.SHOP,
                            onClick = { onSelectUseType(UseType.SHOP) },
                            testTag = "settings_use_shop",
                        )
                        SelectableChipButton(
                            label = stringResource(R.string.use_type_pharmacy_title),
                            icon = Icons.Rounded.LocalPharmacy,
                            selected = preferences.useType == UseType.PHARMACY,
                            onClick = { onSelectUseType(UseType.PHARMACY) },
                            testTag = "settings_use_pharmacy",
                        )
                        SelectableChipButton(
                            label = stringResource(R.string.use_type_restaurant_title),
                            icon = Icons.Rounded.Restaurant,
                            selected = preferences.useType == UseType.RESTAURANT,
                            onClick = { onSelectUseType(UseType.RESTAURANT) },
                            testTag = "settings_use_restaurant",
                        )
                        SelectableChipButton(
                            label = stringResource(R.string.use_type_home_title),
                            icon = Icons.Rounded.Home,
                            selected = preferences.useType == UseType.HOME,
                            onClick = { onSelectUseType(UseType.HOME) },
                            testTag = "settings_use_home",
                        )
                    }
                }

                // Display & Reading
                SettingsCard(
                    icon = Icons.Rounded.FormatSize,
                    title = stringResource(R.string.settings_section_display),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.settings_theme_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SelectableChipButton(
                                label = stringResource(R.string.settings_theme_system),
                                icon = Icons.Rounded.PhoneAndroid,
                                selected = preferences.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                                testTag = "settings_theme_system",
                            )
                            SelectableChipButton(
                                label = stringResource(R.string.settings_theme_light),
                                icon = Icons.Rounded.LightMode,
                                selected = preferences.themeMode == ThemeMode.LIGHT,
                                onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                testTag = "settings_theme_light",
                            )
                            SelectableChipButton(
                                label = stringResource(R.string.settings_theme_dark),
                                icon = Icons.Rounded.DarkMode,
                                selected = preferences.themeMode == ThemeMode.DARK,
                                onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                testTag = "settings_theme_dark",
                            )
                        }

                        Text(
                            text = stringResource(R.string.settings_text_size_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SelectableChipButton(
                                label = stringResource(R.string.settings_text_normal),
                                selected = preferences.textScaleMode == TextScaleMode.NORMAL,
                                onClick = { onSelectTextScaleMode(TextScaleMode.NORMAL) },
                                testTag = "settings_text_normal",
                            )
                            SelectableChipButton(
                                label = stringResource(R.string.settings_text_large),
                                selected = preferences.textScaleMode == TextScaleMode.LARGE,
                                onClick = { onSelectTextScaleMode(TextScaleMode.LARGE) },
                                testTag = "settings_text_large",
                            )
                            SelectableChipButton(
                                label = stringResource(R.string.settings_text_extra_large),
                                selected = preferences.textScaleMode == TextScaleMode.EXTRA_LARGE,
                                onClick = { onSelectTextScaleMode(TextScaleMode.EXTRA_LARGE) },
                                testTag = "settings_text_xl",
                            )
                        }
                    }
                }

                // Help & Account
                SettingsCard(
                    icon = Icons.Rounded.HelpOutline,
                    title = stringResource(R.string.settings_section_help),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            onClick = onReplayTutorial,
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_replay_tutorial_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HelpOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_replay_tutorial),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_replay_tutorial_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "  ${stringResource(R.string.logout_button)}",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_logout_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                        ),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
            }
            content()
        }
    }
}

@Composable
private fun SelectableChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: ImageVector? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = Modifier.testTag(testTag),
    )
}
