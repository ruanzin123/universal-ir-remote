package dev.ruam.irremote

import android.app.Application
import android.content.Context
import dev.ruam.irremote.core.ir.ConsumerIrTransport
import dev.ruam.irremote.core.ir.IrTransport
import dev.ruam.irremote.core.prefs.AppPreferences
import dev.ruam.irremote.core.prefs.SharedAppPreferences
import dev.ruam.irremote.core.repository.IrCodeRepository
import dev.ruam.irremote.core.repository.JsonIrCodeRepository

class App : Application() {
    val irTransport: IrTransport by lazy { ConsumerIrTransport(this) }
    val irRepository: IrCodeRepository by lazy { JsonIrCodeRepository(assets) }
    val appPreferences: AppPreferences by lazy { SharedAppPreferences(this) }
}

val Context.app: App get() = applicationContext as App
