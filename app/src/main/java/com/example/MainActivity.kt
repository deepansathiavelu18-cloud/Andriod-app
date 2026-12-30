package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthService
import com.example.auth.DemoAuthService
import com.example.data.local.AppPreferencesStore
import com.example.data.local.SecureSessionStorage
import com.example.data.local.db.FreshShelfDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.data.repository.ShoppingListRepository
import com.example.data.repository.StockRepository
import com.example.data.repository.WasteReportRepository
import com.example.ui.auth.AuthViewModel
import com.example.ui.navigation.FreshShelfNavHost
import com.example.ui.settings.SettingsViewModel
import com.example.ui.shopping.ShoppingListViewModel
import com.example.ui.stock.StockViewModel
import com.example.ui.theme.FreshShelfTheme
import com.example.ui.waste.WasteReportViewModel
import com.example.util.ProvideAppLocaleAndScale
import com.squareup.moshi.Moshi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val moshi = Moshi.Builder().build()
        val database = FreshShelfDatabase.getInstance(applicationContext)
        val preferencesStore = AppPreferencesStore(applicationContext)
        val sessionStorage = SecureSessionStorage(
            context = applicationContext,
            moshi = moshi,
        )

        // Swap DemoAuthService for a real AuthService implementation here when production auth is ready.
        val authService: AuthService = DemoAuthService(
            sessionStorage = sessionStorage,
            userDao = database.userDao(),
        )
        val stockRepository = StockRepository(
            database = database,
            productDao = database.productDao(),
            batchDao = database.batchDao(),
            movementDao = database.movementDao(),
        )
        val wasteReportRepository = WasteReportRepository(
            database = database,
        )
        val shoppingListRepository = ShoppingListRepository(
            shoppingListDao = database.shoppingListDao(),
        )

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(preferencesStore),
            )
            val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            ProvideAppLocaleAndScale(
                language = preferences.language,
                textScaleMode = preferences.textScaleMode,
            ) {
                FreshShelfTheme(
                    darkTheme = darkTheme,
                    isTamil = preferences.language == AppLanguage.TAMIL,
                ) {
                    val authViewModel: AuthViewModel = viewModel(
                        factory = AuthViewModel.Factory(authService),
                    )
                    val stockViewModel: StockViewModel = viewModel(
                        factory = StockViewModel.Factory(stockRepository),
                    )
                    val wasteReportViewModel: WasteReportViewModel = viewModel(
                        factory = WasteReportViewModel.Factory(wasteReportRepository),
                    )
                    val shoppingListViewModel: ShoppingListViewModel = viewModel(
                        factory = ShoppingListViewModel.Factory(shoppingListRepository),
                    )
                    FreshShelfNavHost(
                        authViewModel = authViewModel,
                        stockViewModel = stockViewModel,
                        wasteReportViewModel = wasteReportViewModel,
                        shoppingListViewModel = shoppingListViewModel,
                        settingsViewModel = settingsViewModel,
                    )
                }
            }
        }
    }
}
