package app.gmaaps.ui.compose.wizardDialog

import android.graphics.ImageDecoder
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL

// GS1 AI 01 contains a GTIN-14. Never send serial numbers or verification data.
internal fun markingCode(payload: String): String? {
    val digits = payload.removePrefix("]d2").removePrefix("\u001d")
    if (!digits.startsWith("01") || digits.length < 16) return null
    val gtin = digits.substring(2, 16)
    if (!gtin.startsWith('0') || !gtin.all { it in '0'..'9' }) return null
    val sum = gtin.indices.sumOf { gtin[it].digitToInt() * (if (it % 2 == 0) 3 else 1) }
    return gtin.drop(1).takeIf { sum % 10 == 0 }
}

private fun luminance(pixel: Int): Byte =
    (((pixel shr 16 and 255) + (pixel shr 7 and 510) + (pixel and 255)) shr 2).toByte()

internal fun decodeProductCode(width: Int, height: Int, pixels: IntArray): String? =
    decodeFrame(width, height, ByteArray(pixels.size) { luminance(pixels[it]) })

private fun decodeFrame(width: Int, height: Int, gray: ByteArray): String? {
    val formats = listOf(BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A)
    fun read(w: Int, h: Int, data: ByteArray, matrix: Boolean = false): String? {
        val source = PlanarYUVLuminanceSource(data, w, h, 0, 0, w, h, false)
        return try {
            val result = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), mapOf(
                DecodeHintType.POSSIBLE_FORMATS to if (matrix) listOf(BarcodeFormat.DATA_MATRIX) else formats,
                DecodeHintType.TRY_HARDER to true
            ))
            if (matrix) markingCode(result.text) else result.text
        } catch (_: NotFoundException) {
            null
        }
    }

    read(width, height, gray)?.let { return it }
    // Sample scan lines across the picture instead of rotating a second full-size bitmap.
    for (slope in listOf(0.0, 0.36, -0.36, 0.84, -0.84)) {
        for (vertical in listOf(true, false)) {
            if (!vertical && slope == 0.0) continue
            val w = if (vertical) height else width
            val h = if (vertical) width else height
            val offsets = IntArray(w) { ((it - w / 2) * slope).toInt() }
            val rows = 128
            val samples = ByteArray(rows * w)
            for (row in 0 until rows) {
                val center = row * h / rows
                for (x in 0 until w) {
                    val y = center + offsets[x]
                    samples[row * w + x] = when {
                        y !in 0 until h -> -1
                        vertical -> gray[x * width + y]
                        else -> gray[y * width + x]
                    }
                }
            }
            read(w, rows, samples)?.let { return it }
        }
    }
    return read(width, height, gray, matrix = true)
}

internal fun readProductCode(photo: File): String? {
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val size = info.size
        decoder.setTargetSampleSize((maxOf(size.width, size.height) + 4095) / 4096)
    }
    val w = bitmap.width
    val h = bitmap.height
    val gray = ByteArray(w * h)
    try {
        val row = IntArray(w)
        for (y in 0 until h) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1)
            for (x in row.indices) gray[y * w + x] = luminance(row[x])
        }
    } finally {
        bitmap.recycle()
    }
    return decodeFrame(w, h, gray)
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
        product.optString("product_name_ru").ifBlank { product.optString("product_name") }.take(120),
        value.stripTrailingZeros().toPlainString(),
        kcal?.stripTrailingZeros()?.toPlainString().orEmpty()
    )
}

internal fun lookupProduct(code: String): Product? {
    val url = URL("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=code,product_name_ru,product_name,nutriments")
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
