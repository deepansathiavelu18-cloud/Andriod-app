package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthService
import com.example.auth.DemoAuthService
import com.example.data.local.SecureSessionStorage
import com.example.data.local.db.FreshShelfDatabase
import com.example.data.repository.StockRepository
import com.example.data.repository.WasteReportRepository
import com.example.ui.auth.AuthViewModel
import com.example.ui.navigation.FreshShelfNavHost
import com.example.ui.stock.StockViewModel
import com.example.ui.theme.FreshShelfTheme
import com.example.ui.waste.WasteReportViewModel
import com.squareup.moshi.Moshi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val moshi = Moshi.Builder().build()
        val database = FreshShelfDatabase.getInstance(applicationContext)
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
            productDao = database.productDao(),
            batchDao = database.batchDao(),
        )
        val wasteReportRepository = WasteReportRepository(
            database = database,
        )

        setContent {
            FreshShelfTheme {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(authService),
                )
                val stockViewModel: StockViewModel = viewModel(
                    factory = StockViewModel.Factory(stockRepository),
                )
                val wasteReportViewModel: WasteReportViewModel = viewModel(
                    factory = WasteReportViewModel.Factory(wasteReportRepository),
                )
                FreshShelfNavHost(
                    authViewModel = authViewModel,
                    stockViewModel = stockViewModel,
                    wasteReportViewModel = wasteReportViewModel,
                )
            }
        }
    }
}
