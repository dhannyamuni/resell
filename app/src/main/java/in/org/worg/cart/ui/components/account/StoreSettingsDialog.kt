package `in`.org.worg.cart.ui.components.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooStoreConfig
import `in`.org.worg.cart.ui.theme.WooPurple

@Composable
fun StoreSettingsDialog(
    config: WooStoreConfig,
    onDismiss: () -> Unit,
    onSaveConfig: (WooStoreConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var storeUrl by remember { mutableStateOf(config.storeUrl) }
    var isDemoMode by remember { mutableStateOf(config.isDemoMode) }
    var urlError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.testTag("store_settings_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Store,
                    contentDescription = null,
                    tint = WooPurple,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "WorgCart Store Connection",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Status Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDemoMode) WooPurple.copy(alpha = 0.1f) else Color(0xFFE8F5E9)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDemoMode) Icons.Default.Store else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isDemoMode) WooPurple else Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isDemoMode) "Curated Demo Catalog Active" else "WorgCart BFF Endpoint Active",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isDemoMode) WooPurple else Color(0xFF2E7D32)
                            )
                            Text(
                                text = if (isDemoMode) "Offline preview products, cart & orders"
                                else "${storeUrl.removeSuffix("/")}/wp-json/worgcart/v1",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Demo Store Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Toggle off to connect via WorgCart BFF API", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = isDemoMode,
                        onCheckedChange = { isDemoMode = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = WooPurple, checkedTrackColor = WooPurple.copy(alpha = 0.3f))
                    )
                }

                if (!isDemoMode) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Store HTTPS Base URL:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = storeUrl,
                        onValueChange = {
                            storeUrl = it
                            urlError = null
                        },
                        placeholder = { Text("https://worg.org.in") },
                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = WooPurple) },
                        isError = urlError != null,
                        supportingText = urlError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("store_url_field")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = WooPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Store credentials stay strictly on the WordPress server. This app signs in using short-lived session tokens stored with Android Keystore encryption.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        isDemoMode = true
                        storeUrl = "https://worg.org.in"
                        urlError = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reset_demo_button")
                ) {
                    Text("Reset to Sample Store", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = storeUrl.trim()
                    if (!isDemoMode && !trimmed.startsWith("https://", ignoreCase = true)) {
                        urlError = "Please enter a valid https:// URL"
                        return@Button
                    }
                    onSaveConfig(
                        config.copy(
                            storeUrl = trimmed,
                            isDemoMode = isDemoMode
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_store_config_button")
            ) {
                Text("Save & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
