package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.TextScaleMode
import com.example.data.model.ThemeMode
import com.example.data.model.UseType
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.auth.DemoModeBadge
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    isDemoMode: Boolean,
    preferences: AppPreferences,
    shoppingPendingCount: Int,
    onOpenShoppingList: () -> Unit,
    onOpenWasteReport: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectUseType: (UseType) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectTextScaleMode: (TextScaleMode) -> Unit,
    onReplayTutorial: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_screen_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )

            // Account & Workspace Identity Card
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_shelfkeep_fg),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = profile.name.ifBlank { profile.shop },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (profile.shop.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.profile_workspace_format, profile.shop),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        if (profile.phoneNumber.isNotBlank()) {
                            Text(
                                text = profile.phoneNumber,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            if (!preferences.useType.skipsRoleSelection) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (profile.parsedRole == UserRole.MANAGER) R.string.profile_role_manager
                                            else R.string.profile_role_staff
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (isDemoMode) {
                                DemoModeBadge(inverted = false)
                            }
                        }
                    }
                }
            }

            // Tools & Reports Card
            ProfileSectionCard(title = stringResource(R.string.profile_tools_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileToolRow(
                        icon = Icons.Outlined.ShoppingCart,
                        title = stringResource(R.string.shopping_list_title),
                        subtitle = stringResource(R.string.profile_shopping_list_desc),
                        badgeCount = shoppingPendingCount,
                        onClick = onOpenShoppingList,
                        testTag = "profile_shopping_list_button",
                    )
                    ProfileToolRow(
                        icon = Icons.Outlined.Assessment,
                        title = stringResource(R.string.waste_report_title),
                        subtitle = stringResource(R.string.profile_waste_report_desc),
                        badgeCount = 0,
                        onClick = onOpenWasteReport,
                        testTag = "profile_waste_report_button",
                    )
                }
            }

            // Language (English & Tamil ONLY)
            ProfilePreferenceCard(
                icon = Icons.Rounded.Translate,
                title = stringResource(R.string.settings_section_language),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileFilterChip(
                        label = stringResource(R.string.language_english_label),
                        selected = preferences.language == AppLanguage.ENGLISH,
                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                        testTag = "settings_lang_en",
                    )
                    ProfileFilterChip(
                        label = stringResource(R.string.language_tamil_label),
                        selected = preferences.language == AppLanguage.TAMIL,
                        onClick = { onSelectLanguage(AppLanguage.TAMIL) },
                        testTag = "settings_lang_ta",
                    )
                }
            }

            // Use Type
            ProfilePreferenceCard(
                icon = Icons.Rounded.Storefront,
                title = stringResource(R.string.settings_section_use_type),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileFilterChip(
                        label = stringResource(R.string.use_type_shop_title),
                        icon = Icons.Rounded.Storefront,
                        selected = preferences.useType == UseType.SHOP,
                        onClick = { onSelectUseType(UseType.SHOP) },
                        testTag = "settings_use_shop",
                    )
                    ProfileFilterChip(
                        label = stringResource(R.string.use_type_pharmacy_title),
                        icon = Icons.Rounded.LocalPharmacy,
                        selected = preferences.useType == UseType.PHARMACY,
                        onClick = { onSelectUseType(UseType.PHARMACY) },
                        testTag = "settings_use_pharmacy",
                    )
                    ProfileFilterChip(
                        label = stringResource(R.string.use_type_restaurant_title),
                        icon = Icons.Rounded.Restaurant,
                        selected = preferences.useType == UseType.RESTAURANT,
                        onClick = { onSelectUseType(UseType.RESTAURANT) },
                        testTag = "settings_use_restaurant",
                    )
                    ProfileFilterChip(
                        label = stringResource(R.string.use_type_home_title),
                        icon = Icons.Rounded.Home,
                        selected = preferences.useType == UseType.HOME,
                        onClick = { onSelectUseType(UseType.HOME) },
                        testTag = "settings_use_home",
                    )
                }
            }

            // Display & Reading
            ProfilePreferenceCard(
                icon = Icons.Rounded.FormatSize,
                title = stringResource(R.string.settings_section_display),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_theme_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileFilterChip(
                            label = stringResource(R.string.settings_theme_system),
                            icon = Icons.Rounded.PhoneAndroid,
                            selected = preferences.themeMode == ThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                            testTag = "settings_theme_system",
                        )
                        ProfileFilterChip(
                            label = stringResource(R.string.settings_theme_light),
                            icon = Icons.Rounded.LightMode,
                            selected = preferences.themeMode == ThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                            testTag = "settings_theme_light",
                        )
                        ProfileFilterChip(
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
                        ProfileFilterChip(
                            label = stringResource(R.string.settings_text_normal),
                            selected = preferences.textScaleMode == TextScaleMode.NORMAL,
                            onClick = { onSelectTextScaleMode(TextScaleMode.NORMAL) },
                            testTag = "settings_text_normal",
                        )
                        ProfileFilterChip(
                            label = stringResource(R.string.settings_text_large),
                            selected = preferences.textScaleMode == TextScaleMode.LARGE,
                            onClick = { onSelectTextScaleMode(TextScaleMode.LARGE) },
                            testTag = "settings_text_large",
                        )
                        ProfileFilterChip(
                            label = stringResource(R.string.settings_text_extra_large),
                            selected = preferences.textScaleMode == TextScaleMode.EXTRA_LARGE,
                            onClick = { onSelectTextScaleMode(TextScaleMode.EXTRA_LARGE) },
                            testTag = "settings_text_xl",
                        )
                    }
                }
            }

            // Help & Sign out
            ProfilePreferenceCard(
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                title = stringResource(R.string.settings_section_help),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileToolRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = stringResource(R.string.settings_replay_tutorial),
                        subtitle = stringResource(R.string.settings_replay_tutorial_desc),
                        badgeCount = 0,
                        onClick = onReplayTutorial,
                        testTag = "settings_replay_tutorial_button",
                    )

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("logout_button"),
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
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun ProfilePreferenceCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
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
private fun ProfileToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ProfileFilterChip(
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
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.testTag(testTag),
    )
}
