package com.carlese.dispensa.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.carlese.dispensa.app.R

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    XLSX(
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        labelRes = R.string.export_format_xlsx,
        icon = Icons.Rounded.TableChart
    ),
    CSV(
        extension = "csv",
        mimeType = "text/csv",
        labelRes = R.string.export_format_csv,
        icon = Icons.Rounded.Description
    ),
    JSON(
        extension = "json",
        mimeType = "application/json",
        labelRes = R.string.export_format_json,
        icon = Icons.Rounded.DataObject
    )
}

/**
 * Opens the system "save as" picker with the right MIME type for the chosen
 * format, then writes the prepared bytes to the selected document.
 */
@Composable
fun rememberExportFileSaver(): (ExportFormat, String, ByteArray) -> Unit {
    val context = LocalContext.current
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun complete(uri: Uri?) {
        val bytes = pendingBytes
        pendingBytes = null
        if (uri == null || bytes == null) return
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri) ?: return@runCatching
            stream.use { it.write(bytes) }
        }
    }

    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.XLSX.mimeType)
    ) { uri -> complete(uri) }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.CSV.mimeType)
    ) { uri -> complete(uri) }
    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.JSON.mimeType)
    ) { uri -> complete(uri) }

    return { format, fileName, bytes ->
        pendingBytes = bytes
        when (format) {
            ExportFormat.XLSX -> xlsxLauncher.launch(fileName)
            ExportFormat.CSV -> csvLauncher.launch(fileName)
            ExportFormat.JSON -> jsonLauncher.launch(fileName)
        }
    }
}
