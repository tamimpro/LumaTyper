package com.example.ui.dashboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.example.ime.LumaTyperImeService

data class ImeActivationStatus(
    val isEnabled: Boolean = false,
    val isDefault: Boolean = false
)

object ImeStatusHelper {

    fun checkStatus(context: Context): ImeActivationStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return ImeActivationStatus()

        val packageName = context.packageName
        val serviceName = LumaTyperImeService::class.java.name
        val enabledList = imm.enabledInputMethodList
        val isEnabled = enabledList.any { it.packageName == packageName }

        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ).orEmpty()

        val isDefault = defaultIme.startsWith("$packageName/") ||
            defaultIme.contains(serviceName)

        return ImeActivationStatus(
            isEnabled = isEnabled,
            isDefault = isDefault
        )
    }

    fun openEnableKeyboardSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun showInputMethodPicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}
