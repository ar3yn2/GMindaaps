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

    @Test fun readsRussianEanWithTiltAndRotation() {
        val code = "4601234567893"
        val bars = EAN13Writer().encode(code, BarcodeFormat.EAN_13, 480, 60)
        val frame = IntArray(640 * 420) {
            val x = it % 640 - 80
            val y = it / 640 - 180 - ((x - 240) * 0.36).toInt()
            if (x in 0..479 && y in 0..59 && bars[x, y]) 0 else -1
        }
        assertEquals(code, decodeProductCode(640, 420, frame))
        val rotated = IntArray(frame.size) { frame[(419 - it % 420) * 640 + it / 420] }
        assertEquals(code, decodeProductCode(420, 640, rotated))
    }

    @Test fun markingReturnsOnlyCheckedGtin() {
        val payload = "010460123456789321serial"
        assertEquals("4601234567893", markingCode(payload))
        assertNull(markingCode(payload.replace("893", "894")))
        assertNull(markingCode("https://example.com"))
        val bars = com.google.zxing.datamatrix.DataMatrixWriter().encode(payload, BarcodeFormat.DATA_MATRIX, 300, 300)
        val pixels = IntArray(400 * 400) {
            val x = it % 400 - 50
            val y = it / 400 - 50
            if (x in 0..299 && y in 0..299 && bars[x, y]) 0 else -1
        }
        assertEquals("4601234567893", decodeProductCode(400, 400, pixels))
    }

    @Test fun labelRequiresExplicitUnitsAndUnambiguousValues() {
        val label = "На 100 г продукта: белки 5 г, углеводы — 12,5 г. 420 кДж / 100 ккал"
        assertEquals(LabelValues("12.5", "100"), parseLabel(label))
        assertNull(parseLabel(label.replace("100 г", "50 г")))
        assertNull(parseLabel(label.replace("12,5", "125")))
        assertNull(parseLabel(label + " Углеводы 7 г"))
    }

    @Test fun labelDistinguishesNutritionBasisFromPackageAndServingSizes() {
        assertEquals(LabelValues("4.2", ""), parseLabel("В 100 мл напитка\nУглеводы 4,2 г"))
        assertNull(parseLabel("Масса нетто 100 г. Углеводы 12 г"))
        assertNull(parseLabel("На 100 г / на порцию 50 г. Углеводы 12 г"))
        assertNull(parseLabel("На 100 г сухого продукта / на 100 мл смеси. Углеводы 12 г"))
        assertNull(parseLabel("Углеводы 100 г"))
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
