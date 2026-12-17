package app.gmaaps.ui.compose.wizardDialog

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import app.gmaaps.ui.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CarbScannerTest {

    @get:Rule val compose = createComposeRule()

    @Test fun standaloneScannerShowsTotalsWithoutTransfer() {
        val context = RuntimeEnvironment.getApplication()
        compose.setContent { MaterialTheme { ProductScannerAction() } }
        compose.onNodeWithContentDescription(context.getString(R.string.product_scan)).performClick()
        compose.onNodeWithText(context.getString(R.string.product_camera)).assertExists()
        compose.onNodeWithText(context.getString(R.string.food_camera)).assertExists()
        compose.onNodeWithText(context.getString(R.string.label_camera)).assertExists()
        compose.onNodeWithText(context.getString(R.string.product_density)).performTextInput("25")
        compose.onNodeWithText(context.getString(R.string.product_energy)).performTextInput("250")
        compose.onNodeWithText(context.getString(R.string.product_portion)).performTextInput("80")
        compose.onNodeWithText(context.getString(R.string.product_carbs, 20)).assertExists()
        compose.onNodeWithText(context.getString(R.string.product_kcal, 200)).assertExists()
        compose.onNodeWithText(context.getString(R.string.product_apply, 20)).assertDoesNotExist()
    }

    @Test fun onlyConfirmedPortionReplacesCarbs() {
        val context = RuntimeEnvironment.getApplication()
        val updates = mutableListOf<Double>()
        compose.setContent {
            MaterialTheme { CarbScanner(40) { updates.add(it) } }
        }
        compose.onNodeWithText(context.getString(R.string.product_scan)).performClick()
        compose.onNodeWithText(context.getString(R.string.product_density)).performTextInput("25")
        compose.onNodeWithText(context.getString(R.string.product_energy)).performTextInput("250")
        val portion = compose.onNodeWithText(context.getString(R.string.product_portion))
        portion.performTextInput("200")
        compose.onNodeWithText(context.getString(R.string.product_apply, 50)).assertDoesNotExist()
        portion.performTextReplacement("80")
        compose.onNodeWithText(context.getString(R.string.product_kcal, 200)).assertExists()
        assertEquals(emptyList<Double>(), updates)
        compose.onNodeWithText(context.getString(R.string.product_apply, 20)).performClick()
        compose.runOnIdle { assertEquals(listOf(20.0), updates) }
    }
}
