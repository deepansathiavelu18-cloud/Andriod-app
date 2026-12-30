package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.repository.DeleteSnapshot
import com.example.ui.auth.AuthState
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.OtpVerifyScreen
import com.example.ui.auth.PhoneLoginScreen
import com.example.ui.auth.RoleSelectScreen
import com.example.ui.components.MainTab
import com.example.ui.onboarding.LanguageSelectScreen
import com.example.ui.onboarding.TutorialScreen
import com.example.ui.onboarding.UseTypeSelectScreen
import com.example.ui.scanner.BarcodeScannerScreen
import com.example.ui.scanner.ExpiryDateScannerScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.shopping.ShoppingListScreen
import com.example.ui.shopping.ShoppingListViewModel
import com.example.ui.stock.BatchFormScreen
import com.example.ui.stock.ExpiringSoonScreen
import com.example.ui.stock.ProductDetailScreen
import com.example.ui.stock.ProductFormScreen
import com.example.ui.stock.QuickAddItemScreen
import com.example.ui.stock.StockViewModel
import com.example.ui.waste.WasteReportScreen
import com.example.ui.waste.WasteReportViewModel

object FreshShelfRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING_LANGUAGE = "onboarding_language"
    const val ONBOARDING_USE_TYPE = "onboarding_use_type"
    const val TUTORIAL = "tutorial"

    const val LOGIN_PHONE = "login_phone"
    const val LOGIN_OTP = "login_otp"
    const val ROLE_SELECT = "role_select"

    const val PRODUCTS_LIST = "products_list"
    const val EXPIRING_SOON = "expiring_soon"
    const val QUICK_ADD = "quick_add"
    const val SETTINGS = "settings"
    const val BARCODE_SCANNER = "barcode_scanner"
    const val EXPIRY_SCANNER = "expiry_scanner"
    const val WASTE_REPORT = "waste_report"
    const val SHOPPING_LIST = "shopping_list"
    const val PRODUCT_NEW = "product_new"
    const val PRODUCT_EDIT = "product_edit/{productId}"
    const val PRODUCT_DETAIL = "product_detail/{productId}"
    const val BATCH_NEW = "batch_new/{productId}"
    const val BATCH_EDIT = "batch_edit/{productId}/{batchId}"

    fun productEdit(productId: String) = "product_edit/$productId"
    fun productDetail(productId: String) = "product_detail/$productId"
    fun batchNew(productId: String) = "batch_new/$productId"
    fun batchEdit(productId: String, batchId: String) = "batch_edit/$productId/$batchId"
}

@Composable
fun FreshShelfNavHost(
    authViewModel: AuthViewModel,
    stockViewModel: StockViewModel,
    wasteReportViewModel: WasteReportViewModel,
    shoppingListViewModel: ShoppingListViewModel,
    settingsViewModel: SettingsViewModel,
) {
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()
    val products by stockViewModel.products.collectAsStateWithLifecycle()
    val isStockLoading by stockViewModel.isLoading.collectAsStateWithLifecycle()
    val stockErrorMessage by stockViewModel.errorMessage.collectAsStateWithLifecycle()
    val stockSuccessMessage by stockViewModel.successMessage.collectAsStateWithLifecycle()
    val productForm by stockViewModel.productForm.collectAsStateWithLifecycle()
    val batchForm by stockViewModel.batchForm.collectAsStateWithLifecycle()
    val quickAddForm by stockViewModel.quickAddForm.collectAsStateWithLifecycle()
    val pendingUndo by stockViewModel.pendingUndo.collectAsStateWithLifecycle()
    val selectedMonth by wasteReportViewModel.selectedMonth.collectAsStateWithLifecycle()
    val wasteReport by wasteReportViewModel.report.collectAsStateWithLifecycle()
    val availableBatches by wasteReportViewModel.availableBatches.collectAsStateWithLifecycle()
    val wasteLogDialog by wasteReportViewModel.logDialog.collectAsStateWithLifecycle()
    val shoppingItems by shoppingListViewModel.items.collectAsStateWithLifecycle()
    val shoppingPendingCount by shoppingListViewModel.pendingCount.collectAsStateWithLifecycle()
    val shoppingDialog by shoppingListViewModel.dialogState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val localizedContext = LocalContext.current
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }

    // Global Undo Snackbar handler for product & batch deletes
    LaunchedEffect(pendingUndo) {
        val snapshot = pendingUndo ?: return@LaunchedEffect
        val message = when (snapshot) {
            is DeleteSnapshot.Product ->
                localizedContext.getString(R.string.deleted_item_format, snapshot.product.name)
            is DeleteSnapshot.Batch ->
                localizedContext.getString(R.string.deleted_batch_message)
        }
        val undoLabel = localizedContext.getString(R.string.undo_action)
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            stockViewModel.undoLastDelete()
        } else {
            stockViewModel.dismissUndo()
        }
    }

    // Global Success Snackbar handler for saves and recorded movements
    LaunchedEffect(stockSuccessMessage) {
        val msg = stockSuccessMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short,
        )
        stockViewModel.dismissSuccess()
    }

    val rootRoute = when (authUiState.authState) {
        AuthState.CheckingSession -> FreshShelfRoutes.SPLASH
        AuthState.Unauthenticated -> {
            if (!preferences.hasCompletedOnboarding) FreshShelfRoutes.ONBOARDING_LANGUAGE
            else FreshShelfRoutes.LOGIN_PHONE
        }
        is AuthState.AwaitingOtp -> FreshShelfRoutes.LOGIN_OTP
        is AuthState.SelectingRole -> FreshShelfRoutes.ROLE_SELECT
        is AuthState.Authenticated -> {
            if (!preferences.hasSeenTutorial) FreshShelfRoutes.TUTORIAL
            else FreshShelfRoutes.PRODUCTS_LIST
        }
    }

    LaunchedEffect(authUiState.authState) {
        val authenticated = authUiState.authState as? AuthState.Authenticated
        if (authenticated != null) {
            stockViewModel.setSessionContext(
                shop = authenticated.profile.shop,
                userId = authenticated.profile.id,
            )
            shoppingListViewModel.setShop(authenticated.profile.shop)
            wasteReportViewModel.setSessionContext(
                shop = authenticated.profile.shop,
                userId = authenticated.profile.id,
            )
        } else {
            stockViewModel.setSessionContext(shop = "", userId = "")
            shoppingListViewModel.setShop("")
            wasteReportViewModel.setSessionContext(shop = "", userId = "")
        }
    }

    // Automatically add items that are finished or below their minimum quantity
    LaunchedEffect(products) {
        shoppingListViewModel.syncWithStock(products)
    }

    LaunchedEffect(rootRoute) {
        val currentRoute = navController.currentDestination?.route
        val isOnboardingSubRoute = currentRoute == FreshShelfRoutes.ONBOARDING_LANGUAGE ||
            currentRoute == FreshShelfRoutes.ONBOARDING_USE_TYPE
        val isStockSubRoute = currentRoute == FreshShelfRoutes.BARCODE_SCANNER ||
            currentRoute == FreshShelfRoutes.EXPIRY_SCANNER ||
            currentRoute == FreshShelfRoutes.WASTE_REPORT ||
            currentRoute == FreshShelfRoutes.SHOPPING_LIST ||
            currentRoute == FreshShelfRoutes.EXPIRING_SOON ||
            currentRoute == FreshShelfRoutes.QUICK_ADD ||
            currentRoute == FreshShelfRoutes.SETTINGS ||
            currentRoute == FreshShelfRoutes.PRODUCT_NEW ||
            currentRoute == FreshShelfRoutes.PRODUCT_EDIT ||
            currentRoute == FreshShelfRoutes.PRODUCT_DETAIL ||
            currentRoute == FreshShelfRoutes.BATCH_NEW ||
            currentRoute == FreshShelfRoutes.BATCH_EDIT

        if (rootRoute == FreshShelfRoutes.LOGIN_PHONE && isOnboardingSubRoute) {
            return@LaunchedEffect
        }
        if (rootRoute == FreshShelfRoutes.ONBOARDING_LANGUAGE && isOnboardingSubRoute) {
            return@LaunchedEffect
        }
        if (rootRoute == FreshShelfRoutes.PRODUCTS_LIST && isStockSubRoute) {
            return@LaunchedEffect
        }
        if (currentRoute != rootRoute) {
            navController.navigate(rootRoute) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = FreshShelfRoutes.SPLASH,
    ) {
        composable(FreshShelfRoutes.SPLASH) {
            SessionCheckScreen()
        }

        composable(FreshShelfRoutes.ONBOARDING_LANGUAGE) {
            LanguageSelectScreen(
                selectedLanguage = preferences.language,
                onSelectLanguage = settingsViewModel::setLanguage,
                onContinue = {
                    if (preferences.hasCompletedOnboarding) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(FreshShelfRoutes.ONBOARDING_USE_TYPE)
                    }
                },
            )
        }

        composable(FreshShelfRoutes.ONBOARDING_USE_TYPE) {
            UseTypeSelectScreen(
                selectedUseType = preferences.useType,
                onSelectUseType = settingsViewModel::setUseType,
                onContinue = {
                    settingsViewModel.completeOnboarding()
                    navController.navigate(FreshShelfRoutes.LOGIN_PHONE) {
                        popUpTo(FreshShelfRoutes.ONBOARDING_LANGUAGE) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.TUTORIAL) {
            TutorialScreen(
                onFinish = {
                    settingsViewModel.completeTutorial()
                },
            )
        }

        composable(FreshShelfRoutes.LOGIN_PHONE) {
            PhoneLoginScreen(
                uiState = authUiState,
                onPhoneNumberChanged = authViewModel::onPhoneNumberChanged,
                onContinueToOtp = authViewModel::requestOtp,
                onOpenLanguageSelect = {
                    navController.navigate(FreshShelfRoutes.ONBOARDING_LANGUAGE)
                },
            )
        }

        composable(FreshShelfRoutes.LOGIN_OTP) {
            val awaiting = authUiState.authState as? AuthState.AwaitingOtp
            val homeDefaultName = stringResource(R.string.vocab_home_default_name)
            if (awaiting != null) {
                OtpVerifyScreen(
                    phoneNumber = awaiting.phoneNumber,
                    uiState = authUiState,
                    onOtpChanged = authViewModel::onOtpCodeChanged,
                    onVerifyOtp = {
                        authViewModel.verifyOtp(
                            skipRoleForHome = preferences.useType.skipsRoleSelection,
                            defaultHomeWorkspace = homeDefaultName,
                        )
                    },
                    onChangeNumber = authViewModel::changePhoneNumber,
                )
            }
        }

        composable(FreshShelfRoutes.ROLE_SELECT) {
            if (authUiState.authState is AuthState.SelectingRole) {
                RoleSelectScreen(
                    uiState = authUiState,
                    onRoleSelected = authViewModel::onRoleSelected,
                    onNameChanged = authViewModel::onDisplayNameChanged,
                    onShopChanged = authViewModel::onShopNameChanged,
                    onContinue = authViewModel::completeRoleSelection,
                    onBack = authViewModel::backToOtp,
                    useType = preferences.useType,
                )
            }
        }

        composable(FreshShelfRoutes.PRODUCTS_LIST) {
            val authenticated = authUiState.authState as? AuthState.Authenticated
            if (authenticated != null) {
                MainShellScreen(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    profile = authenticated.profile,
                    isDemoMode = authUiState.isDemoMode,
                    preferences = preferences,
                    products = products,
                    isLoading = isStockLoading,
                    errorMessage = stockErrorMessage,
                    shoppingPendingCount = shoppingPendingCount,
                    snackbarHostState = snackbarHostState,
                    onRetryLoad = stockViewModel::retryLoad,
                    onDismissError = stockViewModel::dismissError,
                    onScanBarcode = {
                        navController.navigate(FreshShelfRoutes.BARCODE_SCANNER)
                    },
                    onAddProduct = {
                        stockViewModel.startQuickAdd()
                        navController.navigate(FreshShelfRoutes.QUICK_ADD)
                    },
                    onOpenProduct = { productId ->
                        navController.navigate(FreshShelfRoutes.productDetail(productId))
                    },
                    onEditProduct = { item ->
                        stockViewModel.startEditProduct(item.product)
                        navController.navigate(FreshShelfRoutes.productEdit(item.product.id))
                    },
                    onDeleteProduct = { productId ->
                        stockViewModel.deleteProduct(productId) {}
                    },
                    onOpenWasteReport = {
                        navController.navigate(FreshShelfRoutes.WASTE_REPORT)
                    },
                    onOpenShoppingList = {
                        navController.navigate(FreshShelfRoutes.SHOPPING_LIST)
                    },
                    onSelectLanguage = settingsViewModel::setLanguage,
                    onSelectUseType = settingsViewModel::setUseType,
                    onSelectThemeMode = settingsViewModel::setThemeMode,
                    onSelectTextScaleMode = settingsViewModel::setTextScaleMode,
                    onReplayTutorial = settingsViewModel::replayTutorial,
                    onSignOut = authViewModel::signOut,
                )
            }
        }

        composable(FreshShelfRoutes.EXPIRING_SOON) {
            ExpiringSoonScreen(
                products = products,
                snackbarHostState = snackbarHostState,
                onOpenProduct = { productId ->
                    navController.navigate(FreshShelfRoutes.productDetail(productId))
                },
                onDeleteProduct = { productId ->
                    stockViewModel.deleteProduct(productId) {}
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.QUICK_ADD) {
            QuickAddItemScreen(
                useType = preferences.useType,
                formState = quickAddForm,
                onNameChanged = stockViewModel::onQuickNameChanged,
                onExpiryDateSelected = stockViewModel::onQuickExpiryChanged,
                onScanExpiryDate = {
                    stockViewModel.expiryScanTarget = StockViewModel.ExpiryScanTarget.QUICK_ADD
                    navController.navigate(FreshShelfRoutes.EXPIRY_SCANNER)
                },
                onQuantityChanged = stockViewModel::onQuickQuantityChanged,
                onStepQuantity = stockViewModel::stepQuickQuantity,
                onCategoryChanged = stockViewModel::onQuickCategoryChanged,
                onBarcodeChanged = stockViewModel::onQuickBarcodeChanged,
                onSupplierChanged = stockViewModel::onQuickSupplierChanged,
                onBatchNumberChanged = stockViewModel::onQuickBatchNumberChanged,
                onLocationChanged = stockViewModel::onQuickLocationChanged,
                onCostChanged = stockViewModel::onQuickCostChanged,
                onMinQtyChanged = stockViewModel::onQuickMinQtyChanged,
                onPhotoChanged = stockViewModel::onQuickPhotoChanged,
                onToggleMoreDetails = stockViewModel::toggleQuickMoreDetails,
                onSave = {
                    stockViewModel.saveQuickItem {
                        navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.SETTINGS) {
            SettingsScreen(
                preferences = preferences,
                onSelectLanguage = settingsViewModel::setLanguage,
                onSelectUseType = settingsViewModel::setUseType,
                onSelectThemeMode = settingsViewModel::setThemeMode,
                onSelectTextScaleMode = settingsViewModel::setTextScaleMode,
                onReplayTutorial = {
                    settingsViewModel.replayTutorial()
                },
                onSignOut = authViewModel::signOut,
                onBack = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.BARCODE_SCANNER) {
            BarcodeScannerScreen(
                onBarcodeScanned = { scannedCode ->
                    navController.popBackStack()
                    stockViewModel.lookupScannedBarcode(
                        barcode = scannedCode,
                        onExistingProduct = { existing ->
                            stockViewModel.startNewBatch(existing.id, existing.name)
                            navController.navigate(FreshShelfRoutes.batchNew(existing.id))
                        },
                        onNewBarcode = { newCode ->
                            stockViewModel.startNewProductWithBarcode(newCode)
                            navController.navigate(FreshShelfRoutes.PRODUCT_NEW)
                        },
                    )
                },
                onManualEntry = {
                    navController.popBackStack()
                    stockViewModel.startQuickAdd()
                    navController.navigate(FreshShelfRoutes.QUICK_ADD)
                },
                onClose = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.EXPIRY_SCANNER) {
            ExpiryDateScannerScreen(
                onDateConfirmed = { isoDate, isMonthEndAssumed ->
                    stockViewModel.applyScannedExpiryDate(isoDate, isMonthEndAssumed)
                    navController.popBackStack()
                },
                onManualEntry = { navController.popBackStack() },
                onClose = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.WASTE_REPORT) {
            WasteReportScreen(
                selectedMonth = selectedMonth,
                report = wasteReport,
                availableBatches = availableBatches,
                logDialogState = wasteLogDialog,
                onPreviousMonth = wasteReportViewModel::previousMonth,
                onNextMonth = wasteReportViewModel::nextMonth,
                onPrepareLogDialog = wasteReportViewModel::prepareLogDialog,
                onSelectBatch = wasteReportViewModel::onSelectBatch,
                onQuantityChanged = wasteReportViewModel::onWasteQuantityChanged,
                onConfirmRecordWaste = wasteReportViewModel::recordWaste,
                onBack = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.SHOPPING_LIST) {
            ShoppingListScreen(
                items = shoppingItems,
                dialogState = shoppingDialog,
                onStartAddItem = shoppingListViewModel::startAddItem,
                onStartEditItem = shoppingListViewModel::startEditItem,
                onDialogNameChanged = shoppingListViewModel::onDialogNameChanged,
                onDialogQuantityChanged = shoppingListViewModel::onDialogQuantityChanged,
                onStepDialogQuantity = shoppingListViewModel::stepDialogQuantity,
                onDialogNoteChanged = shoppingListViewModel::onDialogNoteChanged,
                onSaveDialogItem = shoppingListViewModel::saveDialogItem,
                onToggleChecked = shoppingListViewModel::toggleChecked,
                onDeleteItem = shoppingListViewModel::deleteItem,
                onClearChecked = shoppingListViewModel::clearChecked,
                onBack = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.PRODUCT_NEW) {
            ProductFormScreen(
                formState = productForm,
                onNameChanged = stockViewModel::onProductNameChanged,
                onBarcodeChanged = stockViewModel::onProductBarcodeChanged,
                onCategoryChanged = stockViewModel::onProductCategoryChanged,
                onSupplierChanged = stockViewModel::onProductSupplierChanged,
                onMinQtyChanged = stockViewModel::onProductMinQtyChanged,
                onPhotoChanged = stockViewModel::onProductPhotoChanged,
                onSave = {
                    stockViewModel.saveProduct { saved ->
                        navController.popBackStack()
                        navController.navigate(FreshShelfRoutes.productDetail(saved.id))
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = FreshShelfRoutes.PRODUCT_EDIT,
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId").orEmpty()
            LaunchedEffect(productId) {
                if (productForm.existingId != productId) {
                    stockViewModel.loadProductForEdit(productId)
                }
            }
            val batchCount = remember(products, productId) {
                products.find { it.product.id == productId }?.batches?.size ?: 0
            }
            ProductFormScreen(
                formState = productForm,
                batchCountForDelete = batchCount,
                onNameChanged = stockViewModel::onProductNameChanged,
                onBarcodeChanged = stockViewModel::onProductBarcodeChanged,
                onCategoryChanged = stockViewModel::onProductCategoryChanged,
                onSupplierChanged = stockViewModel::onProductSupplierChanged,
                onMinQtyChanged = stockViewModel::onProductMinQtyChanged,
                onPhotoChanged = stockViewModel::onProductPhotoChanged,
                onSave = {
                    stockViewModel.saveProduct {
                        navController.popBackStack()
                    }
                },
                onDelete = {
                    stockViewModel.deleteProduct(productId) {
                        navController.popBackStack(FreshShelfRoutes.PRODUCTS_LIST, inclusive = false)
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = FreshShelfRoutes.PRODUCT_DETAIL,
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId").orEmpty()
            val detailFlow = remember(productId) { stockViewModel.observeProductDetail(productId) }
            val productDetail by detailFlow.collectAsStateWithLifecycle()
            val movementsFlow = remember(productId) { stockViewModel.observeMovementsForProduct(productId) }
            val productMovements by movementsFlow.collectAsStateWithLifecycle()

            ProductDetailScreen(
                productWithBatches = productDetail,
                movements = productMovements,
                onRecordMovement = stockViewModel::recordMovement,
                snackbarHostState = snackbarHostState,
                onBack = { navController.popBackStack() },
                onEditProduct = {
                    productDetail?.product?.let { product ->
                        stockViewModel.startEditProduct(product)
                        navController.navigate(FreshShelfRoutes.productEdit(product.id))
                    }
                },
                onDeleteProduct = {
                    stockViewModel.deleteProduct(productId) {
                        navController.popBackStack(FreshShelfRoutes.PRODUCTS_LIST, inclusive = false)
                    }
                },
                onAddBatch = {
                    val name = productDetail?.product?.name.orEmpty()
                    stockViewModel.startNewBatch(productId, name)
                    navController.navigate(FreshShelfRoutes.batchNew(productId))
                },
                onEditBatch = { batch ->
                    navController.navigate(FreshShelfRoutes.batchEdit(productId, batch.id))
                },
                onDeleteBatch = { batchId ->
                    stockViewModel.deleteBatch(batchId)
                },
            )
        }

        composable(
            route = FreshShelfRoutes.BATCH_NEW,
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId").orEmpty()
            LaunchedEffect(productId) {
                if (batchForm.existingId != null || batchForm.productId != productId) {
                    stockViewModel.startNewBatch(productId, "")
                }
                stockViewModel.loadProductNameForNewBatch(productId)
            }
            BatchFormScreen(
                formState = batchForm,
                onBatchNumberChanged = stockViewModel::onBatchNumberChanged,
                onExpiryDateSelected = stockViewModel::onBatchExpiryChanged,
                onQuantityChanged = stockViewModel::onBatchQuantityChanged,
                onLocationChanged = stockViewModel::onBatchLocationChanged,
                onCostChanged = stockViewModel::onBatchCostChanged,
                onSave = {
                    stockViewModel.saveBatch {
                        navController.popBackStack()
                    }
                },
                onScanExpiryDate = {
                    stockViewModel.expiryScanTarget = StockViewModel.ExpiryScanTarget.BATCH_FORM
                    navController.navigate(FreshShelfRoutes.EXPIRY_SCANNER)
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = FreshShelfRoutes.BATCH_EDIT,
            arguments = listOf(
                navArgument("productId") { type = NavType.StringType },
                navArgument("batchId") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId").orEmpty()
            val batchId = backStackEntry.arguments?.getString("batchId").orEmpty()
            LaunchedEffect(productId, batchId) {
                if (batchForm.existingId != batchId) {
                    stockViewModel.loadBatchForEdit(productId, batchId)
                }
            }
            BatchFormScreen(
                formState = batchForm,
                onBatchNumberChanged = stockViewModel::onBatchNumberChanged,
                onExpiryDateSelected = stockViewModel::onBatchExpiryChanged,
                onQuantityChanged = stockViewModel::onBatchQuantityChanged,
                onLocationChanged = stockViewModel::onBatchLocationChanged,
                onCostChanged = stockViewModel::onBatchCostChanged,
                onSave = {
                    stockViewModel.saveBatch {
                        navController.popBackStack()
                    }
                },
                onScanExpiryDate = {
                    stockViewModel.expiryScanTarget = StockViewModel.ExpiryScanTarget.BATCH_FORM
                    navController.navigate(FreshShelfRoutes.EXPIRY_SCANNER)
                },
                onDelete = {
                    stockViewModel.deleteBatch(batchId) {
                        navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun SessionCheckScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = stringResource(R.string.checking_session),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
