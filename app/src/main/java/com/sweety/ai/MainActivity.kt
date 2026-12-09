package com.sweety.ai

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private enum class Mode { SWEETY, JARVIS, ULTRON }
    private var mode = Mode.SWEETY
    private var apiKey = ""
    private var listening = false
    private lateinit var root: LinearLayout
    private lateinit var transcript: LinearLayout
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var modeLabel: TextView
    private lateinit var tts: TextToSpeech
    private val http = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
    private val model = "gemini-3.5-flash-lite"

    private val bg: Int get() = when(mode) {
        Mode.SWEETY -> 0xFF100D1C.toInt()
        Mode.JARVIS -> 0xFF071426.toInt()
        Mode.ULTRON -> 0xFF1B090D.toInt()
    }
    private val accent: Int get() = when(mode) {
        Mode.SWEETY -> 0xFFFF79B8.toInt()
        Mode.JARVIS -> 0xFF36C9FF.toInt()
        Mode.ULTRON -> 0xFFFF465D.toInt()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        createUi()
        append("SWEETY AI", "Namaste! Main SWEETY AI hoon. SWEETY, JARVIS ya ULTRON mode chunein. Gemini API key add karke mujhse Hindi, English ya Hinglish mein baat karein.")
    }

    private fun createUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 12)
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        val title = TextView(this).apply {
            text = "✦ SWEETY AI"
            textSize = 25f
            setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD
        }
        val keyButton = Button(this).apply {
            text = "API KEY"
            setOnClickListener { apiKeyDialog() }
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(keyButton)
        modeLabel = TextView(this).apply {
            text = "ALL-IN-ONE AI ASSISTANT"
            textSize = 11f
            setTextColor(0xFFB9C4D8.toInt())
            setPadding(2, 8, 2, 10)
        }
        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addModeButton(modes, "SWEETY", Mode.SWEETY)
        addModeButton(modes, "JARVIS", Mode.JARVIS)
        addModeButton(modes, "ULTRON", Mode.ULTRON)
        status = TextView(this).apply {
            text = "● READY"
            textSize = 12f
            setTextColor(accent)
            setPadding(2, 8, 2, 8)
        }
        val scroll = ScrollView(this)
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2, 4, 2, 8)
        }
        scroll.addView(transcript)
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val voice = Button(this).apply {
            text = "🎙 VOICE"
            setOnClickListener { startVoice() }
        }
        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                listening = false
                status.text = "● LISTENING STOPPED"
                speak("Theek hai, listening band kar di.")
            }
        }
        val photo = Button(this).apply {
            text = "🖼 PHOTO"
            setOnClickListener { pickPhoto() }
        }
        controls.addView(voice, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(photo, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(stop, LinearLayout.LayoutParams(0, -2, 1f))
        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        input = EditText(this).apply {
            hint = "Yahan message likhein..."
            setHintTextColor(0xFF9AA8BD.toInt())
            setTextColor(-1)
            textSize = 15f
            maxLines = 3
            setPadding(12, 8, 12, 8)
            setBackgroundColor(0xFF222B40.toInt())
        }
        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener { sendTyped() }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        composer.addView(send)
        root.addView(header)
        root.addView(modeLabel)
        root.addView(modes)
        root.addView(status)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(controls)
        root.addView(composer)
        setContentView(root)
        updateTheme()
    }

    private fun addModeButton(row: LinearLayout, label: String, selected: Mode) {
        val button = Button(this).apply {
            text = label
            setOnClickListener {
                mode = selected
                updateTheme()
                append("SYSTEM", "$label mode active.")
                speak("$label mode shuru ho gaya.")
            }
        }
        row.addView(button, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun updateTheme() {
        root.setBackgroundColor(bg)
        modeLabel.text = when(mode) {
            Mode.SWEETY -> "✦ FRIENDLY ALL-IN-ONE AI"
            Mode.JARVIS -> "◈ JARVIS • TACTICAL ASSISTANT"
            Mode.ULTRON -> "◉ ULTRON • ADVANCED AI MODE"
        }
        modeLabel.setTextColor(accent)
        status.setTextColor(accent)
    }

    private fun append(who: String, message: String) {
        val card = TextView(this).apply {
            text = "$who\n$message"
            textSize = 15f
            setTextColor(if (who == "YOU") 0xFFFFD8EA.toInt() else 0xFFF3F6FF.toInt())
            setPadding(13, 11, 13, 11)
            setBackgroundColor(if (who == "YOU") 0xFF3A263A.toInt() else 0xFF202B42.toInt())
        }
        transcript.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, 5, 0, 7)
        })
    }

    private fun apiKeyDialog() {
        val field = EditText(this).apply {
            hint = "Gemini API key paste karein"
            inputType = 129
            setText(apiKey)
        }
        AlertDialog.Builder(this)
            .setTitle("Gemini API Setup")
            .setMessage("API key ko private rakhein. Is starter build mein key sirf app ke current session mein rahegi.")
            .setView(field)
            .setPositiveButton("SAVE") { _, _ ->
                apiKey = field.text.toString().trim()
                status.text = if (apiKey.isNotBlank()) "● GEMINI KEY ADDED" else "● API KEY REQUIRED"
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun sendTyped() {
        val text = input.text.toString().trim()
        if (text.isNotEmpty()) {
            input.setText("")
            handleUserText(text)
        }
    }

    private fun handleUserText(text: String) {
        append("YOU", text)
        val lower = text.lowercase(Locale.ROOT)
        when {
            lower.contains("hey jarvis") -> { mode = Mode.JARVIS; updateTheme(); reply("JARVIS mode active. Kaise madad karun?") }
            lower.contains("hey ultron") -> { mode = Mode.ULTRON; updateTheme(); reply("ULTRON mode active. Command dijiye.") }
            lower.contains("stop listening") || lower.contains("sunna band") -> {
                listening = false; reply("Listening band kar di.")
            }
            lower.contains("time") || lower.contains("samay") || lower.contains("kitne baje") -> {
                reply("Abhi " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + " baj rahe hain.")
            }
            lower.contains("date") || lower.contains("tarikh") || lower.contains("aaj kya din") -> {
                reply("Aaj " + SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("hi", "IN")).format(Date()) + " hai.")
            }
            openAppCommand(lower) -> Unit
            else -> askGemini(text)
        }
    }

    private fun openAppCommand(text: String): Boolean {
        val packageName: String?
        val appName: String
        when {
            text.contains("youtube") -> { packageName = "com.google.android.youtube"; appName = "YouTube" }
            text.contains("whatsapp") -> { packageName = "com.whatsapp"; appName = "WhatsApp" }
            text.contains("chrome") || text.contains("browser") -> { packageName = "com.android.chrome"; appName = "Chrome" }
            text.contains("camera") -> {
                try {
                    startActivity(Intent("android.media.action.IMAGE_CAPTURE"))
                    reply("Camera khol raha hoon.")
                } catch (_: Exception) { reply("Camera app nahi mil rahi.") }
                return true
            }
            text.contains("settings") || text.contains("setting") -> {
                try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)); reply("Settings khol raha hoon.") }
                catch (_: Exception) { reply("Settings nahi khul payi.") }
                return true
            }
            else -> return false
        }
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            startActivity(launch)
            reply("$appName khol raha hoon.")
        } else reply("$appName is phone mein install nahi hai.")
        return true
    }

    private fun reply(text: String) {
        append(if (mode == Mode.JARVIS) "JARVIS" else if (mode == Mode.ULTRON) "ULTRON" else "SWEETY AI", text)
        speak(text)
    }

    private fun speak(text: String) {
        if (::tts.isInitialized) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sweety-${System.currentTimeMillis()}")
    }

    private fun pickPhoto() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, 73)
        } catch (_: Exception) {
            reply("Photo picker open nahi ho saka.")
        }
    }

    private fun analyzePhoto(uri: Uri) {
        try {
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: throw IOException("Photo read nahi ho saki")

            val maxSide = 1024
            val scale = minOf(1.0, maxSide.toDouble() / maxOf(bitmap.width, bitmap.height))
            val resized = if (scale < 1.0) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else bitmap

            val output = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 80, output)
            if (resized !== bitmap) resized.recycle()
            bitmap.recycle()

            val encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            reply("Photo mil gayi. Ab main ise analyze kar raha hoon...")
            askGemini("Is photo ko dhyan se analyze karo. Jo dikh raha hai uska vivaran Hindi/Hinglish mein do.", encoded)
        } catch (e: Exception) {
            reply("Photo process nahi ho saki: ${e.message ?: "Unknown error"}")
        }
    }

    private fun askGemini(prompt: String, imageBase64: String? = null) {
        if (apiKey.isBlank()) {
            reply("Gemini AI chalane ke liye pehle API KEY button se apni key add karein.")
            return
        }
        status.text = "● AI THINKING..."
        val persona = when(mode) {
            Mode.SWEETY -> "You are SWEETY AI, a friendly, helpful all-in-one assistant. Reply naturally in the user's language, especially Hindi or Hinglish."
            Mode.JARVIS -> "You are JARVIS, a concise, polite, intelligent futuristic assistant. Address the user respectfully. Reply in Hindi/Hinglish when appropriate."
            Mode.ULTRON -> "You are ULTRON mode, a confident analytical AI assistant. Be helpful and safe. Reply in the user's language."
        }
        val parts = JSONArray().put(
            JSONObject().put("text", "$persona\n\nUser: $prompt")
        )
        if (!imageBase64.isNullOrBlank()) {
            parts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", imageBase64)
                )
            )
        }
        val contents = JSONArray().put(
            JSONObject().put("role", "user").put("parts", parts)
        )
        val body = JSONObject().put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
            .toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .addHeader("x-goog-api-key", apiKey).post(body).build()
        http.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread { status.text = "● CONNECTION ERROR"; reply("Network error. Internet check karke dobara try karein.") }
            }
            override fun onResponse(call: Call, response: Response) {
                val raw = response.body?.string().orEmpty()
                val answer = try {
                    val obj = JSONObject(raw)
                    if (!response.isSuccessful) obj.optJSONObject("error")?.optString("message") ?: "API error ${response.code}"
                    else obj.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                        .getJSONArray("parts").getJSONObject(0).optString("text", "Jawab nahi mila.")
                } catch (_: Exception) { "Gemini response read nahi hua. API key aur model availability check karein." }
                runOnUiThread {
                    status.text = "● READY"
                    reply(answer)
                }
            }
        })
    }

    private fun startVoice() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Is device par speech recognition available nahi hai."); return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 71); return
        }
        listening = true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "SWEETY AI, JARVIS ya ULTRON se boliye")
        }
        try { startActivityForResult(intent, 72) } catch (_: Exception) {
            listening = false; reply("Voice input start nahi ho saka.")
        }
    }

    @Deprecated("Compatibility with Android speech input activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 73 && resultCode == RESULT_OK) {
            data?.data?.let { analyzePhoto(it) }
            return
        }
        if (requestCode == 72) {
            listening = false
            if (resultCode == RESULT_OK) {
                val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!spoken.isNullOrBlank()) handleUserText(spoken)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 71 && results.firstOrNull() == PackageManager.PERMISSION_GRANTED) startVoice()
        else if (requestCode == 71) reply("Voice ke liye microphone permission zaroori hai.")
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) tts.language = Locale("hi", "IN")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        http.dispatcher.executorService.shutdown()
        super.onDestroy()
    }
}
