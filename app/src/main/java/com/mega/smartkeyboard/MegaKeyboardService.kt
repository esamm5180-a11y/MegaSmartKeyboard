package com.mega.smartkeyboard

import android.content.Context
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray

class MegaKeyboardService : InputMethodService() {

    private var suggestionsContainer: LinearLayout? = null
    private var numpadLayout: LinearLayout? = null
    private var lettersLayout: LinearLayout? = null
    private var row1: LinearLayout? = null
    private var row2: LinearLayout? = null
    private var row3: LinearLayout? = null

    private val clientsList = mutableListOf<Pair<String, String>>()
    private var isArabic = true

    private val arRows = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
        listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
        listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "د")
    )

    private val enRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m", "@", ".")
    )

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        suggestionsContainer = view.findViewById(R.id.suggestionsContainer)
        numpadLayout = view.findViewById(R.id.numpadLayout)
        lettersLayout = view.findViewById(R.id.lettersLayout)
        row1 = view.findViewById(R.id.rowLetters1)
        row2 = view.findViewById(R.id.rowLetters2)
        row3 = view.findViewById(R.id.rowLetters3)

        loadClients()

        val charKeys = listOf(
            R.id.key0 to "0", R.id.key1 to "1", R.id.key2 to "2",
            R.id.key3 to "3", R.id.key4 to "4", R.id.key5 to "5",
            R.id.key6 to "6", R.id.key7 to "7", R.id.key8 to "8",
            R.id.key9 to "9", R.id.keyStar to "*", R.id.keyHash to "#"
        )

        for ((id, ch) in charKeys) {
            view.findViewById<Button>(id).setOnClickListener {
                currentInputConnection?.commitText(ch, 1)
                updateSuggestions()
            }
        }

        // الضغط المطول على 0 يكتب +
        view.findViewById<Button>(R.id.key0).setOnLongClickListener {
            currentInputConnection?.commitText("+", 1)
            true
        }

        val btnDel = view.findViewById<Button>(R.id.keyDel)
        btnDel.setOnClickListener {
            currentInputConnection?.deleteSurroundingText(1, 0)
            updateSuggestions()
        }
        btnDel.setOnLongClickListener {
            currentInputConnection?.deleteSurroundingText(25, 0)
            updateSuggestions()
            true
        }

        view.findViewById<Button>(R.id.keyDone).setOnClickListener {
            performDoneAction()
        }

        view.findViewById<Button>(R.id.keyToLetters).setOnClickListener {
            showLettersMode()
        }

        view.findViewById<Button>(R.id.keyToNum).setOnClickListener {
            showNumpadMode()
        }

        view.findViewById<Button>(R.id.keyLang).setOnClickListener {
            isArabic = !isArabic
            buildLetterRows()
        }

        view.findViewById<Button>(R.id.keySpace).setOnClickListener {
            currentInputConnection?.commitText(" ", 1)
        }

        view.findViewById<Button>(R.id.keyLettersDel).setOnClickListener {
            currentInputConnection?.deleteSurroundingText(1, 0)
            updateSuggestions()
        }

        view.findViewById<Button>(R.id.keyLettersDone).setOnClickListener {
            performDoneAction()
        }

        view.findViewById<Button>(R.id.keySwitch).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        buildLetterRows()
        return view
    }

    private fun performDoneAction() {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo
        val actionId = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(actionId)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun showNumpadMode() {
        numpadLayout?.visibility = View.VISIBLE
        lettersLayout?.visibility = View.GONE
    }

    private fun showLettersMode() {
        numpadLayout?.visibility = View.GONE
        lettersLayout?.visibility = View.VISIBLE
    }

    private fun buildLetterRows() {
        val rowsData = if (isArabic) arRows else enRows
        val containers = listOf(row1, row2, row3)

        for (i in containers.indices) {
            val container = containers[i] ?: continue
            container.removeAllViews()
            for (letter in rowsData[i]) {
                val btn = Button(this).apply {
                    text = letter
                    setTextColor(Color.WHITE)
                    textSize = 16f
                    isAllCaps = false
                    setBackgroundColor(Color.parseColor("#2C2C2C"))
                    setPadding(0, 0, 0, 0)
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                        setMargins(2, 2, 2, 2)
                    }
                    layoutParams = params
                    setOnClickListener {
                        currentInputConnection?.commitText(letter, 1)
                        updateSuggestions()
                    }
                }
                container.addView(btn)
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        loadClients()
        val inputClass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        if (inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE) {
            showNumpadMode()
        } else {
            showLettersMode()
        }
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
                text = "اكتب أول 3 أرقام من رقم العميل لإكماله تلقائياً..."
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
