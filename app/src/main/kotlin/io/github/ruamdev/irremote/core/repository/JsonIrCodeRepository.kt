package io.github.ruamdev.irremote.core.repository

import android.content.res.AssetManager
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.IrCommand
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class JsonIrCodeRepository(private val assets: AssetManager) : IrCodeRepository {

    // Chave do cache: "SAMSUNG_0", "SAMSUNG_1", etc.
    private val cache = ConcurrentHashMap<String, Map<CommandKey, IrCommand>>()

    override fun getCommands(brand: Brand, setIndex: Int): Map<CommandKey, IrCommand> {
        val cacheKey = "${brand.name}_$setIndex"
        return cache.getOrPut(cacheKey) { loadFromAssets(brand, setIndex) }
    }

    override fun getCommand(brand: Brand, key: CommandKey, setIndex: Int): IrCommand? =
        getCommands(brand, setIndex)[key]

    override fun getSupportedBrands(): List<Brand> = Brand.entries.toList()

    override fun getCodeSetCount(brand: Brand): Int {
        val files = try {
            assets.list("ir_codes") ?: return 0
        } catch (e: Exception) {
            return 0
        }
        if (!files.contains(assetFileFor(brand, 0))) return 0
        var count = 1
        while (files.contains(assetFileFor(brand, count))) count++
        return count
    }

    private fun assetFileFor(brand: Brand, setIndex: Int): String {
        val base = brand.name.lowercase()
        return if (setIndex == 0) "$base.json" else "${base}_$setIndex.json"
    }

    private fun loadFromAssets(brand: Brand, setIndex: Int): Map<CommandKey, IrCommand> {
        val fileName = assetFileFor(brand, setIndex)
        val json = try {
            assets.open("ir_codes/$fileName").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            throw BrandNotFoundException(brand)
        }

        val root = JSONObject(json)
        val frequency = root.getInt("frequency")
        val codesArray = root.getJSONArray("codes")

        val result = mutableMapOf<CommandKey, IrCommand>()
        for (i in 0 until codesArray.length()) {
            val obj = codesArray.getJSONObject(i)
            val key = parseCommandKey(obj.getString("function")) ?: continue
            val patternArray = obj.getJSONArray("pattern")
            val pattern = List(patternArray.length()) { j -> patternArray.getInt(j) }
            result[key] = IrCommand(key = key, frequency = frequency, pattern = pattern)
        }
        return result
    }

    private fun parseCommandKey(function: String): CommandKey? = when (function) {
        "power"    -> CommandKey.POWER
        "vol_up"   -> CommandKey.VOL_UP
        "vol_down" -> CommandKey.VOL_DOWN
        "mute"     -> CommandKey.MUTE
        "ch_up"    -> CommandKey.CH_UP
        "ch_down"  -> CommandKey.CH_DOWN
        "ok"       -> CommandKey.OK
        "back"     -> CommandKey.BACK
        "home"     -> CommandKey.HOME
        "menu"     -> CommandKey.MENU
        "up"       -> CommandKey.NAV_UP
        "down"     -> CommandKey.NAV_DOWN
        "left"     -> CommandKey.NAV_LEFT
        "right"    -> CommandKey.NAV_RIGHT
        "input"    -> CommandKey.INPUT
        "info"     -> CommandKey.INFO
        else       -> null  // função desconhecida — ignora silenciosamente
    }
}
