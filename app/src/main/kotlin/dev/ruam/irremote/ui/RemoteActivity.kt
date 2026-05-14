package dev.ruam.irremote.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import dev.ruam.irremote.R
import dev.ruam.irremote.data.BrandPreferences
import dev.ruam.irremote.ui.viewmodel.RemoteViewModel
import dev.ruam.irremote.util.DebounceClickListener
import dev.ruam.irremote.util.HapticFeedback

/**
 * Tela do controle remoto IR para uma marca de TV específica.
 *
 * Stage 3: layout completo — Power, Canais, D-pad, Volume, Mute, Home, Back, Menu.
 * A marca é recebida do Intent via [KEY_BRAND] (padrão: "samsung").
 *
 * Fluxo de cada botão:
 * 1. Toque com debounce → haptic feedback → viewModel.sendCommand(brand, function)
 * 2. LiveData [RemoteViewModel.commandResult] observado → falha logada com Log.w
 * 3. clearResult() chamado após consumir o resultado
 */
class RemoteActivity : AppCompatActivity() {

    companion object {
        const val KEY_BRAND = "extra_brand"
        private const val TAG = "RemoteActivity"

        // Marca padrão — usado apenas se nenhuma marca for passada via Intent
        private const val BRAND_DEFAULT = "samsung"
    }

    private val viewModel: RemoteViewModel by viewModels()

    // Marca recebida do Intent ou fallback para "samsung"
    private lateinit var brand: String

    // Controles principais
    private lateinit var btnPower: MaterialButton
    private lateinit var btnVolUp: MaterialButton
    private lateinit var btnVolDown: MaterialButton
    private lateinit var btnMute: MaterialButton

    // Controles de navegação e canais
    private lateinit var btnChUp: MaterialButton
    private lateinit var btnChDown: MaterialButton
    private lateinit var btnUp: MaterialButton
    private lateinit var btnDown: MaterialButton
    private lateinit var btnLeft: MaterialButton
    private lateinit var btnRight: MaterialButton
    private lateinit var btnOk: MaterialButton
    private lateinit var btnBack: MaterialButton
    private lateinit var btnHome: MaterialButton
    private lateinit var btnMenu: MaterialButton
    private lateinit var btnInput: MaterialButton

    // Atalhos de streaming (Chip) — abrem aviso para abrir manualmente na TV
    private lateinit var btnNetflix: Chip
    private lateinit var btnYoutube: Chip
    private lateinit var btnPrime: Chip
    private lateinit var btnDisney: Chip
    private lateinit var btnGlobo: Chip
    private lateinit var btnMax: Chip

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_remote)

        // Lê a marca do Intent; se ausente usa o padrão
        brand = intent.getStringExtra(KEY_BRAND) ?: BRAND_DEFAULT

        configurarToolbar()
        inicializarBotoes()
        observarResultado()

        // Botão físico/gesto de voltar → seleção de marca (não sai do app)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                irParaSelecaoDeMarca()
            }
        })
    }

    /** Configura a Toolbar com o nome da marca capitalizado e navegação de retorno. */
    private fun configurarToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = brand.replaceFirstChar { it.uppercase() }
        }
        // Seta de voltar na toolbar → mesmo destino que o botão físico: seleção de marca
        toolbar.setNavigationOnClickListener { irParaSelecaoDeMarca() }
    }

    /** Vincula todos os botões às views e configura os listeners com debounce e haptic. */
    private fun inicializarBotoes() {
        // --- Controles principais ---
        btnPower   = findViewById(R.id.btnPower)
        btnVolUp   = findViewById(R.id.btnVolUp)
        btnVolDown = findViewById(R.id.btnVolDown)
        btnMute    = findViewById(R.id.btnMute)

        // --- Controles de navegação e canais ---
        btnChUp   = findViewById(R.id.btnChUp)
        btnChDown = findViewById(R.id.btnChDown)
        btnUp     = findViewById(R.id.btnUp)
        btnDown   = findViewById(R.id.btnDown)
        btnLeft   = findViewById(R.id.btnLeft)
        btnRight  = findViewById(R.id.btnRight)
        btnOk     = findViewById(R.id.btnOk)
        btnBack   = findViewById(R.id.btnBack)
        btnHome   = findViewById(R.id.btnHome)
        btnMenu   = findViewById(R.id.btnMenu)
        btnInput  = findViewById(R.id.btnInput)

        // Atalhos de streaming
        btnNetflix = findViewById(R.id.btnNetflix)
        btnYoutube = findViewById(R.id.btnYoutube)
        btnPrime   = findViewById(R.id.btnPrime)
        btnDisney  = findViewById(R.id.btnDisney)
        btnGlobo   = findViewById(R.id.btnGlobo)
        btnMax     = findViewById(R.id.btnMax)


        // Cada botão usa DebounceClickListener + confirmação "Funcionou?"
        // A confirmação aparece apenas para funções perceptíveis (power, vol, canal).
        // Botões de navegação (setas, ok, back, home, menu) não confirmam — são
        // usados em rajada e o feedback visual da TV já é imediato.

        btnPower.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnPower)
            viewModel.sendCommand(brand, "power")
            confirmar(btnPower, R.string.confirm_power)
        })

        btnVolUp.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnVolUp)
            viewModel.sendCommand(brand, "vol_up")
            confirmar(btnVolUp, R.string.confirm_vol_up)
        })

        btnVolDown.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnVolDown)
            viewModel.sendCommand(brand, "vol_down")
            confirmar(btnVolDown, R.string.confirm_vol_down)
        })

        btnMute.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnMute)
            viewModel.sendCommand(brand, "mute")
            confirmar(btnMute, R.string.confirm_mute)
        })

        // --- Canais ---
        btnChUp.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnChUp)
            viewModel.sendCommand(brand, "ch_up")
            confirmar(btnChUp, R.string.confirm_ch_up)
        })

        btnChDown.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnChDown)
            viewModel.sendCommand(brand, "ch_down")
            confirmar(btnChDown, R.string.confirm_ch_down)
        })

        // --- D-pad direcional — sem confirmação (uso em rajada) ---
        btnUp.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnUp)
            viewModel.sendCommand(brand, "up")
        })

        btnDown.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnDown)
            viewModel.sendCommand(brand, "down")
        })

        btnLeft.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnLeft)
            viewModel.sendCommand(brand, "left")
        })

        btnRight.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnRight)
            viewModel.sendCommand(brand, "right")
        })

        btnOk.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnOk)
            viewModel.sendCommand(brand, "ok")
        })

        btnBack.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnBack)
            viewModel.sendCommand(brand, "back")
        })

        btnHome.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnHome)
            viewModel.sendCommand(brand, "home")
        })

        btnMenu.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnMenu)
            viewModel.sendCommand(brand, "menu")
        })

        btnInput.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnInput)
            viewModel.sendCommand(brand, "input")
        })

        // Streaming — orienta o usuário a abrir manualmente (IR não controla apps)
        val streamingClick = { chip: Chip ->
            HapticFeedback.performClick(chip)
            Snackbar.make(chip, R.string.streaming_open_manually, Snackbar.LENGTH_SHORT).show()
        }
        btnNetflix.setOnClickListener { streamingClick(btnNetflix) }
        btnYoutube.setOnClickListener { streamingClick(btnYoutube) }
        btnPrime.setOnClickListener   { streamingClick(btnPrime) }
        btnDisney.setOnClickListener  { streamingClick(btnDisney) }
        btnGlobo.setOnClickListener   { streamingClick(btnGlobo) }
        btnMax.setOnClickListener     { streamingClick(btnMax) }
    }

    /**
     * Exibe Snackbar de confirmação uma única vez por marca.
     * Após ser dispensado (funcionou), marca a marca como confirmada e nunca mais exibe.
     * Se o usuário tocar "Não funcionou", vai para seleção de marca.
     *
     * Aparece apenas para ações perceptíveis (power, vol, canal, mudo).
     * Navegação D-pad não confirma — uso em rajada, feedback vem da TV.
     */
    private fun confirmar(anchor: android.view.View, labelRes: Int) {
        val brandPrefs = BrandPreferences(this)
        if (brandPrefs.isConfirmed(brand)) return // já confirmado antes, não exibe

        val snack = Snackbar.make(anchor, labelRes, Snackbar.LENGTH_LONG)
        snack.setAction(R.string.confirm_no) {
            // "Não funcionou" → vai para seleção de marca (sem marcar como confirmado)
            irParaSelecaoDeMarca()
        }
        snack.addCallback(object : com.google.android.material.snackbar.Snackbar.Callback() {
            override fun onDismissed(transientBottomBar: com.google.android.material.snackbar.Snackbar?, event: Int) {
                // Qualquer dispensa que não seja por ação = funcionou → confirma permanentemente
                if (event != DISMISS_EVENT_ACTION) {
                    brandPrefs.setConfirmed(brand)
                }
            }
        })
        snack.show()
    }

    /**
     * Observa o resultado de cada transmissão IR.
     * Em falha: loga o motivo com Log.w (sem popup — o haptic já confirma o toque).
     * Em sucesso: nenhuma ação visual (o usuário percebe pela TV).
     * Sempre chama clearResult() para evitar reprocessamento em rotações de tela.
     */
    private fun observarResultado() {
        viewModel.commandResult.observe(this) { resultado ->
            resultado ?: return@observe // null = estado inicial, ignora

            resultado.onFailure { erro ->
                Log.e(TAG, "Falha na transmissão IR: ${erro.message}")
                // Mostra o erro visualmente para ajudar no diagnóstico
                Snackbar.make(
                    findViewById(android.R.id.content),
                    "IR falhou: ${erro.message}",
                    Snackbar.LENGTH_LONG
                ).show()
            }

            // Consome o evento para não reprocessar após rotação de tela
            viewModel.clearResult()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_remote, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_trocar_tv -> {
                irParaSelecaoDeMarca()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        irParaSelecaoDeMarca()
        return true
    }

    /**
     * Limpa a marca salva e navega para a tela de seleção de marca.
     * Usado pelo botão de voltar (toolbar e físico) e pelo menu "Trocar TV".
     * FLAG_ACTIVITY_CLEAR_TOP destrói IrTestActivity se ainda estiver na pilha.
     */
    private fun irParaSelecaoDeMarca() {
        BrandPreferences(this).clearLastBrand()
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
    }
}
