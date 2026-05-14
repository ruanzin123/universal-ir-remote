package dev.ruam.irremote.ir

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Carrega os códigos IR de cada marca suportada a partir do diretório assets/ir_codes/.
 *
 * Os arquivos JSON são lidos uma única vez por marca e mantidos em cache de memória
 * para evitar I/O repetido durante o uso normal do controle remoto.
 *
 * @param context Contexto da aplicação (applicationContext) — evita vazamento de Activity.
 */
class IrCodeRepository(private val context: Context) {

    // Cache em memória: chave = nome da marca, valor = lista de códigos IR
    private val cache = HashMap<String, List<IrCode>>()

    /**
     * Retorna todos os códigos IR disponíveis para a marca informada.
     * O identificador de marca deve corresponder ao nome do arquivo JSON em assets/ir_codes/
     * (ex: "samsung" → assets/ir_codes/samsung.json).
     *
     * Retorna lista vazia se o arquivo não existir ou se houver erro de parsing.
     */
    fun getCodesForBrand(brand: String): List<IrCode> {
        // Retorna do cache se já foi carregado anteriormente
        cache[brand]?.let { return it }

        return try {
            // Lê o JSON do diretório assets
            val json = context.assets.open("ir_codes/$brand.json")
                .bufferedReader()
                .use { it.readText() }

            val root = JSONObject(json)
            val frequency = root.getInt("frequency")
            val codesArray: JSONArray = root.getJSONArray("codes")

            // Mapeia cada objeto JSON para uma instância de IrCode
            val codes = (0 until codesArray.length()).map { i ->
                val obj = codesArray.getJSONObject(i)
                val function = obj.getString("function")
                val patternArray = obj.getJSONArray("pattern")
                val pattern = IntArray(patternArray.length()) { j -> patternArray.getInt(j) }
                IrCode(
                    brand = brand,
                    function = function,
                    frequency = frequency,
                    pattern = pattern
                )
            }

            // Armazena no cache antes de retornar
            cache[brand] = codes
            codes
        } catch (e: Exception) {
            // Falha silenciosa: arquivo não encontrado ou JSON malformado
            emptyList()
        }
    }

    /**
     * Retorna o código IR para uma função específica.
     *
     * [setIndex] 0 → usa brand.json, 1 → usa brand_1.json, etc.
     * Isso permite que marcas com múltiplos conjuntos de códigos (ex: LG com dois
     * endereços NEC) sejam varridas durante o teste sem alterar o fluxo principal.
     */
    fun getCode(brand: String, function: String, setIndex: Int = 0): IrCode? {
        val key = if (setIndex == 0) brand else "${brand}_$setIndex"
        return getCodesForBrand(key).firstOrNull { it.function == function }
    }

    /**
     * Retorna quantos conjuntos de códigos existem para a marca.
     * Conta brand.json (set 0) + brand_1.json, brand_2.json... até não encontrar.
     */
    fun getCodeSetCount(brand: String): Int {
        val files = try {
            context.assets.list("ir_codes") ?: return 1
        } catch (e: Exception) {
            return 1
        }
        if (!files.contains("$brand.json")) return 0
        var count = 1
        while (files.contains("${brand}_$count.json")) count++
        return count
    }
}
