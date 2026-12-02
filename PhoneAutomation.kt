package com.example.automation

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.AlarmClock
import android.provider.MediaStore
import android.widget.Toast
import com.example.service.PanduAccessibilityService
import java.io.File
import java.net.URLEncoder

enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    MINECRAFT_VIVID("Blocky Vivid"),
    WARM_SUNSET("Sunset"),
    CYBER_CYAN("Cyber Cyan"),
    NOIR_MONO("Noir B&W")
}

object PhoneAutomation {

    fun openWhatsApp(context: Context, message: String? = null, phone: String? = null): String {
        return try {
            if (!phone.isNullOrBlank()) {
                val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
                val encodedMsg = URLEncoder.encode(message.orEmpty(), "UTF-8")
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/$cleanPhone?text=$encodedMsg")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                "WhatsApp chat khol diya bhai!"
            } else if (!message.isNullOrBlank()) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage("com.whatsapp")
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(sendIntent)
                "WhatsApp pe message bhejne ke liye screen khol di bhai!"
            } else {
                val launch = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) {
                    context.startActivity(launch)
                    "WhatsApp khol diya bhai!"
                } else {
                    "Bhai phone me WhatsApp install nahi dikh raha!"
                }
            }
        } catch (e: Exception) {
            "WhatsApp kholne me dikkat aayi: ${e.localizedMessage}"
        }
    }

    fun openYouTube(context: Context, searchQuery: String? = null): String {
        return try {
            if (!searchQuery.isNullOrBlank()) {
                val encoded = URLEncoder.encode(searchQuery, "UTF-8")
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                "YouTube pe '$searchQuery' chala diya bhai!"
            } else {
                val launch = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) {
                    context.startActivity(launch)
                    "YouTube khol diya bhai!"
                } else {
                    val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(web)
                    "YouTube browser me khol diya bhai!"
                }
            }
        } catch (e: Exception) {
            "YouTube nahi khul paya bhai: ${e.localizedMessage}"
        }
    }

    fun openInstagram(context: Context): String {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage("com.instagram.android")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                context.startActivity(launch)
                "Instagram khol diya bhai!"
            } else {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(web)
                "Instagram browser me khol diya bhai!"
            }
        } catch (e: Exception) {
            "Instagram kholne me error: ${e.localizedMessage}"
        }
    }

    fun openPackageOrFallback(context: Context, packageName: String, label: String): String {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) {
                context.startActivity(intent)
                "$label khol diya bhai!"
            } else {
                "$label phone me install nahi mila bhai!"
            }
        } catch (e: Exception) {
            "$label open fail: ${e.localizedMessage}"
        }
    }

    fun openTermuxCommand(context: Context, command: String): String {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Kali Command", command))

            val termux = context.packageManager.getLaunchIntentForPackage("com.termux")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (termux != null) {
                context.startActivity(termux)
                "Command clipboard pe copy karke Termux khol diya bhai! Bas paste karke Enter daba do."
            } else {
                Toast.makeText(context, "Command copied: $command", Toast.LENGTH_SHORT).show()
                "Command copy ho gaya bhai! Termux install nahi hai, Play Store/F-Droid se Termux daal sakte ho."
            }
        } catch (e: Exception) {
            "Termux launch error: ${e.localizedMessage}"
        }
    }

    fun setAlarm(context: Context, hour: Int, minute: Int, label: String = "Pandu Alarm"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            String.format("Bhai %02d:%02d ka alarm set karne ke liye Clock khol diya!", hour, minute)
        } catch (e: Exception) {
            "Alarm app nahi khul paya: ${e.localizedMessage}"
        }
    }

    fun scrollScreen(up: Boolean): String {
        val service = PanduAccessibilityService.instance
        return if (service != null) {
            val ok = if (up) service.scrollUp() else service.scrollDown()
            if (ok) {
                if (up) "Screen upar scroll kar diya bhai!" else "Screen neeche scroll kar diya bhai!"
            } else {
                "Scroll gesture abhi support nahi hua is screen pe."
            }
        } else {
            "Scroll ke liye Settings me 'PANDU Automation Agent' Accessibility ON karo bhai!"
        }
    }

    fun saveWorkspaceFileToDisk(context: Context, fileName: String, content: String): File {
        val dir = File(context.filesDir, "pandu_workspace")
        if (!dir.exists()) dir.mkdirs()
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "output.txt" }
        val file = File(dir, safeName)
        file.writeText(content)
        return file
    }

    fun applyPhotoFilter(
        source: Bitmap,
        preset: PhotoFilterPreset,
        brightness: Float = 0f,
        contrast: Float = 1f
    ): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cm = ColorMatrix()

        when (preset) {
            PhotoFilterPreset.ORIGINAL -> Unit
            PhotoFilterPreset.MINECRAFT_VIVID -> cm.setSaturation(1.45f)
            PhotoFilterPreset.WARM_SUNSET -> cm.set(
                floatArrayOf(
                    1.2f, 0f, 0f, 0f, 15f,
                    0f, 1.05f, 0f, 0f, 5f,
                    0f, 0f, 0.85f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilterPreset.CYBER_CYAN -> cm.set(
                floatArrayOf(
                    0.85f, 0f, 0f, 0f, 0f,
                    0f, 1.15f, 0f, 0f, 10f,
                    0f, 0f, 1.3f, 0f, 20f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilterPreset.NOIR_MONO -> cm.setSaturation(0f)
        }

        val adjust = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(adjust)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return result
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, titlePrefix: String = "PanduEdit"): Uri? {
        val fileName = "${titlePrefix}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PanduMobile")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }
}
