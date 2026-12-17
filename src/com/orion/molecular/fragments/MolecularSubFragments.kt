/*
 * SPDX-FileCopyrightText: 2026 The OrionOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.orion.molecular.fragments

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.om.IOverlayManager
import android.content.om.OverlayInfo
import android.os.Bundle
import android.os.ServiceManager
import android.os.UserHandle
import android.provider.Settings
import androidx.preference.ListPreference
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment
import lineageos.providers.LineageSettings
import org.json.JSONObject

abstract class MolecularBaseFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_HOMEPAGE

    override fun getPreferenceScreenBindingKey(context: Context): String? = null
}

class ThemesFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularThemes"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_themes

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)
        setupThemeStyle()
        setupOverlayPicker("molecular_theme_font", OVERLAY_CATEGORY_FONT)
        setupOverlayPicker("molecular_theme_icon_shape", OVERLAY_CATEGORY_ICON_SHAPE)
    }

    private fun setupThemeStyle() {
        val stylePref = findPreference<ListPreference>("molecular_theme_style") ?: return
        val resolver = requireContext().contentResolver
        val raw = Settings.Secure.getStringForUser(
            resolver, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, UserHandle.USER_CURRENT
        )
        val json = try {
            if (raw.isNullOrEmpty()) JSONObject() else JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
        val currentStyle = json.optString(THEME_STYLE_KEY, "TONAL_SPOT")
        stylePref.value = currentStyle
        stylePref.summary = stylePref.entry ?: currentStyle
        stylePref.setOnPreferenceChangeListener { _, newValue ->
            val selected = newValue as String
            val updated = try {
                val cur = Settings.Secure.getStringForUser(
                    resolver, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, UserHandle.USER_CURRENT
                )
                if (cur.isNullOrEmpty()) JSONObject() else JSONObject(cur)
            } catch (_: Exception) {
                JSONObject()
            }
            updated.put(THEME_STYLE_KEY, selected)
            Settings.Secure.putStringForUser(
                resolver,
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES,
                updated.toString(),
                UserHandle.USER_CURRENT
            )
            val idx = stylePref.findIndexOfValue(selected)
            if (idx >= 0) stylePref.summary = stylePref.entries[idx]
            true
        }
    }

    private fun setupOverlayPicker(prefKey: String, category: String) {
        val pref = findPreference<ListPreference>(prefKey) ?: return
        val overlayManager = IOverlayManager.Stub.asInterface(
            ServiceManager.getService(Context.OVERLAY_SERVICE)
        ) ?: run {
            pref.isVisible = false
            return
        }
        val pm = requireContext().packageManager
        val userId = UserHandle.myUserId()
        val overlays = try {
            @Suppress("UNCHECKED_CAST")
            (overlayManager.getOverlayInfosForTarget("android", userId) as List<OverlayInfo>)
                .filter { it.category == category }
        } catch (_: Exception) {
            emptyList()
        }
        if (overlays.isEmpty()) {
            pref.isVisible = false
            return
        }

        val defaultLabel = getString(R.string.molecular_theme_overlay_default)
        val labeled = overlays.map { info ->
            val label = try {
                pm.getApplicationInfo(info.packageName, 0).loadLabel(pm).toString()
            } catch (_: Exception) {
                info.packageName
            }
            label to info
        }.sortedBy { it.first.lowercase() }

        val entries = ArrayList<CharSequence>(labeled.size + 1)
        val values = ArrayList<CharSequence>(labeled.size + 1)
        entries.add(defaultLabel)
        values.add(OVERLAY_DEFAULT)

        var activePkg = OVERLAY_DEFAULT
        var activeLabel: CharSequence = defaultLabel
        for ((label, info) in labeled) {
            entries.add(label)
            values.add(info.packageName)
            if (info.isEnabled) {
                activePkg = info.packageName
                activeLabel = label
            }
        }

        pref.entries = entries.toTypedArray()
        pref.entryValues = values.toTypedArray()
        pref.value = activePkg
        pref.summary = activeLabel

        pref.setOnPreferenceChangeListener { _, newValue ->
            val selectedPkg = newValue as String
            try {
                if (selectedPkg == OVERLAY_DEFAULT) {
                    for ((_, info) in labeled) {
                        if (info.isEnabled) {
                            overlayManager.setEnabled(info.packageName, false, userId)
                        }
                    }
                } else {
                    overlayManager.setEnabledExclusiveInCategory(selectedPkg, userId)
                }
                val idx = pref.findIndexOfValue(selectedPkg)
                if (idx >= 0) pref.summary = pref.entries[idx]
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    companion object {
        private const val THEME_STYLE_KEY = "android.theme.customization.theme_style"
        private const val OVERLAY_CATEGORY_FONT = "android.theme.customization.font"
        private const val OVERLAY_CATEGORY_ICON_SHAPE = "android.theme.customization.adaptive_icon_shape"
        private const val OVERLAY_DEFAULT = "default"
    }
}

class StatusBarFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularStatusBar"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_statusbar
}

class QuickSettingsFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularQuickSettings"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_qs

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)
        val resolver = requireContext().contentResolver

        val showSlider = findPreference<ListPreference>("qs_show_brightness_slider")
        val sliderPos = findPreference<ListPreference>("qs_brightness_slider_position")
        val autoBrightness = findPreference<SwitchPreferenceCompat>("qs_show_auto_brightness")

        val showValue = LineageSettings.Secure.getIntForUser(
            resolver, LineageSettings.Secure.QS_SHOW_BRIGHTNESS_SLIDER, 1, UserHandle.USER_CURRENT
        )
        showSlider?.apply {
            value = showValue.toString()
            summary = entry
            setOnPreferenceChangeListener { _, newValue ->
                val intVal = (newValue as String).toInt()
                LineageSettings.Secure.putIntForUser(
                    resolver, LineageSettings.Secure.QS_SHOW_BRIGHTNESS_SLIDER,
                    intVal, UserHandle.USER_CURRENT
                )
                val idx = findIndexOfValue(newValue)
                if (idx >= 0) summary = entries[idx]
                sliderPos?.isEnabled = intVal != 0
                autoBrightness?.isEnabled = intVal != 0
                true
            }
        }

        val posValue = LineageSettings.Secure.getIntForUser(
            resolver, LineageSettings.Secure.QS_BRIGHTNESS_SLIDER_POSITION, 0, UserHandle.USER_CURRENT
        )
        sliderPos?.apply {
            value = posValue.toString()
            summary = entry
            isEnabled = showValue != 0
            setOnPreferenceChangeListener { _, newValue ->
                val intVal = (newValue as String).toInt()
                LineageSettings.Secure.putIntForUser(
                    resolver, LineageSettings.Secure.QS_BRIGHTNESS_SLIDER_POSITION,
                    intVal, UserHandle.USER_CURRENT
                )
                val idx = findIndexOfValue(newValue)
                if (idx >= 0) summary = entries[idx]
                true
            }
        }

        val autoValue = LineageSettings.Secure.getIntForUser(
            resolver, LineageSettings.Secure.QS_SHOW_AUTO_BRIGHTNESS, 1, UserHandle.USER_CURRENT
        ) != 0
        autoBrightness?.apply {
            isChecked = autoValue
            isEnabled = showValue != 0
            setOnPreferenceChangeListener { _, newValue ->
                LineageSettings.Secure.putIntForUser(
                    resolver, LineageSettings.Secure.QS_SHOW_AUTO_BRIGHTNESS,
                    if (newValue as Boolean) 1 else 0, UserHandle.USER_CURRENT
                )
                true
            }
        }
    }
}

class LockscreenFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularLockscreen"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_lockscreen
}

class NotificationsFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularNotifications"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_notifications
}

class DynamicBarFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularDynamicBar"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_dynamic_bar
}

class ButtonsFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularButtons"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_buttons
}

class MiscFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularMisc"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_misc
}

class AboutOrionFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularAboutOrion"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_about
}
