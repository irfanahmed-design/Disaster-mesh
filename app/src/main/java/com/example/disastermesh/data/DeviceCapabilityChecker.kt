package com.example.disastermesh.data

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.disastermesh.model.DeviceCapabilityReport

/**
 * Evaluates actual Android hardware, memory, storage, and connectivity capabilities
 * before enabling heavy on-device AI or P2P radio features.
 */
object DeviceCapabilityChecker {

    fun evaluate(context: Context): DeviceCapabilityReport {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val availableStorageMb = (statFs.availableBytes / (1024L * 1024L)).coerceAtLeast(0L)

        val pm = context.packageManager
        val hasWifiDirect = pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        val hasWifiAware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pm.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE)
        } else {
            false
        }
        val hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val btAdapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        val hasCodedPhy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && btAdapter != null) {
            runCatching { btAdapter.isLeCodedPhySupported }.getOrDefault(false)
        } else {
            false
        }
        val hasMicrophone = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        val isOnline = isNetworkAvailable(context)

        val canRunLocalLlm = totalRamMb >= 4096L && availableStorageMb >= 2500L
        val recommendation = if (canRunLocalLlm) {
            "Device meets minimum 4 GB RAM & 2.5 GB storage for optional on-device quantized LLM; lightweight offline KB remains active as instant zero-latency fallback."
        } else {
            "Low-RAM/storage profile ($totalRamMb MB RAM, $availableStorageMb MB free): Using ultra-lightweight local Emergency Knowledge Base (<1 MB) to preserve battery & stability."
        }

        return DeviceCapabilityReport(
            totalRamMb = totalRamMb,
            availableStorageMb = availableStorageMb,
            hasWifiDirect = hasWifiDirect,
            hasWifiAware = hasWifiAware,
            hasBle = hasBle,
            hasCodedPhy = hasCodedPhy,
            hasMicrophone = hasMicrophone,
            isOnline = isOnline,
            canRunLocalLlm = canRunLocalLlm,
            recommendation = recommendation
        )
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
