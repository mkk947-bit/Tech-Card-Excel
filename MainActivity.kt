package com.custom.techcard

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {

    private lateinit var spCorps: Spinner
    private lateinit var spCardType: Spinner
    private lateinit var etCardNo: EditText
    private lateinit var etReqNo: EditText
    private lateinit var etReqDate: EditText
    private lateinit var etEquipType: AutoCompleteTextView
    private lateinit var etModel: AutoCompleteTextView
    private lateinit var etSerial: EditText
    private lateinit var etTests: AutoCompleteTextView
    private lateinit var etResult: AutoCompleteTextView
    private lateinit var etNotes: EditText
    private lateinit var tvCounter: TextView
    private lateinit var listItems: ListView
    private lateinit var adapter: ArrayAdapter<String>

    private val records = mutableListOf<JSONObject>()
    private val displayList = mutableListOf<String>()
    private var photoUri: Uri? = null
    private var scanMode = 0

    private val cBg = Color.parseColor("#0B1120")
    private val cCard = Color.parseColor("#162032")
    private val cInput = Color.parseColor("#0F172A")
    private val cGold = Color.parseColor("#D4AF37")
    private val cPrimary = Color.parseColor("#0284C7")
    private val cSuccess = Color.parseColor("#059669")
    private val cDanger = Color.parseColor("#DC2626")
    private val cText = Color.parseColor("#F8FAFC")
    private val cSub = Color.parseColor("#94A3B8")

    private val modelToTypeMap = mapOf(
        "RD985" to "ربيتر هيتيرا",
        "RD982" to "ربيتر هيتيرا",
        "RD625" to "ربيتر هيتيرا",
        "HR1065" to "ربيتر هيتيرا رقمي",
        "PD785" to "قبضة لاسلكية هيتيرا",
        "PD705" to "قبضة لاسلكية هيتيرا",
        "PD685" to "قبضة لاسلكية هيتيرا",
        "PD605" to "قبضة لاسلكية هيتيرا",
        "PD505" to "قبضة لاسلكية هيتيرا",
        "PD485" to "قبضة لاسلكية هيتيرا",
        "HP785" to "قبضة لاسلكية هيتيرا",
        "HP685" to "قبضة لاسلكية هيتيرا",
        "MD785" to "جهاز قاعدة / عربة هيتيرا",
        "MD655" to "جهاز قاعدة / عربة هيتيرا",
        "HM785" to "جهاز قاعدة / عربة هيتيرا"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = cBg
        buildModernUI()
        loadCorpsData()
    }

    private fun pill(color: Int, r: Float = 12f, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = r * resources.displayMetrics.density
        if (strokeColor != 0) setStroke((1.5f * resources.displayMetrics.density).toInt(), strokeColor)
    }

    private fun styledEdit(hintText: String, defaultVal: String = ""): EditText = EditText(this).apply {
        hint = hintText
        setText(defaultVal)
        setHintTextColor(cSub)
        setTextColor(cText)
        textSize = 14f
        background = pill(cInput, 10f, Color.parseColor("#334155"))
        setPadding(24, 18, 24, 18)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 7, 0, 7) }
    }

    private fun styledAuto(hintText: String, defaultVal: String, items: Array<String>): AutoCompleteTextView =
        AutoCompleteTextView(this).apply {
            hint = hintText
            setText(defaultVal)
            setHintTextColor(cSub)
            setTextColor(cText)
            textSize = 14f
            threshold = 1
            background = pill(cInput, 10f, Color.parseColor("#334155"))
            setPadding(24, 18, 24, 18)
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, items))
            setOnClickListener { showDropDown() }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 7, 0, 7) }
        }

    private fun buildModernUI() {
        val scroll = ScrollView(this).apply { setBackgroundColor(cBg) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 26, 26, 26)
        }

        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pill(cCard, 16f, cGold)
            setPadding(24, 20, 24, 20)
            gravity = Gravity.CENTER
        }
        banner.addView(TextView(this).apply {
            text = "الجمهورية العربية السورية - وزارة الدفاع"
            setTextColor(cGold); textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
        })
        banner.addView(TextView(this).apply {
            text = "فرع الصيانة / الرحبة الشمالية - كشف وإصلاح العتاد"
            setTextColor(cText); textSize = 13f; gravity = Gravity.CENTER
            setPadding(0, 4, 0, 0)
        })
        root.addView(banner)

        val corpsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pill(cCard, 14f)
            setPadding(22, 18, 22, 18)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 14, 0, 14) }
        }
        corpsCard.addView(TextView(this).apply {
            text = "الجهة / الفيلق (ملف إكسل مستقل لكل فيلق):"
            setTextColor(cSub); textSize = 12f; setTypeface(null, Typeface.BOLD)
        })

        val corpsList = arrayOf("الفيلق الأول", "الفيلق الثاني", "الفيلق الثالث", "الفيلق الرابع", "الفيلق الخامس", "الرحبة الشمالية")
        spCorps = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, corpsList)
            setSelection(1)
            setBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 8) }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { loadCorpsData() }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        corpsCard.addView(spCorps)

        tvCounter = TextView(this).apply {
            text = "إجمالي الأجهزة المسجلة: 0"
            setTextColor(Color.parseColor("#38BDF8")); textSize = 14f; setTypeface(null, Typeface.BOLD)
        }
        corpsCard.addView(tvCounter)
        root.addView(corpsCard)

        val formCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pill(cCard, 14f)
            setPadding(22, 18, 22, 18)
        }

        spCardType = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, arrayOf("بطاقة كشف فني", "بطاقة إصلاح عتاد فني"))
            setBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 4, 0, 8) }
        }
        formCard.addView(spCardType)

        val today = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
        val rowNums = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        etCardNo = styledEdit("رقم البطاقة", "5").apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 6, 6, 6) }
        }
        etReqNo = styledEdit("رقم طلب الإصلاح", "4").apply {
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(6, 6, 0, 6) }
        }
        rowNums.addView(etCardNo); rowNums.addView(etReqNo)
        formCard.addView(rowNums)

        etReqDate = styledEdit("تاريخ طلب الإصلاح", today)
        formCard.addView(etReqDate)

        val scanRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 10)
        }
        val btnSmartCam = Button(this).apply {
            text = "📸 تعرف ذكي على الجهاز / البطاقة"
            setTextColor(Color.BLACK); background = pill(cGold); setTypeface(null, Typeface.BOLD); textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, -2, 1.2f).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { startCameraCapture(2) }
        }
        val btnBarcode = Button(this).apply {
            text = "🔍 باركود S/N"
            setTextColor(Color.WHITE); background = pill(cPrimary); setTypeface(null, Typeface.BOLD); textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, -2, 0.8f).apply { setMargins(6, 0, 0, 0) }
            setOnClickListener { startCameraCapture(1) }
        }
        scanRow.addView(btnSmartCam); scanRow.addView(btnBarcode)
        formCard.addView(scanRow)

        val equipTypes = arrayOf("ربيتر هيتيرا", "قبضة لاسلكية هيتيرا", "جهاز قاعدة / عربة هيتيرا", "جهاز اتصال لاسلكي", "وحدة تغذية / شاحن")
        val models = modelToTypeMap.keys.toTypedArray()

        etEquipType = styledAuto("نوع العتاد (كتابة أو من الكاميرا)", "ربيتر هيتيرا", equipTypes)
        etModel = styledAuto("الطراز (مثال: RD985 / PD785)", "RD985", models)
        etSerial = styledEdit("الرقم التسلسلي S/N (كتابة أو باركود)")
        etTests = styledAuto("الفحوص المجراة / العمل المنفذ", "فحص شامل وبرمجة", arrayOf("فحص شامل وبرمجة", "تصفير وإعادة برمجة", "صيانة دائرة الإرسال", "فحص استطاعة واستقبال", "استبدال قطع"))
        etResult = styledAuto("نتيجة الفحص", "صالح للعمل", arrayOf("صالح للعمل", "تم الإصلاح بنجاح", "يحتاج قطع تبديل", "خارج الخدمة"))
        etNotes = styledEdit("التوصية / الملاحظات", "-")

        formCard.addView(etEquipType)
        formCard.addView(etModel)
        formCard.addView(etSerial)
        formCard.addView(etTests)
        formCard.addView(etResult)
        formCard.addView(etNotes)

        val btnAdd = Button(this).apply {
            text = "➕ إضافة الجهاز إلى سجل الفيلق"
            setTextColor(Color.WHITE); background = pill(cSuccess); setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 12, 0, 0) }
            setOnClickListener { addRecord() }
        }
        formCard.addView(btnAdd)
        root.addView(formCard)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)
        listItems = ListView(this).apply {
            this.adapter = this@MainActivity.adapter
            setBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1, 350).apply { setMargins(0, 14, 0, 14) }
            setOnItemLongClickListener { _, _, pos, _ ->
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("حذف السطر")
                    .setMessage("هل تريد حذف هذا الجهاز من سجل الفيلق؟")
                    .setPositiveButton("حذف") { _, _ -> records.removeAt(pos); saveCorpsData(); refreshList() }
                    .setNegativeButton("إلغاء", null).show()
                true
            }
        }
        root.addView(listItems)

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnExport = Button(this).apply {
            text = "📊 إصدار ملف إكسل للفيلق"
            setTextColor(Color.WHITE); background = pill(cPrimary); setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, -2, 2f).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { exportExcelCsv() }
        }
        val btnClear = Button(this).apply {
            text = "تصفير"
            setTextColor(Color.WHITE); background = pill(cDanger)
            layoutParams = LinearLayout.LayoutParams(0, -2, 0.8f)
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("تصفير سجل الفيلق")
                    .setMessage("هل تريد حذف جميع بيانات ${spCorps.selectedItem}؟")
                    .setPositiveButton("نعم") { _, _ -> records.clear(); saveCorpsData(); refreshList() }
                    .setNegativeButton("لا", null).show()
            }
        }
        actionRow.addView(btnExport); actionRow.addView(btnClear)
        root.addView(actionRow)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun startCameraCapture(mode: Int) {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 200)
            return
        }
        scanMode = mode
        val imgFile = File(cacheDir, "device_scan.jpg")
        photoUri = FileProvider.getUriForFile(this, "$packageName.provider", imgFile)
        startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply { putExtra(MediaStore.EXTRA_OUTPUT, photoUri) }, 300)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 300 && res == RESULT_OK && photoUri != null) {
            val image = InputImage.fromFilePath(this, photoUri!!)
            if (scanMode == 1) {
                BarcodeScanning.getClient().process(image).addOnSuccessListener { barcodes ->
                    val code = barcodes.firstOrNull()?.rawValue
                    if (!code.isNullOrEmpty()) {
                        etSerial.setText(code.trim())
                        Toast.makeText(this, "تم مسح الباركود: $code", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(this, "لم يُعثر على باركود واضح", Toast.LENGTH_SHORT).show()
                }
            } else {
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image).addOnSuccessListener { visionText ->
                    val upperText = visionText.text.uppercase()

                    var detectedModel = ""
                    for ((modelKey, equipName) in modelToTypeMap) {
                        if (upperText.contains(modelKey)) {
                            detectedModel = modelKey
                            etModel.setText(modelKey)
                            etEquipType.setText(equipName)
                            break
                        }
                    }

                    val snRegex = Regex("[A-Z0-9]{8,14}")
                    val serials = snRegex.findAll(upperText).map { it.value }
                        .filter { it.any { c -> c.isDigit() } && it.any { c -> c.isLetter() } && !modelToTypeMap.containsKey(it) }
                        .distinct().toList()

                    if (serials.size == 1) {
                        etSerial.setText(serials[0])
                        val msg = if (detectedModel.isNotEmpty()) "تم التعرف على: $detectedModel | S/N: ${serials[0]}" else "تم استخراج S/N: ${serials[0]}"
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    } else if (serials.size > 1) {
                        AlertDialog.Builder(this)
                            .setTitle("تم التعرف على ${serials.size} أجهزة")
                            .setMessage("الطراز المكتشف: ${detectedModel.ifEmpty { etModel.text }}\nالأرقام التسلسلية:\n${serials.joinToString("\n")}")
                            .setPositiveButton("إضافة الكل للجدول") { _, _ ->
                                for (sn in serials) { etSerial.setText(sn); addRecord(silent = true) }
                                Toast.makeText(this, "تمت إضافة ${serials.size} أجهزة بنجاح!", Toast.LENGTH_LONG).show()
                            }
                            .setNeutralButton("إدخال الأول فقط") { _, _ -> etSerial.setText(serials[0]) }
                            .show()
                    } else if (detectedModel.isNotEmpty()) {
                        Toast.makeText(this, "تم التعرف على الطراز ($detectedModel) - يرجى مسح الباركود للرقم التسلسلي", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "لم يتم التعرف على بيانات الجهاز، حاول تصوير الملصق بوضوح", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun addRecord(silent: Boolean = false) {
        val sn = etSerial.text.toString().trim()
        if (sn.isEmpty()) {
            if (!silent) Toast.makeText(this, "يرجى كتابة أو مسح الرقم التسلسلي S/N", Toast.LENGTH_SHORT).show()
            return
        }
        val obj = JSONObject().apply {
            put("cardType", spCardType.selectedItem.toString())
            put("cardNo", etCardNo.text.toString().trim())
            put("reqNo", etReqNo.text.toString().trim())
            put("reqDate", etReqDate.text.toString().trim())
            put("equipType", etEquipType.text.toString().trim())
            put("model", etModel.text.toString().trim())
            put("serial", sn)
            put("tests", etTests.text.toString().trim())
            put("result", etResult.text.toString().trim())
            put("notes", etNotes.text.toString().trim())
            put("entryDate", SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()))
        }
        records.add(obj)
        saveCorpsData()
        refreshList()
        etSerial.setText("")
        if (!silent) Toast.makeText(this, "تمت إضافة الجهاز ($sn)", Toast.LENGTH_SHORT).show()
    }

    private fun corpsKey() = "corps_${spCorps.selectedItemPosition}"

    private fun saveCorpsData() {
        val arr = JSONArray()
        records.forEach { arr.put(it) }
        getSharedPreferences("TechCardsDB", MODE_PRIVATE).edit().putString(corpsKey(), arr.toString()).apply()
    }

    private fun loadCorpsData() {
        records.clear()
        val json = getSharedPreferences("TechCardsDB", MODE_PRIVATE).getString(corpsKey(), "") ?: ""
        if (json.isNotEmpty()) {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) records.add(arr.getJSONObject(i))
        }
        refreshList()
    }

    private fun refreshList() {
        displayList.clear()
        for ((idx, r) in records.withIndex()) {
            displayList.add("${idx + 1}. ${r.optString("equipType")} (${r.optString("model")}) | S/N: ${r.optString("serial")}")
        }
        adapter.notifyDataSetChanged()
        tvCounter.text = "إجمالي الأجهزة المسجلة لـ (${spCorps.selectedItem}): ${records.size}"
    }

    private fun exportExcelCsv() {
        if (records.isEmpty()) {
            Toast.makeText(this, "الجدول فارغ! أضف جهازاً واحداً على الأقل", Toast.LENGTH_SHORT).show()
            return
        }
        val corpsName = spCorps.selectedItem.toString().replace(" ", "_").replace("/", "-")
        val file = File(cacheDir, "كشف_فني_$corpsName.csv")
        FileOutputStream(file).use { out ->
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val sb = StringBuilder()
            sb.appendLine("م,الجهة / الفيلق,نوع البطاقة,رقم البطاقة,رقم طلب الإصلاح,تاريخ الطلب,نوع العتاد,الطراز,الرقم التسلسلي S/N,الفحوص المجراة,نتيجة الفحص,التوصية,تاريخ الكشف")
            for ((i, r) in records.withIndex()) {
                sb.appendLine("${i + 1},\"${spCorps.selectedItem}\",\"${r.optString("cardType")}\",\"${r.optString("cardNo")}\",\"${r.optString("reqNo")}\",\"${r.optString("reqDate")}\",\"${r.optString("equipType")}\",\"${r.optString("model")}\",\"${r.optString("serial")}\",\"${r.optString("tests")}\",\"${r.optString("result")}\",\"${r.optString("notes")}\",\"${r.optString("entryDate")}\"")
            }
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }

        val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "كشف فني - ${spCorps.selectedItem}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "إرسال أو حفظ ملف إكسل (${spCorps.selectedItem})"))
    }
}
