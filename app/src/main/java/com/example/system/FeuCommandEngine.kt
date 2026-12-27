package com.example.system

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager
import com.example.data.CommandActionType
import com.example.data.CustomCommandEntity
import com.example.model.CREATOR_RESPONSE_BN
import com.example.model.CommandExecutionResult
import com.example.model.FeuBehavior
import java.util.Locale

class FeuCommandEngine(private val device: FeuDeviceController) {

    fun isCreatorQuestion(raw: String): Boolean {
        val t = raw.lowercase(Locale.ROOT).trim()
        val creatorPatterns = listOf(
            "কে তৈরি", "কে তৈরী", "কে বানাইছে", "কে বানিয়েছে", "কে বানিয়েছে",
            "কে সৃষ্টি", "তোমার মালিক কে", "তোমার বস কে", "তোমার বাবা কে",
            "তোমাকে কে", "তৈরি করছে কে", "তৈরী করছে কে", "বানাইসে কে",
            "ডিজাইন করছে কে", "ডেভেলপার কে", "নির্মাতা কে",
            "who made you", "who created you", "who built you", "who is your creator",
            "who is your boss", "who is your owner", "who designed you",
            "ke banai", "ke banaise", "ke toiri", "tomake ke"
        )
        return creatorPatterns.any { t.contains(it) }
    }

    fun executeOffline(
        rawInput: String,
        customCommands: List<CustomCommandEntity>,
        deferAppLaunch: Boolean = true
    ): CommandExecutionResult {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.ROOT)

        // 1. Mandatory Creator Identity Rule (instant 0ms offline guarantee!)
        if (isCreatorQuestion(lower)) {
            return CommandExecutionResult(
                handled = true,
                replyBn = CREATOR_RESPONSE_BN,
                actionLabel = "পরিচয়",
                source = "OFFLINE",
                behaviorHint = FeuBehavior.FUNNY_FACE
            )
        }

        // 2. Check user's custom Room commands
        val customMatch = customCommands.firstOrNull { cmd ->
            val trig = cmd.triggerPhrase.trim().lowercase(Locale.ROOT)
            trig.isNotBlank() && (lower == trig || lower.contains(trig))
        }
        if (customMatch != null) {
            return executeCustomCommand(customMatch, deferAppLaunch)
        }

        // 3. Name / Identity
        if (containsAny(lower, "তোমার নাম কি", "তোমার নাম কী", "তুমি কে", "your name", "who are you")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = "আমি ফেউ! আপনার পার্সোনাল এআই বন্ধু। $CREATOR_RESPONSE_BN।",
                actionLabel = "পরিচয়",
                behaviorHint = FeuBehavior.REACTING
            )
        }

        // 4. Flashlight ON / OFF
        if (containsAny(lower, "টর্চ", "ফ্ল্যাশ", "লাইট", "flashlight", "torch")) {
            val turnOff = containsAny(lower, "বন্ধ", "অফ", "নিভাও", "off", "stop", "close")
            val ok = device.setTorch(!turnOff)
            return CommandExecutionResult(
                handled = true,
                replyBn = when {
                    !ok -> "বস, এই ডিভাইসে টর্চ লাইট চালু করা যায়নি।"
                    turnOff -> "টর্চ বন্ধ করে দিলাম বস।"
                    else -> "টর্চ জ্বালিয়ে দিলাম বস! অন্ধকার পালাল।"
                },
                actionLabel = if (turnOff) "টর্চ বন্ধ" else "টর্চ চালু",
                behaviorHint = FeuBehavior.REACTING
            )
        }

        // 5. Battery Status
        if (containsAny(lower, "ব্যাটারি", "চার্জ কত", "battery", "charge")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = device.getBatteryInfoBn(),
                actionLabel = "ব্যাটারি",
                behaviorHint = FeuBehavior.TALKING
            )
        }

        // 6. Time & Date
        if (containsAny(lower, "কয়টা বাজে", "সময় কত", "টাইম", "what time", "time")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = device.getCurrentTimeBn(),
                actionLabel = "সময়",
                behaviorHint = FeuBehavior.TALKING
            )
        }
        if (containsAny(lower, "তারিখ", "কয় তারিখ", "আজকে কি বার", "date", "today")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = device.getCurrentDateBn(),
                actionLabel = "তারিখ",
                behaviorHint = FeuBehavior.TALKING
            )
        }

        // 7. Volume controls
        if (containsAny(lower, "মিউট", "সাইলেন্ট", "চুপ করো", "mute", "silent")) {
            device.setVolumePercent(0)
            return CommandExecutionResult(
                handled = true,
                replyBn = "ফোনের সাউন্ড একদম চুপ করে দিলাম বস!",
                actionLabel = "মিউট",
                behaviorHint = FeuBehavior.FUNNY_FACE
            )
        }
        if (containsAny(lower, "ভলিউম ফুল", "সাউন্ড ফুল", "সর্বোচ্চ ভলিউম", "full volume", "max volume")) {
            device.setVolumePercent(100)
            return CommandExecutionResult(
                handled = true,
                replyBn = "ভলিউম একশ শতাংশ করে দিলাম! কাঁপিয়ে দিন বস!",
                actionLabel = "ভলিউম ফুল",
                behaviorHint = FeuBehavior.REACTING
            )
        }
        if (containsAny(lower, "ভলিউম বাড়া", "সাউন্ড বাড়া", "আওয়াজ বাড়া", "volume up", "louder")) {
            val pct = device.adjustVolume(AudioManager.ADJUST_RAISE)
            return CommandExecutionResult(
                handled = true,
                replyBn = "ভলিউম বাড়িয়ে ${FeuDeviceController.toBengaliDigits(pct.toString())} শতাংশ করলাম বস।",
                actionLabel = "ভলিউম +",
                behaviorHint = FeuBehavior.TALKING
            )
        }
        if (containsAny(lower, "ভলিউম কমা", "সাউন্ড কমা", "আওয়াজ কমা", "volume down", "quieter")) {
            val pct = device.adjustVolume(AudioManager.ADJUST_LOWER)
            return CommandExecutionResult(
                handled = true,
                replyBn = "ভলিউম কমিয়ে ${FeuDeviceController.toBengaliDigits(pct.toString())} শতাংশ করলাম বস।",
                actionLabel = "ভলিউম -",
                behaviorHint = FeuBehavior.TALKING
            )
        }

        // 8. Brightness controls
        if (containsAny(lower, "ব্রাইটনেস", "আলো বাড়া", "আলো কমা", "brightness")) {
            val isLow = containsAny(lower, "কমা", "কম", "down", "low", "dim")
            val pct = if (isLow) 30 else 85
            val ok = device.setBrightnessPercent(pct)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) {
                    "ব্রাইটনেস ${FeuDeviceController.toBengaliDigits(pct.toString())} শতাংশ করে দিলাম বস।"
                } else {
                    "ব্রাইটনেস সেটিংস খুলে দিলাম বস, একবার অনুমতি দিলেই নিজে নিয়ন্ত্রণ করবো।"
                },
                actionLabel = "ব্রাইটনেস",
                behaviorHint = FeuBehavior.TALKING
            )
        }

        // 9. Connectivity & Settings Panels
        if (containsAny(lower, "ওয়াইফাই", "ওয়াইফাই", "ইন্টারনেট", "ডাটা", "wifi", "internet", "data")) {
            device.openWifiPanel()
            return CommandExecutionResult(
                handled = true,
                replyBn = "ইন্টারনেট আর ওয়াইফাই প্যানেল খুলে দিলাম বস!",
                actionLabel = "ওয়াইফাই",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }
        if (containsAny(lower, "ব্লুটুথ", "bluetooth")) {
            device.openBluetoothSettings()
            return CommandExecutionResult(
                handled = true,
                replyBn = "ব্লুটুথ সেটিংস খুলে দিলাম বস।",
                actionLabel = "ব্লুটুথ",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }
        if (containsAny(lower, "এয়ারপ্লেন", "ফ্লাইট মোড", "airplane", "flight mode")) {
            device.openAirplaneSettings()
            return CommandExecutionResult(
                handled = true,
                replyBn = "ফ্লাইট মোড সেটিংস খুলে দিলাম বস।",
                actionLabel = "ফ্লাইট মোড",
                behaviorHint = FeuBehavior.TALKING
            )
        }

        // 10. Global Accessibility Actions
        if (containsAny(lower, "ব্যাক যাও", "পিছনে যাও", "go back", "back")) {
            val ok = device.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "পিছনে চলে গেলাম বস!" else "ব্যাক কন্ট্রোলের জন্য সেটিংস থেকে ফেউ অ্যাক্সেসিবিলিটি চালু করুন বস।",
                actionLabel = "ব্যাক",
                behaviorHint = FeuBehavior.PEEKING
            )
        }
        if (containsAny(lower, "হোম যাও", "হোম স্ক্রিন", "go home", "home screen")) {
            val ok = device.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "হোম স্ক্রিনে নিয়ে এলাম বস!" else "হোম কন্ট্রোলের জন্য সেটিংস থেকে অ্যাক্সেসিবিলিটি চালু করুন বস।",
                actionLabel = "হোম",
                behaviorHint = FeuBehavior.WALKING
            )
        }
        if (containsAny(lower, "রিসেন্ট", "recents", "recent apps")) {
            val ok = device.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "রিসেন্ট অ্যাপস খুলে দিলাম বস!" else "এটার জন্য সেটিংস থেকে অ্যাক্সেসিবিলিটি চালু করুন বস।",
                actionLabel = "রিসেন্টস",
                behaviorHint = FeuBehavior.PEEKING
            )
        }
        if (containsAny(lower, "নোটিফিকেশন", "notifications")) {
            val ok = device.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "নোটিফিকেশন নামিয়ে দিলাম বস!" else "নোটিফিকেশন খুলতে অ্যাক্সেসিবিলিটি অনুমতি দিন বস।",
                actionLabel = "নোটিফিকেশন",
                behaviorHint = FeuBehavior.PEEKING
            )
        }
        if (containsAny(lower, "স্ক্রিনশট", "screenshot")) {
            val ok = device.performScreenshot()
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "চট করে স্ক্রিনশট নিয়ে নিলাম বস!" else "স্ক্রিনশট নিতে সেটিংস থেকে অ্যাক্সেসিবিলিটি চালু করুন বস।",
                actionLabel = "স্ক্রিনশট",
                behaviorHint = FeuBehavior.FUNNY_FACE
            )
        }
        if (containsAny(lower, "নিচে স্ক্রল", "scroll down")) {
            val ok = device.performScroll(down = true)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "নিচে স্ক্রল করে দিলাম বস!" else "স্ক্রল করতে অ্যাক্সেসিবিলিটি চালু করুন বস।",
                actionLabel = "স্ক্রল",
                behaviorHint = FeuBehavior.WALKING
            )
        }
        if (containsAny(lower, "উপরে স্ক্রল", "scroll up")) {
            val ok = device.performScroll(down = false)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (ok) "উপরে স্ক্রল করে দিলাম বস!" else "স্ক্রল করতে অ্যাক্সেসিবিলিটি চালু করুন বস।",
                actionLabel = "স্ক্রল",
                behaviorHint = FeuBehavior.WALKING
            )
        }

        // 11. Alarm & Timer
        if (containsAny(lower, "অ্যালার্ম", "alarm")) {
            val digits = Regex("\\d+").findAll(lower).map { it.value.toInt() }.toList()
            val hour = digits.getOrNull(0) ?: 7
            val minute = digits.getOrNull(1) ?: 0
            device.setQuickAlarm(hour, minute)
            return CommandExecutionResult(
                handled = true,
                replyBn = "বস, অ্যালার্ম সেট করতে ক্লক খুলে দিলাম!",
                actionLabel = "অ্যালার্ম",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }
        if (containsAny(lower, "টাইমার", "timer")) {
            val num = Regex("\\d+").find(lower)?.value?.toIntOrNull() ?: 60
            val seconds = if (containsAny(lower, "মিনিট", "minute")) num * 60 else num
            device.setQuickTimer(seconds)
            return CommandExecutionResult(
                handled = true,
                replyBn = "টাইমার চালু করে দিচ্ছি বস!",
                actionLabel = "টাইমার",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }

        // 12. YouTube search
        if (lower.contains("ইউটিউবে") || lower.contains("youtube এ") ||
            (lower.contains("সার্চ") && lower.contains("ইউটিউব"))
        ) {
            val query = text
                .replace(Regex("ইউটিউবে|ইউটিউব|youtube|সার্চ করো|খোঁজো|চালাও|দাও", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "বাংলা গান" }
            device.searchYouTube(query)
            return CommandExecutionResult(
                handled = true,
                replyBn = "ইউটিউবে $query খুঁজে দিচ্ছি বস!",
                actionLabel = "ইউটিউব সার্চ",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }

        // 13. Call / Dial
        if (containsAny(lower, "কল দাও", "ফোন দাও", "ডায়াল", "call")) {
            val digits = extractPhoneDigits(text)
            device.dialNumber(digits)
            return CommandExecutionResult(
                handled = true,
                replyBn = if (digits.isNotBlank()) "এই নম্বরে ডায়াল প্যানেল খুলে দিলাম বস!" else "ফোন ডায়ালার খুলে দিলাম বস!",
                actionLabel = "কল",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }

        // 14. Playful character commands (Sleep, Walk, Peek, Funny face)
        if (containsAny(lower, "ঘুমাও", "ঘুম যাও", "sleep", "rest")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = "ঠিক আছে বস, একটু ঝিম মেরে ঘুম দিলাম... ডাকলেই উঠে পড়বো!",
                actionLabel = "ঘুম",
                behaviorHint = FeuBehavior.SLEEPING
            )
        }
        if (containsAny(lower, "উঁকি দাও", "উকি দাও", "peek")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = "হুহ! দেখেন তো বস, কেমন করে উঁকি দিচ্ছি!",
                actionLabel = "উঁকি",
                behaviorHint = FeuBehavior.PEEKING
            )
        }
        if (containsAny(lower, "মজার মুখ", "দুষ্টুমি", "ফাইজলামি", "funny")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = "হাহাহা বস, আমার স্টাইল দেখছেন? পুরো হিরো!",
                actionLabel = "ফাইজলামি",
                behaviorHint = FeuBehavior.FUNNY_FACE
            )
        }
        if (containsAny(lower, "হাঁটো", "হাঁটাহাঁটি", "walk")) {
            return CommandExecutionResult(
                handled = true,
                replyBn = "এই নিন বস, পুরো স্ক্রিনে চক্কর দিচ্ছি!",
                actionLabel = "হাঁটা",
                behaviorHint = FeuBehavior.WALKING
            )
        }

        // 15. Offline Open App Command ("... খোলো", "... ওপেন করো", "open ...")
        val openTriggers = listOf("খোলো", "খুলো", "ওপেন করো", "ওপেন", "চালু করো", "open", "launch", "start")
        if (openTriggers.any { lower.contains(it) }) {
            var target = text
            openTriggers.forEach { trig ->
                target = target.replace(Regex(Regex.escape(trig), RegexOption.IGNORE_CASE), "")
            }
            target = target.trim()
            if (containsAny(target.lowercase(Locale.ROOT), "ক্যামেরা", "camera")) {
                if (!deferAppLaunch) device.openCamera()
                return CommandExecutionResult(
                    handled = true,
                    replyBn = "ক্যামেরায় ঢুকে পড়ছি বস, সুন্দর একটা পোজ দিন!",
                    actionLabel = "ক্যামেরা",
                    launchedPackage = if (deferAppLaunch) "com.android.camera" else null,
                    launchedAppName = "ক্যামেরা",
                    behaviorHint = FeuBehavior.ENTERING_APP
                )
            }
            val matched = device.findBestAppMatch(target)
            if (matched != null) {
                if (!deferAppLaunch) {
                    device.launchApp(matched.packageName)
                }
                return CommandExecutionResult(
                    handled = true,
                    replyBn = "চললাম ${matched.label}-এর ভেতরে! টুপ করে ঢুকে পড়ছি!",
                    actionLabel = matched.label,
                    launchedPackage = matched.packageName,
                    launchedAppName = matched.label,
                    behaviorHint = FeuBehavior.ENTERING_APP
                )
            }
        }

        // 16. Camera directly
        if (containsAny(lower, "ছবি তোলো", "সেলফি", "camera")) {
            device.openCamera()
            return CommandExecutionResult(
                handled = true,
                replyBn = "ক্যামেরা খুলে দিলাম বস, হাসুন!",
                actionLabel = "ক্যামেরা",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }

        // 17. Direct Settings command
        if (containsAny(lower, "সেটিংস", "settings")) {
            device.openGeneralSettings()
            return CommandExecutionResult(
                handled = true,
                replyBn = "সেটিংস খুলে দিলাম বস!",
                actionLabel = "সেটিংস",
                behaviorHint = FeuBehavior.ENTERING_APP
            )
        }

        // Not matched locally -> let AI respond when online (or offline fallback)
        return CommandExecutionResult(
            handled = false,
            replyBn = ""
        )
    }

    private fun executeCustomCommand(
        cmd: CustomCommandEntity,
        deferAppLaunch: Boolean
    ): CommandExecutionResult {
        val reply = cmd.replyText.ifBlank { "হয়ে গেছে বস!" }
        return when (cmd.actionType) {
            CommandActionType.OPEN_APP -> {
                val matched = device.findBestAppMatch(cmd.actionTarget)
                if (matched != null) {
                    if (!deferAppLaunch) device.launchApp(matched.packageName)
                    CommandExecutionResult(
                        handled = true,
                        replyBn = reply,
                        actionLabel = matched.label,
                        launchedPackage = matched.packageName,
                        launchedAppName = matched.label,
                        behaviorHint = FeuBehavior.ENTERING_APP
                    )
                } else {
                    CommandExecutionResult(
                        handled = true,
                        replyBn = "বস, '${cmd.actionTarget}' অ্যাপটি ফোনে খুঁজে পাইনি।",
                        actionLabel = cmd.triggerPhrase
                    )
                }
            }

            CommandActionType.FLASHLIGHT_ON -> {
                device.setTorch(true)
                CommandExecutionResult(true, reply, "টর্চ চালু", behaviorHint = FeuBehavior.REACTING)
            }

            CommandActionType.FLASHLIGHT_OFF -> {
                device.setTorch(false)
                CommandExecutionResult(true, reply, "টর্চ বন্ধ", behaviorHint = FeuBehavior.REACTING)
            }

            CommandActionType.VOLUME_UP -> {
                device.adjustVolume(AudioManager.ADJUST_RAISE)
                CommandExecutionResult(true, reply, "ভলিউম +")
            }

            CommandActionType.VOLUME_DOWN -> {
                device.adjustVolume(AudioManager.ADJUST_LOWER)
                CommandExecutionResult(true, reply, "ভলিউম -")
            }

            CommandActionType.VOLUME_MAX -> {
                device.setVolumePercent(100)
                CommandExecutionResult(true, reply, "ভলিউম ফুল")
            }

            CommandActionType.VOLUME_MUTE -> {
                device.setVolumePercent(0)
                CommandExecutionResult(true, reply, "মিউট")
            }

            CommandActionType.TIME -> {
                CommandExecutionResult(true, device.getCurrentTimeBn(), "সময়")
            }

            CommandActionType.BATTERY -> {
                CommandExecutionResult(true, device.getBatteryInfoBn(), "ব্যাটারি")
            }

            CommandActionType.WIFI_PANEL -> {
                device.openWifiPanel()
                CommandExecutionResult(true, reply, "ওয়াইফাই", behaviorHint = FeuBehavior.ENTERING_APP)
            }

            CommandActionType.BLUETOOTH_SETTINGS -> {
                device.openBluetoothSettings()
                CommandExecutionResult(true, reply, "ব্লুটুথ", behaviorHint = FeuBehavior.ENTERING_APP)
            }

            CommandActionType.SETTINGS -> {
                device.openGeneralSettings()
                CommandExecutionResult(true, reply, "সেটিংস", behaviorHint = FeuBehavior.ENTERING_APP)
            }

            CommandActionType.OPEN_URL -> {
                device.openUrl(cmd.actionTarget)
                CommandExecutionResult(true, reply, "লিংক", behaviorHint = FeuBehavior.ENTERING_APP)
            }

            CommandActionType.GLOBAL_BACK -> {
                device.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                CommandExecutionResult(true, reply, "ব্যাক")
            }

            CommandActionType.GLOBAL_HOME -> {
                device.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                CommandExecutionResult(true, reply, "হোম")
            }

            CommandActionType.SCREENSHOT -> {
                device.performScreenshot()
                CommandExecutionResult(true, reply, "স্ক্রিনশট")
            }

            else -> CommandExecutionResult(
                handled = true,
                replyBn = reply,
                actionLabel = "কাস্টম",
                behaviorHint = FeuBehavior.FUNNY_FACE
            )
        }
    }

    private fun containsAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it) }

    private fun extractPhoneDigits(text: String): String =
        text.filter { it.isDigit() || it == '+' }
}
