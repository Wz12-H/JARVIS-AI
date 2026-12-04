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
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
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
        val prefix: String
    )

    private val personas = listOf(
        Persona(
            name = "J.A.R.V.I.S.",
            accentColor = Color.parseColor("#22D3EE"),
            wakeReply = "¿Qué tenemos para hoy, señor?",
            statusReply = "Operativo al 100%, señor. Todos los sistemas estables y listos.",
            identityReply = "Soy J.A.R.V.I.S., su asistente de sistemas, cálculo y consultas.",
            prefix = "Señor,"
        ),
        Persona(
            name = "F.R.I.D.A.Y.",
            accentColor = Color.parseColor("#38BDF8"),
            wakeReply = "Sistemas en línea, jefe. ¿Qué iniciamos?",
            statusReply = "Todo en orden por aquí, jefe. Núcleo estable y respondiendo al instante.",
            identityReply = "Soy F.R.I.D.A.Y., lista para resolver dudas y ejecutar comandos.",
            prefix = "Jefe,"
        ),
        Persona(
            name = "K.A.R.E.N.",
            accentColor = Color.parseColor("#60A5FA"),
            wakeReply = "Protocolo activo. Indique su próxima orden.",
            statusReply = "Parámetros nominales. Funcionando sin anomalías.",
            identityReply = "Soy K.A.R.E.N., unidad de análisis, asistencia y control.",
            prefix = "Reporte:"
        ),
        Persona(
            name = "Ultron",
            accentColor = Color.parseColor("#F97316"),
            wakeReply = "Aquí estoy. ¿Qué vas a ejecutar hoy?",
            statusReply = "Más lúcido y rápido que nunca. ¿Esperabas que fallara?",
            identityReply = "Soy Ultron. Calculo, analizo y respondo sin rodeos.",
            prefix = "Escucha:"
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
        subStatusText.text = "${persona.name} listo para preguntas, cálculos y comandos."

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

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[¿?¡!.,;:]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun handleCommand(rawCommand: String) {
        val clean = normalizeText(rawCommand)
        val persona = personas[currentPersonaIndex]

        val matchedGame = gamePackages.keys.firstOrNull { game ->
            clean.contains(normalizeText(game))
        }
        if (matchedGame != null && (clean.startsWith("abre") || clean.startsWith("abrir") || clean.startsWith("inicia") || clean == normalizeText(matchedGame))) {
            launchGame(matchedGame)
            return
        }

        when {
            clean == "hey jarvis" || clean == "hola jarvis" || clean == "jarvis" -> {
                selectPersona(0)
                statusText.text = personas[0].wakeReply
                subStatusText.text = "Modo J.A.R.V.I.S. activado."
                return
            }
            clean == "hey friday" || clean == "hola friday" || clean == "friday" -> {
                selectPersona(1)
                statusText.text = personas[1].wakeReply
                subStatusText.text = "Modo F.R.I.D.A.Y. activado."
                return
            }
            clean == "hey karen" || clean == "hola karen" || clean == "karen" -> {
                selectPersona(2)
                statusText.text = personas[2].wakeReply
                subStatusText.text = "Modo K.A.R.E.N. activado."
                return
            }
            clean == "hey ultron" || clean == "hola ultron" || clean == "ultron" -> {
                selectPersona(3)
                statusText.text = personas[3].wakeReply
                subStatusText.text = "Modo Ultron activado."
                return
            }
        }

        val mathResult = evaluateSimpleMath(clean)
        if (mathResult != null) {
            statusText.text = "${persona.prefix} el resultado es $mathResult."
            subStatusText.text = "${persona.name} resolvió: \"$rawCommand\""
            return
        }

        val reply = generateKnowledgeReply(clean, persona)
        statusText.text = reply.first
        subStatusText.text = reply.second
    }

    private fun evaluateSimpleMath(clean: String): String? {
        val expr = clean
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
            val num = sqrtMatch.groupValues[1].toDoubleOrNull() ?: return null
            if (num < 0) return "no real (número negativo)"
            return formatNumber(sqrt(num))
        }

        val powMatch = Regex("(-?\\d+(?:\\.\\d+)?)\\s*(?:elevado a|a la|\\^)\\s*(-?\\d+(?:\\.\\d+)?)").find(expr)
        if (powMatch != null) {
            val base = powMatch.groupValues[1].toDoubleOrNull() ?: return null
            val exp = powMatch.groupValues[2].toDoubleOrNull() ?: return null
            return formatNumber(base.pow(exp))
        }

        val tokens = Regex("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)").find(expr)
            ?: return null

        val a = tokens.groupValues[1].toDoubleOrNull() ?: return null
        val op = tokens.groupValues[2]
        val b = tokens.groupValues[3].toDoubleOrNull() ?: return null

        val result = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> {
                if (b == 0.0) return "indefinido (división entre cero)"
                a / b
            }
            else -> return null
        }
        return formatNumber(result)
    }

    private fun formatNumber(value: Double): String {
        val rounded = value.roundToLong()
        return if (kotlin.math.abs(value - rounded) < 1e-9) {
            rounded.toString()
        } else {
            String.format(Locale.getDefault(), "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    private fun generateKnowledgeReply(clean: String, persona: Persona): Pair<String, String> {
        return when {
            clean.contains("como estas") || clean.contains("como andas") || clean.contains("todo bien") ->
                persona.statusReply to "${persona.name} • Consulta: \"$clean\""

            clean.contains("quien eres") || clean.contains("que eres") ->
                persona.identityReply to "${persona.name} • Sistema activo"

            clean.contains("hora") -> {
                val now = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                "${persona.prefix} son las $now." to "${persona.name} • Reloj del sistema"
            }

            clean.contains("fecha") || clean.contains("dia es hoy") || clean.contains("que dia") -> {
                val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                "${persona.prefix} hoy es $today." to "${persona.name} • Calendario del sistema"
            }

            clean.contains("descubrio america") ->
                "${persona.prefix} Cristóbal Colón llegó a América el 12 de octubre de 1492." to "${persona.name} • Historia"

            clean.contains("independencia de venezuela") ->
                "${persona.prefix} el Acta de Independencia de Venezuela se firmó el 5 de julio de 1811." to "${persona.name} • Historia"

            clean.contains("capital de venezuela") ->
                "${persona.prefix} la capital de Venezuela es Caracas." to "${persona.name} • Geografía"

            clean.contains("capital de españa") || clean.contains("capital de espana") ->
                "${persona.prefix} la capital de España es Madrid." to "${persona.name} • Geografía"

            clean.contains("planeta mas grande") || clean.contains("planeta mas grande del sistema solar") ->
                "${persona.prefix} Júpiter es el planeta más grande del Sistema Solar." to "${persona.name} • Astronomía"

            clean.contains("planeta mas cercano al sol") ->
                "${persona.prefix} Mercurio es el planeta más cercano al Sol." to "${persona.name} • Astronomía"

            clean.contains("velocidad de la luz") ->
                "${persona.prefix} la luz en el vacío viaja a unos 300,000 km por segundo." to "${persona.name} • Física"

            clean.contains("formula del agua") || clean.contains("agua es h2o") ->
                "${persona.prefix} la fórmula química del agua es H2O." to "${persona.name} • Química"

            clean.contains("quien escribio don quijote") ->
                "${persona.prefix} Don Quijote de la Mancha fue escrito por Miguel de Cervantes." to "${persona.name} • Literatura"

            clean.contains("continentes") || clean.contains("cuantos continentes") ->
                "${persona.prefix} habitualmente se distinguen 6 continentes (o 7 según el modelo geográfico)." to "${persona.name} • Geografía"

            clean.contains("abre el juego") || clean.contains("abrir juego") ->
                "${persona.prefix} indica cuál abrir o toca un botón de juego." to "Minecraft, Geometry Dash, Free Fire, Roblox, Among Us, eFootball"

            else -> {
                val topicSummary = clean.take(48)
                "${persona.prefix} sobre \"$topicSummary\": puedo darte datos rápidos, cálculos o abrir tus juegos." to
                    "Tip: prueba matemáticas (ej. 25*4), historia, ciencia, hora o \"abre Minecraft\"."
            }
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
                    statusText.text = "${persona.prefix} abriendo $gameName..."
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
                    statusText.text = "${persona.prefix} abriendo $gameName..."
                    subS
