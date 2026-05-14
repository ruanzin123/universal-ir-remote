package dev.ruam.irremote.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton
import dev.ruam.irremote.R
import dev.ruam.irremote.data.BrandPreferences
import dev.ruam.irremote.ir.IrManager

/**
 * Tela de seleção de marca.
 *
 * - Se há marca salva em BrandPreferences → vai direto para RemoteActivity
 * - Caso contrário → mostra grid de marcas disponíveis
 *
 * Ao escolher uma marca:
 * 1. Salva em BrandPreferences
 * 2. Navega para IrTestActivity passando a marca via Intent
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Verifica IR blaster antes de qualquer navegação
        if (!IrManager(applicationContext).hasIrEmitter()) {
            startActivity(Intent(this, NoIrActivity::class.java))
            finish()
            return
        }

        // Se já tem marca salva, vai direto para o controle remoto
        val marcaSalva = BrandPreferences(this).getLastBrand()
        if (marcaSalva != null) {
            abrirRemote(marcaSalva)
            return
        }

        setContentView(R.layout.activity_main)
        configurarToolbar()
        configurarBotoesMarca()
    }

    private fun configurarToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false) // título customizado no layout
    }

    private fun configurarBotoesMarca() {
        // Marca só é salva em BrandPreferences após confirmação do IR em IrTestActivity ("Funcionou")
        listOf(
            "lg"      to R.id.btnLg,
            "samsung" to R.id.btnSamsung,
            "tcl"     to R.id.btnTcl,
            "aoc"     to R.id.btnAoc,
            "philips" to R.id.btnPhilips,
            "philco"  to R.id.btnPhilco,
            "sony"    to R.id.btnSony
        ).forEach { (brand, id) ->
            findViewById<MaterialButton>(id).setOnClickListener {
                abrirTeste(brand)
            }
        }
    }

    /** Navega para IrTestActivity passando a marca escolhida. */
    private fun abrirTeste(brand: String) {
        val intent = Intent(this, IrTestActivity::class.java).apply {
            putExtra(RemoteActivity.KEY_BRAND, brand)
        }
        startActivity(intent)
    }

    /** Navega direto para RemoteActivity (marca já testada anteriormente). */
    private fun abrirRemote(brand: String) {
        startActivity(Intent(this, RemoteActivity::class.java).apply {
            putExtra(RemoteActivity.KEY_BRAND, brand)
        })
        finish()
    }
}
