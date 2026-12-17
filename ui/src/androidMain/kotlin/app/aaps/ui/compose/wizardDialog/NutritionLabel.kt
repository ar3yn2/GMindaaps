package app.gmaaps.ui.compose.wizardDialog

import android.content.Context
import android.graphics.ImageDecoder
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

private val hundred = Regex("""(?<![\p{L}\d])(?:на|в)\s+100\s*(?:г(?:рамм(?:ов|ах)?)?|мл)(?![\p{L}\d])""", RegexOption.IGNORE_CASE)
private val serving = Regex("""(?<!\p{L})порци[а-яё]*""", RegexOption.IGNORE_CASE)
private val carbsLine = Regex(
    """(?<!\p{L})углеводы\s*(?:[,\(]\s*г\s*\)?)?\s*[:—–-]?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*г(?![\p{L}\d])""",
    RegexOption.IGNORE_CASE
)
private val kcalLine = Regex("""(?<![\d.,])(\d{1,4}(?:[.,]\d{1,2})?)\s*ккал(?![\p{L}\d])""", RegexOption.IGNORE_CASE)

internal data class LabelValues(val carbs: String, val kcal: String)

internal fun parseLabel(text: String): LabelValues? {
    if (hundred.findAll(text).singleOrNull() == null || serving.containsMatchIn(text)) return null
    fun value(pattern: Regex, maximum: Int) = pattern.findAll(text)
        .map { it.groupValues[1].replace(',', '.') }.distinct().singleOrNull()
        ?.takeIf { it.toBigDecimal() <= maximum.toBigDecimal() }
    return LabelValues(value(carbsLine, 100) ?: return null, value(kcalLine, 1000).orEmpty())
}

@Synchronized
private fun languageDirectory(context: Context): File {
    val root = File(context.cacheDir, "label-ocr")
    val data = File(root, "tessdata/rus.traineddata")
    if (!data.isFile) {
        data.parentFile!!.mkdirs()
        val tmp = File(root, "rus.tmp")
        context.assets.open("rus.traineddata").use { input -> tmp.outputStream().use { input.copyTo(it) } }
        check(tmp.renameTo(data))
    }
    return root
}

internal fun readLabel(context: Context, photo: File): LabelValues? {
    val api = TessBaseAPI()
    try {
        check(api.init(languageDirectory(context).absolutePath, "rus"))
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize((maxOf(info.size.width, info.size.height) / 1600).coerceAtLeast(1))
        }
        try {
            api.setImage(bitmap)
            api.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
            return parseLabel(api.getUTF8Text().orEmpty())
        } finally {
            bitmap.recycle()
        }
    } finally {
        api.recycle()
    }
}
