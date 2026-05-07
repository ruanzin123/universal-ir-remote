package dev.ruam.irremote.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * Displays the IR remote control interface for a specific TV brand.
 *
 * Stage 0: stub — full layout and IR transmission in Stage 1+.
 * Launched from [MainActivity] via Intent with extra KEY_BRAND.
 */
class RemoteActivity : AppCompatActivity() {

    companion object {
        const val KEY_BRAND = "extra_brand"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Stage 0: no layout yet — implemented in Stage 1
    }
}
