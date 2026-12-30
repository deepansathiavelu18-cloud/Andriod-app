package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.ExpiryBucket
import com.example.data.model.TextScaleMode
import com.example.data.model.ThemeMode
import com.example.data.model.UseType
import com.example.data.model.UserProfile
import com.example.ui.alerts.AlertsScreen
import com.example.ui.components.MainTab
import com.example.ui.components.ShelfKeepBottomBar
import com.example.ui.home.HomeDashboardScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.stock.StockScreen
import com.example.util.ExpiryStatusClassifier

@Composable
fun MainShellScreen(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    profile: UserProfile,
    isDemoMode: Boolean,
    preferences: AppPreferences,
    products: List<ProductWithBatches>,
    isLoading: Boolean,
    errorMessage: String?,
    shoppingPendingCount: Int,
    snackbarHostState: SnackbarHostState,
    onRetryLoad: () -> Unit,
    onDismissError: () -> Unit,
    onScanBarcode: () -> Unit,
    onAddProduct: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onEditProduct: (ProductWithBatches) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onOpenWasteReport: () -> Unit,
    onOpenShoppingList: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectUseType: (UseType) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectTextScaleMode: (TextScaleMode) -> Unit,
    onReplayTutorial: () -> Unit,
    onSignOut: () -> Unit,
) {
    val urgentBadgeCount = remember(products) {
        val today = ExpiryStatusClassifier.todayIsoLocal()
        products.count { item ->
            val bucket = ExpiryStatusClassifier.classifyProduct(item.batches, today)?.bucket
            bucket == ExpiryBucket.EXPIRED || bucket == ExpiryBucket.EXPIRING_7_DAYS
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                ShelfKeepSnackbar(data = data)
            }
        },
        bottomBar = {
            ShelfKeepBottomBar(
                currentTab = currentTab,
                alertsBadgeCount = urgentBadgeCount,
                onSelectTab = onSelectTab,
                onScanClick = onScanBarcode,
            )
        },
    ) { innerPadding ->
        Crossfade(
            targetState = currentTab,
            animationSpec = tween(durationMillis = 200),
            label = "main_tab_crossfade",
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) { tab ->
            when (tab) {
                MainTab.HOME -> HomeDashboardScreen(
                    profile = profile,
                    isDemoMode = isDemoMode,
                    useType = preferences.useType,
                    products = products,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    shoppingPendingCount = shoppingPendingCount,
                    onRetryLoad = onRetryLoad,
                    onDismissError = onDismissError,
                    onAddProduct = onAddProduct,
                    onOpenAlerts = { onSelectTab(MainTab.ALERTS) },
                    onOpenProduct = onOpenProduct,
                    onOpenWasteReport = onOpenWasteReport,
                    onOpenShoppingList = onOpenShoppingList,
                    contentPadding = innerPadding,
                )

                MainTab.STOCK -> StockScreen(
                    useType = preferences.useType,
                    products = products,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    shoppingPendingCount = shoppingPendingCount,
                    onRetryLoad = onRetryLoad,
                    onDismissError = onDismissError,
                    onAddProduct = onAddProduct,
                    onOpenProduct = onOpenProduct,
                    onEditProduct = onEditProduct,
                    onDeleteProduct = onDeleteProduct,
                    onOpenShoppingList = onOpenShoppingList,
                    contentPadding = innerPadding,
                )

                MainTab.ALERTS -> AlertsScreen(
                    products = products,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    shoppingPendingCount = shoppingPendingCount,
                    onRetryLoad = onRetryLoad,
                    onDismissError = onDismissError,
                    onOpenProduct = onOpenProduct,
                    onDeleteProduct = onDeleteProduct,
                    onOpenWasteReport = onOpenWasteReport,
                    onOpenShoppingList = onOpenShoppingList,
                    contentPadding = innerPadding,
                )

                MainTab.PROFILE -> ProfileScreen(
                    profile = profile,
                    isDemoMode = isDemoMode,
                    preferences = preferences,
                    shoppingPendingCount = shoppingPendingCount,
                    onOpenShoppingList = onOpenShoppingList,
                    onOpenWasteReport = onOpenWasteReport,
                    onSelectLanguage = onSelectLanguage,
                    onSelectUseType = onSelectUseType,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectTextScaleMode = onSelectTextScaleMode,
                    onReplayTutorial = onReplayTutorial,
                    onSignOut = onSignOut,
                    contentPadding = innerPadding,
                )
            }
        }
    }
}

@Composable
private fun ShelfKeepSnackbar(data: SnackbarData) {
    val isUndo = data.visuals.actionLabel != null
    Snackbar(
        shape = RoundedCornerShape(14.dp),
        containerColor = if (isUndo) MaterialTheme.colorScheme.inverseSurface else MaterialTheme.colorScheme.tertiary,
        contentColor = if (isUndo) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onTertiary,
        action = data.visuals.actionLabel?.let { label ->
            {
                TextButton(onClick = { data.performAction() }) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.inversePrimary,
                    )
                }
            }
        },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isUndo) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
