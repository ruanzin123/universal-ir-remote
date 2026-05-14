package dev.ruam.irremote.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import dev.ruam.irremote.data.BrandPreferences
import dev.ruam.irremote.ir.IrCodeRepository
import dev.ruam.irremote.ir.IrManager

/**
 * ViewModel para [dev.ruam.irremote.ui.RemoteActivity].
 *
 * Estende [AndroidViewModel] para ter acesso ao [Application] context sem vazar Activity.
 * Instancia [IrManager] e [IrCodeRepository] usando applicationContext.
 *
 * Fluxo:
 * 1. Activity chama [sendCommand] com a marca e função desejada.
 * 2. ViewModel busca o IrCode no repositório e transmite via IrManager.
 * 3. Resultado (sucesso ou falha) é exposto via [commandResult] LiveData.
 * 4. Activity observa, trata a falha se houver, e chama [clearResult] para resetar.
 */
class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val irManager = IrManager(application)
    private val repository = IrCodeRepository(application)

    // null = sem resultado pendente | success = transmissão OK | failure = erro
    private val _commandResult = MutableLiveData<Result<Unit>?>()
    val commandResult: LiveData<Result<Unit>?> get() = _commandResult

    /**
     * Busca o código IR para [brand]/[function] e transmite via IR blaster.
     * Atualiza [commandResult] com o resultado da operação.
     */
    fun sendCommand(brand: String, function: String) {
        // Usa o índice do conjunto de códigos que o usuário confirmou no teste
        val setIndex = BrandPreferences(getApplication()).getCodeSetIndex(brand)
        val code = repository.getCode(brand, function, setIndex)

        if (code == null) {
            _commandResult.value = Result.failure(
                IllegalArgumentException("Código não encontrado: $brand/$function (set=$setIndex)")
            )
            return
        }

        _commandResult.value = irManager.transmit(code.frequency, code.pattern)
    }

    /**
     * Reseta [commandResult] para null após a Activity consumir o evento.
     * Evita que o observer re-processe o mesmo resultado em rotações de tela.
     */
    fun clearResult() {
        _commandResult.value = null
    }
}
