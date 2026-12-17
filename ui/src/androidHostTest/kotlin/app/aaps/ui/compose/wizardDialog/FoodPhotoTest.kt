package app.gmaaps.ui.compose.wizardDialog

import app.gmaaps.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodPhotoTest {

    @Test fun weakOrUnsupportedPredictionsLeaveFieldsEmpty() {
        val scores = ByteArray(1000)
        assertNull(foodCandidate(scores))
        scores[954] = 128.toByte()
        assertNull(foodCandidate(scores))
        scores[954] = 50
        scores[12] = 200.toByte()
        assertNull(foodCandidate(scores))
    }

    @Test fun moderatePredictionsMustAgreeAcrossCrops() {
        fun prediction(index: Int) = ByteArray(1000).apply { this[index] = 90 }
        assertNull(consistentFood(listOf(prediction(954), prediction(963), prediction(1))))
        assertEquals(954, consistentFood(listOf(prediction(954), prediction(954), prediction(1))))
    }

    @Test fun fruitUsesUnsignedScoreAndEdibleWeight() {
        val index = foodCandidate(ByteArray(1000).apply { this[954] = 245.toByte() })
        val food = foodReferences.getValue(requireNotNull(index))
        assertEquals(R.string.food_banana, food.nameId)
        assertNull(portionCarbs(food.carbs, ""))
        assertEquals(27, portionCarbs(food.carbs, "120"))
        assertEquals(107, portionKcal(food.kcal, "120"))
    }

    @Test fun preparedDishUsesItsOwnRecipe() {
        val index = foodCandidate(ByteArray(1000).apply { this[963] = 215.toByte() })
        val food = foodReferences.getValue(requireNotNull(index))
        assertEquals(R.string.food_pizza, food.nameId)
        assertEquals(50, portionCarbs(food.carbs, "150"))
    }
}
