package com.example.voicecontroller

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Environment
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SmsManager
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

class VoiceCommandProcessor(private val context: Context) {

    fun lockScreen(): String {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = ComponentName(context, MyDeviceAdminReceiver::class.java)
            if (dpm.isAdminActive(admin)) {
                dpm.lockNow()
                "تم قفل الشاشة"
            } else {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                    putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "لتفعيل قفل الشاشة")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "يرجى منح صلاحية مسؤول الجهاز"
            }
        } catch (e: Exception) { "فشل قفل الشاشة" }
    }

    fun openApp(appName: String): String {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0)
        val matched = apps.find {
            pm.getApplicationLabel(it).toString().lowercase().contains(appName.lowercase())
        } ?: return "لم أجد تطبيق $appName"
        val intent = pm.getLaunchIntentForPackage(matched.packageName) ?: return "فشل فتح التطبيق"
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return "تم فتح ${pm.getApplicationLabel(matched)}"
    }

    fun exitToHome(): String {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(homeIntent)
        return "تم الخروج للشاشة الرئيسية"
    }

    fun makeCall(text: String): String {
        val target = text.substringAfter("ب").trim()
        val number = if (target.all { it.isDigit() || it == '+' }) target
        else findContactNumber(target) ?: return "لم أجد جهة الاتصال"
        return try {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "جاري الاتصال"
        } catch (e: Exception) { "فشل الاتصال" }
    }

    private fun findContactNumber(name: String): String? {
        val uri = Uri.withAppendedPath(
            android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI,
            Uri.encode(name))
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null)
        cursor?.use { if (it.moveToFirst()) return it.getString(0) }
        return null
    }

    fun sendSms(text: String): String {
        return try {
            val body = text.substringAfter(":").trim()
            val target = text.substringBefore(":").substringAfter("إلى").trim()
            val number = if (target.all { it.isDigit() }) target
            else findContactNumber(target) ?: return "لم أجد جهة الاتصال"
            SmsManager.getDefault().sendTextMessage(number, null, body, null, null)
            "تم إرسال الرسالة"
        } catch (e: Exception) { "فشل إرسال الرسالة" }
    }

    fun readNotifications(): String = NotificationListener.lastNotification

    fun toggleMusic(): String {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val key = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            am.dispatchMediaKeyEvent(key)
            "تم تبديل الموسيقى"
        } catch (e: Exception) { "فشل التحكم بالموسيقى" }
    }

    fun adjustVolume(up: Boolean): String {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI)
            if (up) "تم رفع الصوت" else "تم خفض الصوت"
        } catch (e: Exception) { "فشل تعديل الصوت" }
    }

    fun openCamera(): String {
        return try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "تم فتح الكاميرا"
        } catch (e: Exception) { "فشل فتح الكاميرا" }
    }

    fun openWifiSettings(): String {
        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "تم فتح إعدادات الواي فاي"
    }

    fun openBluetoothSettings(): String {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "تم فتح إعدادات البلوتوث"
    }

    fun openAirplaneSettings(): String {
        context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "تم فتح إعدادات الطيران"
    }

    fun setAlarm(text: String): String {
        val hour = Regex("(\\d{1,2})").find(text)?.value?.toIntOrNull() ?: return "حدد الساعة"
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, 0)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "تم ضبط المنبه على الساعة $hour"
    }

    fun openSettings(): String {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "تم فتح الإعدادات"
    }

    fun readBattery(): String {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        val level = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return "البطارية $level بالمئة"
    }

    fun currentTime(): String = "الساعة ${SimpleDateFormat("HH:mm").format(Date())}"
    fun currentDate(): String = "التاريخ ${SimpleDateFormat("dd/MM/yyyy").format(Date())}"

    fun createExcelFromVoice(cells: List<List<String>>): String {
        return try {
            val dir = File(Environment.getExternalStorageDirectory(), "Documents")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "جدول_${System.currentTimeMillis()}.xlsx")
            val wb = XSSFWorkbook()
            val sheet = wb.createSheet("Sheet1")
            cells.forEachIndexed { r, row ->
                val rowObj = sheet.createRow(r)
                row.forEachIndexed { c, v -> rowObj.createCell(c).setCellValue(v) }
            }
            file.outputStream().use { wb.write(it) }
            wb.close()
            "تم إنشاء الجدول في مجلد المستندات"
        } catch (e: Exception) { "فشل إنشاء الجدول" }
    }

    fun readLatestExcel(): String {
        return try {
            val dir = File(Environment.getExternalStorageDirectory(), "Documents")
            val latest = dir.listFiles { f -> f.extension == "xlsx" }
                ?.maxByOrNull { it.lastModified() } ?: return "لا يوجد ملف إكسل"
            val wb = WorkbookFactory.create(latest)
            val sheet = wb.getSheetAt(0)
            val sb = StringBuilder()
            for (row in sheet) {
                for (cell in row) sb.append("${cell} ")
                sb.append("\n")
            }
            wb.close()
            sb.toString().take(300)
        } catch (e: Exception) { "فشل قراءة الملف" }
    }

    fun process(command: String): String {
        val t = command.lowercase().trim()
        return when {
            t.contains("اقفل") && t.contains("شاشة") -> lockScreen()
            t.contains("اخرج") || t.contains("خروج") -> exitToHome()
            t.contains("اتصل") -> makeCall(t)
            t.contains("ارسل") && t.contains("رسالة") -> sendSms(t)
            t.contains("اقرأ") && (t.contains("اشعار") || t.contains("إشعار")) -> readNotifications()
            t.contains("شغل") && t.contains("موسيقى") -> toggleMusic()
            t.contains("اوقف") && t.contains("موسيقى") -> toggleMusic()
            t.contains("ارفع") && t.contains("صوت") -> adjustVolume(true)
            t.contains("اخفض") && t.contains("صوت") -> adjustVolume(false)
            t.contains("صور") || t.contains("التقط") -> openCamera()
            t.contains("واي فاي") || t.contains("wifi") -> openWifiSettings()
            t.contains("بلوتوث") -> openBluetoothSettings()
            t.contains("طيران") -> openAirplaneSettings()
            t.contains("منبه") -> setAlarm(t)
            t.contains("اعدادات") || t.contains("إعدادات") -> openSettings()
            t.contains("بطارية") -> readBattery()
            t.contains("الساعة") -> currentTime()
            t.contains("التاريخ") -> currentDate()
            t.contains("أنشئ جدول") || t.contains("انشئ جدول") -> {
                createExcelFromVoice(listOf(
                    listOf("الاسم", "العمر", "المدينة"),
                    listOf("أحمد", "25", "بغداد")
                ))
            }
            t.contains("اقرأ جدول") || t.contains("اقرأ ملف") -> readLatestExcel()
            t.startsWith("افتح") -> {
                val app = t.removePrefix("افتح").trim()
                when {
                    app.contains("كاميرا") -> openCamera()
                    app.contains("اعدادات") || app.contains("إعدادات") -> openSettings()
                    else -> openApp(app)
                }
            }
            else -> "لم أفهم الأمر"
        }
    }
}
