package com.pereiranord.ilhadinamica.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import com.pereiranord.ilhadinamica.R

enum class EventCategory(@StringRes val title: Int) {
    OTHER(R.string.cat_other),
    BATTERY(R.string.cat_battery),
    SAVER(R.string.cat_saver),
    WIFI(R.string.cat_wifi),
    VPN(R.string.cat_vpn),
    AUDIO(R.string.cat_audio),
    AIRPLANE(R.string.cat_airplane),
    LOCATION(R.string.cat_location),
    SOUND(R.string.cat_sound),
    DISPLAY(R.string.cat_display),
    ROTATION(R.string.cat_rotation),
    USB(R.string.cat_usb),
    HOTSPOT(R.string.cat_hotspot),
    PRIVACY(R.string.cat_privacy),
}

/**
 * Short notices ("mini capsule events") the island shows when something changes in the system.
 * [defaultOn] marks the few that are on after installing; everything else starts off.
 */
enum class SystemEvent(
    val category: EventCategory,
    @StringRes val title: Int,
    @StringRes val summary: Int,
    @StringRes val shortText: Int,
    val icon: ImageVector,
    val tint: Color,
    val defaultOn: Boolean = false,
) {
    UNLOCKED(EventCategory.OTHER, R.string.ev_unlock, R.string.ev_unlock_d, R.string.cap_unlocked, Icons.Rounded.LockOpen, Color(0xFF7CC4FF)),
    CHARGING_ON(EventCategory.BATTERY, R.string.ev_charge_on, R.string.ev_charge_on_d, R.string.cap_charging, Icons.Rounded.Bolt, Color(0xFF5EE6A8), true),
    CHARGING_OFF(EventCategory.BATTERY, R.string.ev_charge_off, R.string.ev_charge_off_d, R.string.cap_unplugged, Icons.Rounded.PowerOff, Color(0xFFB8BEC5)),
    BATTERY_LOW(EventCategory.BATTERY, R.string.ev_battery_low, R.string.ev_battery_low_d, R.string.cap_low_battery, Icons.Rounded.Battery1Bar, Color(0xFFFF6B7A), true),
    BATTERY_FULL(EventCategory.BATTERY, R.string.ev_battery_full, R.string.ev_battery_full_d, R.string.cap_charged, Icons.Rounded.BatteryFull, Color(0xFF5EE6A8)),
    SAVER_ON(EventCategory.SAVER, R.string.ev_saver_on, R.string.ev_saver_on_d, R.string.cap_saver_on, Icons.Rounded.EnergySavingsLeaf, Color(0xFFFFC46B)),
    SAVER_OFF(EventCategory.SAVER, R.string.ev_saver_off, R.string.ev_saver_off_d, R.string.cap_saver_off, Icons.Rounded.EnergySavingsLeaf, Color(0xFFB8BEC5)),
    WIFI_ON(EventCategory.WIFI, R.string.ev_wifi_on, R.string.ev_wifi_on_d, R.string.cap_wifi_on, Icons.Rounded.Wifi, Color(0xFF7CC4FF)),
    WIFI_OFF(EventCategory.WIFI, R.string.ev_wifi_off, R.string.ev_wifi_off_d, R.string.cap_wifi_off, Icons.Rounded.WifiOff, Color(0xFFFF8FA0)),
    VPN_ON(EventCategory.VPN, R.string.ev_vpn_on, R.string.ev_vpn_on_d, R.string.cap_vpn_on, Icons.Rounded.VpnLock, Color(0xFFA78BFA)),
    VPN_OFF(EventCategory.VPN, R.string.ev_vpn_off, R.string.ev_vpn_off_d, R.string.cap_vpn_off, Icons.Rounded.VpnKeyOff, Color(0xFFB8BEC5)),
    HEADPHONES_ON(EventCategory.AUDIO, R.string.ev_head_on, R.string.ev_head_on_d, R.string.cap_connected, Icons.Rounded.Headphones, Color(0xFF7CC4FF), true),
    HEADPHONES_OFF(EventCategory.AUDIO, R.string.ev_head_off, R.string.ev_head_off_d, R.string.cap_disconnected, Icons.Rounded.HeadsetOff, Color(0xFFB8BEC5)),
    HEADPHONES_BATTERY(EventCategory.AUDIO, R.string.ev_head_batt, R.string.ev_head_batt_d, R.string.cap_battery, Icons.Rounded.BatteryChargingFull, Color(0xFF5EE6A8)),
    BLUETOOTH_ON(EventCategory.AUDIO, R.string.ev_bt_on, R.string.ev_bt_on_d, R.string.cap_bt_on, Icons.Rounded.Bluetooth, Color(0xFF7CC4FF)),
    BLUETOOTH_OFF(EventCategory.AUDIO, R.string.ev_bt_off, R.string.ev_bt_off_d, R.string.cap_bt_off, Icons.Rounded.BluetoothDisabled, Color(0xFFB8BEC5)),
    AIRPLANE_ON(EventCategory.AIRPLANE, R.string.ev_air_on, R.string.ev_air_on_d, R.string.cap_air_on, Icons.Rounded.AirplanemodeActive, Color(0xFFFFC46B)),
    AIRPLANE_OFF(EventCategory.AIRPLANE, R.string.ev_air_off, R.string.ev_air_off_d, R.string.cap_air_off, Icons.Rounded.AirplanemodeInactive, Color(0xFFB8BEC5)),
    LOCATION_ON(EventCategory.LOCATION, R.string.ev_loc_on, R.string.ev_loc_on_d, R.string.cap_loc_on, Icons.Rounded.LocationOn, Color(0xFF5EE6A8)),
    LOCATION_OFF(EventCategory.LOCATION, R.string.ev_loc_off, R.string.ev_loc_off_d, R.string.cap_loc_off, Icons.Rounded.LocationOff, Color(0xFFB8BEC5)),
    RINGER(EventCategory.SOUND, R.string.ev_ringer, R.string.ev_ringer_d, R.string.cap_ring, Icons.Rounded.NotificationsActive, Color(0xFFFFC46B), true),
    DND_ON(EventCategory.SOUND, R.string.ev_dnd_on, R.string.ev_dnd_on_d, R.string.cap_dnd_on, Icons.Rounded.DoNotDisturbOn, Color(0xFFA78BFA), true),
    DND_OFF(EventCategory.SOUND, R.string.ev_dnd_off, R.string.ev_dnd_off_d, R.string.cap_dnd_off, Icons.Rounded.DoNotDisturbOff, Color(0xFFB8BEC5)),
    ADAPTIVE_BRIGHTNESS(EventCategory.DISPLAY, R.string.ev_bright, R.string.ev_bright_d, R.string.cap_auto, Icons.Rounded.BrightnessAuto, Color(0xFFFFC46B)),
    DARK_THEME(EventCategory.DISPLAY, R.string.ev_dark, R.string.ev_dark_d, R.string.cap_dark, Icons.Rounded.DarkMode, Color(0xFFA78BFA)),
    ROTATION_ON(EventCategory.ROTATION, R.string.ev_rot_on, R.string.ev_rot_on_d, R.string.cap_rot_on, Icons.Rounded.ScreenRotation, Color(0xFF7CC4FF)),
    ROTATION_OFF(EventCategory.ROTATION, R.string.ev_rot_off, R.string.ev_rot_off_d, R.string.cap_rot_off, Icons.Rounded.ScreenLockRotation, Color(0xFFB8BEC5)),
    USB_ON(EventCategory.USB, R.string.ev_usb_on, R.string.ev_usb_on_d, R.string.cap_usb_on, Icons.Rounded.Usb, Color(0xFF7CC4FF)),
    USB_OFF(EventCategory.USB, R.string.ev_usb_off, R.string.ev_usb_off_d, R.string.cap_usb_off, Icons.Rounded.UsbOff, Color(0xFFB8BEC5)),
    HOTSPOT_ON(EventCategory.HOTSPOT, R.string.ev_hot_on, R.string.ev_hot_on_d, R.string.cap_hot_on, Icons.Rounded.WifiTethering, Color(0xFF5EE6A8)),
    HOTSPOT_OFF(EventCategory.HOTSPOT, R.string.ev_hot_off, R.string.ev_hot_off_d, R.string.cap_hot_off, Icons.Rounded.WifiTetheringOff, Color(0xFFB8BEC5)),
    CAMERA_IN_USE(EventCategory.PRIVACY, R.string.ev_cam, R.string.ev_cam_d, R.string.cap_camera, Icons.Rounded.Videocam, Color(0xFF5EE6A8)),
    MIC_IN_USE(EventCategory.PRIVACY, R.string.ev_mic, R.string.ev_mic_d, R.string.cap_mic, Icons.Rounded.Mic, Color(0xFFFFB35C));

    val enabledPref get() = BoolPref("event.$name", defaultOn)
    /** Custom text the user typed for this notice; empty means the default text. */
    val customTextPref get() = StringPref("event.$name.text", "")
}
