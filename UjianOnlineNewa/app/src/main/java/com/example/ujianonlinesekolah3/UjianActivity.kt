package com.example.ujianonlinesekolah3

import android.annotation.SuppressLint
import android.content.*
import android.media.MediaPlayer
import android.media.AudioManager
import android.os.*
import android.text.InputType
import android.view.KeyEvent
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.content.ClipData

class UjianActivity : AppCompatActivity() {

    private val PASSWORD_GURU = "21233234"

    private val LOCK_DURATION = 5 * 60 * 60 * 1000L
    private val ALARM_SHORT = 10 * 1000L
    private val ALARM_LONG = 5 * 60 * 1000L
    private val EXIT_DELAY = 3000L

    private lateinit var timer: CountDownTimer
    private lateinit var clipboard: ClipboardManager
    private lateinit var audioManager: AudioManager

    // 🔥 ALARM SYSTEM
    private var mediaPlayer: MediaPlayer? = null
    private var alarmHandler: Handler? = null
    private var alarmRunnable: Runnable? = null
    private var isKioskActive = false

    private var originalVolume = 0
    private var sudahPeringatan = false
    private var durasiUjian: Long = 90 * 60 * 1000L
    private var WARNING_TIME = 30 * 60 * 1000L

    private var isAllowedExit = false
    private var isCheat = false

    // ===============================
    // 🔊 ALARM (FIX TOTAL)
    // ===============================
    private fun playAlarm(duration: Long) {
        try {
            // stop alarm sebelumnya
            alarmRunnable?.let { alarmHandler?.removeCallbacks(it) }

            mediaPlayer?.let {
                try {
                    if (it.isPlaying) it.stop()
                } catch (_: Exception) {}
                it.release()
            }

            val afd = resources.openRawResourceFd(R.raw.alarm)

            mediaPlayer = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()

                setAudioStreamType(AudioManager.STREAM_ALARM)
                isLooping = true

                prepare()
                start()
            }

            alarmHandler = Handler(Looper.getMainLooper())
            alarmRunnable = Runnable {
                mediaPlayer?.let {
                    try {
                        if (it.isPlaying) it.stop()
                    } catch (_: Exception) {}
                    it.release()
                }
                mediaPlayer = null
            }

            alarmHandler?.postDelayed(alarmRunnable!!, duration)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setVolumeMax() {
        val maxMusic = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val maxAlarm = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)

        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxMusic, 0)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxAlarm, 0)
    }

    private fun restoreVolume() {
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
    }

    // ===============================
    // cek baterai
    // ===============================
    private fun checkBatteryLevel() {
        val batteryManager = getSystemService(BATTERY_SERVICE) as android.os.BatteryManager
        val level = batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)

        if (level <= 20) {
            AlertDialog.Builder(this)
                .setTitle("Peringatan Baterai")
                .setMessage("Baterai Anda lemah ($level%).\nSilakan charge HP agar ujian tidak terganggu.")
                .setCancelable(false)
                .setPositiveButton("OK", null)
                .show()
        }
    }

    // ===============================
    // hapus cache
    // ===============================
    private fun clearWebViewData() {
        try {
            val webView = findViewById<WebView>(R.id.webViewUjian)

            webView.clearCache(true)
            webView.clearHistory()
            webView.clearFormData()

            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            android.webkit.CookieManager.getInstance().flush()

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ===============================
    // CLIPBOARD
    // ===============================
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val emptyClip = ClipData.newPlainText("", "")
        clipboard.setPrimaryClip(emptyClip)

        setVolumeMax()
        playAlarm(ALARM_SHORT)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )

        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        setContentView(R.layout.activity_ujian)

        checkBatteryLevel()
        
        try {
            startLockTask()
            isKioskActive = true
        } catch (_: Exception) {}

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)

        durasiUjian = intent.getLongExtra("durasi", durasiUjian)

        clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.addPrimaryClipChangedListener(clipListener)

        val webView = findViewById<WebView>(R.id.webViewUjian)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
        }
        webView.webViewClient = WebViewClient()

        val url = intent.getStringExtra("url") ?: ""
        webView.loadUrl(url)

        webView.setOnLongClickListener { true }
        webView.isLongClickable = false

        timer = object : CountDownTimer(durasiUjian, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                if (millisUntilFinished <= WARNING_TIME && !sudahPeringatan) {
                    sudahPeringatan = true
                    showWarningDialog("⚠️ Waktu tersisa 30 menit!")
                }
            }

            override fun onFinish() {
                showFinishDialog()
            }
        }.start()
    }

    // ===============================
    // ALERT
    // ===============================
    private fun showWarningDialog(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Peringatan")
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showFinishDialog() {
        AlertDialog.Builder(this)
            .setTitle("Waktu Habis")
            .setMessage("Ujian telah selesai")
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ ->
                isAllowedExit = true
                keluarAman()
            }
            .show()
    }

    // ===============================
    // DETEKSI CURANG
    // ===============================
    override fun onPause() {
        super.onPause()

        if (!isAllowedExit) {
            isCheat = true
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        if (isInMultiWindowMode && !isAllowedExit) {
            triggerCheat()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isKioskActive) {
            try {
                startLockTask()
                isKioskActive = true
            } catch (_: Exception) {}
        }
        if (isCheat && !isAllowedExit) {
            triggerCheat()
        }
    }

    private fun triggerCheat() {
        isCheat = true

        setVolumeMax()
        playAlarm(ALARM_LONG)

        val prefs = getSharedPreferences("exam", MODE_PRIVATE)
        val lockTime = System.currentTimeMillis() + LOCK_DURATION
        prefs.edit().putLong("locked_until", lockTime).apply()

        Toast.makeText(this, "ANDA TERDETEKSI TIDAK JUJUR!", Toast.LENGTH_LONG).show()

        Handler(Looper.getMainLooper()).postDelayed({
            keluarPaksa()
        }, EXIT_DELAY)
    }

    private fun keluarPaksa() {
        isCheat = false

        if (::timer.isInitialized) timer.cancel()

        clipboard.removePrimaryClipChangedListener(clipListener)

        clearWebViewData()

        mediaPlayer?.release()
        mediaPlayer = null

        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)

        finish()
    }

    // ===============================
    // BACK (PASSWORD GURU)
    // ===============================
    @SuppressLint("MissingSuperCall")
    override fun onBackPressed() {
        val input = EditText(this)
        input.inputType =
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("Mode Guru")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ ->
                if (input.text.toString() == PASSWORD_GURU) {
                    isAllowedExit = true
                    keluarAman()
                } else {
                    setVolumeMax()
                    playAlarm(ALARM_SHORT)
                    Toast.makeText(this, "Password salah!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        ) {
            setVolumeMax()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun keluarAman() {
        if (::timer.isInitialized) timer.cancel()

        try {
            stopLockTask()
            isKioskActive = false
        } catch (_: Exception) {}

        clipboard.removePrimaryClipChangedListener(clipListener)
        restoreVolume()

        clearWebViewData()

        mediaPlayer?.release()
        mediaPlayer = null

        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()

        try {
            stopLockTask()
            isKioskActive = false
        } catch (_: Exception) {}

        if (::timer.isInitialized) timer.cancel()

        mediaPlayer?.release()
        mediaPlayer = null

        if (::clipboard.isInitialized) {
            clipboard.removePrimaryClipChangedListener(clipListener)
        }
    }
}