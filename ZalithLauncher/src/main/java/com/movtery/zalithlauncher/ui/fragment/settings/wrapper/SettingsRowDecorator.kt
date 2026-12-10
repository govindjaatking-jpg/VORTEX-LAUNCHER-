package com.movtery.zalithlauncher.ui.fragment.settings.wrapper

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import com.movtery.zalithlauncher.R

/** Adds a consistent, Mojo-style icon rail to the settings rows without changing their behavior. */
internal object SettingsRowDecorator {
    private const val DECORATED_TAG = "vortex_settings_icon"

    fun decorate(context: Context, row: View) {
        if (row !is RelativeLayout || row.findViewWithTag<View>(DECORATED_TAG) != null) return

        val idName = resourcesIdName(context, row.id)
        val iconRes = iconFor(idName)
        if (iconRes == 0) return

        val density = context.resources.displayMetrics.density
        val size = (34 * density).toInt()
        val icon = ImageView(context).apply {
            tag = DECORATED_TAG
            id = View.generateViewId()
            layoutParams = RelativeLayout.LayoutParams(size, size).apply {
                addRule(RelativeLayout.ALIGN_PARENT_START)
                addRule(RelativeLayout.CENTER_VERTICAL)
            }
            setBackgroundResource(R.drawable.vortex_nav_icon)
            setPadding((8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(iconRes)
            imageTintList = android.content.res.ColorStateList.valueOf(
                context.getColor(if ((idName.hashCode() and 1) == 0) R.color.vortex_accent else R.color.vortex_accent_secondary)
            )
        }
        row.addView(icon)

        for (index in 0 until row.childCount) {
            val child = row.getChildAt(index)
            val childName = resourcesIdName(context, child.id)
            val isText = child is TextView && (
                childName.endsWith("_title") ||
                    childName.endsWith("_summary") ||
                    childName.endsWith("_value")
                )
            val isSeekBar = child is android.widget.SeekBar
            if (!isText && !isSeekBar) continue
            val params = child.layoutParams as RelativeLayout.LayoutParams
            params.removeRule(RelativeLayout.ALIGN_PARENT_START)
            params.addRule(RelativeLayout.RIGHT_OF, icon.id)
            params.marginStart = (10 * density).toInt()
            child.layoutParams = params
        }
    }

    private fun resourcesIdName(context: Context, id: Int): String {
        if (id == View.NO_ID) return ""
        val entry = runCatching { context.resources.getResourceEntryName(id) }.getOrNull() ?: ""
        return entry.replace("_layout", "")
    }

    private fun iconFor(name: String): Int = when {
        name.contains("download", ignoreCase = true) -> R.drawable.ic_download
        name.contains("background", ignoreCase = true) -> R.drawable.ic_profile_resource_pack
        name.contains("control", ignoreCase = true) -> R.drawable.ic_menu_custom_controls
        name.contains("clean", ignoreCase = true) -> R.drawable.ic_reset
        name.contains("update", ignoreCase = true) -> R.drawable.ic_refresh
        name.contains("animation", ignoreCase = true) -> R.drawable.ic_launch_link
        name.contains("theme", ignoreCase = true) -> R.drawable.ic_about
        name.contains("notification", ignoreCase = true) -> R.drawable.ic_menu_settings
        name.contains("manifest", ignoreCase = true) -> R.drawable.ic_check
        name.contains("log", ignoreCase = true) -> R.drawable.ic_profile_logs
        name.contains("quit", ignoreCase = true) -> R.drawable.ic_close
        name.contains("renderer", ignoreCase = true) -> R.drawable.ic_setting_video
        name.contains("memory", ignoreCase = true) -> R.drawable.ic_setting_game
        name.contains("version", ignoreCase = true) -> R.drawable.ic_setting_launcher
        else -> R.drawable.ic_setting
    }
}
