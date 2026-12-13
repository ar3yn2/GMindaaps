package app.gmaaps.ui.compose.wizardDialog

import com.google.zxing.BarcodeFormat
import com.google.zxing.oned.EAN13Writer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ProductScanTest {

    @Test fun readsBarcodeAndRejectsBlankFrame() {
        val code = "4006381333931"
        val bars = EAN13Writer().encode(code, BarcodeFormat.EAN_13, 480, 120)
        val pixels = IntArray(480 * 120) { if (bars[it % 480, it / 480]) 0 else -1 }
        assertEquals(code, decodeProductCode(480, 120, pixels))
        assertNull(decodeProductCode(480, 120, IntArray(pixels.size)))
    }

    @Test fun usesOnlyMatchingProductAndCarbsPerHundred() {
        val body = """{"status":1,"product":{"code":"0123456789012","product_name":"Test",
            "nutriments":{"carbohydrates_100g":12.5,"energy-kcal_100g":250,"sugars_100g":6,"carbohydrates_serving":15}}}"""
        val code = "123456789012"
        assertEquals(Product("Test", "12.5", "250"), parseProduct(body, code))
        assertNull(parseProduct(body, "123456789013"))
        assertNull(parseProduct(body.replace("12.5", "101"), code))
        assertNull(parseProduct(body.replace("carbohydrates_100g", "fat_100g"), code))
        assertNull(parseProduct("""{"status":0}""", code))
    }

    @Test fun roundsOnceAndRejectsInvalidInputs() {
        assertEquals(200, portionKcal("250", "80"))
        assertNull(portionKcal("", "80"))
        assertNull(portionKcal("1001", "80"))
        assertEquals(10, portionCarbs("12,5", "80"))
        assertEquals(13, portionCarbs("25", "50.0"))
        assertEquals(1, portionCarbs("0.5", "100"))
        listOf("-1", "101", "NaN", "1e2", "", "2,3.4").forEach { assertNull(portionCarbs(it, "50")) }
        listOf("-1", "0", "Infinity", "", "3 g").forEach { assertNull(portionCarbs("25", it)) }
    }
}
