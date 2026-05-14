package dev.ruam.irremote.core.repository

import dev.ruam.irremote.core.model.Brand

class BrandNotFoundException(brand: Brand) :
    Exception("Arquivo de códigos IR não encontrado para: ${brand.name.lowercase()}.json")
