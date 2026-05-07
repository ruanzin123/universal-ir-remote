package dev.ruam.irremote.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import dev.ruam.irremote.ir.IrManager

/**
 * ViewModel for [dev.ruam.irremote.ui.MainActivity].
 *
 * Uses [AndroidViewModel] to safely hold Application context without
 * leaking an Activity reference.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val irManager = IrManager(application)

    private val _irAvailable = MutableLiveData<Boolean>()

    /** Emits true if the device has a functional IR blaster. */
    val irAvailable: LiveData<Boolean> get() = _irAvailable

    init {
        _irAvailable.value = irManager.hasIrEmitter()
    }
}
