package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.model.FirebaseModuleStatus

object FcmArchitectureConfig {
    const val CHANNEL_SOS_CRITICAL = "panchbibi_sos_critical"
    const val CHANNEL_REPORTS = "panchbibi_reports"
    const val TOPIC_APPROVED_MEMBERS = "panchbibi_approved_members"
    const val TOPIC_ADMINS = "panchbibi_admins"
    const val PUSH_STATUS_FIRESTORE_QUEUED = "FIRESTORE_ACTIVE_FCM_REQUIRES_SETUP"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val sosChannel = NotificationChannel(
                CHANNEL_SOS_CRITICAL,
                "জরুরি SOS সতর্কতা",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "পাঁচবিবি জরুরি SOS সংকেত এবং তাৎক্ষণিক সতর্কবার্তা"
                enableVibration(true)
            }
            val reportChannel = NotificationChannel(
                CHANNEL_REPORTS,
                "জরুরি তথ্য ও রিপোর্ট স্ট্যাটাস",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "অ্যাডমিন অনুমোদন এবং রিপোর্টের অবস্থার আপডেট"
            }
            manager.createNotificationChannel(sosChannel)
            manager.createNotificationChannel(reportChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getFirebaseModuleStatuses(): List<FirebaseModuleStatus> = listOf(
        FirebaseModuleStatus(
            title = "Cloud Firestore (রিয়েল-টাইম ডেটাবেস)",
            isConfigured = true,
            statusLabel = "সক্রিয় ও সংযুক্ত",
            detail = "সদস্য প্রোফাইল, অনুমোদন, SOS সতর্কতা, নিশ্চিতকরণ ও জরুরি রিপোর্ট সরাসরি রিয়েল-টাইমে সংরক্ষিত হচ্ছে।"
        ),
        FirebaseModuleStatus(
            title = "Firebase Authentication (Google সাইন-ইন)",
            isConfigured = true,
            statusLabel = "সক্রিয় ও সংযুক্ত",
            detail = "Jetpack Credential Manager-এর মাধ্যমে নিরাপদ Google অ্যাকাউন্ট লগইন চালু রয়েছে।"
        ),
        FirebaseModuleStatus(
            title = "Email/Password Authentication",
            isConfigured = true,
            statusLabel = "অ্যাপ কোড প্রস্তুত",
            detail = "Firebase Auth লগইন, নিবন্ধন, ত্রুটি বার্তা ও পাসওয়ার্ড রিসেট অ্যাপে যুক্ত হয়েছে। Firebase Console → Authentication → Sign-in method থেকে Email/Password Provider সক্রিয় থাকলেই এটি কাজ করবে।"
        ),
        FirebaseModuleStatus(
            title = "Firebase Cloud Messaging (ব্যাকগ্রাউন্ড পুশ)",
            isConfigured = false,
            statusLabel = "কনসোল ও সার্ভার সেটআপ প্রয়োজন",
            detail = "অ্যাপ খোলা থাকলে Firestore রিয়েল-টাইম সতর্কতা কাজ করে। ব্যাকগ্রাউন্ড পুশ নোটিফিকেশনের জন্য Firebase Console-এ FCM ও Cloud Functions সেটআপ করতে হবে।"
        )
    )
}
