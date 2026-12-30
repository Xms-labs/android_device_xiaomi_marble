/*
 * SPDX-FileCopyrightText: 2020 The LineageOS Project
 * SPDX-FileCopyrightText: 2025 Paranoid Android
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.thermal

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.UserHandle
import android.provider.MediaStore
import android.telecom.TelecomManager
import androidx.annotation.StringRes
import androidx.preference.PreferenceManager
import com.android.settingslib.applications.AppUtils.isBrowserApp
import org.lineageos.settings.R
import org.lineageos.settings.utils.FileUtils
import org.lineageos.settings.utils.Logging

/**
 * Helper utility class for per-app thermal profiles.
 * Thermal management is always active automatically without requiring a master toggle.
 */
class ThermalUtils
private constructor(
    private val context: Context,
) {
    private val sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context)
    private val serviceIntent = Intent(context, ThermalService::class.java)

    var value: String = readValue()
        set(value) {
            if (field == value) return
            field = value
            writeValue(value)
        }

    fun startService() {
        Logging.d(TAG, "startService (auto-active)")
        context.startServiceAsUser(serviceIntent, UserHandle.CURRENT)
    }

    private fun writeValue(value: String) {
        Logging.d(TAG, "writing pref value: $value")
        sharedPrefs.edit().putString(THERMAL_CONTROL, value).apply()
    }

    private fun readValue(): String = sharedPrefs.getString(THERMAL_CONTROL, null) ?: DEFAULT_VALUE

    fun writePackage(packageName: String, mode: Int) {
        Logging.d(TAG, "writePackage: $packageName -> $mode")
        val cleaned = value.replace("$packageName,", "")
        val modes = cleaned.split(":").toMutableList()
        if (mode < modes.size) {
            modes[mode] += "$packageName,"
        }
        value = modes.joinToString(":")
        startService()
    }

    fun getStateForPackage(packageName: String): ThermalState {
        val modes = value.split(":")
        return ThermalState.entries.find { state ->
            state.id < modes.size && modes[state.id].contains("$packageName,")
        } ?: getDefaultStateForPackage(packageName)
    }

    /** Count of packages explicitly customized by the user in preferences. */
    fun getCustomizedCount(): Int {
        val modes = value.split(":")
        var count = 0
        for (mode in modes) {
            val eqIdx = mode.indexOf('=')
            if (eqIdx == -1 || eqIdx + 1 >= mode.length) continue
            val pkgs = mode.substring(eqIdx + 1).split(",")
            count += pkgs.count { it.isNotBlank() }
        }
        return count
    }

    fun resetProfiles() {
        Logging.d(TAG, "resetProfiles")
        value = DEFAULT_VALUE
    }

    fun setDefaultThermalProfile() {
        Logging.d(TAG, "setDefaultThermalProfile")
        FileUtils.writeLine(THERMAL_SCONFIG, THERMAL_STATE_DEFAULT)
    }

    fun setIdleProfile() {
        Logging.d(TAG, "setIdleProfile")
        FileUtils.writeLine(THERMAL_SCONFIG, ThermalState.DEFAULT.config)
    }

    fun setThermalProfile(packageName: String) {
        if (packageName.isEmpty()) {
            Logging.d(TAG, "setThermalProfile: packageName is empty")
            return
        }
        val state = getStateForPackage(packageName)
        Logging.d(TAG, "setThermalProfile: $packageName -> $state")
        FileUtils.writeLine(THERMAL_SCONFIG, state.config)
    }

    private fun getDefaultStateForPackage(packageName: String): ThermalState {
        runCatching { context.packageManager.getApplicationInfo(packageName, 0) }
            .onSuccess {
                when (it.category) {
                    ApplicationInfo.CATEGORY_GAME -> return ThermalState.GAMING
                    ApplicationInfo.CATEGORY_VIDEO -> return ThermalState.VIDEO
                    ApplicationInfo.CATEGORY_MAPS -> return ThermalState.NAVIGATION
                }
            }
            .onFailure {
                return ThermalState.DEFAULT
            }

        return when {
            GAMING_PACKAGES.contains(packageName) -> ThermalState.GAMING
            NAVIGATION_PACKAGES.contains(packageName) -> ThermalState.NAVIGATION
            VIDEO_CALL_PACKAGES.contains(packageName) -> ThermalState.VIDEOCALL
            BENCHMARKING_PACKAGES.contains(packageName) -> ThermalState.BENCHMARK
            context.getSystemService(TelecomManager::class.java)
                ?.defaultDialerPackage == packageName -> ThermalState.DIALER
            isBrowserApp(context, packageName, UserHandle.myUserId()) -> ThermalState.BROWSER
            isCameraApp(packageName) -> ThermalState.CAMERA
            else -> ThermalState.DEFAULT
        }
    }

    private fun isCameraApp(packageName: String): Boolean {
        val cameraIntent =
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).setPackage(packageName)
        val activities =
            context.packageManager.queryIntentActivitiesAsUser(
                cameraIntent,
                PackageManager.MATCH_ALL,
                UserHandle.myUserId(),
            )
        return activities.any { it.activityInfo != null }
    }

    enum class ThermalState(
        val id: Int,
        val config: String,
        val prefix: String,
        @StringRes val label: Int,
    ) {
        DEFAULT(8, "0", "thermal.default=", R.string.thermal_default),
        GAMING(4, "23", "thermal.gaming=", R.string.thermal_gaming),
        BENCHMARK(0, "10", "thermal.benchmark=", R.string.thermal_benchmark),
        CAMERA(2, "12", "thermal.camera=", R.string.thermal_camera),
        VIDEO(7, "21", "thermal.video=", R.string.thermal_video),
        VIDEOCALL(6, "4", "thermal.streaming=", R.string.thermal_streaming),
        BROWSER(1, "11", "thermal.browser=", R.string.thermal_browser),
        NAVIGATION(5, "19", "thermal.navigation=", R.string.thermal_navigation),
        DIALER(3, "8", "thermal.dialer=", R.string.thermal_dialer),
    }

    companion object {
        private const val TAG = "ThermalUtils"
        private const val THERMAL_CONTROL = "thermal_control_v2"

        private const val THERMAL_SCONFIG = "/sys/class/thermal/thermal_message/sconfig"
        private const val THERMAL_STATE_DEFAULT = "20" // thermal-mgame.conf

        private val DEFAULT_VALUE = ThermalState.entries
            .sortedBy { it.id }
            .joinToString(":") { "${it.prefix}," }

        private val NAVIGATION_PACKAGES = arrayOf(
            "com.google.android.apps.maps",
            "com.google.android.apps.mapslite",
            "com.waze",
        )
        private val VIDEO_CALL_PACKAGES = arrayOf(
            "com.google.android.apps.tachyon",
            "us.zoom.videomeetings",
            "com.microsoft.teams",
            "com.skype.raider",
        )
        private val BENCHMARKING_PACKAGES = arrayOf(
            "com.primatelabs.geekbench5",
            "com.primatelabs.geekbench6",
            "com.antutu.ABenchMark",
            "com.futuremark.dmandroid.application",
            "com.futuremark.pcmark.android.benchmark",
            "com.glbenchmark.glbenchmark27",
            "com.texts.throttlebench",
            "skynet.cputhrottlingtest",
        )
        private val GAMING_PACKAGES = arrayOf(
            "com.tencent.ig",
            "com.pubg.imobile",
            "com.dts.freefireth",
            "com.activision.callofduty.shooter",
            "com.riotgames.league.wildrift",
            "com.mojang.minecraftpe",
            "com.roblox.client",
        )

        @Volatile private var instance: ThermalUtils? = null

        @JvmStatic
        fun getInstance(context: Context) =
            instance ?: synchronized(this) {
                instance ?: ThermalUtils(context.applicationContext).also { instance = it }
            }
    }
}
