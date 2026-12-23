package com.example.taskalarm

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("alarm", Context.MODE_PRIVATE)

// Each alarm is stored as minutes after midnight
object Scheduler {
    private fun set(c: Context, key: String) =
        prefs(c).getStringSet(key, emptySet())!!.map { it.toInt() }.toSet()

    private fun store(c: Context, all: Set<Int>, off: Set<Int>) = prefs(c).edit()
        .putStringSet("alarms", all.map { it.toString() }.toSet())
        .putStringSet("off", off.map { it.toString() }.toSet())
        .remove("on").apply()

    fun all(c: Context): List<Int> {
        val p = prefs(c)
        if (p.contains("on")) { // keep the alarm saved by the earlier version
            val old = p.getInt("h", 7) * 60 + p.getInt("m", 0)
            store(c, setOf(old), if (p.getBoolean("on", false)) emptySet() else setOf(old))
        }
        return set(c, "alarms").sorted()
    }

    fun isOn(c: Context, t: Int) = t !in set(c, "off")

    fun put(c: Context, t: Int, on: Boolean) {
        all(c)
        store(c, set(c, "alarms") + t, if (on) set(c, "off") - t else set(c, "off") + t)
        if (on) schedule(c) else cancel(c, t)
    }

    fun delete(c: Context, t: Int) {
        cancel(c, t)
        store(c, set(c, "alarms") - t, set(c, "off") - t)
    }

    private fun pending(c: Context, t: Int) = PendingIntent.getBroadcast(
        c, 100 + t, Intent(c, AlarmReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)

    fun schedule(c: Context) {
        val show = PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        all(c).filter { isOn(c, it) }.forEach { t ->
            val time = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, t / 60)
                set(Calendar.MINUTE, t % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            c.getSystemService(AlarmManager::class.java)
                .setAlarmClock(AlarmManager.AlarmClockInfo(time, show), pending(c, t))
        }
    }

    private fun cancel(c: Context, t: Int) =
        c.getSystemService(AlarmManager::class.java).cancel(pending(c, t))
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        ContextCompat.startForegroundService(c, Intent(c, AlarmService::class.java))
        Scheduler.schedule(c) // repeats daily
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) Scheduler.schedule(c)
    }
}

class AlarmService : Service() {
    private var player: MediaPlayer? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("alarm", "Alarm", NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) })
        val screen = PendingIntent.getActivity(this, 3,
            Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE)
        startForeground(1, NotificationCompat.Builder(this, "alarm")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Wake up!")
            .setContentText("Tap to complete the task")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .setOngoing(true)
            .build())
        if (player == null) {
            val chosen = prefs(this).getString("sound", null)?.let { Uri.parse(it) }
            val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            player = chosen?.let { play(it) } ?: play(fallback)
        }
        return START_STICKY
    }

    private fun play(uri: Uri): MediaPlayer? {
        val m = MediaPlayer()
        return try {
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            m.setDataSource(this, uri)
            m.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            m.isLooping = true
            m.prepare()
            m.start()
            m
        } catch (e: Exception) { m.release(); null }
    }

    override fun onDestroy() { player?.release(); player = null }
}
