package app.gmaaps.ui.compose.wizardDialog

import android.graphics.ImageDecoder
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL

internal fun decodeProductCode(width: Int, height: Int, pixels: IntArray): String? {
    val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, height, pixels)))
    val formats = listOf(BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A)
    return try {
        MultiFormatReader().decode(bitmap, mapOf(
            DecodeHintType.POSSIBLE_FORMATS to formats,
            DecodeHintType.TRY_HARDER to true
        )).text
    } catch (_: NotFoundException) {
        null
    }
}

internal fun readProductCode(photo: File): String? {
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val size = info.size
        decoder.setTargetSampleSize((maxOf(size.width, size.height) + 2047) / 2048)
    }
    return try {
        // ZXing's RGB source cannot rotate. Try both orientations for vertical barcodes.
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        decodeProductCode(w, h, pixels) ?: decodeProductCode(h, w, IntArray(pixels.size) { i ->
            pixels[(h - 1 - i % h) * w + i / h]
        })
    } finally {
        bitmap.recycle()
    }
}

internal data class Product(val name: String, val carbs: String, val kcal: String = "")

internal fun parseProduct(body: String, code: String): Product? {
    val response = JSONObject(body)
    if (response.optInt("status") != 1) return null
    val product = response.optJSONObject("product") ?: return null
    if (product.optString("code").trimStart('0') != code.trimStart('0')) return null
    val nutrients = product.optJSONObject("nutriments") ?: return null
    val value = nutrients.optString("carbohydrates_100g").toBigDecimalOrNull() ?: return null
    if (value !in BigDecimal.ZERO..BigDecimal(100) || value.scale() !in -6..12) return null
    val kcal = nutrients.optString("energy-kcal_100g").toBigDecimalOrNull()
        ?.takeIf { it.scale() in -6..12 && it in BigDecimal.ZERO..BigDecimal(1000) }
    return Product(
        product.optString("product_name").take(120),
        value.stripTrailingZeros().toPlainString(),
        kcal?.stripTrailingZeros()?.toPlainString().orEmpty()
    )
}

internal fun lookupProduct(code: String): Product? {
    val url = URL("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=code,product_name,nutriments")
    val connection = url.openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        connection.setRequestProperty("User-Agent", "GM-AAPS/1.0 (Android, product scanner)")
        if (connection.responseCode == 404) return null
        parseProduct(connection.inputStream.bufferedReader().use { it.readText() }, code)
    } finally {
        connection.disconnect()
    }
}

private val decimal = Regex("[0-9]{1,6}([.,][0-9]{1,12})?")

internal fun portionCarbs(perHundred: String, portion: String) = portionTotal(perHundred, portion, 100)

internal fun portionKcal(perHundred: String, portion: String) = portionTotal(perHundred, portion, 1000)

private fun portionTotal(perHundred: String, portion: String, maximum: Int): Int? {
    if (!decimal.matches(perHundred) || !decimal.matches(portion)) return null
    val density = perHundred.replace(',', '.').toBigDecimal()
    val amount = portion.replace(',', '.').toBigDecimal()
    if (density > BigDecimal(maximum) || amount.signum() <= 0) return null
    return (density * amount).movePointLeft(2).setScale(0, RoundingMode.HALF_UP).toInt()
}
