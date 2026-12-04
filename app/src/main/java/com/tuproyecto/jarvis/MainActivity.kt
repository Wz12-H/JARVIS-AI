package com.tuproyecto.jarvis

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B0F17"))
            setPadding(36, 48, 36, 36)
        }

        val titleView = TextView(this).apply {
            text = "J.A.R.V.I.S // ONLINE"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 22f
            setPadding(0, 0, 0, 24)
        }

        val logView = TextView(this).apply {
            text = "Sistema listo.\nEscribe un comando o consulta abajo.\n"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 15f
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            addView(logView)
        }

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 20, 0, 0)
        }

        val inputEdit = EditText(this).apply {
            hint = "Escribe a JARVIS..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(24, 20, 24, 20)
            imeOptions = EditorInfo.IME_ACTION_SEND
            inputType = InputType.TYPE_CLASS_TEXT
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val sendBtn = Button(this).apply {
            text = "Enviar"
            setBackgroundColor(Color.parseColor("#0284C7"))
            setTextColor(Color.WHITE)
            setPadding(28, 20, 28, 20)
        }

        fun sendMessage() {
            val msg = inputEdit.text.toString().trim()
            if (msg.isEmpty()) return
            logView.append("\nTú: $msg\nJARVIS: Comando recibido -> \"$msg\"\n")
            inputEdit.text.clear()
            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
        }

        sendBtn.setOnClickListener { sendMessage() }
        inputEdit.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }

        inputRow.addView(inputEdit)
        inputRow.addView(sendBtn)

        root.addView(titleView)
        root.addView(scrollView)
        root.addView(inputRow)

        setContentView(root)
    }
}
