package com.example.voicecontroller

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvLastCommand: TextView
    private lateinit var tvLastResult: TextView
    private lateinit var btnSpeak: FloatingActionButton
    private lateinit var rvHistory: RecyclerView

    private lateinit var speechHelper: SpeechRecognizerHelper
    private lateinit var processor: VoiceCommandProcessor
    private lateinit var ttsHelper: ArabicTtsHelper
    private lateinit var historyAdapter: HistoryAdapter
    private var isListening = false
    private var ttsReady = false

    private val permissions = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CAMERA,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.SEND_SMS,
        Manifest.permission.READ_CONTACTS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvLastCommand = findViewById(R.id.tvLastCommand)
        tvLastResult = findViewById(R.id.tvLastResult)
        btnSpeak = findViewById(R.id.btnSpeak)
        rvHistory = findViewById(R.id.rvHistory)

        historyAdapter = HistoryAdapter()
        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = historyAdapter

        requestPermissions()
        requestAllFilesPermissionIfNeeded()

        processor = VoiceCommandProcessor(this)
        ttsHelper = ArabicTtsHelper(this)
        ttsHelper.init()
        ttsReady = true

        speechHelper = SpeechRecognizerHelper(
            context = this,
            onResult = { command -> handleCommand(command) },
            onError = { err ->
                isListening = false
                btnSpeak.setImageResource(android.R.drawable.ic_btn_speak_now)
                tvStatus.text = "خطأ: $err"
                if (err != "صلاحية الميكروفون مرفوضة") restartListening()
            },
            onReady = { tvStatus.text = "أسمعك..." }
        )

        btnSpeak.setOnClickListener {
            if (!isListening) startListening() else stopListening()
        }
    }

    private fun startListening() {
        tvStatus.text = "جاري الاستماع..."
        btnSpeak.setImageResource(android.R.drawable.ic_media_pause)
        speechHelper.startListening()
        isListening = true
    }

    private fun stopListening() {
        speechHelper.stopListening()
        isListening = false
        btnSpeak.setImageResource(android.R.drawable.ic_btn_speak_now)
        tvStatus.text = "جاهز — قل أمرك"
    }

    private fun restartListening() {
        btnSpeak.postDelayed({
            if (!isListening) startListening()
        }, 100)
    }

    private fun handleCommand(command: String) {
        isListening = false
        btnSpeak.setImageResource(android.R.drawable.ic_btn_speak_now)
        tvLastCommand.text = command
        tvStatus.text = "النتيجة:"
        val result = processor.process(command)
        tvLastResult.text = result
        historyAdapter.add(command, result)
        rvHistory.smoothScrollToPosition(0)
        if (ttsReady) ttsHelper.speak(result)
        restartListening()
    }

    private fun requestPermissions() {
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 100)
        }
    }

    private fun requestAllFilesPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                } catch (_: Exception) {}
            }
        }
    }

    override fun onDestroy() {
        speechHelper.destroy()
        ttsHelper.shutdown()
        super.onDestroy()
    }
}
