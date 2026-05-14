package dev.ruam.irremote.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import dev.ruam.irremote.R
import dev.ruam.irremote.data.BrandPreferences
import dev.ruam.irremote.ir.IrCodeRepository
import dev.ruam.irremote.ir.IrManager
import dev.ruam.irremote.util.DebounceClickListener
import dev.ruam.irremote.util.HapticFeedback

/**
 * Tela de validação do IR blaster — fluxo guiado por estados inline.
 *
 * Estados:
 * 1. INITIAL   → botão "TESTAR AGORA"
 * 2. ASK_TV    → card "A TV está desligada?" (exibido apenas UMA vez por sessão)
 * 3. VOL_TEST  → botão VOL+ circular (aponta e toca)
 * 4. VOL_RESULT → card "O volume aumentou?" com Sim / Não
 * 5. TROUBLESHOOT → card de dicas quando todos os conjuntos falham
 *
 * Decisão do estado da TV ([tvJaEstaLigada]) é memorizada na sessão:
 * depois de responder uma vez, o fluxo pula direto para VOL_TEST.
 */
class IrTestActivity : AppCompatActivity() {

    private lateinit var irManager: IrManager
    private lateinit var repo: IrCodeRepository

    // Views de estado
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

    // Manter compatibilidade com código que ainda referencia esses IDs
    private lateinit var layoutResult: View
    private lateinit var btnWorked: MaterialButton
    private lateinit var btnNotWorked: MaterialButton

    private lateinit var brand: String
    private var currentSetIndex = 0
    private var totalCodeSets = 1

    /**
     * Memoriza se a TV já estava ligada quando a pergunta foi respondida.
     * null = ainda não perguntou | true = ligada | false = desligada
     * Uma vez definido, não pergunta mais na mesma sessão.
     */
    private var tvJaEstaLigada: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ir_test)

        brand = intent.getStringExtra(RemoteActivity.KEY_BRAND) ?: "samsung"
        irManager = IrManager(applicationContext)
        repo = IrCodeRepository(applicationContext)
        totalCodeSets = repo.getCodeSetCount(brand)

        Log.d(TAG, "brand=$brand totalCodeSets=$totalCodeSets")

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        ivIrIcon          = findViewById(R.id.ivIrIcon)
        tvInstruction     = findViewById(R.id.tvInstruction)
        tvSubtitle        = findViewById(R.id.tvSubtitle)
        btnTest           = findViewById(R.id.btnTest)
        cardAskTV         = findViewById(R.id.cardAskTV)
        btnTVOff          = findViewById(R.id.btnTVOff)
        btnTVOn           = findViewById(R.id.btnTVOn)
        layoutVolTest     = findViewById(R.id.layoutVolTest)
        btnVolTest        = findViewById(R.id.btnVolTest)
        cardVolResult     = findViewById(R.id.cardVolResult)
        btnVolYes         = findViewById(R.id.btnVolYes)
        btnVolNo          = findViewById(R.id.btnVolNo)
        cardTroubleshooting = findViewById(R.id.cardTroubleshooting)
        btnRetry          = findViewById(R.id.btnRetry)
        layoutResult      = findViewById(R.id.layoutResult)
        btnWorked         = findViewById(R.id.btnWorked)
        btnNotWorked      = findViewById(R.id.btnNotWorked)

        updateSubtitle()
        setupClickListeners()
    }

    private fun setupClickListeners() {

        // Estado 1 → 2 ou 3 dependendo do que já sabemos
        btnTest.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnTest)
            when (tvJaEstaLigada) {
                null  -> mostrarPerguntaTV()         // primeira vez — pergunta
                true  -> mostrarBotaoVol()           // já sabe que está ligada — pula
                false -> enviarPowerEMostrarVol()    // já sabe que estava desligada — liga
            }
        })

        // Estado 2 — TV estava desligada
        btnTVOff.setOnClickListener {
            tvJaEstaLigada = false
            enviarPowerEMostrarVol()
        }

        // Estado 2 — TV já estava ligada (grava a decisão, não pergunta mais)
        btnTVOn.setOnClickListener {
            tvJaEstaLigada = true
            mostrarBotaoVol()
        }

        // Estado 3 — Envia Vol+ e vai para pergunta de resultado
        btnVolTest.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnVolTest)
            enviarVolUp()
        })

        // Estado 4 — Sim: volume subiu → confirma e abre controle
        btnVolYes.setOnClickListener {
            confirmarENavegar()
        }

        // Estado 4 — Não: tenta próximo conjunto
        btnVolNo.setOnClickListener {
            tentarProximoConjunto()
        }

        // Estado 5 — Reinicia do zero
        btnRetry.setOnClickListener {
            currentSetIndex = 0
            tvJaEstaLigada = null  // reseta também a decisão da TV ao recomeçar do zero
            updateSubtitle()
            mostrarEstadoInicial()
        }
    }

    // ─── Transições de estado ────────────────────────────────────────────────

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
        layoutVolTest.visibility = View.VISIBLE   // mantém o botão visível (contexto)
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

    // ─── Ações IR ────────────────────────────────────────────────────────────

    /** Envia Power (para ligar TV) e exibe o botão Vol+ */
    private fun enviarPowerEMostrarVol() {
        val powerCode = repo.getCode(brand, "power", currentSetIndex)
        if (powerCode != null) {
            Log.d(TAG, "Enviando power set=$currentSetIndex para ligar TV")
            irManager.transmit(powerCode.frequency, powerCode.pattern)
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

    /** Envia Vol+ e exibe o card de resultado */
    private fun enviarVolUp() {
        val volCode = repo.getCode(brand, "vol_up", currentSetIndex)
        val result = if (volCode != null) {
            Log.d(TAG, "Enviando vol_up set=$currentSetIndex")
            irManager.transmit(volCode.frequency, volCode.pattern)
        } else {
            Log.w(TAG, "Código vol_up não encontrado para set=$currentSetIndex")
            Result.failure(IllegalStateException("Código não encontrado para $brand set $currentSetIndex"))
        }

        result.onFailure { e ->
            Log.e(TAG, "IR FALHOU: ${e.message}")
            Snackbar.make(
                findViewById(android.R.id.content),
                "Erro IR: ${e.message}",
                Snackbar.LENGTH_SHORT
            ).show()
        }

        mostrarPerguntaVolume()
    }

    // ─── Navegação ───────────────────────────────────────────────────────────

    private fun confirmarENavegar() {
        BrandPreferences(this).apply {
            setLastBrand(brand)
            setCodeSetIndex(brand, currentSetIndex)
        }
        Log.d(TAG, "Confirmado! brand=$brand set=$currentSetIndex")
        startActivity(Intent(this, RemoteActivity::class.java).apply {
            putExtra(RemoteActivity.KEY_BRAND, brand)
        })
        finish()
    }

    private fun tentarProximoConjunto() {
        val nextSet = currentSetIndex + 1
        if (nextSet < totalCodeSets) {
            currentSetIndex = nextSet
            Log.d(TAG, "Tentando próximo: set=$currentSetIndex de $totalCodeSets")
            updateSubtitle()
            // Se TV já estava ligada, vai direto para Vol+ sem perguntar de novo
            if (tvJaEstaLigada == true) {
                mostrarBotaoVol()
            } else {
                mostrarEstadoInicial()
            }
        } else {
            // Todos os conjuntos falharam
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
