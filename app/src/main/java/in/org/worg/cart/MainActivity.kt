package `in`.org.worg.cart

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.org.worg.cart.data.auth.EncryptedWorgCartTokenStore
import `in`.org.worg.cart.data.local.WorgCartDatabase
import `in`.org.worg.cart.ui.screens.shared.WooCommerceMainScreen
import `in`.org.worg.cart.ui.theme.MyApplicationTheme
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WooCommerceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = WorgCartDatabase.getInstance(applicationContext)
        viewModel.initLocalDatabase(database)
        viewModel.initAuthBridge(EncryptedWorgCartTokenStore(applicationContext))

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            MyApplicationTheme(darkTheme = state.isDarkTheme) {
                WooCommerceMainScreen(viewModel = viewModel)
            }
        }
    }
}
