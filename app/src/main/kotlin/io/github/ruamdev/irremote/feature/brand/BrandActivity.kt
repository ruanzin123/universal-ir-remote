package io.github.ruamdev.irremote.feature.brand

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton
import io.github.ruamdev.irremote.R
import io.github.ruamdev.irremote.app
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.feature.remote.IrTestActivity
import io.github.ruamdev.irremote.feature.remote.RemoteActivity

/**
 * Tela de seleção de marca.
 *
 * - Se há marca salva em AppPreferences → vai direto para RemoteActivity
 * - Caso contrário → mostra grid de marcas disponíveis
 *
 * Ao escolher uma marca:
 * 1. Navega para IrTestActivity passando a marca via Intent
 * (a marca só é salva após confirmação do IR em IrTestActivity)
 */
class BrandActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!app.irTransport.isAvailable()) {
            startActivity(Intent(this, NoIrActivity::class.java))
            finish()
            return
        }

        val marcaSalva = app.appPreferences.selectedBrand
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
        supportActionBar?.setDisplayShowTitleEnabled(false)
    }

    private fun configurarBotoesMarca() {
        listOf(
            Brand.LG      to R.id.btnLg,
            Brand.SAMSUNG to R.id.btnSamsung,
            Brand.TCL     to R.id.btnTcl,
            Brand.AOC     to R.id.btnAoc,
            Brand.PHILIPS to R.id.btnPhilips,
            Brand.PHILCO  to R.id.btnPhilco,
            Brand.SONY    to R.id.btnSony
        ).forEach { (brand, id) ->
            findViewById<MaterialButton>(id).setOnClickListener {
                abrirTeste(brand)
            }
        }
    }

    private fun abrirTeste(brand: Brand) {
        startActivity(Intent(this, IrTestActivity::class.java).apply {
            putExtra(RemoteActivity.KEY_BRAND, brand.name)
        })
    }

    private fun abrirRemote(brand: Brand) {
        startActivity(Intent(this, RemoteActivity::class.java).apply {
            putExtra(RemoteActivity.KEY_BRAND, brand.name)
        })
        finish()
    }
}
