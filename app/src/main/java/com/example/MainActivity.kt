package com.example

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.firebase.configureAppCheck
import com.example.ui.GoonjApp

class MainActivity : ComponentActivity() {
    private var wifiDialog: AlertDialog? = null
    private var dismissedWifiPrompt = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            GoonjApp()
        }
    }

    override fun onStart() {
        super.onStart()
        checkWifiAndPrompt()
    }

    override fun onDestroy() {
        wifiDialog?.dismiss()
        wifiDialog = null
        super.onDestroy()
    }

    private fun checkWifiAndPrompt() {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val isWifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(true)
        if (isWifiEnabled) {
            dismissedWifiPrompt = false
            wifiDialog?.dismiss()
            wifiDialog = null
            return
        }

        if (dismissedWifiPrompt || wifiDialog?.isShowing == true) return

        wifiDialog = AlertDialog.Builder(this)
            .setTitle("Wi-Fi बंद है")
            .setMessage("नज़दीकी डिवाइस से Wi-Fi Direct शेयरिंग और मैप टाइल्स लोड करने के लिए कृपया Wi-Fi चालू करें।")
            .setCancelable(true)
            .setPositiveButton("Wi-Fi सेटिंग्स खोलें") { _, _ ->
                openWifiSettings()
            }
            .setNegativeButton("अभी नहीं") { dialog, _ ->
                dismissedWifiPrompt = true
                dialog.dismiss()
            }
            .setOnCancelListener {
                dismissedWifiPrompt = true
            }
            .show()
    }

    private fun openWifiSettings() {
        val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        runCatching {
            startActivity(panelIntent)
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        }
    }
}
