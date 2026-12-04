package com.tuproyecto.jarvis

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private data class Persona(
        val name: String,
        val accentColor: Int,
        val greeting: String
    )

    private val personas = listOf(
        Persona("J.A.R.V.I.S.", Color.parseColor("#22D3EE"), "¿Qué tenemos para hoy, señor?"),
        Persona("F.R.I.D.A.Y.", Color.parseColor("#38BDF8"), "Sistemas en línea, jefe. ¿Qué iniciamos?"),
        Persona("K.A.R.E.N.", Color.parseColor("#60A5FA"), "Protocolo activo. Indique su próxima orden."),
        Persona("Ultron", Color.parseColor("#F97316"), "Aquí estoy. ¿Qué vas a ejecutar hoy?")
    )

    private val gamePackages = linkedMapOf(
        "Minecraft" to listOf("com.mojang.minecraftpe"),
        "Geometry Dash" to listOf("com.robtopx.geometryjump", "com.robtopx.geometrydashlite"),
        "Free Fire" to listOf("com.dts.freefireth", "com.dts.freefiremax"),
        "Roblox" to listOf("com.roblox.client"),
        "Among Us" to listOf("com.innersloth.spacemafia"),
        "eFootball" to listOf("jp.konami.pesam")
    )

    private var currentPersonaIndex = 0
    private lateinit var hudView: HudCoreView
    private lateinit var statusText: TextView
    private lateinit var subStatusText: TextView
    private lateinit var personaButtons: List<Button>

    private val voiceRequestCode = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050A12"))
            setPadding(28, 36, 28, 28)
        }

        val headerBar = TextView(this).apply {
            text = "J.A.R.V.I.S. v0.2 [BETA]"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 18f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0D1829"))
            setPadding(20, 22, 20, 22)
        }

        val personasRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 12)
        }

        personaButtons = personas.mapIndexed { index, persona ->
            Button(this).apply {
                text = persona.name
                textSize = 11f
                setAllCaps(false)
                setPadding(6, 10, 6, 10)
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                params.setMargins(4, 0, 4, 0)
                layoutParams = params
                setOnClickListener { selectPersona(index) }
            }
        }
        personaButtons.forEach { personasRow.addView(it) }

        hudView = HudCoreView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        statusText = TextView(this).apply {
            textSize = 19f
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 4)
        }

        subStatusText = TextView(this).apply {
            text = "(Escuchando... \"Abre el juego\")"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(12, 0, 12, 14)
        }

        val grid = GridLayout(this).apply {
            columnCount = 2
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        gamePackages.keys.forEach { gameName ->
            val btn = Button(this).apply {
                text = gameName
                textSize = 14f
                setAllCaps(false)
                setTextColor(Color.parseColor("#E2E8F0"))
                setBackgroundColor(Color.parseColor("#0C192C"))
                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(8, 8, 8, 8)
                }
                layoutParams = params
                setPadding(12, 22, 12, 22)
                setOnClickListener { handleCommand(gameName) }
            }
            grid.addView(btn)
        }

        val commandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 16, 4, 0)
        }

        val cmdInput = EditText(this).apply {
            hint = "Escribe un comando..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0E1A2E"))
            setPadding(20, 16, 20, 16)
            imeOptions = EditorInfo.IME_ACTION_SEND
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            maxLines = 1
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            params.setMargins(0, 0, 10, 0)
            layoutParams = params
        }

        val micBtn = Button(this).apply {
            text = "MIC"
            setTextColor(Color.parseColor("#050A12"))
            setBackgroundColor(Color.parseColor("#22D3EE"))
            setPadding(20, 16, 20, 16)
            setOnClickListener { startVoiceInput() }
        }

        fun submitInput() {
            val text = cmdInput.text.toString().trim()
            if (text.isEmpty()) return
            handleCommand(text)
            cmdInput.text.clear()
        }

        cmdInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitInput()
                true
            } else {
                false
            }
        }

        commandRow.addView(cmdInput)
        commandRow.addView(micBtn)

        root.addView(headerBar)
        root.addView(personasRow)
        root.addView(hudView)
        root.addView(statusText)
        root.addView(subStatusText)
        root.addView(grid)
        root.addView(commandRow)

        setContentView(root)
        selectPersona(0)
    }

    private fun selectPersona(index: Int) {
        currentPersonaIndex = index
        val persona = personas[index]
        hudView.setCoreLabel(persona.name)
        hudView.setAccentColor(persona.accentColor)
        statusText.text = persona.greeting
        statusText.setTextColor(persona.accentColor)

        personaButtons.forEachIndexed { idx, btn ->
            if (idx == index) {
                btn.setBackgroundColor(persona.accentColor)
                btn.setTextColor(Color.parseColor("#050A12"))
            } else {
                btn.setBackgroundColor(Color.parseColor("#0E1A2E"))
                btn.setTextColor(Color.parseColor("#CBD5E1"))
            }
        }
    }

    private fun handleCommand(rawCommand: String) {
        val lower = rawCommand.lowercase(Locale.getDefault())
        val matchedGame = gamePackages.keys.firstOrNull { game ->
            lower.contains(game.lowercase(Locale.getDefault()))
        }

        if (matchedGame != null) {
            launchGame(matchedGame)
        } else if (lower.contains("abre el juego") || lower.contains("abrir juego")) {
            subStatusText.text = "Elige cuál abrir: Minecraft, Geometry Dash, Free Fire, Roblox, Among Us o eFootball."
        } else {
            val persona = personas[currentPersonaIndex]
            subStatusText.text = "${persona.name}: Ejecutando \"$rawCommand\"..."
        }
    }

    private fun launchGame(gameName: String) {
        val packages = gamePackages[gameName].orEmpty()
        for (pkg in packages) {
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                subStatusText.text = "Abriendo $gameName..."
                return
            }
        }
        subStatusText.text = "$gameName no está instalado en este dispositivo."
        Toast.makeText(this, "$gameName no encontrado", Toast.LENGTH_SHORT).show()
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla con ${personas[currentPersonaIndex].name}")
        }
        try {
            startActivityForResult(intent, voiceRequestCode)
        } catch (_: Exception) {
            subStatusText.text = "Voz no disponible aquí; escribe el comando arriba."
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == voiceRequestCode && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                handleCommand(spoken)
            }
        }
    }

    private class HudCoreView(context: Context) : View(context) {
        private var label: String = "J.A.R.V.I.S."
        private var accentColor: Int = Color.parseColor("#22D3EE")

        private val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }

        private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }

        private val centerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#0A192F")
        }

        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 42f
            isFakeBoldText = true
        }

        fun setCoreLabel(newLabel: String) {
            label = newLabel
            invalidate()
        }

        fun setAccentColor(newColor: Int) {
            accentColor = newColor
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val maxRadius = (minOf(width, height) / 2f) - 18f
            if (maxRadius <= 20f) return

            outerRingPaint.color = accentColor
            outerRingPaint.alpha = 110
            canvas.drawCircle(cx, cy, maxRadius, outerRingPaint)

            innerRingPaint.color = accentColor
            innerRingPaint.alpha = 230
            canvas.drawCircle(cx, cy, maxRadius * 0.72f, innerRingPaint)

            canvas.drawCircle(cx, cy, maxRadius * 0.52f, centerFillPaint)

            textPaint.color = Color.WHITE
            val textY = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)
            canvas.drawText(label, cx, textY, textPaint)
        }
    }
}
