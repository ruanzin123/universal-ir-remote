package io.github.ruamdev.irremote.feature.brand

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.ruamdev.irremote.R

/**
 * Shown when the device does not have an IR blaster.
 * This is a terminal screen — no retry, no navigation forward.
 * The user can only learn what an IR blaster is.
 */
class NoIrActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_no_ir)

        findViewById<MaterialButton>(R.id.btnLearnMore).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.no_ir_dialog_title))
                .setMessage(getString(R.string.no_ir_dialog_message))
                .setPositiveButton(getString(R.string.no_ir_dialog_ok)) { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }
}
