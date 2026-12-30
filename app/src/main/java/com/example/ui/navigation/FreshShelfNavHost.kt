package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.auth.AuthState
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.OtpVerifyScreen
import com.example.ui.auth.PhoneLoginScreen
import com.example.ui.auth.RoleSelectScreen
import com.example.ui.scanner.BarcodeScannerScreen
import com.example.ui.scanner.ExpiryDateScannerScreen
import com.example.ui.stock.BatchFormScreen
import com.example.ui.stock.ProductDetailScreen
import com.example.ui.stock.ProductFormScreen
import com.example.ui.stock.ProductListScreen
import com.example.ui.stock.StockViewModel
import com.example.ui.waste.WasteReportScreen
import com.example.ui.waste.WasteReportViewModel

object FreshShelfRoutes {
    const val SPLASH = "splash"
    const val LOGIN_PHONE = "login_phone"
    const val LOGIN_OTP = "login_otp"
    const val ROLE_SELECT = "role_select"

    const val PRODUCTS_LIST = "products_list"
    const val BARCODE_SCANNER = "barcode_scanner"
    const val EXPIRY_SCANNER = "expiry_scanner"
    const val WASTE_REPORT = "waste_report"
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
) {
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val products by stockViewModel.products.collectAsStateWithLifecycle()
    val productForm by stockViewModel.productForm.collectAsStateWithLifecycle()
    val batchForm by stockViewModel.batchForm.collectAsStateWithLifecycle()
    val selectedMonth by wasteReportViewModel.selectedMonth.collectAsStateWithLifecycle()
    val wasteReport by wasteReportViewModel.report.collectAsStateWithLifecycle()
    val availableBatches by wasteReportViewModel.availableBatches.collectAsStateWithLifecycle()
    val wasteLogDialog by wasteReportViewModel.logDialog.collectAsStateWithLifecycle()

    val navController = rememberNavController()

    val authRootRoute = when (authUiState.authState) {
        AuthState.CheckingSession -> FreshShelfRoutes.SPLASH
        AuthState.Unauthenticated -> FreshShelfRoutes.LOGIN_PHONE
        is AuthState.AwaitingOtp -> FreshShelfRoutes.LOGIN_OTP
        is AuthState.SelectingRole -> FreshShelfRoutes.ROLE_SELECT
        is AuthState.Authenticated -> FreshShelfRoutes.PRODUCTS_LIST
    }

    LaunchedEffect(authUiState.authState) {
        val authenticated = authUiState.authState as? AuthState.Authenticated
        if (authenticated != null) {
            stockViewModel.setShop(authenticated.profile.shop)
            wasteReportViewModel.setSessionContext(
                shop = authenticated.profile.shop,
                userId = authenticated.profile.id,
            )
        } else {
            stockViewModel.setShop("")
            wasteReportViewModel.setSessionContext(shop = "", userId = "")
        }
    }

    LaunchedEffect(authRootRoute) {
        val currentRoute = navController.currentDestination?.route
        val isStockSubRoute = currentRoute == FreshShelfRoutes.BARCODE_SCANNER ||
            currentRoute == FreshShelfRoutes.EXPIRY_SCANNER ||
            currentRoute == FreshShelfRoutes.WASTE_REPORT ||
            currentRoute == FreshShelfRoutes.PRODUCT_NEW ||
            currentRoute == FreshShelfRoutes.PRODUCT_EDIT ||
            currentRoute == FreshShelfRoutes.PRODUCT_DETAIL ||
            currentRoute == FreshShelfRoutes.BATCH_NEW ||
            currentRoute == FreshShelfRoutes.BATCH_EDIT

        if (authRootRoute == FreshShelfRoutes.PRODUCTS_LIST && isStockSubRoute) {
            return@LaunchedEffect
        }
        if (currentRoute != authRootRoute) {
            navController.navigate(authRootRoute) {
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

        composable(FreshShelfRoutes.LOGIN_PHONE) {
            PhoneLoginScreen(
                uiState = authUiState,
                onPhoneNumberChanged = authViewModel::onPhoneNumberChanged,
                onContinueToOtp = authViewModel::requestOtp,
            )
        }

        composable(FreshShelfRoutes.LOGIN_OTP) {
            val awaiting = authUiState.authState as? AuthState.AwaitingOtp
            if (awaiting != null) {
                OtpVerifyScreen(
                    phoneNumber = awaiting.phoneNumber,
                    uiState = authUiState,
                    onOtpChanged = authViewModel::onOtpCodeChanged,
                    onVerifyOtp = authViewModel::verifyOtp,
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
                )
            }
        }

        composable(FreshShelfRoutes.PRODUCTS_LIST) {
            val authenticated = authUiState.authState as? AuthState.Authenticated
            if (authenticated != null) {
                ProductListScreen(
                    profile = authenticated.profile,
                    isDemoMode = authUiState.isDemoMode,
                    products = products,
                    onScanBarcode = {
                        navController.navigate(FreshShelfRoutes.BARCODE_SCANNER)
                    },
                    onAddProduct = {
                        stockViewModel.startNewProduct()
                        navController.navigate(FreshShelfRoutes.PRODUCT_NEW)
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
                    onSignOut = authViewModel::signOut,
                )
            }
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
                    stockViewModel.startNewProduct()
                    navController.navigate(FreshShelfRoutes.PRODUCT_NEW)
                },
                onClose = { navController.popBackStack() },
            )
        }

        composable(FreshShelfRoutes.EXPIRY_SCANNER) {
            ExpiryDateScannerScreen(
                onDateConfirmed = { isoDate ->
                    stockViewModel.onBatchExpiryChanged(isoDate)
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

        composable(FreshShelfRoutes.PRODUCT_NEW) {
            ProductFormScreen(
                formState = productForm,
                onNameChanged = stockViewModel::onProductNameChanged,
                onBarcodeChanged = stockViewModel::onProductBarcodeChanged,
                onCategoryChanged = stockViewModel::onProductCategoryChanged,
                onSupplierChanged = stockViewModel::onProductSupplierChanged,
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

            ProductDetailScreen(
                productWithBatches = productDetail,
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
