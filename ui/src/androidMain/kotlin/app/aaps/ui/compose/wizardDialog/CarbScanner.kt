package app.gmaaps.ui.compose.wizardDialog

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.gmaaps.ui.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal actual fun CarbScanner(maxCarbs: Int, onCarbsChange: (Double) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Button(onClick = { open = true }) {
        Icon(Icons.Default.PhotoCamera, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.product_scan))
    }
    if (open) ProductDialog(maxCarbs, { open = false }, onCarbsChange)
}

@Composable
internal actual fun ProductScannerAction() {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Default.PhotoCamera, contentDescription = stringResource(R.string.product_scan))
    }
    if (open) ProductDialog(dismiss = { open = false })
}

private enum class ScanMode { FOOD, BARCODE, LABEL }

@Composable
private fun ProductDialog(maxCarbs: Int? = null, dismiss: () -> Unit, onCarbsChange: ((Double) -> Unit)? = null) {
    val context = LocalContext.current
    var path by rememberSaveable { mutableStateOf<String?>(null) }
    var mode by rememberSaveable { mutableStateOf(ScanMode.BARCODE) }
    val foodMode = mode == ScanMode.FOOD
    var pendingMode by rememberSaveable { mutableStateOf(ScanMode.BARCODE) }
    var candidate by rememberSaveable { mutableStateOf<Int?>(null) }
    var processing by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var density by rememberSaveable { mutableStateOf("") }
    var energy by rememberSaveable { mutableStateOf("") }
    var portion by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf(R.string.product_instructions) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && path != null) {
            mode = pendingMode
            candidate = null
            processing = true
            density = ""
            energy = ""
            portion = ""
            name = ""
            code = null
        } else {
            path?.let { File(it).delete() }
            path = null
        }
    }

    LaunchedEffect(processing) {
        if (!processing) return@LaunchedEffect
        try {
            if (mode == ScanMode.LABEL) {
                val photo = File(requireNotNull(path))
                val label = withContext(Dispatchers.IO) { readLabel(context, photo) }
                photo.delete()
                path = null
                density = label?.carbs.orEmpty()
                energy = label?.kcal.orEmpty()
                message = if (label == null) R.string.label_missing else R.string.label_verify
                processing = false
                return@LaunchedEffect
            }
            if (foodMode) {
                val photo = File(requireNotNull(path))
                candidate = withContext(Dispatchers.IO) { recognizeFood(context, photo) }
                photo.delete()
                path = null
                message = if (candidate == null) R.string.food_unknown else R.string.food_verify
                processing = false
                return@LaunchedEffect
            }
            if (code == null) {
                val photo = File(requireNotNull(path))
                code = withContext(Dispatchers.IO) { readProductCode(photo) }
                photo.delete()
                path = null
            }
            val barcode = code
            if (barcode == null) {
                message = R.string.product_error
            } else {
                val product = withContext(Dispatchers.IO) { lookupProduct(barcode) }
                name = product?.name.orEmpty()
                density = product?.carbs.orEmpty()
                energy = product?.kcal.orEmpty()
                message = if (product == null) R.string.product_missing else R.string.product_verify
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            path?.let { File(it).delete() }
            path = null
            message = when {
                mode == ScanMode.LABEL -> R.string.label_missing
                foodMode -> R.string.food_error
                code == null -> R.string.product_error
                else -> R.string.product_network
            }
        }
        processing = false
    }

    fun takePhoto(scan: ScanMode) {
        try {
            pendingMode = scan
            val photo = File.createTempFile("scan-", ".jpg", context.cacheDir)
            path = photo.path
            camera.launch(FileProvider.getUriForFile(context, context.packageName + ".fileprovider", photo))
        } catch (_: Exception) {
            path?.let { File(it).delete() }
            path = null
            message = R.string.camera_error
        }
    }

    fun close() {
        path?.let { File(it).delete() }
        dismiss()
    }

    val total = portionCarbs(density, portion)
    val valid = total != null && maxCarbs != null && total in 1..maxCarbs
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(stringResource(R.string.product_title)) },
        text = {
            if (processing) CircularProgressIndicator()
            else Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                code?.let { Text("Open Food Facts · $it") }
                if (name.isNotBlank()) Text(name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(message))
                candidate?.let { index ->
                    val food = foodReferences.getValue(index)
                    val suggestedName = stringResource(food.nameId)
                    if (name.isBlank()) {
                        Button(onClick = {
                            name = suggestedName
                            density = food.carbs
                            energy = food.kcal
                            message = R.string.food_portion_hint
                        }) { Text(stringResource(R.string.food_confirm, suggestedName)) }
                        TextButton(onClick = {
                            candidate = null
                            message = R.string.food_unknown
                        }) { Text(stringResource(R.string.food_reject)) }
                    }
                }
                TextButton(enabled = path == null, onClick = { takePhoto(ScanMode.FOOD) }) {
                    Text(stringResource(R.string.food_camera))
                }
                TextButton(enabled = path == null, onClick = { takePhoto(ScanMode.BARCODE) }) {
                    Text(stringResource(R.string.product_camera))
                }
                TextButton(enabled = path == null, onClick = { takePhoto(ScanMode.LABEL) }) {
                    Text(stringResource(R.string.label_camera))
                }
                if (candidate != null && name.isBlank()) return@Column
                OutlinedTextField(
                    value = density, onValueChange = { density = it },
                    label = { Text(stringResource(if (foodMode) R.string.food_density else R.string.product_density)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
                OutlinedTextField(
                    value = energy, onValueChange = { energy = it },
                    label = { Text(stringResource(if (foodMode) R.string.food_energy else R.string.product_energy)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                    isError = energy.isNotBlank() && portionKcal(energy, "100") == null
                )
                OutlinedTextField(
                    value = portion, onValueChange = { portion = it },
                    label = { Text(stringResource(if (foodMode) R.string.food_portion else R.string.product_portion)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true
                )
                portionKcal(energy, portion)?.let { kcal ->
                    Text(stringResource(R.string.product_kcal, kcal), style = MaterialTheme.typography.titleMedium)
                }
                if (maxCarbs == null && total != null) {
                    Text(stringResource(R.string.product_carbs, total), style = MaterialTheme.typography.titleMedium)
                } else if (!valid && portion.isNotEmpty()) {
                    Text(
                        if (total == null || maxCarbs == null) stringResource(R.string.product_invalid) else stringResource(R.string.product_limit, maxCarbs),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (valid && !processing && path == null && onCarbsChange != null) {
                Button(onClick = {
                    onCarbsChange(total.toDouble())
                    dismiss()
                }) { Text(stringResource(R.string.product_apply, total)) }
            }
        },
        dismissButton = { TextButton(onClick = ::close) { Text(stringResource(android.R.string.cancel)) } }
    )
}
