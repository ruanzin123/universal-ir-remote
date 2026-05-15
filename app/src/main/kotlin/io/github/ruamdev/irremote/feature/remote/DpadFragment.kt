package io.github.ruamdev.irremote.feature.remote

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import io.github.ruamdev.irremote.R
import io.github.ruamdev.irremote.core.model.CommandKey

class DpadFragment : Fragment() {

    // Compartilha o mesmo RemoteViewModel da Activity
    private val viewModel: RemoteViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_dpad, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Botões IR — mapeados para CommandKey
        val buttonMap = mapOf(
            R.id.btn_power    to CommandKey.POWER,
            R.id.btn_vol_up   to CommandKey.VOL_UP,
            R.id.btn_vol_down to CommandKey.VOL_DOWN,
            R.id.btn_mute     to CommandKey.MUTE,
            R.id.btn_ch_up    to CommandKey.CH_UP,
            R.id.btn_ch_down  to CommandKey.CH_DOWN,
            R.id.btn_ok       to CommandKey.OK,
            R.id.btn_back     to CommandKey.BACK,
            R.id.btn_home     to CommandKey.HOME,
            R.id.btn_menu     to CommandKey.MENU,
            R.id.btn_up       to CommandKey.NAV_UP,
            R.id.btn_down     to CommandKey.NAV_DOWN,
            R.id.btn_left     to CommandKey.NAV_LEFT,
            R.id.btn_right    to CommandKey.NAV_RIGHT,
            R.id.btn_input    to CommandKey.INPUT
        )
        buttonMap.forEach { (id, key) ->
            view.findViewById<View>(id)?.setOnClickListener { viewModel.sendCommand(key) }
        }

        // Streaming — IR não controla apps, orienta usuário
        val streamingClick = { chip: Chip ->
            Snackbar.make(chip, R.string.streaming_open_manually, Snackbar.LENGTH_SHORT).show()
        }
        listOf(
            R.id.btnNetflix, R.id.btnYoutube, R.id.btnPrime,
            R.id.btnDisney, R.id.btnGlobo, R.id.btnMax
        ).forEach { id ->
            view.findViewById<Chip>(id)?.setOnClickListener { streamingClick(it as Chip) }
        }
    }
}
