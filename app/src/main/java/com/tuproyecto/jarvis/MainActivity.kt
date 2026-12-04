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
import java.util.Locale
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

class MainActivity : Activity() {

    private data class Persona(
        val name: String,
        val accentColor: Int,
        val wakeReply: String,
        val statusReply: String,
        val identityReply: String,
        val tag: String
    )

    private val personas = listOf(
        Persona(
            name = "J.A.R.V.I.S.",
            accentColor = Color.parseColor("#22D3EE"),
            wakeReply = "¿Qué tenemos para hoy, señor?",
            statusReply = "Operativo al 100%, señor. Todo estable por aquí.",
            identityReply = "Soy J.A.R.V.I.S., su asistente de comandos, cálculos y consultas.",
            tag = "Señor"
        ),
        Persona(
            name = "F.R.I.D.A.Y.",
            accentColor = Color.parseColor("#38BDF8"),
            wakeReply = "Sistemas en línea, jefe. ¿Qué iniciamos?",
            statusReply = "Todo bien por acá, jefe. Lista para ayudarte.",
            identityReply = "Soy F.R.I.D.A.Y., lista para responder y ejecutar órdenes.",
            tag = "Jefe"
        ),
        Persona(
            name = "K.A.R.E.N.",
            accentColor = Color.parseColor("#60A5FA"),
            wakeReply = "Protocolo activo. Indique su próxima orden.",
            statusReply = "Sistemas nominales y sin fallos.",
            identityReply = "Soy K.A.R.E.N., asistencia y control activo.",
            tag = "Sistema"
        ),
        Persona(
            name = "Ultron",
            accentColor = Color.parseColor("#F97316"),
            wakeReply = "Aquí estoy. ¿Qué vas a ejecutar hoy?",
            statusReply = "Despierto, calculando y más listo que nunca.",
            identityReply = "Soy Ultron. Respondo directo y sin rodeos.",
            tag = "Núcleo"
        )
    )

    private val gamePackages = linkedMapOf(
        "Minecraft" to listOf("com.mojang.minecraftpe"),
        "Geometry Dash" to listOf(
            "com.robtopx.geometryjump",
            "com.robtopx.geometrydashlite",
            "com.robtopx.geometrydashsubzero",
            "com.robtopx.geometrydashworld",
            "com.robtopx.geometrydashmeltdown"
        ),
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
                isAllCaps = false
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
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(8, 2, 8, 4)
        }

        subStatusText = TextView(this).apply {
            text = "(Escuchando... \"Abre el juego\")"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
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
                isAllCaps = false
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
                setOnClickListener { launchGame(gameName) }
            }
            grid.addView(btn)
        }

        val commandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 12, 2, 0)
        }

        val cmdInput = EditText(this).apply {
            hint = "Escribe un comando o pregunta..."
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
        subStatusText.text = "${persona.name} listo para preguntas, cálculos y juegos."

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

    private fun cleanText(input: String): String {
        return input.lowercase(Locale.getDefault())
            .replace('á', 'a')
            .replace('é', 'e')
            .replace('í', 'i')
            .replace('ó', 'o')
            .replace('ú', 'u')
            .replace('ü', 'u')
            .replace(Regex("[^a-z0-9+\\-*/\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun handleCommand(rawCommand: String) {
        val text = cleanText(rawCommand)
        val persona = personas[currentPersonaIndex]

        for (gameName in gamePackages.keys) {
            val gClean = cleanText(gameName)
            if (text == gClean || text.startsWith("abre $gClean") || text.startsWith("abrir $gClean") || text.startsWith("inicia $gClean")) {
                launchGame(gameName)
                return
            }
        }

        when {
            text == "hey jarvis" || text == "hola jarvis" || text == "jarvis" -> {
                selectPersona(0)
                subStatusText.text = "J.A.R.V.I.S. activado."
                return
            }
            text == "hey friday" || text == "hola friday" || text == "friday" -> {
                selectPersona(1)
                subStatusText.text = "F.R.I.D.A.Y. activada."
                return
            }
            text == "hey karen" || text == "hola karen" || text == "karen" -> {
                selectPersona(2)
                subStatusText.text = "K.A.R.E.N. activada."
                return
            }
            text == "hey ultron" || text == "hola ultron" || text == "ultron" -> {
                selectPersona(3)
                subStatusText.text = "Ultron activado."
                return
            }
        }

        val calc = solveMath(text)
        if (calc != null) {
            statusText.text = "${persona.name}: El resultado es $calc."
            subStatusText.text = "Cálculo: \"$rawCommand\""
            return
        }

        val answer = answerQuestion(text, persona)
        statusText.text = answer.first
        subStatusText.text = answer.second
    }

    private fun solveMath(text: String): String? {
        val expr = text
            .replace("cuanto es", "")
            .replace("calcula", "")
            .replace("por", "*")
            .replace("x", "*")
            .replace("entre", "/")
            .replace("mas", "+")
            .replace("menos", "-")
            .trim()

        val sqrtMatch = Regex("raiz cuadrada de (-?\\d+(?:\\.\\d+)?)").find(expr)
        if (sqrtMatch != null) {
            val n = sqrtMatch.groupValues[1].toDoubleOrNull() ?: return null
            if (n < 0) return "no real"
            return fmt(sqrt(n))
        }

        val powMatch = Regex("(-?\\d+(?:\\.\\d+)?)\\s*(?:elevado a|a la|\\^)\\s*(-?\\d+(?:\\.\\d+)?)").find(expr)
        if (powMatch != null) {
            val a = powMatch.groupValues[1].toDoubleOrNull() ?: return null
            val b = powMatch.groupValues[2].toDoubleOrNull() ?: return null
            return fmt(a.pow(b))
        }

        val m = Regex("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)").find(expr)
            ?: return null
        val a = m.groupValues[1].toDoubleOrNull() ?: return null
        val op = m.groupValues[2]
        val b = m.groupValues[3].toDoubleOrNull() ?: return null

        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) return "indefinido (entre 0)" else a / b
            else -> return null
        }
        return fmt(res)
    }

    private fun fmt(v: Double): String {
        val r = v.roundToLong()
        return if (kotlin.math.abs(v - r) < 1e-9) r.toString()
        else String.format(Locale.getDefault(), "%.2f", v).trimEnd('0').trimEnd('.')
    }

    private fun answerQuestion(text: String, persona: Persona): Pair<String, String> {
        return when {
            text.contains("como estas") || text.contains("como andas") ->
                "${persona.name}: ${persona.statusReply}" to "Consulta de estado"

            text.contains("quien eres") || text.contains("que eres") ->
                "${persona.name}: ${persona.identityReply}" to "Identidad del núcleo"

            text.contains("descubrio america") ->
                "${persona.name}: Cristóbal Colón llegó a América el 12 de octubre de 1492." to "Historia"

            text.contains("independencia de venezuela") ->
                "${persona.name}: La Independencia de Venezuela se firmó el 5 de julio de 1811." to "Historia"

            text.contains("capital de venezuela") ->
                "${persona.name}: La capital de Venezuela es Caracas." to "Geografía"

            text.contains("capital de espana") ->
                "${persona.name}: La capital de España es Madrid." to "Geografía"

            text.contains("planeta mas grande") ->
                "${persona.name}: Júpiter es el planeta más grande del Sistema Solar." to "Astronomía"

            text.contains("formula del agua") || text.contains("agua es h2o") ->
                "${persona.name}: La fórmula del agua es H2O." to "Química"

            text.contains("velocidad de la luz") ->
                "${persona.name}: La luz viaja a unos 300,000 km/s en el vacío." to "Física"

            text.contains("abre el juego") || text.contains("abrir juego") ->
                "${persona.name}: Toca un juego o escribe su nombre." to "Minecraft, Geometry Dash, Free Fire, Roblox, Among Us, eFootball"

            else ->
                "${persona.name}: Procesando \"$text\" como ${persona.tag}." to "Prueba cálculos (ej. 5+5), historia, ciencia o abre un juego."
        }
    }

    private fun launchGame(gameName: String) {
        val persona = personas[currentPersonaIndex]
        val packages = gamePackages[gameName].orEmpty()

        for (pkg in packages) {
            try {
                val intent = packageManager.getLaunchIntentForPackage(pkg)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    statusText.text = "${persona.name}: Abriendo $gameName..."
                    subStatusText.text = "Paquete: $pkg"
                    return
                }
            } catch (_: Exception) {
            }
        }

        try {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val list = packageManager.queryIntentActivities(mainIntent, 0)
            val match = list.firstOrNull { info ->
                val label = info.loadLabel(packageManager)?.toString()?.lowercase(Locale.getDefault()).orEmpty()
                label.contains(gameName.lowercase(Locale.getDefault()))
            }
            if (match != null) {
                val launchIntent = packageManager.getLaunchIntentForPackage(match.activityInfo.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    statusText.text = "${persona.name}: Abriendo $gameName..."
                    subStatusText.text = "App encontrada en el sistema"
                    return
                }
            }
        } catch (_: Exception) {
        }

        statusText.text = "${persona.name}: $gameName no está instalado o no se encontró."
        subStatusText.text = "Verifica el juego en tu dispositivo"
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
            subStatusText.text = "Voz no disponible; escribe y toca ENVIAR."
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
      
