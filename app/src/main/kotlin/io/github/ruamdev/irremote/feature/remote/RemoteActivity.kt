package io.github.ruamdev.irremote.feature.remote

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import io.github.ruamdev.irremote.R
import io.github.ruamdev.irremote.app
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.ViewMode
import io.github.ruamdev.irremote.feature.brand.BrandActivity
import io.github.ruamdev.irremote.feature.touchpad.TouchpadFragment
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class RemoteActivity : AppCompatActivity() {

    companion object {
        const val KEY_BRAND = "extra_brand"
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

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = brand.displayName
        }
        toolbar.setNavigationOnClickListener { irParaSelecaoDeMarca() }

        val btnToggleMode = findViewById<MaterialButton>(R.id.btn_toggle_mode)

        // Observa o viewMode e troca o fragment quando muda
        viewModel.state
            .map { it.viewMode }
            .distinctUntilChanged()
            .onEach { mode ->
                val fragment = when (mode) {
                    ViewMode.DPAD     -> DpadFragment()
                    ViewMode.TOUCHPAD -> TouchpadFragment.newInstance(brand)
                }
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit()
                btnToggleMode.isChecked = (mode == ViewMode.TOUCHPAD)
                btnToggleMode.text = if (mode == ViewMode.TOUCHPAD)
                    getString(R.string.action_dpad_mode)
                else
                    getString(R.string.action_touchpad_mode)
            }
            .launchIn(lifecycleScope)

        btnToggleMode.setOnClickListener { viewModel.toggleViewMode() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                irParaSelecaoDeMarca()
            }
        })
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
