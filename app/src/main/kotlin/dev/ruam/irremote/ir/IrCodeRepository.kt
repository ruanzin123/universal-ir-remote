package dev.ruam.irremote.ir

/**
 * Loads IR codes for each supported brand from the assets/ir_codes/ directory.
 *
 * Stage 0: stub implementation — returns empty list.
 * Stage 2: will parse JSON files from assets and cache results in memory.
 */
class IrCodeRepository {

    /**
     * Returns all IR codes available for the given brand.
     * Brand identifiers match the JSON filenames in assets/ir_codes/ (e.g., "lg", "samsung").
     */
    fun getCodesForBrand(brand: String): List<IrCode> = emptyList()

    /**
     * Returns the IR code for a specific function within a brand, or null if not found.
     */
    fun getCode(brand: String, function: String): IrCode? =
        getCodesForBrand(brand).firstOrNull { it.function == function }
}
