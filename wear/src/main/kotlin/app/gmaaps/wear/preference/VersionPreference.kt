package app.gmaaps.wear.preference

import android.content.Context
import android.util.AttributeSet
import android.widget.Toast
import app.gmaaps.wear.BuildConfig
import app.gmaaps.wear.R

/**
 * Preference for displaying the app version
 */
@Suppress("unused")
class VersionPreference(context: Context, attrs: AttributeSet?) : WearListPreference(context, attrs) {

    override fun getSummaryText(context: Context): CharSequence {
        return BuildConfig.BUILDVERSION
    }

    override fun onPreferenceClick(context: Context) {
        Toast.makeText(context, context.getString(R.string.build_version_message, BuildConfig.BUILDVERSION), Toast.LENGTH_LONG).show()
    }

    init {
        entries = arrayOf<CharSequence>(BuildConfig.BUILDVERSION)
        entryValues = arrayOf<CharSequence>(BuildConfig.BUILDVERSION)
    }
}
