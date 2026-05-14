package dev.ruam.irremote.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists the user's last selected TV brand using [SharedPreferences].
 *
 * This is the only persistent state in the app (zero account, zero backend).
 * Key: "last_brand" → value: brand identifier string (e.g., "lg", "samsung").
 *
 * Stage 0: stub — full implementation arrives in Stage 6.
 */
class BrandPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Returns the last brand the user selected, or null on first launch. */
    fun getLastBrand(): String? = prefs.getString(KEY_LAST_BRAND, null)

    /** Persists the selected brand so the app skips the selection screen on next launch. */
    fun setLastBrand(brand: String) {
        prefs.edit().putString(KEY_LAST_BRAND, brand).apply()
    }

    /** Clears the stored brand (used by the "Change brand" setting). */
    fun clearLastBrand() {
        prefs.edit().remove(KEY_LAST_BRAND).apply()
    }

    /** Returns true if the user already confirmed this brand works (skip confirmation prompt). */
    fun isConfirmed(brand: String): Boolean =
        prefs.getBoolean("$KEY_CONFIRMED_PREFIX$brand", false)

    /** Marks the brand as confirmed — confirmation prompt will never appear again for it. */
    fun setConfirmed(brand: String) {
        prefs.edit().putBoolean("$KEY_CONFIRMED_PREFIX$brand", true).apply()
    }

    /**
     * Returns the index of the code set that worked for this brand (0 = default).
     * Used when a brand has multiple IR code variants (e.g., different LG address families).
     */
    fun getCodeSetIndex(brand: String): Int =
        prefs.getInt("$KEY_CODE_SET_PREFIX$brand", 0)

    /** Saves which code set index worked for this brand. */
    fun setCodeSetIndex(brand: String, index: Int) {
        prefs.edit().putInt("$KEY_CODE_SET_PREFIX$brand", index).apply()
    }

    companion object {
        private const val PREFS_NAME = "ir_remote_prefs"
        private const val KEY_LAST_BRAND = "last_brand"
        private const val KEY_CONFIRMED_PREFIX = "confirmed_"
        private const val KEY_CODE_SET_PREFIX = "codeset_"
    }
}
