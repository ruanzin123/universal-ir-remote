package dev.ruam.irremote.ui

import android.os.Bundle
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import dev.ruam.irremote.R
import dev.ruam.irremote.ui.viewmodel.MainViewModel

/**
 * Entry point of the app. In Stage 0, displays the setup status and IR availability.
 *
 * Stage 1+: will show brand selection grid or auto-navigate to [RemoteActivity]
 * if a brand was previously selected (via [dev.ruam.irremote.data.BrandPreferences]).
 */
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvIrStatus = findViewById<TextView>(R.id.tvIrStatus)

        viewModel.irAvailable.observe(this) { available ->
            tvIrStatus.text = if (available) {
                getString(R.string.ir_status_available)
            } else {
                getString(R.string.ir_status_unavailable)
            }
        }
    }
}
