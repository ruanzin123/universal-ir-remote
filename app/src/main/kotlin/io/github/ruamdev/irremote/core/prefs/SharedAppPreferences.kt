package io.github.ruamdev.irremote.core.prefs

import android.content.Context
import androidx.core.content.edit
import io.github.ruamdev.irremote.core.model.AppLanguage
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.ViewMode

/**
 * Chaves SharedPreferences idênticas às do BrandPreferences antigo para garantir
 * migração transparente — nenhum usuário perde a TV configurada ao atualizar.
 *
 * Mapeamento de chaves:
 *   "last_brand"        → selectedBrand  (brand.name.lowercase() = "samsung", "lg"…)
 *   "confirmed_samsung" → isConfirmed / setConfirmed
 *   "codeset_samsung"   → getCodeSetIndex / setCodeSetIndex
 */
class SharedAppPreferences(context: Context) : AppPreferences {

    private val prefs = context.getSharedPreferences("ir_remote_prefs", Context.MODE_PRIVATE)

    override var selectedBrand: Brand?
        get() = prefs.getString("last_brand", null)
            ?.let { stored -> Brand.entries.firstOrNull { it.name.lowercase() == stored } }
        set(value) = prefs.edit { putString("last_brand", value?.name?.lowercase()) }

    override var language: AppLanguage
        get() {
            val code = prefs.getString("language", AppLanguage.PORTUGUESE.code)
            return AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.PORTUGUESE
        }
        set(value) = prefs.edit { putString("language", value.code) }

    override var touchpadSensitivity: Float
        get() = prefs.getFloat("touchpad_sensitivity", 1.5f)
        set(value) = prefs.edit { putFloat("touchpad_sensitivity", value) }

    override var lastViewMode: ViewMode
        get() {
            val name = prefs.getString("view_mode", ViewMode.DPAD.name)
            return ViewMode.entries.firstOrNull { it.name == name } ?: ViewMode.DPAD
        }
        set(value) = prefs.edit { putString("view_mode", value.name) }

    override fun getCodeSetIndex(brand: Brand): Int =
        prefs.getInt("codeset_${brand.name.lowercase()}", 0)

    override fun setCodeSetIndex(brand: Brand, index: Int) =
        prefs.edit { putInt("codeset_${brand.name.lowercase()}", index) }

    override fun isConfirmed(brand: Brand): Boolean =
        prefs.getBoolean("confirmed_${brand.name.lowercase()}", false)

    override fun setConfirmed(brand: Brand) =
        prefs.edit { putBoolean("confirmed_${brand.name.lowercase()}", true) }
}
