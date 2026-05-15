package io.github.ruamdev.irremote.feature.remote

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import io.github.ruamdev.irremote.R
import io.github.ruamdev.irremote.app
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.util.DebounceClickListener
import io.github.ruamdev.irremote.util.HapticFeedback

/**
 * Tela de validação do IR blaster — fluxo guiado por estados inline.
 *
 * Estados:
 * 1. INITIAL       → botão "TESTAR AGORA"
 * 2. ASK_TV        → card "A TV está desligada?" (uma vez por sessão)
 * 3. VOL_TEST      → botão VOL+ circular
 * 4. VOL_RESULT    → card "O volume aumentou?" com Sim / Não
 * 5. TROUBLESHOOT  → card de dicas quando todos os conjuntos falham
 */
class IrTestActivity : AppCompatActivity() {

    private lateinit var brand: Brand

    private lateinit var ivIrIcon: View
    private lateinit var tvInstruction: View
    private lateinit var tvSubtitle: android.widget.TextView
    private lateinit var btnTest: MaterialButton
    private lateinit var cardAskTV: MaterialCardView
    private lateinit var btnTVOff: MaterialButton
    private lateinit var btnTVOn: MaterialButton
    private lateinit var layoutVolTest: View
    private lateinit var btnVolTest: MaterialButton
    private lateinit var cardVolResult: MaterialCardView
    private lateinit var btnVolYes: MaterialButton
    private lateinit var btnVolNo: MaterialButton
    private lateinit var cardTroubleshooting: MaterialCardView
    private lateinit var btnRetry: MaterialButton
    private lateinit var layoutResult: View
    private lateinit var btnWorked: MaterialButton
    private lateinit var btnNotWorked: MaterialButton

    private var currentSetIndex = 0
    private var totalCodeSets = 1

    /** null = não perguntou | true = ligada | false = desligada */
    private var tvJaEstaLigada: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ir_test)

        brand = intent.getStringExtra(RemoteActivity.KEY_BRAND)
            ?.let { runCatching { Brand.valueOf(it) }.getOrNull() }
            ?: Brand.SAMSUNG

        totalCodeSets = app.irRepository.getCodeSetCount(brand)
        Log.d(TAG, "brand=$brand totalCodeSets=$totalCodeSets")

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        ivIrIcon            = findViewById(R.id.ivIrIcon)
        tvInstruction       = findViewById(R.id.tvInstruction)
        tvSubtitle          = findViewById(R.id.tvSubtitle)
        btnTest             = findViewById(R.id.btnTest)
        cardAskTV           = findViewById(R.id.cardAskTV)
        btnTVOff            = findViewById(R.id.btnTVOff)
        btnTVOn             = findViewById(R.id.btnTVOn)
        layoutVolTest       = findViewById(R.id.layoutVolTest)
        btnVolTest          = findViewById(R.id.btnVolTest)
        cardVolResult       = findViewById(R.id.cardVolResult)
        btnVolYes           = findViewById(R.id.btnVolYes)
        btnVolNo            = findViewById(R.id.btnVolNo)
        cardTroubleshooting = findViewById(R.id.cardTroubleshooting)
        btnRetry            = findViewById(R.id.btnRetry)
        layoutResult        = findViewById(R.id.layoutResult)
        btnWorked           = findViewById(R.id.btnWorked)
        btnNotWorked        = findViewById(R.id.btnNotWorked)

        updateSubtitle()
        setupClickListeners()
    }

    private fun setupClickListeners() {
        btnTest.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnTest)
            when (tvJaEstaLigada) {
                null  -> mostrarPerguntaTV()
                true  -> mostrarBotaoVol()
                false -> enviarPowerEMostrarVol()
            }
        })

        btnTVOff.setOnClickListener {
            tvJaEstaLigada = false
            enviarPowerEMostrarVol()
        }

        btnTVOn.setOnClickListener {
            tvJaEstaLigada = true
            mostrarBotaoVol()
        }

        btnVolTest.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnVolTest)
            enviarVolUp()
        })

        btnVolYes.setOnClickListener { confirmarENavegar() }
        btnVolNo.setOnClickListener  { tentarProximoConjunto() }

        btnRetry.setOnClickListener {
            currentSetIndex = 0
            tvJaEstaLigada = null
            updateSubtitle()
            mostrarEstadoInicial()
        }
    }

    private fun mostrarPerguntaTV() {
        btnTest.visibility = View.GONE
        cardAskTV.visibility = View.VISIBLE
    }

    private fun mostrarBotaoVol() {
        btnTest.visibility = View.GONE
        cardAskTV.visibility = View.GONE
        layoutVolTest.visibility = View.VISIBLE
        cardVolResult.visibility = View.GONE
    }

    private fun mostrarPerguntaVolume() {
        layoutVolTest.visibility = View.VISIBLE
        cardVolResult.visibility = View.VISIBLE
    }

    private fun mostrarEstadoInicial() {
        ivIrIcon.visibility = View.VISIBLE
        tvInstruction.visibility = View.VISIBLE
        tvSubtitle.visibility = View.VISIBLE
        btnTest.visibility = View.VISIBLE
        cardAskTV.visibility = View.GONE
        layoutVolTest.visibility = View.GONE
        cardVolResult.visibility = View.GONE
        cardTroubleshooting.visibility = View.GONE
    }

    private fun enviarPowerEMostrarVol() {
        val command = app.irRepository.getCommand(brand, CommandKey.POWER, currentSetIndex)
        if (command != null) {
            Log.d(TAG, "Enviando power set=$currentSetIndex para ligar TV")
            app.irTransport.send(command)
            Snackbar.make(
                findViewById(android.R.id.content),
                R.string.ir_test_power_sent,
                Snackbar.LENGTH_SHORT
            ).show()
        } else {
            Log.w(TAG, "Código power não encontrado para set=$currentSetIndex")
        }
        mostrarBotaoVol()
    }

    private fun enviarVolUp() {
        val command = app.irRepository.getCommand(brand, CommandKey.VOL_UP, currentSetIndex)
        if (command != null) {
            Log.d(TAG, "Enviando vol_up set=$currentSetIndex")
            app.irTransport.send(command)
        } else {
            Log.w(TAG, "Código vol_up não encontrado para set=$currentSetIndex")
            Snackbar.make(
                findViewById(android.R.id.content),
                "Código não encontrado para $brand set $currentSetIndex",
                Snackbar.LENGTH_SHORT
            ).show()
        }
        mostrarPerguntaVolume()
    }

    private fun confirmarENavegar() {
        app.appPreferences.apply {
            selectedBrand = brand
            setCodeSetIndex(brand, currentSetIndex)
            setConfirmed(brand)
        }
        Log.d(TAG, "Confirmado! brand=$brand set=$currentSetIndex")
        startActivity(Intent(this, RemoteActivity::class.java).apply {
            putExtra(RemoteActivity.KEY_BRAND, brand.name)
        })
        finish()
    }

    private fun tentarProximoConjunto() {
        val nextSet = currentSetIndex + 1
        if (nextSet < totalCodeSets) {
            currentSetIndex = nextSet
            Log.d(TAG, "Tentando próximo: set=$currentSetIndex de $totalCodeSets")
            updateSubtitle()
            if (tvJaEstaLigada == true) mostrarBotaoVol() else mostrarEstadoInicial()
        } else {
            ivIrIcon.visibility = View.GONE
            tvInstruction.visibility = View.GONE
            tvSubtitle.visibility = View.GONE
            btnTest.visibility = View.GONE
            cardAskTV.visibility = View.GONE
            layoutVolTest.visibility = View.GONE
            cardVolResult.visibility = View.GONE
            cardTroubleshooting.visibility = View.VISIBLE
        }
    }

    private fun updateSubtitle() {
        tvSubtitle.text = if (totalCodeSets > 1) {
            getString(R.string.ir_test_subtitle, currentSetIndex + 1, totalCodeSets)
        } else {
            getString(R.string.ir_test_subtitle_single)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        private const val TAG = "IrTestActivity"
    }
}
