package com.carlese.dispensa.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.ui.components.DispensaFilterChip
import com.carlese.dispensa.app.ui.components.ExportFormat
import com.carlese.dispensa.app.ui.components.FormPopup
import com.carlese.dispensa.app.ui.components.spaceDefaultName
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import com.carlese.dispensa.app.util.InventoryExport

@Composable
fun ExportFormatSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onSelect: (ExportFormat) -> Unit
) {
    ContextActionsSheet(
        title = title,
        subtitle = subtitle,
        icon = Icons.Rounded.FileDownload,
        actions = ExportFormat.entries.map { format ->
            ContextAction(
                icon = format.icon,
                label = stringResource(format.labelRes),
                onClick = { onSelect(format) }
            )
        },
        onDismiss = onDismiss
    )
}

@Composable
fun inventoryExportHeaders(): InventoryExport.CsvHeaders = InventoryExport.CsvHeaders(
    space = stringResource(R.string.export_col_space),
    name = stringResource(R.string.export_col_name),
    brand = stringResource(R.string.export_col_brand),
    category = stringResource(R.string.export_col_category),
    quantity = stringResource(R.string.export_col_quantity),
    unit = stringResource(R.string.export_col_unit),
    packageSize = stringResource(R.string.export_col_package_size),
    minQuantity = stringResource(R.string.export_col_min_quantity),
    expirationDate = stringResource(R.string.export_col_expiration_date),
    expiryAlertDays = stringResource(R.string.export_col_expiry_alert_days),
    barcode = stringResource(R.string.export_col_barcode),
    notes = stringResource(R.string.export_col_notes)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryExportSheet(
    spaces: List<StorageSpace>,
    onDismiss: () -> Unit,
    onExport: (selectedSpaceIds: Set<String>, format: ExportFormat) -> Unit
) {
    var selectedIds by remember(spaces) { mutableStateOf(spaces.map { it.id }.toSet()) }
    var format by remember { mutableStateOf(ExportFormat.XLSX) }
    val allSelected = spaces.isNotEmpty() && selectedIds.size == spaces.size

    FormPopup(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.inventory_export_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.inventory_export_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.inventory_export_select_spaces),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = spaces.isNotEmpty()) {
                        selectedIds = if (allSelected) emptySet() else spaces.map { it.id }.toSet()
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = allSelected,
                    onCheckedChange = { checked ->
                        selectedIds = if (checked) spaces.map { it.id }.toSet() else emptySet()
                    },
                    enabled = spaces.isNotEmpty()
                )
                Text(
                    text = stringResource(R.string.shopping_select_all),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                spaces.forEach { space ->
                    val checked = space.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - space.id else selectedIds + space.id
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { value ->
                                selectedIds = if (value) selectedIds + space.id else selectedIds - space.id
                            }
                        )
                        Text(
                            text = space.name.ifBlank { spaceDefaultName(space.iconKey) },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.export_choose_format),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExportFormat.entries.forEach { option ->
                    DispensaFilterChip(
                        selected = format == option,
                        onClick = { format = option },
                        label = { Text(stringResource(option.labelRes)) },
                        leadingIcon = {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { onExport(selectedIds, format) },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalDispensaAccent.current,
                    contentColor = LocalOnDispensaAccent.current
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("inventory_export_confirm")
            ) {
                Text(stringResource(R.string.inventory_export_action))
            }
        }
    }
}
