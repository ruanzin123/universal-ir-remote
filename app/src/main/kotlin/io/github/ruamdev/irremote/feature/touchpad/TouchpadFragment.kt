package io.github.ruamdev.irremote.feature.touchpad

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import io.github.ruamdev.irremote.R
import io.github.ruamdev.irremote.app
import io.github.ruamdev.irremote.util.HapticFeedback
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.feature.touchpad.dispatcher.ThrottledIrDispatcher
import io.github.ruamdev.irremote.feature.touchpad.view.TouchpadView

class TouchpadFragment : Fragment() {

    companion object {
        private const val ARG_BRAND = "brand"

        fun newInstance(brand: Brand): TouchpadFragment {
            val fragment = TouchpadFragment()
            fragment.arguments = Bundle().apply { putString(ARG_BRAND, brand.name) }
            return fragment
        }
    }

    private val viewModel: TouchpadViewModel by viewModels {
        val brand = Brand.valueOf(requireArguments().getString(ARG_BRAND)!!)
        val dispatcher = ThrottledIrDispatcher(
            transport  = requireContext().app.irTransport,
            repository = requireContext().app.irRepository,
            brand      = brand,
            scope      = lifecycleScope
        )
        TouchpadViewModel.Factory(
            dispatcher = dispatcher,
            prefs      = requireContext().app.appPreferences,
            density    = resources.displayMetrics.density
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_touchpad, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val touchpadView = view.findViewById<TouchpadView>(R.id.touchpad_view)
        val btnBack  = view.findViewById<View>(R.id.btn_back)
        val btnHome  = view.findViewById<View>(R.id.btn_home)
        val btnMenu  = view.findViewById<View>(R.id.btn_menu)

        touchpadView.onTouchRaw = { viewModel.onTouch(it) }

        btnBack.setOnClickListener  { HapticFeedback.performClick(it); viewModel.onButtonTap(CommandKey.BACK) }
        btnHome.setOnClickListener  { HapticFeedback.performClick(it); viewModel.onButtonTap(CommandKey.HOME) }
        btnMenu.setOnClickListener  { HapticFeedback.performClick(it); viewModel.onButtonTap(CommandKey.MENU) }
    }
}
