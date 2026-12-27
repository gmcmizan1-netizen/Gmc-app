package com.example.system

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Path
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppItem
import com.example.service.FeuAccessibilityService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "FeuDeviceController"

class FeuDeviceController(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var torchEnabled = false

    private val appAliases: Map<String, List<String>> = mapOf(
        "youtube" to listOf("youtube", "ইউটিউব", "ইউ টিউব", "yt", "video"),
        "whatsapp" to listOf("whatsapp", "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ", "হোয়াটস অ্যাপ", "ওয়াটসঅ্যাপ"),
        "facebook" to listOf("facebook", "ফেসবুক", "ফেস বুক", "fb"),
        "messenger" to listOf("messenger", "মেসেঞ্জার", "ম্যাসেঞ্জার"),
        "instagram" to listOf("instagram", "ইনস্টাগ্রাম", "ইন্সটাগ্রাম", "insta"),
        "tiktok" to listOf("tiktok", "টিকটক", "টিক টক"),
        "chrome" to listOf("chrome", "ক্রোম", "ব্রাউজার", "browser"),
        "camera" to listOf("camera", "ক্যামেরা", "ক্যাম"),
        "gallery" to listOf("gallery", "photos", "গ্যালারি", "ছবি", "ফটো"),
        "maps" to listOf("maps", "google maps", "ম্যাপ", "ম্যাপস", "মানচিত্র"),
        "settings" to listOf("settings", "সেটিংস", "সেটিং"),
        "calculator" to listOf("calculator", "ক্যালকুলেটর", "হিসাব"),
        "clock" to listOf("clock", "alarm", "ঘড়ি", "ঘড়ি", "অ্যালার্ম"),
        "calendar" to listOf("calendar", "ক্যালেন্ডার", "তারিখ"),
        "messages" to listOf("messages", "sms", "মেসেজ", "ম্যাসেজ", "এসএমএস"),
        "phone" to listOf("phone", "dialer", "ফোন", "ডায়ালার", "ডায়ালার", "কল"),
        "play store" to listOf("play store", "playstore", "প্লে স্টোর", "প্লেস্টোর"),
        "gmail" to listOf("gmail", "email", "জিমেইল", "ইমেইল"),
        "spotify" to listOf("spotify", "স্পটিফাই", "গান", "মিউজিক", "music"),
        "files" to listOf("files", "file manager", "ফাইল", "ফাইল ম্যানেজার"),
        "telegram" to listOf("telegram", "টেলিগ্রাম"),
        "imo" to listOf("imo", "ইমো"),
        "notes" to listOf("notes", "keep", "নোট", "নোটস")
    )

    fun loadInstalledApps(limit: Int = 60): List<InstalledAppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query installed apps", e)
            emptyList()
        }

        return resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                InstalledAppItem(
                    label = info.loadLabel(pm)?.toString()?.trim().orEmpty(),
                    packageName = info.activityInfo.packageName,
                    icon = try {
                        info.loadIcon(pm)
                    } catch (_: Exception) {
                        null
                    }
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
            .take(limit)
            .toList()
    }

    fun findBestAppMatch(query: String): InstalledAppItem? {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return null

        val installed = loadInstalledApps(limit = 200)
        if (installed.isEmpty()) return null

        // Direct alias expansion
        val expandedTokens = mutableListOf(clean)
        for ((canonical, aliases) in appAliases) {
            if (aliases.any { clean.contains(it) || it.contains(clean) }) {
                expandedTokens.add(canonical)
                expandedTokens.addAll(aliases)
            }
        }

        // Exact label match first
        installed.firstOrNull { app ->
            val lbl = app.label.lowercase(Locale.ROOT)
            expandedTokens.any { token -> lbl == token }
        }?.let { return it }

        // Contains match
        installed.firstOrNull { app ->
            val lbl = app.label.lowercase(Locale.ROOT)
            val pkg = app.packageName.lowercase(Locale.ROOT)
            expandedTokens.any { token ->
                token.length >= 2 && (lbl.contains(token) || pkg.contains(token))
            }
        }?.let { return it }

        return null
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch $packageName", e)
            false
        }
    }

    fun setTorch(enable: Boolean): Boolean {
        return try {
            val camId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: return false
            cameraManager.setTorchMode(camId, enable)
            torchEnabled = enable
            true
        } catch (e: Exception) {
            Log.e(TAG, "Flashlight error", e)
            false
        }
    }

    fun isTorchOn(): Boolean = torchEnabled

    fun adjustVolume(direction: Int): Int {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (current * 100) / max
    }

    fun setVolumePercent(percent: Int): Int {
        val safe = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((safe / 100f) * max).toInt().coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return safe
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        if (!Settings.System.canWrite(context)) {
            openDisplaySettings()
            return false
        }
        return try {
            val value = ((percent.coerceIn(5, 100) / 100f) * 255).toInt().coerceIn(10, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Brightness error", e)
            openDisplaySettings()
            false
        }
    }

    fun getBatteryInfoBn(): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        if (pct < 0) return "ব্যাটারির তথ্য এখন পাওয়া যাচ্ছে না বস।"
        val bnPct = toBengaliDigits(pct.toString())
        return if (charging) {
            "এখন ব্যাটারি $bnPct শতাংশ আছে এবং ফোন চার্জ হচ্ছে বস!"
        } else if (pct <= 20) {
            "বস, ব্যাটারি মাত্র $bnPct শতাংশ! তাড়াতাড়ি চার্জার দিন, নাহলে আমি ঘুমিয়ে পড়বো।"
        } else {
            "বস, আপনার ফোনের ব্যাটারি এখন $bnPct শতাংশ আছে।"
        }
    }

    fun getCurrentTimeBn(): String {
        val now = Date()
        val hour24 = SimpleDateFormat("H", Locale.US).format(now).toIntOrNull() ?: 12
        val period = when (hour24) {
            in 4..5 -> "ভোর"
            in 6..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকেল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hourMin = SimpleDateFormat("h:mm", Locale.US).format(now)
        return "এখন $period ${toBengaliDigits(hourMin)} টা বাজে বস।"
    }

    fun getCurrentDateBn(): String {
        val sdf = SimpleDateFormat("d MMMM, yyyy", Locale("bn", "BD"))
        return "আজকের তারিখ হলো ${toBengaliDigits(sdf.format(Date()))} বস।"
    }

    fun openWifiPanel(): Boolean {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        return startSafeIntent(Intent(action))
    }

    fun openBluetoothSettings(): Boolean = startSafeIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openDisplaySettings(): Boolean = startSafeIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    fun openSoundSettings(): Boolean = startSafeIntent(Intent(Settings.ACTION_SOUND_SETTINGS))
    fun openGeneralSettings(): Boolean = startSafeIntent(Intent(Settings.ACTION_SETTINGS))
    fun openAirplaneSettings(): Boolean = startSafeIntent(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun openCamera(): Boolean = startSafeIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    fun openVoicePackSettings(): Boolean {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_LOCALE_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return candidates.any { startSafeIntent(it) }
    }

    fun dialNumber(rawNumber: String): Boolean {
        val digits = rawNumber.filter { it.isDigit() || it == '+' }
        val uri = if (digits.isNotBlank()) Uri.parse("tel:$digits") else Uri.parse("tel:")
        return startSafeIntent(Intent(Intent.ACTION_DIAL, uri))
    }

    fun openUrl(url: String): Boolean {
        val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        return startSafeIntent(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }

    fun searchYouTube(query: String): Boolean {
        val encoded = Uri.encode(query)
        return startSafeIntent(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded"))
        )
    }

    fun searchWeb(query: String): Boolean {
        val encoded = Uri.encode(query)
        return startSafeIntent(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
        )
    }

    fun setQuickAlarm(hour: Int, minute: Int, label: String = "ফেউ অ্যালার্ম"): Boolean {
        return startSafeIntent(
            Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
        )
    }

    fun setQuickTimer(seconds: Int, label: String = "ফেউ টাইমার"): Boolean {
        return startSafeIntent(
            Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
        )
    }

    fun performGlobalAction(action: Int): Boolean {
        val service = FeuAccessibilityService.instance ?: return false
        return try {
            service.performGlobalAction(action)
        } catch (e: Exception) {
            Log.e(TAG, "Accessibility global action failed", e)
            false
        }
    }

    fun performScroll(down: Boolean): Boolean {
        val service = FeuAccessibilityService.instance ?: return false
        return try {
            val path = Path().apply {
                if (down) {
                    moveTo(540f, 1450f)
                    lineTo(540f, 450f)
                } else {
                    moveTo(540f, 550f)
                    lineTo(540f, 1450f)
                }
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 280))
                .build()
            service.dispatchGesture(gesture, null, null)
        } catch (e: Exception) {
            Log.e(TAG, "Accessibility scroll failed", e)
            false
        }
    }

    fun performScreenshot(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    fun performLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun sendMediaKey(keyCode: Int): Boolean {
        return try {
            val eventTime = SystemClock.uptimeMillis()
            val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
            val upEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(downEvent)
            audioManager.dispatchMediaKeyEvent(upEvent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Media key dispatch failed", e)
            false
        }
    }

    fun getDeviceTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val stat = try {
            StatFs(Environment.getDataDirectory().path)
        } catch (_: Exception) {
            null
        }
        val gbDiv = 1024f * 1024f * 1024f
        val freeGb = stat?.let { (it.availableBlocksLong * it.blockSizeLong) / gbDiv } ?: 0f
        val totalGb = stat?.let { (it.blockCountLong * it.blockSizeLong) / gbDiv } ?: 0f

        val memInfo = ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.getMemoryInfo(memInfo)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)

        val (netLabel, online) = getNetworkStatus()
        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = charging,
            batteryTempC = tempRaw / 10f,
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            availableRamMb = availRamMb,
            totalRamMb = totalRamMb,
            networkLabelBn = netLabel,
            isOnline = online
        )
    }

    private fun getNetworkStatus(): Pair<String, Boolean> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return "অফলাইন" to false
            val network = cm.activeNetwork ?: return "অফলাইন" to false
            val caps = cm.getNetworkCapabilities(network) ?: return "অফলাইন" to false
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "ওয়াইফাই" to true
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "মোবাইল ডাটা" to true
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ইথারনেট" to true
                else -> "সংযুক্ত" to true
            }
        } catch (_: Exception) {
            "অফলাইন" to false
        }
    }

    fun getDeviceHealthBn(): String {
        val t = getDeviceTelemetry()
        val batt = if (t.batteryPercent >= 0) "${toBengaliDigits(t.batteryPercent.toString())}%" else "অজানা"
        val temp = toBengaliDigits(String.format(Locale.US, "%.1f", t.batteryTempC))
        val freeStor = toBengaliDigits(String.format(Locale.US, "%.1f", t.freeStorageGb))
        val freeRam = toBengaliDigits(t.availableRamMb.toString())
        return "বস, আপনার ফোনের অবস্থা: ব্যাটারি $batt (তাপমাত্রা $temp°C), ফ্রি স্টোরেজ $freeStor জিবি, ফ্রি র‍্যাম $freeRam এমবি, এবং নেটওয়ার্ক ${t.networkLabelBn}।"
    }

    fun getMorningBriefBn(): String {
        val time = getCurrentTimeBn()
        val date = getCurrentDateBn()
        val t = getDeviceTelemetry()
        val batt = if (t.batteryPercent >= 0) "${toBengaliDigits(t.batteryPercent.toString())} শতাংশ" else "ঠিক আছে"
        val freeStor = toBengaliDigits(String.format(Locale.US, "%.1f", t.freeStorageGb))
        return "শুভ দিন বস! $time $date ব্যাটারি $batt, ফ্রি স্টোরেজ $freeStor জিবি, নেটওয়ার্ক ${t.networkLabelBn}। বলুন আজ কী সাহায্য করবো?"
    }

    fun readClipboardBn(): String {
        return try {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = cb?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (text.isBlank()) {
                "বস, আপনার ক্লিপবোর্ড এখন খালি আছে।"
            } else {
                val preview = if (text.length > 140) text.take(140) + "..." else text
                "ক্লিপবোর্ডে লেখা আছে: $preview"
            }
        } catch (_: Exception) {
            "ক্লিপবোর্ড পড়া যায়নি বস।"
        }
    }

    fun copyToClipboard(text: String, label: String = "ফেউ উত্তর"): Boolean {
        return try {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            cb.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareText(text: String, title: String = "ফেউ থেকে শেয়ার করুন"): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Share text failed", e)
            false
        }
    }

    fun searchMaps(query: String): Boolean {
        val encoded = Uri.encode(query)
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
        if (startSafeIntent(geoIntent)) return true
        return openUrl("https://www.google.com/maps/search/?api=1&query=$encoded")
    }

    fun openSmsComposer(body: String = ""): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
        }
        return startSafeIntent(intent)
    }

    fun openHotspotSettings(): Boolean {
        val candidates = listOf(
            Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings"),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return candidates.any { startSafeIntent(it) }
    }

    fun openBatterySaverSettings(): Boolean {
        return startSafeIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) ||
            startSafeIntent(Intent(Settings.ACTION_SETTINGS))
    }

    fun openStorageSettings(): Boolean {
        return startSafeIntent(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) ||
            startSafeIntent(Intent(Settings.ACTION_SETTINGS))
    }

    private fun startSafeIntent(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not start intent: ${intent.action}", e)
            false
        }
    }

    companion object {
        fun toBengaliDigits(input: String): String {
            val map = mapOf(
                '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
                '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
            )
            return input.map { map[it] ?: it }.joinToString("")
        }

        fun toAsciiDigits(input: String): String {
            val map = mapOf(
                '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
                '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
            )
            return input.map { map[it] ?: it }.joinToString("")
        }
    }
}
