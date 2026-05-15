package io.github.ruamdev.irremote.feature.settings

import android.os.Bundle
import android.widget.RadioGroup
import android.widget.SeekBar
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.github.ruamdev.irremote.R
import io.github.ruamdev.irremote.app
import io.github.ruamdev.irremote.core.model.AppLanguage
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class SettingsActivity : AppCompatActivity() {

    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(app.appPreferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val rgLanguage = findViewById<RadioGroup>(R.id.rg_language)
        val seekSensitivity = findViewById<SeekBar>(R.id.seekbar_sensitivity)

        viewModel.state.onEach { state ->
            rgLanguage.check(
                if (state.currentLanguage == AppLanguage.PORTUGUESE) R.id.rb_portuguese
                else R.id.rb_english
            )
            // SeekBar: 0-30 mapeado para 0.5-3.5 (step 0.1)
            seekSensitivity.progress = ((state.touchpadSensitivity - 0.5f) * 10).toInt()
        }.launchIn(lifecycleScope)

        rgLanguage.setOnCheckedChangeListener { _, checkedId ->
            val lang = if (checkedId == R.id.rb_portuguese) AppLanguage.PORTUGUESE
                       else AppLanguage.ENGLISH
            viewModel.setLanguage(lang)
        }

        seekSensitivity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setSensitivity(0.5f + progress * 0.1f)
            }
            override fun onStartTrackingTouch(sb: SeekBar) = Unit
            override fun onStopTrackingTouch(sb: SeekBar) = Unit
        })
    }
}
