package com.yesmin.ai.domain

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ActionExecutor(private val context: Context) {

    fun executeAction(action: YesminAction): String {
        return when (action.type) {
            ActionType.OPEN_APP -> openInstalledApp(action.target)
            ActionType.PLAY_YOUTUBE -> searchAndPlayYouTube(action.target)
            ActionType.TOGGLE_FLASHLIGHT -> toggleFlashlight(action.target.equals("ON", true))
            ActionType.SET_VOLUME -> adjustVolume(action.target)
            ActionType.SET_ALARM -> setDeviceAlarm(action.target, action.extra)
            ActionType.CHECK_BATTERY -> getBatteryStatus()
            ActionType.READ_TIME_DATE -> getCurrentDateTime()
            ActionType.MAKE_CALL -> initiateCall(action.target)
            ActionType.COMPOSE_SMS -> composeSms(action.target, action.extra)
            ActionType.OPEN_SETTINGS -> openSystemSettings()
            else -> ""
        }
    }

    fun openInstalledApp(appName: String): String {
        val clean = appName.trim().lowercase()
        val known = mapOf(
            "youtube" to "com.google.android.youtube",
            "youtube music" to "com.google.android.apps.youtube.music",
            "whatsapp" to "com.whatsapp",
            "instagram" to "com.instagram.android",
            "chrome" to "com.android.chrome",
            "settings" to "com.android.settings",
            "camera" to "com.android.camera",
            "contacts" to "com.android.contacts"
        )
        val pm = context.packageManager
        known[clean]?.let { pkg ->
            pm.getLaunchIntentForPackage(pkg)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
                return "$appName खोल दिया गया है।"
            }
        }
        if (clean.contains("setting")) return openSystemSettings()

        for (info in pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (pm.getApplicationLabel(info).toString().lowercase().contains(clean)) {
                pm.getLaunchIntentForPackage(info.packageName)?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                    return "${pm.getApplicationLabel(info)} खोल दिया गया है।"
                }
            }
        }
        return "माफ़ करना, '$appName' ऐप फ़ोन में नहीं मिला।"
    }

    fun searchAndPlayYouTube(query: String): String {
        return try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra(SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "YouTube पर '$query' सर्च कर रही हूँ।"
        } catch (e: Exception) {
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com{Uri.encode(query)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(web)
            "ब्राउज़र में YouTube पर '$query' खोल रही हूँ।"
        }
    }

    fun toggleFlashlight(turnOn: Boolean): String {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull() ?: return "फ़्लैशलाइट उपलब्ध नहीं है।"
            cm.setTorchMode(id, turnOn)
            if (turnOn) "टॉर्च ऑन कर दी है।" else "टॉर्च बंद कर दी है।"
        } catch (e: Exception) {
            "टॉर्च कंट्रोल करने में समस्या आई: ${e.localizedMessage}"
        }
    }

    fun adjustVolume(cmd: String): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return when (cmd.uppercase()) {
            "UP" -> { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI); "आवाज़ बढ़ा दी है।" }
            "DOWN" -> { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI); "आवाज़ कम कर दी है।" }
            "MUTE" -> { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI); "फ़ोन म्यूट कर दिया है।" }
            "MAX" -> { am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), AudioManager.FLAG_SHOW_UI); "वॉल्यूम फुल कर दिया है।" }
            else -> ""
        }
    }

    private fun setDeviceAlarm(timeStr: String, label: String): String {
        return try {
            val p = timeStr.split(":")
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, p[0].trim().toInt())
                putExtra(AlarmClock.EXTRA_MINUTES, p[1].trim().toInt())
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "YESMIN Alarm" })
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "$timeStr का अलार्म सेट कर दिया है।"
        } catch (e: Exception) { "अलार्म के लिए सही समय बताएं (जैसे 07:30)।" }
    }

    fun getBatteryStatus(): String {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return "अभी आपके फ़ोन की बैटरी ${bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}% चार्ज है।"
    }

    fun getCurrentDateTime(): String {
        val sdf = SimpleDateFormat("EEEE, dd MMMM yyyy, hh:mm a", Locale("hi", "IN"))
        return "अभी समय और तारीख है: ${sdf.format(Date())}"
    }

    private fun initiateCall(target: String): String {
        val num = resolvePhoneNumber(target) ?: target
        val perm = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val intent = Intent(if (perm) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(num)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "$target को कॉल लगा रही हूँ।"
    }

    private fun composeSms(target: String, msg: String): String {
        val num = resolvePhoneNumber(target) ?: target
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(num)}")).apply {
            putExtra("sms_body", msg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "$target के लिए SMS तैयार कर दिया है।"
    }

    private fun resolvePhoneNumber(name: String): String? {
        if (name.any { it.isDigit() }) return name
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"), null
        )?.use { if (it.moveToFirst()) return it.getString(0) }
        return null
    }

    fun openSystemSettings(): String {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        return "फ़ोन की Settings खोल दी है।"
    }
}
