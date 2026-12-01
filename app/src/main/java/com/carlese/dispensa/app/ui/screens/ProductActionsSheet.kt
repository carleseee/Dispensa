package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.AppearanceRepository
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.ui.components.productEmojiFor
import com.carlese.dispensa.app.ui.components.spaceIconFor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Contextual action menu shown when the user long-presses a pantry product
 * (or taps the "more" button on its card).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductActionsSheet(
    item: PantryItem,
    spaces: List<StorageSpace>,
    onEdit: () -> Unit,
    onAddToShopping: () -> Unit,
    onMoveToSpace: (String) -> Unit,
    onSetExpiryAlert: (Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showSpacePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExpiryDialog by remember { mutableStateOf(false) }
    val globalAlertDays = remember(context) {
        AppearanceRepository.getInstance(context).settings.value.expiryAlertDays
    }

    val currentSpace = spaces.firstOrNull { it.id == item.spaceId }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = productEmojiFor(item.name, item.category),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSpace?.name ?: stringResource(R.string.space_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(2.dp))

            ActionRow(
                icon = Icons.Rounded.Edit,
                label = stringResource(R.string.action_edit_product),
                onClick = {
                    onEdit()
                    onDismiss()
                }
            )
            ActionRow(
                icon = Icons.Rounded.AddShoppingCart,
                label = stringResource(R.string.action_add_to_shopping_list),
                onClick = {
                    onAddToShopping()
                    onDismiss()
                }
            )
            if (spaces.size > 1) {
                ActionRow(
                    icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                    label = stringResource(R.string.action_move_space),
                    onClick = { showSpacePicker = true }
                )
            }
            ActionRow(
                icon = Icons.Rounded.NotificationsActive,
                label = stringResource(R.string.expiry_alert_item_action),
                onClick = { showExpiryDialog = true }
            )
            ActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = stringResource(R.string.action_delete_product),
                isDestructive = true,
                onClick = { showDeleteConfirm = true }
            )
        }
    }

    if (showSpacePicker) {
        AlertDialog(
            onDismissRequest = { showSpacePicker = false },
            title = { Text(stringResource(R.string.action_move_to)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    spaces.filter { it.id != item.spaceId }.forEach { space ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onMoveToSpace(space.id)
                                    showSpacePicker = false
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = spaceIconFor(space.iconKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(space.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpacePicker = false }) { Text(stringResource(R.string.update_cancel)) }
            }
        )
    }

    if (showExpiryDialog) {
        val options = buildList {
            add(-1 to stringResource(R.string.expiry_alert_global, globalAlertDays))
            add(0 to stringResource(R.string.expiry_alert_none))
            listOf(1, 2, 3, 5, 7, 14).forEach { days ->
                add(days to stringResource(R.string.expiry_alerts_days_value, days))
            }
        }
        AlertDialog(
            onDismissRequest = { showExpiryDialog = false },
            title = { Text(stringResource(R.string.expiry_alert_custom_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    options.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSetExpiryAlert(value)
                                    showExpiryDialog = false
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.expiryAlertDays == value) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExpiryDialog = false }) {
                    Text(stringResource(R.string.update_cancel))
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_product_confirm)) },
            text = { Text(stringResource(R.string.delete_product_message, item.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.update_cancel)) }
            }
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            fontWeight = FontWeight.Medium
        )
    }
}
