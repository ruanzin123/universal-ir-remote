package io.github.ruamdev.irremote

import android.app.Application
import android.content.Context
import io.github.ruamdev.irremote.core.ir.ConsumerIrTransport
import io.github.ruamdev.irremote.core.ir.IrTransport
import io.github.ruamdev.irremote.core.prefs.AppPreferences
import io.github.ruamdev.irremote.core.prefs.SharedAppPreferences
import io.github.ruamdev.irremote.core.repository.IrCodeRepository
import io.github.ruamdev.irremote.core.repository.JsonIrCodeRepository

class App : Application() {
    val irTransport: IrTransport by lazy { ConsumerIrTransport(this) }
    val irRepository: IrCodeRepository by lazy { JsonIrCodeRepository(assets) }
    val appPreferences: AppPreferences by lazy { SharedAppPreferences(this) }
}

val Context.app: App get() = applicationContext as App
