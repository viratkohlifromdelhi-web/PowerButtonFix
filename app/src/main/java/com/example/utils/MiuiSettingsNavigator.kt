package com.example.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import com.example.service.PowerKeyAccessibilityService

object MiuiSettingsNavigator {

    sealed class LaunchResult {
        data object OpenedTarget : LaunchResult()
        data object FellBackToAppInfo : LaunchResult()
        data object Failed : LaunchResult()
    }

    fun isMiuiDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        return manufacturer.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Redmi", ignoreCase = true) ||
            brand.equals("POCO", ignoreCase = true)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isAccessibilityEnabledInSettings(context: Context): Boolean {
        val expected = ComponentName(context, PowerKeyAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val component = splitter.next()
            if (component.equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun openAccessibilitySettings(context: Context): LaunchResult {
        return launchWithFallback(
            context = context,
            candidates = listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
        )
    }

    fun openMiuiAutostart(context: Context): LaunchResult {
        val candidates = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity",
                ),
            ),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity",
                ),
            ).putExtra("extra_pkgname", context.packageName),
        )
        return launchWithFallback(context, candidates)
    }

    fun openBatteryOptimization(context: Context): LaunchResult {
        val packageUri = Uri.parse("package:${context.packageName}")
        val candidates = listOf(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).setData(packageUri),
            Intent().setComponent(
                ComponentName(
                    "com.miui.powerkeeper",
                    "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
                ),
            ).apply {
                putExtra("package_name", context.packageName)
                putExtra("package_label", "PowerRescue")
            },
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        )
        return launchWithFallback(context, candidates)
    }

    fun openAppInfo(context: Context): LaunchResult {
        val intent = appDetailsIntent(context)
        return try {
            context.startActivity(intent)
            LaunchResult.OpenedTarget
        } catch (_: Throwable) {
            LaunchResult.Failed
        }
    }

    fun openOverlaySettings(context: Context): LaunchResult {
        val packageUri = Uri.parse("package:${context.packageName}")
        return launchWithFallback(
            context = context,
            candidates = listOf(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri),
            ),
        )
    }

    fun openDisplaySettings(context: Context): LaunchResult {
        return launchWithFallback(
            context = context,
            candidates = listOf(
                Intent(Settings.ACTION_DISPLAY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            ),
        )
    }

    fun openBatterySettings(context: Context): LaunchResult {
        return launchWithFallback(
            context = context,
            candidates = listOf(
                Intent().setComponent(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.powercenter.PowerSettings",
                    ),
                ),
                Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
                Intent(Settings.ACTION_SETTINGS),
            ),
        )
    }

    private fun appDetailsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun launchWithFallback(context: Context, candidates: List<Intent>): LaunchResult {
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return LaunchResult.OpenedTarget
            } catch (_: Throwable) {
                // Xiaomi may move or restrict MIUI activities across builds — try next candidate.
            }
        }
        return try {
            context.startActivity(appDetailsIntent(context))
            LaunchResult.FellBackToAppInfo
        } catch (_: Throwable) {
            LaunchResult.Failed
        }
    }
}
