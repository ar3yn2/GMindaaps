package app.gmaaps.wear.complications

import android.app.PendingIntent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import app.gmaaps.core.interfaces.logging.LTag
import app.gmaaps.wear.R

/**
 * COB+IOB Complication
 *
 * Shows both carbs on board (COB) and insulin on board (IOB)
 * Text: IOB value
 * Title: COB value
 *
 */
class CobIobComplication : ModernBaseComplicationProviderService() {


    override fun buildComplicationData(
        type: ComplicationType,
        data: app.gmaaps.wear.data.ComplicationData,
        complicationPendingIntent: PendingIntent
    ): ComplicationData? {
        val statusData = data.statusData

        return when (type) {
            ComplicationType.SHORT_TEXT      -> {
                val cob = statusData.cob
                val iob = statusData.iobSum + getString(R.string.insulin_unit_short)

                ShortTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(text = iob).build(),
                    contentDescription = PlainComplicationText.Builder(text = getString(R.string.desc_iob_cob, iob, cob)).build()
                )
                    .setTitle(PlainComplicationText.Builder(text = cob).build())
                    .setTapAction(complicationPendingIntent)
                    .build()
            }

            else                             -> {
                aapsLogger.warn(LTag.WEAR, "Unexpected complication type $type")
                null
            }
        }
    }

    override fun getProviderCanonicalName(): String = CobIobComplication::class.java.canonicalName!!
    override fun getComplicationAction(): ComplicationAction = ComplicationAction.WIZARD
}

