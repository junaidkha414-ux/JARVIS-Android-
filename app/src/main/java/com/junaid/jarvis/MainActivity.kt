package com.junaid.jarvis

import android.Manifest
import android.app.Activity
import android.provider.AlarmClock
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var answer: TextView
    private lateinit var input: EditText
    private lateinit var tts: TextToSpeech
    private var speech: SpeechRecognizer? = null
    private var wakeEnabled = false
    private val executor = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("jarvis", MODE_PRIVATE) }
    private val navy = 0xFF07111F.toInt()
    private val cyan = 0xFF35D9FF.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildUi()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(navy)
        }
        val title = TextView(this).apply {
            text = "J.A.R.V.I.S"; textSize = 30f; setTextColor(cyan); gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "PERSONAL AI • HINDI EDITION"; textSize = 11f
            setTextColor(0xFF9AB8CA.toInt()); gravity = Gravity.CENTER
        }
        val orb = TextView(this).apply {
            text = "◉"; textSize = 90f; setTextColor(cyan); gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "सिस्टम तैयार है"; textSize = 16f; setTextColor(-1); gravity = Gravity.CENTER
        }
        transcript = TextView(this).apply {
            text = "आपका आदेश यहाँ दिखाई देगा।"; textSize = 14f
            setTextColor(0xFFB8D0E0.toInt()); setPadding(8, 14, 8, 8)
        }
        answer = TextView(this).apply {
            text = "नमस्ते! मैं JARVIS हूँ। बताइए, मैं आपकी क्या मदद करूँ?"
            textSize = 16f; setTextColor(-1); setPadding(8, 8, 8, 12)
        }
        input = EditText(this).apply {
            hint = "यहाँ हिंदी में लिखें..."; setHintTextColor(0xFF8095A5.toInt())
            setTextColor(-1); setSingleLine(false); setBackgroundColor(0xFF14263A.toInt())
            setPadding(14, 10, 14, 10)
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(makeButton("🎙 बोलकर आदेश दें") { startListening(false) })
            addView(makeButton("आदेश भेजें") {
                val q = input.text.toString().trim()
                if (q.isNotEmpty()) handleCommand(q)
            })
            addView(makeButton("Hey JARVIS: चालू / बंद") {
                wakeEnabled = !wakeEnabled
                if (wakeEnabled) startListening(true) else stopListening()
                status.text = if (wakeEnabled) "Hey JARVIS मोड: ऐप खुला रहने पर सक्रिय" else "Wake mode बंद"
            })
            addView(makeButton("AI API Key सेट करें") { askApiKey() })
        }
        root.addView(title); root.addView(subtitle); root.addView(orb); root.addView(status)
        root.addView(transcript); root.addView(answer)
        root.addView(input, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(buttons)
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label; setTextColor(cyan); setBackgroundColor(0xFF17324A.toInt())
            setOnClickListener { action() }
        }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts.language = Locale("hi", "IN")
            tts.setSpeechRate(0.95f)
        }
    }

    private fun startListening(forWake: Boolean) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("इस फोन में speech recognition उपलब्ध नहीं है।"); return
        }
        stopListening()
        speech = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        speech?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = if (forWake) "Hey JARVIS सुन रहा है…" else "सुन रहा हूँ…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                if (forWake && wakeEnabled && !isFinishing) {
                    status.postDelayed({ if (wakeEnabled && !isFinishing) startListening(true) }, 1400)
                } else status.text = "फिर से बोलने के लिए माइक दबाएँ"
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isBlank()) return
                if (forWake) {
                    if (spoken.lowercase().contains("jarvis") || spoken.contains("जार्विस")) {
                        transcript.text = "आप: $spoken"
                        say("जी, बताइए।")
                        startListening(false)
                    } else if (wakeEnabled) startListening(true)
                } else {
                    transcript.text = "आप: $spoken"
                    handleCommand(spoken)
                    if (wakeEnabled) status.postDelayed({ if (wakeEnabled) startListening(true) }, 1800)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try { speech?.startListening(intent) } catch (_: Exception) { status.text = "माइक शुरू नहीं हो पाया" }
    }

    private fun stopListening() {
        try { speech?.cancel(); speech?.destroy() } catch (_: Exception) {}
        speech = null
    }

    private fun handleCommand(raw: String) {
        val q = raw.trim()
        transcript.text = "आप: $q"
        val s = q.lowercase(Locale.ROOT)
        when {
            s.contains("whatsapp") || q.contains("व्हाट्सएप") -> openApp("com.whatsapp", "WhatsApp")
            s.contains("youtube") || q.contains("यूट्यूब") -> openApp("com.google.android.youtube", "YouTube")
            s.contains("chrome") || q.contains("क्रोम") -> openApp("com.android.chrome", "Chrome")
            s.contains("camera") || q.contains("कैमरा") -> launch(Intent("android.media.action.IMAGE_CAPTURE"), "कैमरा")
            s.contains("battery") || q.contains("बैटरी") -> {
                val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                say("आपके फोन की बैटरी " + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + " प्रतिशत है।")
            }
            s.contains("time") || q.contains("समय") || q.contains("टाइम") ->
                say("अभी समय " + java.text.SimpleDateFormat("hh:mm a", Locale("hi", "IN")).format(java.util.Date()) + " है।")
            s.contains("date") || q.contains("तारीख") ->
                say("आज " + java.text.SimpleDateFormat("dd MMMM yyyy", Locale("hi", "IN")).format(java.util.Date()) + " है।")
            s.contains("wifi") || q.contains("वाईफाई") -> launch(Intent(Settings.ACTION_WIFI_SETTINGS), "Wi-Fi सेटिंग")
            s.contains("bluetooth") || q.contains("ब्लूटूथ") -> launch(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth सेटिंग")
            s.contains("settings") || q.contains("सेटिंग") -> launch(Intent(Settings.ACTION_SETTINGS), "सेटिंग")
            s.contains("alarm") || q.contains("अलार्म") ->
                launch(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_MESSAGE, "JARVIS अलार्म"), "अलार्म")
            s.startsWith("search ") || q.contains("सर्च") || q.contains("खोजो") -> {
                val term = q.replace(Regex("(?i)^search\\s+"), "").replace("सर्च", "").replace("खोजो", "").trim()
                launch(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/search?q=" + android.net.Uri.encode(term))), "Google सर्च")
            }
            s.contains("volume up") || q.contains("आवाज़ बढ़ाओ") -> {
                (getSystemService(AUDIO_SERVICE) as AudioManager).adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                say("आवाज़ बढ़ा दी।")
            }
            s.contains("volume down") || q.contains("आवाज़ कम") -> {
                (getSystemService(AUDIO_SERVICE) as AudioManager).adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                say("आवाज़ कम कर दी।")
            }
            else -> askAi(q)
        }
    }

    private fun openApp(pkg: String, label: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) launch(i, label) else say("$label ऐप इस फोन में इंस्टॉल नहीं है।")
    }

    private fun launch(intent: Intent, label: String) {
        try { startActivity(intent); status.text = "$label खोला जा रहा है"; say("$label खोल रहा हूँ।") }
        catch (_: Exception) { say("$label खोलने में समस्या आई।") }
    }

    private fun askApiKey() {
        val field = EditText(this).apply { hint = "OpenAI API key"; setText(prefs.getString("api_key", "")) }
        android.app.AlertDialog.Builder(this)
            .setTitle("AI API Key")
            .setMessage("अपनी निजी API key डालें। इसे GitHub पर साझा न करें।")
            .setView(field)
            .setPositiveButton("सेव करें") { _, _ ->
                prefs.edit().putString("api_key", field.text.toString().trim()).apply()
                say("API key सेव हो गई।")
            }
            .setNegativeButton("रद्द", null).show()
    }

    private fun askAi(question: String) {
        val key = prefs.getString("api_key", "").orEmpty()
        if (key.isBlank()) {
            say("AI जवाब के लिए पहले API key सेट करें। सामान्य फोन कमांड बिना API key भी चलते हैं。"); return
        }
        status.text = "JARVIS सोच रहा है…"
        executor.execute {
            try {
                val conn = (URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 20000; readTimeout = 30000; doOutput = true
                }
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", "तुम JARVIS हो। हमेशा सरल, मददगार हिंदी में जवाब दो। फोन पर कोई कार्रवाई करने का दावा तभी करो जब वास्तव में की हो।"))
                    .put(JSONObject().put("role", "user").put("content", question))
                val body = JSONObject().put("model", "gpt-4o-mini").put("messages", messages)
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val response = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream).bufferedReader().use { it.readText() }
                if (conn.responseCode !in 200..299) throw Exception(JSONObject(response).optJSONObject("error")?.optString("message") ?: "API error")
                val reply = JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
                conn.disconnect()
                runOnUiThread { answer.text = reply; status.text = "तैयार"; tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply") }
            } catch (e: Exception) {
                runOnUiThread { status.text = "AI कनेक्शन में समस्या"; say("माफ कीजिए, AI से कनेक्शन नहीं हो पाया। " + (e.message ?: "")) }
            }
        }
    }

    private fun say(text: String) {
        answer.text = text
        if (::tts.isInitialized) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onDestroy() {
        try { speech?.cancel(); speech?.destroy() } catch (_: Exception) {}
        if (::tts.isInitialized) tts.shutdown()
        executor.shutdown()
        super.onDestroy()
    }
}
