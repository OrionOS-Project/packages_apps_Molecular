/*
 * SPDX-FileCopyrightText: 2026 The OrionOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.orion.molecular.fragments

import android.net.Uri
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import org.json.JSONObject

class SpoofingFragment : MolecularBaseFragment() {

    private val pifPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { handleImportPif(it) }
    }

    private val keyboxPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { handleImportKeybox(it) }
    }

    private val gamePropsPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { handleImportGameProps(it) }
    }

    override fun getLogTag(): String = "MolecularSpoofing"
    override fun getPreferenceScreenResId(): Int = R.xml.molecular_spoofing

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)

        findPreference<Preference>("spoof_pif_import")?.setOnPreferenceClickListener {
            pifPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
            true
        }

        findPreference<Preference>("spoof_pif_clear")?.setOnPreferenceClickListener {
            putSecureString(Settings.Secure.SPOOF_PIF_CONFIG, "")
            Toast.makeText(requireContext(), R.string.spoof_pif_cleared, Toast.LENGTH_SHORT).show()
            updateSummaries()
            true
        }

        findPreference<Preference>("spoof_keybox_import")?.setOnPreferenceClickListener {
            keyboxPicker.launch(arrayOf("text/xml", "application/xml", "*/*"))
            true
        }

        findPreference<Preference>("spoof_keybox_clear")?.setOnPreferenceClickListener {
            putSecureString(Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX, "")
            Toast.makeText(requireContext(), R.string.spoof_keybox_cleared, Toast.LENGTH_SHORT).show()
            updateSummaries()
            true
        }

        findPreference<SwitchPreferenceCompat>("spoof_game_fps_toggle")?.setOnPreferenceChangeListener { _, newValue ->
            val enabled = newValue as Boolean
            setGamePropsEnabled(enabled)
            updateSummaries()
            true
        }

        findPreference<Preference>("spoof_gameprops_import")?.setOnPreferenceClickListener {
            gamePropsPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
            true
        }

        updateSummaries()
    }

    override fun onResume() {
        super.onResume()
        updateSummaries()
    }

    private fun handleImportPif(uri: Uri) {
        val text = readTextFromUri(uri) ?: return
        try {
            JSONObject(text)
            putSecureString(Settings.Secure.SPOOF_PIF_CONFIG, text)
            Toast.makeText(requireContext(), R.string.spoof_pif_imported, Toast.LENGTH_SHORT).show()
            updateSummaries()
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.spoof_invalid_file, Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleImportKeybox(uri: Uri) {
        val text = readTextFromUri(uri) ?: return
        if (!text.contains("<Keybox") && !text.contains("<AndroidAttestation")) {
            Toast.makeText(requireContext(), R.string.spoof_invalid_file, Toast.LENGTH_SHORT).show()
            return
        }
        putSecureString(Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX, text)
        Toast.makeText(requireContext(), R.string.spoof_keybox_imported, Toast.LENGTH_SHORT).show()
        updateSummaries()
    }

    private fun handleImportGameProps(uri: Uri) {
        val text = readTextFromUri(uri) ?: return
        try {
            val json = JSONObject(text)
            if (!json.has("games")) {
                Toast.makeText(requireContext(), R.string.spoof_invalid_file, Toast.LENGTH_SHORT).show()
                return
            }
            putSecureString(Settings.Secure.SPOOF_GAMEPROPS_CONFIG, text)
            Toast.makeText(requireContext(), R.string.spoof_gameprops_imported, Toast.LENGTH_SHORT).show()
            updateSummaries()
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.spoof_invalid_file, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setGamePropsEnabled(enabled: Boolean) {
        val current = getSecureString(Settings.Secure.SPOOF_GAMEPROPS_CONFIG)
        val json = try {
            if (current.isNullOrBlank()) JSONObject(DEFAULT_GAMEPROPS_JSON) else JSONObject(current)
        } catch (_: Exception) {
            JSONObject(DEFAULT_GAMEPROPS_JSON)
        }
        json.put("enabled", enabled)
        putSecureString(Settings.Secure.SPOOF_GAMEPROPS_CONFIG, json.toString())
    }

    private fun updateSummaries() {
        val pifRaw = getSecureString(Settings.Secure.SPOOF_PIF_CONFIG)
        val pifConfigured = !pifRaw.isNullOrBlank()
        findPreference<Preference>("spoof_pif_import")?.summary = if (pifConfigured) {
            try {
                val obj = JSONObject(pifRaw!!)
                val model = obj.optString("MODEL", "")
                if (model.isNotEmpty()) {
                    getString(R.string.spoof_pif_loaded_model, model)
                } else {
                    getString(R.string.spoof_configured)
                }
            } catch (_: Exception) {
                getString(R.string.spoof_configured)
            }
        } else {
            getString(R.string.spoof_not_configured)
        }
        findPreference<Preference>("spoof_pif_clear")?.isEnabled = pifConfigured

        val keyboxRaw = getSecureString(Settings.Secure.SPOOF_TRICKYSTORE_KEYBOX)
        val keyboxConfigured = !keyboxRaw.isNullOrBlank()
        findPreference<Preference>("spoof_keybox_import")?.summary = if (keyboxConfigured) {
            getString(R.string.spoof_configured)
        } else {
            getString(R.string.spoof_not_configured)
        }
        findPreference<Preference>("spoof_keybox_clear")?.isEnabled = keyboxConfigured

        val gameRaw = getSecureString(Settings.Secure.SPOOF_GAMEPROPS_CONFIG)
        val gameEnabled = try {
            if (gameRaw.isNullOrBlank()) false else JSONObject(gameRaw).optBoolean("enabled", false)
        } catch (_: Exception) {
            false
        }
        findPreference<SwitchPreferenceCompat>("spoof_game_fps_toggle")?.isChecked = gameEnabled
    }

    private fun readTextFromUri(uri: Uri): String? {
        return try {
            requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            }
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.spoof_invalid_file, Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun getSecureString(key: String): String? =
        Settings.Secure.getStringForUser(
            requireContext().contentResolver, key, UserHandle.USER_CURRENT
        )

    private fun putSecureString(key: String, value: String) {
        Settings.Secure.putStringForUser(
            requireContext().contentResolver, key, value, UserHandle.USER_CURRENT
        )
    }

    companion object {
        private const val DEFAULT_GAMEPROPS_JSON = """{
  "enabled": true,
  "games": {
    "com.tencent.ig": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.pubg.imobile": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.pubg.krmobile": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.rekoo.pubgm": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.vng.pubgmobile": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.activision.callofduty.shooter": {"MODEL": "2210132G", "MANUFACTURER": "Xiaomi"},
    "com.garena.game.codm": {"MODEL": "2210132G", "MANUFACTURER": "Xiaomi"},
    "com.mobile.legends": {"MODEL": "2210132G", "MANUFACTURER": "Xiaomi"},
    "com.dts.freefireth": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.dts.freefiremax": {"MODEL": "ASUS_AI2201", "MANUFACTURER": "asus"},
    "com.miHoYo.GenshinImpact": {"MODEL": "2210132G", "MANUFACTURER": "Xiaomi"},
    "com.epicgames.fortnite": {"MODEL": "2210132G", "MANUFACTURER": "Xiaomi"},
    "com.levelinfinite.sgameGlobal": {"MODEL": "2210132G", "MANUFACTURER": "Xiaomi"}
  }
}"""
    }
}
