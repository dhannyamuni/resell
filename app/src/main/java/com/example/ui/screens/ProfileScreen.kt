package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.viewmodel.WooCommerceUiState
import com.example.ui.viewmodel.WooCommerceViewModel

/**
 * ProfileScreen acts as the main Account / Profile tab destination,
 * delegating to the unified role-gated UserProfileScreen component.
 */
@Composable
fun ProfileScreen(
    state: WooCommerceUiState,
    viewModel: WooCommerceViewModel,
    modifier: Modifier = Modifier
) {
    UserProfileScreen(
        state = state,
        viewModel = viewModel,
        modifier = modifier
    )
}
