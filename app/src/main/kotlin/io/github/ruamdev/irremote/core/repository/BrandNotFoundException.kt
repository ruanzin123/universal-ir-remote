package io.github.ruamdev.irremote.core.repository

import io.github.ruamdev.irremote.core.model.Brand

class BrandNotFoundException(brand: Brand) :
    Exception("Arquivo de códigos IR não encontrado para: ${brand.name.lowercase()}.json")
