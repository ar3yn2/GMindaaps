package app.gmaaps.ui.compose.wizardDialog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import app.gmaaps.ui.R
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal data class FoodReference(val nameId: Int, val carbs: String, val kcal: String)

// Zero-based indices in the bundled model's labels_without_background.txt.
// USDA FoodData Central SR Legacy, nutrients 1005 and 1008 per 100 g edible portion.
// Fruit and vegetables are raw. Each prepared dish represents one recipe only.
internal val foodReferences = mapOf(
    928 to FoodReference(R.string.food_ice_cream, "23.6", "207"), // FDC 167575
    930 to FoodReference(R.string.food_french_loaf, "51.88", "272"), // FDC 172675
    931 to FoodReference(R.string.food_bagel, "52.38", "264"), // FDC 174899
    932 to FoodReference(R.string.food_pretzel, "69.39", "338"), // FDC 169064
    933 to FoodReference(R.string.food_cheeseburger, "28.03", "308"), // FDC 170690
    935 to FoodReference(R.string.food_mashed_potato, "16.81", "113"), // FDC 168555
    936 to FoodReference(R.string.food_head_cabbage, "5.8", "25"), // FDC 169975
    937 to FoodReference(R.string.food_broccoli, "6.64", "34"), // FDC 170379
    938 to FoodReference(R.string.food_cauliflower, "4.97", "25"), // FDC 169986
    939 to FoodReference(R.string.food_zucchini, "3.11", "17"), // FDC 169291
    940 to FoodReference(R.string.food_spaghetti_squash, "6.91", "31"), // FDC 169298
    941 to FoodReference(R.string.food_acorn_squash, "10.42", "40"), // FDC 168472
    942 to FoodReference(R.string.food_butternut_squash, "11.69", "45"), // FDC 169295
    943 to FoodReference(R.string.food_cucumber, "3.63", "15"), // FDC 168409
    944 to FoodReference(R.string.food_artichoke, "10.51", "47"), // FDC 169205
    945 to FoodReference(R.string.food_bell_pepper, "6.03", "26"), // FDC 170108
    947 to FoodReference(R.string.food_mushroom, "3.26", "22"), // FDC 169251
    948 to FoodReference(R.string.food_granny_smith, "13.61", "58"), // FDC 168203
    949 to FoodReference(R.string.food_strawberry, "7.68", "32"), // FDC 167762
    950 to FoodReference(R.string.food_orange, "11.75", "47"), // FDC 169097
    951 to FoodReference(R.string.food_lemon, "9.32", "29"), // FDC 167746
    952 to FoodReference(R.string.food_fig, "19.18", "74"), // FDC 173021
    953 to FoodReference(R.string.food_pineapple, "13.12", "50"), // FDC 169124
    954 to FoodReference(R.string.food_banana, "22.84", "89"), // FDC 173944
    955 to FoodReference(R.string.food_jackfruit, "23.25", "95"), // FDC 174687
    956 to FoodReference(R.string.food_custard_apple, "25.2", "101"), // FDC 171725
    957 to FoodReference(R.string.food_pomegranate, "18.7", "83"), // FDC 169134
    963 to FoodReference(R.string.food_pizza, "33.33", "266"), // FDC 173292
    965 to FoodReference(R.string.food_burrito, "32.92", "206"), // FDC 172038
    987 to FoodReference(R.string.food_corn, "18.7", "86"), // FDC 169998
)

internal fun foodCandidate(scores: ByteArray): Int? {
    // EfficientNet Lite0 uint8 probabilities have scale 1/256. Never promote a
    // lower-ranked food if the best match is unknown or outside the table.
    val best = scores.indices.maxByOrNull { scores[it].toInt() and 255 } ?: return null
    val score = scores[best].toInt() and 255
    return best.takeIf { score > 128 && it in foodReferences }
}

// Accept a weaker suggestion only when two distinct crops independently
// rank the same supported class first. The user must still confirm it.
internal fun consistentFood(predictions: List<ByteArray>): Int? {
    val votes = predictions.mapNotNull { scores ->
        val best = scores.indices.maxByOrNull { scores[it].toInt() and 255 } ?: return@mapNotNull null
        best.takeIf { it in foodReferences && (scores[it].toInt() and 255) >= 64 }
    }
    return votes.groupingBy { it }.eachCount().filterValues { it >= 2 }.keys.singleOrNull()
}

private const val SIDE = 224

internal fun recognizeFood(context: Context, photo: File): Int? {
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(photo)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSampleSize((maxOf(info.size.width, info.size.height) + 1023) / 1024)
    }
    try {
        val model = context.resources.openRawResource(R.raw.food_efficientnet).use { stream ->
            val bytes = stream.readBytes()
            ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply {
                put(bytes)
                rewind()
            }
        }
        Interpreter(model).use { interpreter ->
            val predictions = mutableListOf<ByteArray>()
            for (percent in listOf(100, 80, 60)) {
                val size = (minOf(bitmap.width, bitmap.height) * percent / 100).coerceAtLeast(1)
                val crop = Bitmap.createBitmap(bitmap, (bitmap.width - size) / 2, (bitmap.height - size) / 2, size, size)
                val scaled = Bitmap.createScaledBitmap(crop, SIDE, SIDE, true)
                val pixels = IntArray(SIDE * SIDE)
                scaled.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)
                if (scaled !== crop) scaled.recycle()
                if (crop !== bitmap) crop.recycle()
                val input = ByteBuffer.allocateDirect(pixels.size * 3).order(ByteOrder.nativeOrder())
                for (pixel in pixels) {
                    input.put((pixel shr 16).toByte())
                    input.put((pixel shr 8).toByte())
                    input.put(pixel.toByte())
                }
                input.rewind()
                val scores = ByteArray(1000)
                interpreter.run(input, arrayOf(scores))
                if (percent == 100) foodCandidate(scores)?.let { return it }
                predictions.add(scores)
            }
            return consistentFood(predictions)
        }
    } finally {
        bitmap.recycle()
    }
}
