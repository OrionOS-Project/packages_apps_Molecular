/*
 * SPDX-FileCopyrightText: 2026 The OrionOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.orion.molecular.fragments

import android.app.settings.SettingsEnums
import android.content.Context
import com.android.settings.R
import com.android.settings.dashboard.DashboardFragment

abstract class MolecularBaseFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_HOMEPAGE

    override fun getPreferenceScreenBindingKey(context: Context): String? = null
}

class ThemesFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularThemes"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_themes
}

class StatusBarFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularStatusBar"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_statusbar
}

class QuickSettingsFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularQuickSettings"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_qs
}

class LockscreenFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularLockscreen"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_lockscreen
}

class NotificationsFragment : MolecularBaseFragment() {
    override fun getLogTag(): String = "MolecularNotifications"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_notifications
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
