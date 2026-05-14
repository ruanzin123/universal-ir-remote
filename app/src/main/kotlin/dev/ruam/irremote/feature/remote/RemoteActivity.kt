package dev.ruam.irremote.feature.remote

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
import dev.ruam.irremote.app
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.feature.brand.BrandActivity
import dev.ruam.irremote.util.DebounceClickListener
import dev.ruam.irremote.util.HapticFeedback

/**
 * Tela do controle remoto IR para uma marca de TV específica.
 *
 * A marca é recebida do Intent via [KEY_BRAND] como `Brand.name` (ex: "SAMSUNG").
 *
 * Fluxo de cada botão:
 * 1. Toque com debounce → haptic feedback → viewModel.sendCommand(CommandKey)
 * 2. Confirmação via Snackbar apenas para ações perceptíveis (power, vol, canal)
 */
class RemoteActivity : AppCompatActivity() {

    companion object {
        const val KEY_BRAND = "extra_brand"
        private const val TAG = "RemoteActivity"
        private val BRAND_DEFAULT = Brand.SAMSUNG
    }

    private lateinit var brand: Brand

    private val viewModel: RemoteViewModel by viewModels {
        RemoteViewModel.Factory(app.irTransport, app.irRepository, app.appPreferences, brand)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        brand = intent.getStringExtra(KEY_BRAND)
            ?.let { runCatching { Brand.valueOf(it) }.getOrNull() }
            ?: BRAND_DEFAULT

        setContentView(R.layout.activity_remote)

        configurarToolbar()
        inicializarBotoes()

        // Toggle stub — conectado aos fragments na Task 25
        findViewById<MaterialButton>(R.id.btn_toggle_mode).setOnClickListener {
            viewModel.toggleViewMode()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                irParaSelecaoDeMarca()
            }
        })
    }

    private fun configurarToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = brand.displayName
        }
        toolbar.setNavigationOnClickListener { irParaSelecaoDeMarca() }
    }

    private fun inicializarBotoes() {
        val btnPower   = findViewById<MaterialButton>(R.id.btnPower)
        val btnVolUp   = findViewById<MaterialButton>(R.id.btnVolUp)
        val btnVolDown = findViewById<MaterialButton>(R.id.btnVolDown)
        val btnMute    = findViewById<MaterialButton>(R.id.btnMute)
        val btnChUp    = findViewById<MaterialButton>(R.id.btnChUp)
        val btnChDown  = findViewById<MaterialButton>(R.id.btnChDown)
        val btnUp      = findViewById<MaterialButton>(R.id.btnUp)
        val btnDown    = findViewById<MaterialButton>(R.id.btnDown)
        val btnLeft    = findViewById<MaterialButton>(R.id.btnLeft)
        val btnRight   = findViewById<MaterialButton>(R.id.btnRight)
        val btnOk      = findViewById<MaterialButton>(R.id.btnOk)
        val btnBack    = findViewById<MaterialButton>(R.id.btnBack)
        val btnHome    = findViewById<MaterialButton>(R.id.btnHome)
        val btnMenu    = findViewById<MaterialButton>(R.id.btnMenu)
        val btnInput   = findViewById<MaterialButton>(R.id.btnInput)

        val btnNetflix = findViewById<Chip>(R.id.btnNetflix)
        val btnYoutube = findViewById<Chip>(R.id.btnYoutube)
        val btnPrime   = findViewById<Chip>(R.id.btnPrime)
        val btnDisney  = findViewById<Chip>(R.id.btnDisney)
        val btnGlobo   = findViewById<Chip>(R.id.btnGlobo)
        val btnMax     = findViewById<Chip>(R.id.btnMax)

        btnPower.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnPower)
            viewModel.sendCommand(CommandKey.POWER)
            confirmar(btnPower, R.string.confirm_power)
        })

        btnVolUp.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnVolUp)
            viewModel.sendCommand(CommandKey.VOL_UP)
            confirmar(btnVolUp, R.string.confirm_vol_up)
        })

        btnVolDown.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnVolDown)
            viewModel.sendCommand(CommandKey.VOL_DOWN)
            confirmar(btnVolDown, R.string.confirm_vol_down)
        })

        btnMute.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnMute)
            viewModel.sendCommand(CommandKey.MUTE)
            confirmar(btnMute, R.string.confirm_mute)
        })

        btnChUp.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnChUp)
            viewModel.sendCommand(CommandKey.CH_UP)
            confirmar(btnChUp, R.string.confirm_ch_up)
        })

        btnChDown.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnChDown)
            viewModel.sendCommand(CommandKey.CH_DOWN)
            confirmar(btnChDown, R.string.confirm_ch_down)
        })

        // D-pad — sem confirmação (uso em rajada)
        btnUp.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnUp)
            viewModel.sendCommand(CommandKey.NAV_UP)
        })

        btnDown.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnDown)
            viewModel.sendCommand(CommandKey.NAV_DOWN)
        })

        btnLeft.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnLeft)
            viewModel.sendCommand(CommandKey.NAV_LEFT)
        })

        btnRight.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnRight)
            viewModel.sendCommand(CommandKey.NAV_RIGHT)
        })

        btnOk.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnOk)
            viewModel.sendCommand(CommandKey.OK)
        })

        btnBack.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnBack)
            viewModel.sendCommand(CommandKey.BACK)
        })

        btnHome.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnHome)
            viewModel.sendCommand(CommandKey.HOME)
        })

        btnMenu.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnMenu)
            viewModel.sendCommand(CommandKey.MENU)
        })

        btnInput.setOnTouchListener(DebounceClickListener {
            HapticFeedback.performClick(btnInput)
            viewModel.sendCommand(CommandKey.INPUT)
        })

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
     * Após dispensado (funcionou), marca a marca como confirmada permanentemente.
     * Se o usuário tocar "Não funcionou", vai para seleção de marca.
     */
    private fun confirmar(anchor: android.view.View, labelRes: Int) {
        val prefs = app.appPreferences
        if (prefs.isConfirmed(brand)) return

        val snack = Snackbar.make(anchor, labelRes, Snackbar.LENGTH_LONG)
        snack.setAction(R.string.confirm_no) {
            irParaSelecaoDeMarca()
        }
        snack.addCallback(object : com.google.android.material.snackbar.Snackbar.Callback() {
            override fun onDismissed(
                transientBottomBar: com.google.android.material.snackbar.Snackbar?,
                event: Int
            ) {
                if (event != DISMISS_EVENT_ACTION) {
                    prefs.setConfirmed(brand)
                }
            }
        })
        snack.show()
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

    private fun irParaSelecaoDeMarca() {
        app.appPreferences.selectedBrand = null
        startActivity(Intent(this, BrandActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
    }
}
