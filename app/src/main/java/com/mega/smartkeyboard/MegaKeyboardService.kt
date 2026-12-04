package com.mega.smartkeyboard

import android.content.Context
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray

class MegaKeyboardService : InputMethodService() {

    private var suggestionsContainer: LinearLayout? = null
    private val clientsList = mutableListOf<Pair<String, String>>()

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        suggestionsContainer = view.findViewById(R.id.suggestionsContainer)

        loadClients()

        val digitIds = listOf(
            R.id.key0 to "0", R.id.key1 to "1", R.id.key2 to "2",
            R.id.key3 to "3", R.id.key4 to "4", R.id.key5 to "5",
            R.id.key6 to "6", R.id.key7 to "7", R.id.key8 to "8",
            R.id.key9 to "9"
        )

        for ((id, digit) in digitIds) {
            view.findViewById<Button>(id).setOnClickListener {
                currentInputConnection?.commitText(digit, 1)
                updateSuggestions()
            }
        }

        val btnDel = view.findViewById<Button>(R.id.keyDel)
        btnDel.setOnClickListener {
            currentInputConnection?.deleteSurroundingText(1, 0)
            updateSuggestions()
        }
        btnDel.setOnLongClickListener {
            currentInputConnection?.deleteSurroundingText(20, 0)
            updateSuggestions()
            true
        }

        view.findViewById<Button>(R.id.keySwitch).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        loadClients()
        updateSuggestions()
    }

    private fun loadClients() {
        clientsList.clear()
        val prefs = getSharedPreferences("mega_kb_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("clients_json", "[]"))
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            clientsList.add(Pair(obj.getString("name"), obj.getString("number")))
        }
    }

    private fun updateSuggestions() {
        val container = suggestionsContainer ?: return
        container.removeAllViews()

        val textBefore = currentInputConnection?.getTextBeforeCursor(15, 0)?.toString() ?: ""
        val typedDigits = textBefore.filter { it.isDigit() }

        if (typedDigits.length < 3) {
            val hint = TextView(this).apply {
                text = "اكتب أول 3 أو 4 أرقام لإكمال رقم العميل تلقائياً..."
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 13f
                setPadding(12, 0, 12, 0)
            }
            container.addView(hint)
            return
        }

        val matches = clientsList.filter { it.second.startsWith(typedDigits) || it.second.contains(typedDigits) }.take(10)

        if (matches.isEmpty()) {
            val empty = TextView(this).apply {
                text = "لا يوجد عميل يبدأ بـ $typedDigits"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 13f
                setPadding(12, 0, 12, 0)
            }
            container.addView(empty)
            return
        }

        for ((name, fullNumber) in matches) {
            val chip = Button(this).apply {
                text = "$name ($fullNumber)"
                setTextColor(Color.WHITE)
                textSize = 13f
                isAllCaps = false
                setBackgroundColor(Color.parseColor("#2563EB"))
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                ).apply {
                    setMargins(6, 4, 6, 4)
                }
                layoutParams = params
                setPadding(18, 0, 18, 0)

                setOnClickListener {
                    val ic = currentInputConnection ?: return@setOnClickListener
                    ic.deleteSurroundingText(typedDigits.length, 0)
                    ic.commitText(fullNumber, 1)
                    container.removeAllViews()
                }
            }
            container.addView(chip)
        }
    }
}
