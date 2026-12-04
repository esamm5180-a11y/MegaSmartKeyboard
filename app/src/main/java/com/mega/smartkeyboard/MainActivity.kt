package com.mega.smartkeyboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var txtStatus: TextView

    private val pickJsonLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { importJsonFromUri(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        txtStatus = findViewById(R.id.txtStatus)
        val btnEnableKb = findViewById<Button>(R.id.btnEnableKb)
        val btnSelectKb = findViewById<Button>(R.id.btnSelectKb)
        val btnImportJson = findViewById<Button>(R.id.btnImportJson)
        val btnAddClient = findViewById<Button>(R.id.btnAddClient)
        val edtName = findViewById<EditText>(R.id.edtName)
        val edtNumber = findViewById<EditText>(R.id.edtNumber)

        btnEnableKb.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        btnSelectKb.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        btnImportJson.setOnClickListener {
            pickJsonLauncher.launch("*/*")
        }

        btnAddClient.setOnClickListener {
            val name = edtName.text.toString().trim()
            val num = edtNumber.text.toString().trim().replace(" ", "")
            if (name.isEmpty() || num.isEmpty()) {
                Toast.makeText(this, "اكتب الاسم والرقم أولاً", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            addSingleClient(name, num)
            edtName.text.clear()
            edtNumber.text.clear()
            updateStatus()
            Toast.makeText(this, "تم حفظ العميل ✅", Toast.LENGTH_SHORT).show()
        }

        updateStatus()
    }

    private fun importJsonFromUri(uri: Uri) {
        try {
            val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return
            val jsonArray = JSONArray(text)
            val cleanList = JSONArray()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                val number = obj.optString("number", "").trim().replace(" ", "")
                if (name.isNotEmpty() && number.isNotEmpty()) {
                    val item = JSONObject()
                    item.put("name", name)
                    item.put("number", number)
                    cleanList.put(item)
                }
            }

            val prefs = getSharedPreferences("mega_kb_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("clients_json", cleanList.toString()).apply()
            updateStatus()
            Toast.makeText(this, "تم استيراد ${cleanList.length()} عميل بنجاح ✅", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "تأكد من اختيار ملف .json الصحيح", Toast.LENGTH_LONG).show()
        }
    }

    private fun addSingleClient(name: String, number: String) {
        val prefs = getSharedPreferences("mega_kb_prefs", Context.MODE_PRIVATE)
        val existingStr = prefs.getString("clients_json", "[]")
        val arr = JSONArray(existingStr)
        val obj = JSONObject()
        obj.put("name", name)
        obj.put("number", number)
        arr.put(obj)
        prefs.edit().putString("clients_json", arr.toString()).apply()
    }

    private fun updateStatus() {
        val prefs = getSharedPreferences("mega_kb_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("clients_json", "[]"))
        txtStatus.text = "عدد العملاء المحفوظين في الكيبورد: ${arr.length()}"
    }
}
