package com.pereiranord.ilhadinamica.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Vibration
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings as SysSettings
import androidx.core.content.ContextCompat
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.CardType
import com.pereiranord.ilhadinamica.data.SystemEvent
import com.pereiranord.ilhadinamica.util.AppLocale

/**
 * Listens to the system (battery, Wi-Fi, Bluetooth, sound modes...) while the island runs, and turns changes into
 * short notices and ongoing cards. Uses only public broadcasts and callbacks; none of them needs internet.
 */
class SystemMonitor(private val ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val res get() = AppLocale.wrap(ctx)
    private val receivers = mutableListOf<BroadcastReceiver>()
    private val observers = mutableListOf<ContentObserver>()
    private var netCallbacks = mutableListOf<ConnectivityManager.NetworkCallback>()
    private var started = false
    private var startedAt = 0L

    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val camera = ctx.getSystemService(CameraManager::class.java)
    private val connectivity = ctx.getSystemService(ConnectivityManager::class.java)

    // last known states, so a notice is shown only on a real change
    private var lastPlugged: Boolean? = null
    private var lastLevel = -1
    private var wifiNetworks = mutableSetOf<Network>()
    private var vpnNetworks = mutableSetOf<Network>()
    private var lastNight: Boolean? = null
    private var torchCamera: String? = null
    private var cameraBusy = mutableSetOf<String>()

    fun start() {
        if (started) return
        started = true
        startedAt = System.currentTimeMillis()
        registerBroadcasts()
        registerObservers()
        registerNetworks()
        registerAudioDevices()
        registerTorch()
        registerPrivacy()
        lastNight = isNight(ctx.resources.configuration)
        refreshLocked()
    }

    fun stop() {
        if (!started) return
        started = false
        receivers.forEach { runCatching { ctx.unregisterReceiver(it) } }
        receivers.clear()
        observers.forEach { ctx.contentResolver.unregisterContentObserver(it) }
        observers.clear()
        netCallbacks.forEach { runCatching { connectivity.unregisterNetworkCallback(it) } }
        netCallbacks.clear()
        runCatching { audio.unregisterAudioDeviceCallback(audioDevices) }
        runCatching { camera.unregisterTorchCallback(torch) }
        runCatching { camera.unregisterAvailabilityCallback(cameraAvailability) }
        if (Build.VERSION.SDK_INT >= 24) runCatching { audio.unregisterAudioRecordingCallback(recording) }
    }

    fun onConfigurationChanged(cfg: Configuration) {
        val night = isNight(cfg)
        if (lastNight != null && night != lastNight) {
            notice(SystemEvent.DARK_THEME, trailing = res.getString(if (night) R.string.cap_on else R.string.cap_off))
        }
        lastNight = night
        IslandController.updateEnv { it.copy(landscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE) }
    }

    // ------------------------------------------------------------------ broadcasts

    private fun registerBroadcasts() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(LocationManager.MODE_CHANGED_ACTION)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(ACTION_USB_STATE)
            addAction(ACTION_HOTSPOT)
            addAction(ACTION_VOLUME)
            addAction(ACTION_BT_BATTERY)
        }
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) = handle(i)
        }
        // These are system broadcasts; RECEIVER_EXPORTED is required for them to arrive on Android 14+.
        ContextCompat.registerReceiver(ctx, r, f, ContextCompat.RECEIVER_EXPORTED)
        receivers += r
    }

    private fun handle(i: Intent) {
        when (i.action) {
            Intent.ACTION_BATTERY_CHANGED -> onBattery(i)
            Intent.ACTION_POWER_CONNECTED -> Unit // handled with the level by BATTERY_CHANGED
            Intent.ACTION_POWER_DISCONNECTED -> Unit
            PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                val on = ctx.getSystemService(PowerManager::class.java).isPowerSaveMode
                IslandController.updateEnv { it.copy(powerSave = on) }
                notice(if (on) SystemEvent.SAVER_ON else SystemEvent.SAVER_OFF)
            }
            Intent.ACTION_USER_PRESENT -> {
                refreshLocked()
                notice(SystemEvent.UNLOCKED)
            }
            Intent.ACTION_SCREEN_ON -> { IslandController.updateEnv { it.copy(screenOn = true) }; refreshLocked() }
            Intent.ACTION_SCREEN_OFF -> { IslandController.updateEnv { it.copy(screenOn = false, locked = true) } }
            Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                val on = i.getBooleanExtra("state", false)
                notice(if (on) SystemEvent.AIRPLANE_ON else SystemEvent.AIRPLANE_OFF)
            }
            BluetoothAdapter.ACTION_STATE_CHANGED -> when (i.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)) {
                BluetoothAdapter.STATE_ON -> notice(SystemEvent.BLUETOOTH_ON)
                BluetoothAdapter.STATE_OFF -> notice(SystemEvent.BLUETOOTH_OFF)
            }
            LocationManager.MODE_CHANGED_ACTION -> {
                val on = ctx.getSystemService(LocationManager::class.java).let {
                    if (Build.VERSION.SDK_INT >= 28) it.isLocationEnabled else it.isProviderEnabled(LocationManager.GPS_PROVIDER)
                }
                notice(if (on) SystemEvent.LOCATION_ON else SystemEvent.LOCATION_OFF)
            }
            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                val (text, icon) = when (audio.ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> R.string.cap_silent to Icons.Rounded.NotificationsOff
                    AudioManager.RINGER_MODE_VIBRATE -> R.string.cap_vibrate to Icons.Rounded.Vibration
                    else -> R.string.cap_ring to Icons.Rounded.NotificationsActive
                }
                notice(SystemEvent.RINGER, text = res.getString(text), icon = icon)
            }
            NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                val f = ctx.getSystemService(NotificationManager::class.java).currentInterruptionFilter
                notice(if (f == NotificationManager.INTERRUPTION_FILTER_ALL) SystemEvent.DND_OFF else SystemEvent.DND_ON)
            }
            ACTION_USB_STATE -> {
                val connected = i.getBooleanExtra("connected", false)
                if (connected != lastUsb && lastUsb != null) notice(if (connected) SystemEvent.USB_ON else SystemEvent.USB_OFF)
                lastUsb = connected
            }
            ACTION_HOTSPOT -> {
                val st = i.getIntExtra("wifi_state", -1)
                if (st == 13 && !lastHotspot) notice(SystemEvent.HOTSPOT_ON)
                if (st == 11 && lastHotspot) notice(SystemEvent.HOTSPOT_OFF)
                lastHotspot = st == 13
            }
            ACTION_VOLUME -> {
                if (i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1) != AudioManager.STREAM_MUSIC) return
                val playing = (IslandController.ongoing.value[CardType.MEDIA.name] as? MediaOngoing)?.playing == true
                if (playing && com.pereiranord.ilhadinamica.data.Settings.isCardEnabled(CardType.VOLUME)) {
                    IslandController.alert(VolumeAlert(audio.getStreamVolume(AudioManager.STREAM_MUSIC), audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)))
                }
            }
            ACTION_BT_BATTERY -> {
                val level = i.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                if (level in 0..100) {
                    notice(SystemEvent.HEADPHONES_BATTERY, trailing = "$level%", level = level / 100f)
                }
            }
        }
    }

    private var lastUsb: Boolean? = null
    private var lastHotspot = false

    private fun onBattery(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isPlugged = plugged != 0
        val full = status == BatteryManager.BATTERY_STATUS_FULL || level >= 100
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> ChargeSource.AC
            BatteryManager.BATTERY_PLUGGED_USB -> ChargeSource.USB
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> ChargeSource.WIRELESS
            else -> ChargeSource.OTHER
        }
        IslandController.updateEnv { it.copy(batteryLevel = level, charging = isPlugged) }

        if (isPlugged) IslandController.setOngoing(ChargingOngoing(level, source, full))
        else IslandController.removeOngoing(CardType.CHARGING.name)

        val prev = lastPlugged
        if (prev != null && prev != isPlugged) {
            if (isPlugged) {
                val src = res.getString(
                    when (source) {
                        ChargeSource.WIRELESS -> R.string.cap_wireless
                        ChargeSource.USB -> R.string.cap_usb_charge
                        else -> R.string.cap_charging
                    }
                )
                notice(SystemEvent.CHARGING_ON, text = src, trailing = "$level%", level = level / 100f)
            } else {
                notice(SystemEvent.CHARGING_OFF, trailing = "$level%", level = level / 100f)
            }
        }
        val low = com.pereiranord.ilhadinamica.data.Settings.economyThreshold.get().coerceAtLeast(5)
        if (!isPlugged && lastLevel > low && level <= low) notice(SystemEvent.BATTERY_LOW, trailing = "$level%", level = level / 100f)
        if (isPlugged && lastLevel in 0..99 && level >= 100) notice(SystemEvent.BATTERY_FULL, trailing = "100%", level = 1f)
        lastPlugged = isPlugged
        lastLevel = level
    }

    // ------------------------------------------------------------------ settings observers

    private fun registerObservers() {
        observe(SysSettings.System.getUriFor(SysSettings.System.SCREEN_BRIGHTNESS_MODE)) {
            val auto = SysSettings.System.getInt(ctx.contentResolver, SysSettings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1
            notice(SystemEvent.ADAPTIVE_BRIGHTNESS, trailing = res.getString(if (auto) R.string.cap_on else R.string.cap_off))
        }
        observe(SysSettings.System.getUriFor(SysSettings.System.ACCELEROMETER_ROTATION)) {
            val on = SysSettings.System.getInt(ctx.contentResolver, SysSettings.System.ACCELEROMETER_ROTATION, 0) == 1
            notice(if (on) SystemEvent.ROTATION_ON else SystemEvent.ROTATION_OFF)
        }
    }

    private fun observe(uri: android.net.Uri, onChange: () -> Unit) {
        val o = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) = onChange()
        }
        ctx.contentResolver.registerContentObserver(uri, false, o)
        observers += o
    }

    // ------------------------------------------------------------------ networks

    private fun registerNetworks() {
        val wifiReq = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val wifiCb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = main.post {
                val first = wifiNetworks.isEmpty()
                wifiNetworks += network
                if (first && settled()) notice(SystemEvent.WIFI_ON)
            }.let { }
            override fun onLost(network: Network) = main.post {
                wifiNetworks -= network
                if (wifiNetworks.isEmpty()) notice(SystemEvent.WIFI_OFF)
            }.let { }
        }
        connectivity.registerNetworkCallback(wifiReq, wifiCb)
        netCallbacks += wifiCb

        val vpnReq = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val vpnCb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = main.post {
                val first = vpnNetworks.isEmpty()
                vpnNetworks += network
                if (first && settled()) notice(SystemEvent.VPN_ON)
            }.let { }
            override fun onLost(network: Network) = main.post {
                vpnNetworks -= network
                if (vpnNetworks.isEmpty()) notice(SystemEvent.VPN_OFF)
            }.let { }
        }
        connectivity.registerNetworkCallback(vpnReq, vpnCb)
        netCallbacks += vpnCb
    }

    /** Callbacks fire once for the current state right after registering; those are not news. */
    private fun settled() = System.currentTimeMillis() - startedAt > 3000

    // ------------------------------------------------------------------ headphones

    private val audioDevices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
            if (!settled()) return
            added.firstOrNull { it.isSink && it.isHeadphones() }?.let {
                notice(SystemEvent.HEADPHONES_ON, text = it.productName?.toString()?.takeIf { n -> n.isNotBlank() })
            }
        }
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) {
            removed.firstOrNull { it.isSink && it.isHeadphones() }?.let {
                notice(SystemEvent.HEADPHONES_OFF, text = it.productName?.toString()?.takeIf { n -> n.isNotBlank() })
            }
        }
    }

    private fun AudioDeviceInfo.isHeadphones(): Boolean = when (type) {
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_USB_HEADSET -> true
        else -> Build.VERSION.SDK_INT >= 31 && (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
    }

    private fun registerAudioDevices() = audio.registerAudioDeviceCallback(audioDevices, main)

    // ------------------------------------------------------------------ flashlight

    private val torch = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != torchCamera) return
            if (enabled) {
                val max = maxTorch(cameraId)
                val cur = if (Build.VERSION.SDK_INT >= 33) runCatching { camera.getTorchStrengthLevel(cameraId) }.getOrDefault(1) else 1
                IslandController.setOngoing(FlashlightOngoing(cur, max))
            } else {
                IslandController.removeOngoing(CardType.FLASHLIGHT.name)
            }
        }
        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId == torchCamera && IslandController.hasCard(CardType.FLASHLIGHT)) {
                IslandController.setOngoing(FlashlightOngoing(newStrengthLevel, maxTorch(cameraId)))
            }
        }
    }

    private fun maxTorch(id: String): Int = if (Build.VERSION.SDK_INT >= 33) {
        camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
    } else 1

    private fun registerTorch() {
        torchCamera = flashCameraId(camera)
        if (torchCamera != null) camera.registerTorchCallback(torch, main)
    }

    // ------------------------------------------------------------------ camera / microphone in use

    private val cameraAvailability = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            if (FlashlightControl.isTorchOn || QrState.scanning) return
            val was = cameraBusy.isNotEmpty()
            cameraBusy += cameraId
            IslandController.updateEnv { it.copy(cameraInUse = true) }
            if (!was && settled()) notice(SystemEvent.CAMERA_IN_USE)
        }
        override fun onCameraAvailable(cameraId: String) {
            cameraBusy -= cameraId
            if (cameraBusy.isEmpty()) IslandController.updateEnv { it.copy(cameraInUse = false) }
        }
    }

    private val recording = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
            val busy = configs.isNotEmpty()
            val was = IslandController.env.value.micInUse
            IslandController.updateEnv { it.copy(micInUse = busy) }
            if (busy && !was) notice(SystemEvent.MIC_IN_USE)
        }
    }

    private fun registerPrivacy() {
        camera.registerAvailabilityCallback(cameraAvailability, main)
        audio.registerAudioRecordingCallback(recording, main)
    }

    // ------------------------------------------------------------------ helpers

    private fun refreshLocked() {
        val km = ctx.getSystemService(KeyguardManager::class.java)
        IslandController.updateEnv { it.copy(locked = km.isKeyguardLocked) }
    }

    private fun isNight(cfg: Configuration) = (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun notice(
        e: SystemEvent,
        text: String? = null,
        trailing: String? = null,
        level: Float? = null,
        icon: androidx.compose.ui.graphics.vector.ImageVector = e.icon,
    ) {
        if (!e.enabledPref.get()) return
        val custom = e.customTextPref.get()
        val shown = custom.ifBlank { text ?: res.getString(e.shortText) }
        IslandController.alert(EventAlert(e, shown, icon, e.tint, level, trailing))
    }

    companion object {
        // Broadcasts the platform sends but does not expose as constants.
        const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
        const val ACTION_HOTSPOT = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        const val ACTION_VOLUME = "android.media.VOLUME_CHANGED_ACTION"
        const val ACTION_BT_BATTERY = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"

        @SuppressLint("NewApi")
        fun flashCameraId(cm: CameraManager): String? = runCatching {
            cm.cameraIdList.firstOrNull { id ->
                val ch = cm.getCameraCharacteristics(id)
                ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    ch.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }
}

/** Shared flags so our own flashlight / QR camera use is not reported as "camera in use". */
object QrState { @Volatile var scanning = false }
