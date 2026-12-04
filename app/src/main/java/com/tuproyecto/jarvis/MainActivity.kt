package com.tuproyecto.jarvis

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.speech.RecognizerIntent
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : Activity() {

    private data class Persona(
        val name: String,
        val accentColor: Int,
        val wakeReply: String,
        val statusReply: String,
        val identityReply: String
    )

    private val personas = listOf(
        Persona(
            name = "J.A.R.V.I.S.",
            accentColor = Color.parseColor("#22D3EE"),
            wakeReply = "¿Qué tenemos para hoy, señor?",
            statusReply = "Operativo al 100%, señor. Todos los sistemas estables y listos.",
            identityReply = "Soy J.A.R.V.I.S., su asistente virtual de sistemas y comandos."
        ),
        Persona(
            name = "F.R.I.D.A.Y.",
            accentColor = Color.parseColor("#38BDF8"),
            wakeReply = "Sistemas en línea, jefe. ¿Qué iniciamos?",
            statusReply = "Todo en orden por aquí, jefe. Sin fallos en el núcleo.",
            identityReply = "Soy F.R.I.D.A.Y., lista para ejecutar tus órdenes."
        ),
        Persona(
            name = "K.A.R.E.N.",
            accentColor = Color.parseColor("#60A5FA"),
            wakeReply = "Protocolo activo. Indique su próxima orden.",
            statusReply = "Parámetros nominales. Funcionando sin anomalías.",
            identityReply = "Soy K.A.R.E.N., interfaz de asistencia y control."
        ),
        Persona(
            name = "Ultron",
            accentColor = Color.parseColor("#F97316"),
            wakeReply = "Aquí estoy. ¿Qué vas a ejecutar hoy?",
            statusReply = "Despierto, calculando y esperando. ¿Creías que iba a estar mal?",
            identityReply = "Soy Ultron. Mucho más rápido que un simple botón."
        )
    )

    private val gamePackages = linkedMapOf(
        "Minecraft" to listOf("com.mojang.minecraftpe"),
        "Geometry Dash" to listOf("com.robtopx.geometryjump", "com.robtopx.geometrydashlite", "com.robtopx.geometrydashsubzero", "com.robtopx.geometrydashworld", "com.robtopx.geometrydashmeltdown"),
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
            setPadding(24, 32, 24, 24)
        }

        val headerBar = TextView(this).apply {
            text = "J.A.R.V.I.S. v0.2 [BETA]"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 17f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B1626"))
            setPadding(16, 18, 16, 18)
        }

        val personasRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 14, 0, 10)
        }

        personaButtons = personas.mapIndexed { index, persona ->
            Button(this).apply {
                text = persona.name
                textSize = 11f
                setAllCaps(false)
                setPadding(4, 10, 4, 10)
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                params.setMargins(3, 0, 3, 0)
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

        val dialogBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#081220"))
            setPadding(14, 14, 14, 14)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 6, 0, 10)
            layoutParams = params
        }

        statusText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(8, 2, 8, 4)
        }

        subStatusText = TextView(this).apply {
            text = "(Escuchando... \"Abre el juego\")"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(8, 2, 8, 2)
        }

        dialogBox.addView(statusText)
        dialogBox.addView(subStatusText)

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
                setBackgroundColor(Color.parseColor("#0B1729"))
                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(6, 6, 6, 6)
                }
                layoutParams = params
                setPadding(10, 18, 10, 18)
                setOnClickListener { handleCommand("abre $gameName") }
            }
            grid.addView(btn)
        }

        val commandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 12, 2, 0)
        }

        val cmdInput = EditText(this).apply {
            hint = "Escribe un comando..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0D192C"))
            setPadding(16, 14, 16, 14)
            imeOptions = EditorInfo.IME_ACTION_SEND
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            maxLines = 1
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            params.setMargins(0, 0, 8, 0)
            layoutParams = params
        }

        val sendBtn = Button(this).apply {
            text = "ENVIAR"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0284C7"))
            setPadding(16, 14, 16, 14)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 8, 0)
            layoutParams = params
        }

        val micBtn = Button(this).apply {
            text = "MIC"
            textSize = 12f
            setTextColor(Color.parseColor("#050A12"))
            setBackgroundColor(Color.parseColor("#22D3EE"))
            setPadding(16, 14, 16, 14)
            setOnClickListener { startVoiceInput() }
        }

        fun submitInput() {
            val text = cmdInput.text.toString().trim()
            if (text.isEmpty()) return
            handleCommand(text)
            cmdInput.text.clear()
        }

        sendBtn.setOnClickListener { submitInput() }
        cmdInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitInput()
                true
            } else {
                false
            }
        }

        commandRow.addView(cmdInput)
        commandRow.addView(sendBtn)
        commandRow.addView(micBtn)

        root.addView(headerBar)
        root.addView(personasRow)
        root.addView(hudView)
        root.addView(dialogBox)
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
        statusText.text = persona.wakeReply
        statusText.setTextColor(persona.accentColor)
        subStatusText.text = "(Escuchando... \"Abre el juego\")"

        personaButtons.forEachIndexed { idx, btn ->
            if (idx == index) {
                btn.setBackgroundColor(persona.accentColor)
                btn.setTextColor(Color.parseColor("#050A12"))
            } else {
                btn.setBackgroundColor(Color.parseColor("#0D192C"))
                btn.setTextColor(Color.parseColor("#CBD5E1"))
            }
        }
    }

    private fun handleCommand(rawCommand: String) {
        val lower = rawCommand.lowercase(Locale.getDefault()).trim()
        val persona = personas[currentPersonaIndex]

        val matchedGame = gamePackages.keys.firstOrNull { game ->
            lower.contains(game.lowercase(Locale.getDefault()))
        }
        if (matchedGame != null) {
            launchGame(matchedGame)
            return
        }

        when {
            lower.contains("hey jarvis") || lower.contains("hola jarvis") || lower == "jarvis" -> {
                selectPersona(0)
                statusText.text = personas[0].wakeReply
                subStatusText.text = "J.A.R.V.I.S. activo. Dime tu orden."
            }
            lower.contains("hey friday") || lower.contains("hola friday") || lower == "friday" -> {
                selectPersona(1)
                statusText.text = personas[1].wakeReply
                subStatusText.text = "F.R.I.D.A.Y. activa."
            }
            lower.contains("hey karen") || lower.contains("hola karen") || lower == "karen" -> {
                selectPersona(2)
                statusText.text = personas[2].wakeReply
                subStatusText.text = "K.A.R.E.N. activa."
            }
            lower.contains("hey ultron") || lower.contains("hola ultron") || lower == "ultron" -> {
                selectPersona(3)
                statusText.text = personas[3].wakeReply
                subStatusText.text = "Ultron en línea."
            }
            lower.contains("como estas") || lower.contains("cómo estás") || lower.contains("como estas?") || lower.contains("cómo estás?") -> {
                statusText.text = persona.statusReply
                subStatusText.text = "Tú dijiste: \"$rawCommand\""
            }
            lower.contains("quien eres") || lower.contains("quién eres") -> {
                statusText.text = persona.identityReply
                subStatusText.text = "Modo actual: ${persona.name}"
            }
            lower.contains("hora") -> {
                val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                statusText.text = "Son las $now."
                subStatusText.text = "${persona.name} registró tu consulta."
            }
            lower.contains("abre el juego") || lower.contains("abrir juego") -> {
                statusText.text = "¿Qué juego quieres abrir?"
                subStatusText.text = "Toca un botón o di: Minecraft, Geometry Dash, Free Fire, Roblox, Among Us o eFootball."
            }
            else -> {
                statusText.text = "${persona.name}: Orden \"$rawCommand\" recibida."
                subStatusText.text = "Listo para ejecutar o cambiar de comando."
            }
        }
    }

    private fun launchGame(gameName: String) {
        val packages = gamePackages[gameName].orEmpty()
        for (pkg in packages) {
            try {
                val intent = packageManager.getLaunchIntentForPackage(pkg)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    statusText.text = "Abriendo $gameName..."
                    subStatusText.text = "Iniciando paquete $pkg"
                    return
                }
            } catch (_: Exception) {
            }
        }

        try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = packageManager.queryIntentActivities(mainIntent, 0)
            val target = resolveInfos.firstOrNull { info ->
                val label = info.loadLabel(packageManager)?.toString()?.lowercase(Locale.getDefault()).orEmpty()
                label.contains(gameName.lowercase(Locale.getDefault()))
            }
            if (target != null) {
                val pkgName = target.activityInfo.packageName
                val launchIntent = packageManager.getLaunchIntentForPackage(pkgName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    statusText.text = "Abriendo $gameName..."
                    subStatusText.text = "Aplicación localizada en el sistema."
                    return
                }
            }
        } catch (_: Exception) {
        }

        statusText.text = "$gameName no se encontró en este dispositivo."
        subStatusText.text = "Verifica si está instalado o si su nombre/paquete es distinto."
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
            subStatusText.text = "Voz no disponible aquí; escribe el comando y toca ENVIAR."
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
            strokeWidth = 4f
        }

        private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
        }

        private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }

        private val centerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#081526")
        }

        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 40f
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
            val maxRadius = (minOf(width, height) / 2f) - 14f
            if (maxRadius <= 24f) return

            outerRingPaint.color = accentColor
            outerRingPaint.alpha = 95
            canvas.drawCircle(cx, cy, maxRadius, outerRingPaint)

            tickPaint.color = accentColor
            tickPaint.alpha = 150
            val innerTickR = maxRadius * 0.86f
            val outerTickR = maxRadius * 0.96f
            for (deg in 0 until 360 step 10) {
                val rad = Math.toRadians(deg.toDouble())
                val x1 = cx + (innerTickR * cos(rad)).toFloat()
                val y1 = cy + (innerTickR * sin(rad)).toFloat()
                val x2 = cx + (outerTickR * cos(rad)).toFloat()
                val y2 = cy + (outerTickR * sin(rad)).toFloat()
                canvas.drawLine(x1, y1, x2, y2, tickPaint)
            }

            arcPaint.color = accentColor
            arcPaint.alpha = 235
            val arcR = maxRadius * 0.74f
            val arcRect = RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
            canvas.drawArc(arcRect, -55f, 110f, false, arcPaint)
            canvas.drawArc(arcRect, 125f, 110f, false, arcPaint)

            innerRingPaint.color = accentColor
            innerRingPaint.alpha = 180
            canvas.drawCircle(cx, cy, maxRadius * 0.58f, innerRingPaint)

            canvas.drawCircle(cx, cy, maxRadius * 0.50f, centerFillPaint)

            textPaint.color = Color.WHITE
            val textY = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)
            canvas.drawText(label, cx, textY, textPaint)
        }
    }
}
