package app.gmaaps.ui.compose.wizardDialog

import androidx.compose.runtime.Composable

@Composable
internal expect fun CarbScanner(maxCarbs: Int, onCarbsChange: (Double) -> Unit)

@Composable
internal expect fun ProductScannerAction()
