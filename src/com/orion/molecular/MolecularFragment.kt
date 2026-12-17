/*
 * SPDX-FileCopyrightText: 2026 The OrionOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.orion.molecular

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.android.internal.util.UserIcons
import com.android.settings.R
import com.android.settings.Utils
import com.android.settings.core.SubSettingLauncher
import com.android.settings.dashboard.DashboardFragment
import com.android.settingslib.drawable.CircleFramedDrawable
import com.android.settingslib.widget.LayoutPreference
import com.orion.molecular.fragments.AboutOrionFragment
import com.orion.molecular.fragments.ButtonsFragment
import com.orion.molecular.fragments.LockscreenFragment
import com.orion.molecular.fragments.MiscFragment
import com.orion.molecular.fragments.NotificationsFragment
import com.orion.molecular.fragments.QuickSettingsFragment
import com.orion.molecular.fragments.StatusBarFragment
import com.orion.molecular.fragments.ThemesFragment

class MolecularFragment : DashboardFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_HOMEPAGE

    override fun getLogTag(): String = LOG_TAG

    override fun getPreferenceScreenResId(): Int = R.xml.molecular

    override fun getPreferenceScreenBindingKey(context: Context): String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setDivider(null)
        setDividerHeight(0)

        val homePref = findPreference<LayoutPreference>("molecular_homepage") ?: return

        val greetingText = homePref.findViewById<TextView>(R.id.molecular_greeting_text)
        val avatarView = homePref.findViewById<ImageView>(R.id.molecular_user_avatar)

        val userManager = requireContext().getSystemService(UserManager::class.java)
        val userInfo = if (userManager != null) {
            Utils.getExistingUser(userManager, Process.myUserHandle())
        } else {
            null
        }
        val ownerName = userInfo?.name ?: "Orion"
        greetingText?.text = getString(R.string.molecular_greeting, ownerName)

        avatarView?.let { avatar ->
            avatar.setImageDrawable(getCircularUserIcon(userManager))
            avatar.setOnClickListener {
                try {
                    startActivity(Intent("android.settings.USER_SETTINGS").apply {
                        setPackage(requireContext().packageName)
                    })
                } catch (_: Exception) {
                }
            }
        }

        bindCard(homePref, R.id.molecular_card_themes, ThemesFragment::class.java, R.string.molecular_themes_title)
        bindCard(homePref, R.id.molecular_card_statusbar, StatusBarFragment::class.java, R.string.molecular_statusbar_title)
        bindCard(homePref, R.id.molecular_card_qs, QuickSettingsFragment::class.java, R.string.molecular_qs_title)
        bindCard(homePref, R.id.molecular_card_lockscreen, LockscreenFragment::class.java, R.string.molecular_lockscreen_title)
        bindCard(homePref, R.id.molecular_card_notifications, NotificationsFragment::class.java, R.string.molecular_notifications_title)
        bindCard(homePref, R.id.molecular_card_buttons, ButtonsFragment::class.java, R.string.molecular_buttons_title)
        bindCard(homePref, R.id.molecular_card_misc, MiscFragment::class.java, R.string.molecular_misc_title)
        bindCard(homePref, R.id.molecular_card_about, AboutOrionFragment::class.java, R.string.molecular_about_title)
    }

    private fun bindCard(
        pref: LayoutPreference,
        viewId: Int,
        destination: Class<*>,
        titleRes: Int,
    ) {
        pref.findViewById<View>(viewId)?.setOnClickListener {
            SubSettingLauncher(requireContext())
                .setDestination(destination.name)
                .setTitleRes(titleRes)
                .setSourceMetricsCategory(metricsCategory)
                .launch()
        }
    }

    private fun getCircularUserIcon(userManager: UserManager?): Drawable {
        var bitmap: Bitmap? = userManager?.getUserIcon(UserHandle.myUserId())
        if (bitmap == null) {
            val fallback = ContextCompat.getDrawable(requireContext(), R.drawable.ic_molecular_about)
            if (fallback != null) {
                bitmap = UserIcons.convertToBitmap(fallback)
            }
        }
        return if (bitmap != null) {
            CircleFramedDrawable(
                bitmap,
                resources.getDimension(com.android.internal.R.dimen.user_icon_size).toInt()
            )
        } else {
            ContextCompat.getDrawable(requireContext(), R.drawable.ic_molecular_about)!!
        }
    }

    companion object {
        private const val LOG_TAG = "MolecularFragment"
    }
}
