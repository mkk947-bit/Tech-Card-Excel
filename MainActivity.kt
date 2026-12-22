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
    private lateinit var etOrganizer: EditText
    private lateinit var etTechnician: EditText
    private lateinit var etInspector: EditText
    private lateinit var tvCounter: TextView
    private lateinit var listItems: ListView
    private lateinit var adapter: ArrayAdapter<String>

    private val records = mutableListOf<JSONObject>()
    private val displayList = mutableListOf<String>()
    private var photoUri: Uri? = null
    private var scanMode = 0
    private var currentTheme = 0

    private var cBg = 0; private var cCard = 0; private var cInput = 0
    private var cAccent = 0; private var cPrimary = 0; private var cSuccess = 0
    private var cDanger = 0; private var cText = 0; private var cSub = 0

    private val modelToTypeMap = mapOf(
        "RD985" to "ربيتر هيتيرا", "RD982" to "ربيتر هيتيرا", "RD625" to "ربيتر هيتيرا",
        "HR1065" to "ربيتر هيتيرا رقمي", "PD785" to "قبضة لاسلكية هيتيرا",
        "PD705" to "قبضة لاسلكية هيتيرا", "PD685" to "قبضة لاسلكية هيتيرا",
        "PD605" to "قبضة لاسلكية هيتيرا", "PD505" to "قبضة لاسلكية هيتيرا",
        "PD485" to "قبضة لاسلكية هيتيرا", "HP785" to "قبضة لاسلكية هيتيرا",
        "HP685" to "قبضة لاسلكية هيتيرا", "MD785" to "جهاز قاعدة / عربة هيتيرا",
        "MD655" to "جهاز قاعدة / عربة هيتيرا", "HM785" to "جهاز قاعدة / عربة هيتيرا"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentTheme = getSharedPreferences("TechCardsDB", MODE_PRIVATE).getInt("theme_idx", 0)
        applyPalette(currentTheme)
        window.statusBarColor = cBg
        buildModernUI()
        loadCorpsData()
    }

    private fun applyPalette(idx: Int) {
        when (idx) {
            1 -> {
                cBg = Color.parseColor("#0D1B12"); cCard = Color.parseColor("#162B1E"); cInput = Color.parseColor("#0B160F")
                cAccent = Color.parseColor("#EAB308"); cPrimary = Color.parseColor("#15803D"); cSuccess = Color.parseColor("#059669")
                cDanger = Color.parseColor("#DC2626"); cText = Color.parseColor("#F8FAFC"); cSub = Color.parseColor("#A7F3D0")
            }
            2 -> {
                cBg = Color.parseColor("#111827"); cCard = Color.parseColor("#1F2937"); cInput = Color.parseColor("#0F172A")
                cAccent = Color.parseColor("#38BDF8"); cPrimary = Color.parseColor("#0284C7"); cSuccess = Color.parseColor("#10B981")
                cDanger = Color.parseColor("#EF4444"); cText = Color.parseColor("#F9FAFB"); cSub = Color.parseColor("#9CA3AF")
            }
            3 -> {
                cBg = Color.parseColor("#F1F5F9"); cCard = Color.parseColor("#FFFFFF"); cInput = Color.parseColor("#F8FAFC")
                cAccent = Color.parseColor("#B45309"); cPrimary = Color.parseColor("#0369A1"); cSuccess = Color.parseColor("#047857")
                cDanger = Color.parseColor("#B91C1C"); cText = Color.parseColor("#0F172A"); cSub = Color.parseColor("#475569")
            }
            else -> {
                cBg = Color.parseColor("#0B1120"); cCard = Color.parseColor("#162032"); cInput = Color.parseColor("#0F172A")
                cAccent = Color.parseColor("#D4AF37"); cPrimary = Color.parseColor("#0284C7"); cSuccess = Color.parseColor("#059669")
                cDanger = Color.parseColor("#DC2626"); cText = Color.parseColor("#F8FAFC"); cSub = Color.parseColor("#94A3B8")
            }
        }
    }

    private fun switchTheme(idx: Int) {
        currentTheme = idx
        getSharedPreferences("TechCardsDB", MODE_PRIVATE).edit().putInt("theme_idx", idx).apply()
        recreate()
    }

    private fun pill(color: Int, r: Float = 12f, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = r * resources.displayMetrics.density
        if (strokeColor != 0) setStroke((1.5f * resources.displayMetrics.density).toInt(), strokeColor)
    }

    private fun fieldLabel(title: String): TextView = TextView(this).apply {
        text = title; setTextColor(cAccent); textSize = 12f; setTypeface(null, Typeface.BOLD); setPadding(4, 10, 4, 2)
    }

    private fun clearSpinner(items: Array<String>): Spinner = Spinner(this).apply {
        adapter = object : ArrayAdapter<String>(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items) {
            override fun getView(pos: Int, cv: View?, parent: ViewGroup): View =
                (super.getView(pos, cv, parent) as TextView).apply { setTextColor(Color.BLACK); textSize = 15f; setTypeface(null, Typeface.BOLD); setPadding(24, 18, 24, 18) }
            override fun getDropDownView(pos: Int, cv: View?, parent: ViewGroup): View =
                (super.getDropDownView(pos, cv, parent) as TextView).apply { setTextColor(Color.BLACK); setBackgroundColor(Color.WHITE); textSize = 15f; setPadding(24, 22, 24, 22) }
        }
        background = pill(Color.WHITE, 10f, cAccent)
    }

    private fun styledEdit(hintText: String, defaultVal: String = ""): EditText = EditText(this).apply {
        hint = hintText; setText(defaultVal); setHintTextColor(cSub); setTextColor(cText); textSize = 14f
        background = pill(cInput, 10f, Color.parseColor("#475569")); setPadding(24, 16, 24, 16)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 2, 0, 6) }
    }

    private fun styledAuto(hintText: String, defaultVal: String, items: Array<String>): AutoCompleteTextView =
        AutoCompleteTextView(this).apply {
            hint = hintText; setText(defaultVal); setHintTextColor(cSub); setTextColor(cText); textSize = 14f; threshold = 1
            background = pill(cInput, 10f, Color.parseColor("#475569")); setPadding(24, 16, 24, 16)
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, items))
            setOnClickListener { showDropDown() }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 2, 0, 6) }
        }

    private fun buildModernUI() {
        val prefs = getSharedPreferences("TechCardsDB", MODE_PRIVATE)
        val scroll = ScrollView(this).apply { setBackgroundColor(cBg) }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(26, 26, 26, 26) }

        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pill(cCard, 16f, cAccent); setPadding(20, 18, 20, 18); gravity = Gravity.CENTER
        }
        banner.addView(TextView(this).apply {
            text = "الجمهورية العربية السورية - وزارة الدفاع"; setTextColor(cAccent); textSize = 15f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
        })
        banner.addView(TextView(this).apply {
            text = "فرع الصيانة / الرحبة الشمالية - كشف وإصلاح العتاد"; setTextColor(cText); textSize = 13f; gravity = Gravity.CENTER; setPadding(0, 4, 0, 12)
        })

        val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val themeNames = arrayOf("كحلي", "عسكري", "فولاذي", "نهاري")
        val themeColors = arrayOf("#0B1120", "#15803D", "#38BDF8", "#F1F5F9")
        for (i in 0..3) {
            val tvTheme = TextView(this).apply {
                text = themeNames[i]; textSize = 12f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD)
                setTextColor(if (i == 3 || i == 2) Color.BLACK else Color.WHITE)
                background = pill(Color.parseColor(themeColors[i]), 16f, if (currentTheme == i) cAccent else Color.GRAY)
                setPadding(4, 14, 4, 14)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(5, 0, 5, 0) }
                setOnClickListener { switchTheme(i) }
            }
            themeRow.addView(tvTheme)
        }
        banner.addView(themeRow)
        root.addView(banner)

        val corpsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pill(cCard, 14f); setPadding(22, 16, 22, 16)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 14, 0, 14) }
        }
        corpsCard.addView(fieldLabel("الجهة الوارد منها / الفيلق:"))
        spCorps = clearSpinner(arrayOf("الفيلق الأول", "الفيلق الثاني", "الفيلق الثالث", "الفيلق الرابع", "الفيلق الخامس", "الرحبة الشمالية")).apply {
            setSelection(1); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 4, 0, 8) }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { loadCorpsData() }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        corpsCard.addView(spCorps)
        tvCounter = TextView(this).apply { text = "إجمالي الأجهزة المسجلة: 0"; setTextColor(cPrimary); textSize = 14f; setTypeface(null, Typeface.BOLD) }
        corpsCard.addView(tvCounter)
        root.addView(corpsCard)

        val formCard = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = pill(cCard, 14f); setPadding(22, 16, 22, 16) }
        formCard.addView(fieldLabel("نوع المعاملة / البطاقة:"))
        spCardType = clearSpinner(arrayOf("بطاقة كشف فني", "بطاقة إصلاح عتاد فني")).apply { layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 4, 0, 8) } }
        formCard.addView(spCardType)

        val today = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
        val rowNums = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val colCardNo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, 6, 0) } }
        colCardNo.addView(fieldLabel("رقم البطاقة:")); etCardNo = styledEdit("رقم البطاقة", "5"); colCardNo.addView(etCardNo)
        val colReqNo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(6, 0, 0, 0) } }
        colReqNo.addView(fieldLabel("رقم طلب الإصلاح (الوصل):")); etReqNo = styledEdit("رقم الوصل", "4"); colReqNo.addView(etReqNo)
        rowNums.addView(colCardNo); rowNums.addView(colReqNo); formCard.addView(rowNums)

        formCard.addView(fieldLabel("تاريخ طلب الإصلاح:")); etReqDate = styledEdit("YYYY/MM/DD", today); formCard.addView(etReqDate)

        val scanRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 12, 0, 8) }
        val btnSmartCam = Button(this).apply {
            text = "📸 تصوير الجهاز (أمام / خلف)"; setTextColor(Color.BLACK); background = pill(cAccent); setTypeface(null, Typeface.BOLD); textSize = 11f
            layoutParams = LinearLayout.LayoutParams(0, -2, 1.1f).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener { startCameraCapture(2) }
        }
        val btnBarcode = Button(this).apply {
            text = "🔍 باركود S/N"; setTextColor(Color.WHITE); background = pill(cPrimary); setTypeface(null, Typeface.BOLD); textSize = 11f
            layoutParams = LinearLayout.LayoutParams(0, -2, 0.9f).apply { setMargins(6, 0, 0, 0) }
            setOnClickListener { startCameraCapture(1) }
        }
        scanRow.addView(btnSmartCam); scanRow.addView(btnBarcode); formCard.addView(scanRow)

        val equipTypes = arrayOf("ربيتر هيتيرا", "قبضة لاسلكية هيتيرا", "جهاز قاعدة / عربة هيتيرا", "جهاز اتصال لاسلكي", "وحدة تغذية / شاحن")
        val models = modelToTypeMap.keys.toTypedArray()

        formCard.addView(fieldLabel("نوع العتاد:")); etEquipType = styledAuto("اختر أو اكتب نوع العتاد", "ربيتر هيتيرا", equipTypes); formCard.addView(etEquipType)
        formCard.addView(fieldLabel("طراز الجهاز (Model):")); etModel = styledAuto("مثال: RD985 / MD785 / PD785", "RD985", models); formCard.addView(etModel)
        formCard.addView(fieldLabel("الرقم التسلسلي (S/N):")); etSerial = styledEdit("امسح الباركود أو اكتب S/N هنا"); formCard.addView(etSerial)
        formCard.addView(fieldLabel("الفحوص المجراة / العمل المنفذ:"))
        etTests = styledAuto("الفحص أو العمل المنفذ", "فحص شامل وبرمجة", arrayOf("فحص شامل وبرمجة", "تصفير وإعادة برمجة", "صيانة دائرة الإرسال", "فحص استطاعة واستقبال", "استبدال قطع")); formCard.addView(etTests)
        formCard.addView(fieldLabel("نتيجة الفحص:"))
        etResult = styledAuto("حالة الجهاز بعد الفحص", "صالح للعمل", arrayOf("صالح للعمل", "تم الإصلاح بنجاح", "يحتاج قطع تبديل", "خارج الخدمة")); formCard.addView(etResult)
        formCard.addView(fieldLabel("التوصية / الملاحظات:")); etNotes = styledEdit("اكتب التوصية أو اتركها (-)", "-"); formCard.addView(etNotes)
        formCard.addView(fieldLabel("اسم منظم الطلب / البطاقة:")); etOrganizer = styledEdit("أدخل اسم منظم الطلب", prefs.getString("staff_org", "") ?: ""); formCard.addView(etOrganizer)
        formCard.addView(fieldLabel("اسم فني الصيانة:")); etTechnician = styledEdit("أدخل اسم فني الصيانة", prefs.getString("staff_tech", "") ?: ""); formCard.addView(etTechnician)
        formCard.addView(fieldLabel("اسم مسؤول الكشف الفني / رئيس القسم:")); etInspector = styledEdit("أدخل اسم مسؤول الكشف الفني", prefs.getString("staff_insp", "") ?: ""); formCard.addView(etInspector)

        val btnAdd = Button(this).apply {
            text = "➕ إضافة الجهاز إلى سجل الفيلق"; setTextColor(Color.WHITE); background = pill(cSuccess); setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 14, 0, 0) }
            setOnClickListener { addRecord() }
        }
        formCard.addView(btnAdd); root.addView(formCard)

        adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, displayList) {
            override fun getView(pos: Int, cv: View?, parent: ViewGroup): View =
                (super.getView(pos, cv, parent) as TextView).apply { setTextColor(Color.BLACK); textSize = 13f }
        }
        listItems = ListView(this).apply {
            this.adapter = this@MainActivity.adapter; setBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1, 350).apply { setMargins(0, 14, 0, 14) }
            setOnItemLongClickListener { _, _, pos, _ ->
                AlertDialog.Builder(this@MainActivity).setTitle("حذف السطر").setMessage("هل تريد حذف هذا الجهاز من سجل الفيلق؟")
                    .setPositiveButton("حذف") { _, _ -> records.removeAt(pos); saveCorpsData(); refreshList() }
                    .setNegativeButton("إلغاء", null).show()
                true
            }
        }
        root.addView(listItems)

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnExport = Button(this).apply {
            text = "📊 إصدار ملف إكسل مطابق للنموذج"; setTextColor(Color.WHITE); background = pill(cPrimary); setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, -2, 2f).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { exportOfficialExcel() }
        }
        val btnClear = Button(this).apply {
            text = "تصفير"; setTextColor(Color.WHITE); background = pill(cDanger); layoutParams = LinearLayout.LayoutParams(0, -2, 0.8f)
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("تصفير سجل الفيلق").setMessage("هل تريد حذف جميع بيانات ${spCorps.selectedItem}؟")
                    .setPositiveButton("نعم") { _, _ -> records.clear(); saveCorpsData(); refreshList() }
                    .setNegativeButton("لا", null).show()
            }
        }
        actionRow.addView(btnExport); actionRow.addView(btnClear); root.addView(actionRow)
        scroll.addView(root); setContentView(scroll)
    }

    private fun startCameraCapture(mode: Int) {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 200); return
        }
        scanMode = mode
        try {
            val imgFile = File(cacheDir, "device_scan.jpg")
            photoUri = FileProvider.getUriForFile(this, "$packageName.provider", imgFile)
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivityForResult(intent, 300)
        } catch (e: Exception) {
            photoUri = null
            try { startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE), 301) }
            catch (_: Exception) { Toast.makeText(this, "تعذر فتح الكاميرا", Toast.LENGTH_SHORT).show() }
        }
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 200 && res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED) startCameraCapture(scanMode)
        else Toast.makeText(this, "يجب منح صلاحية الكاميرا للتصوير", Toast.LENGTH_SHORT).show()
    }

    private fun classifyDeviceFromVisuals(bmp: Bitmap): Pair<String, String> {
        val w = bmp.width; val h = bmp.height
        val scaled = Bitmap.createScaledBitmap(bmp, 64, 64, true)
        var darkPixels = 0; var blueScreen = 0; var orangeBtn = 0
        for (y in 12 until 52) for (x in 12 until 52) {
            val p = scaled.getPixel(x, y)
            val r = (p shr 16) and 0xff; val g = (p shr 8) and 0xff; val b = p and 0xff
            if (r < 75 && g < 75 && b < 85) darkPixels++
            if (b > 130 && g > 90 && r < 110) blueScreen++
            if (r > 180 && g > 100 && b < 80) orangeBtn++
        }
        scaled.recycle()
        return if (h > w * 1.15) {
            if (blueScreen > 35) Pair("PD785", "قبضة لاسلكية هيتيرا") else Pair("PD505", "قبضة لاسلكية هيتيرا")
        } else {
            if (orangeBtn > 18 || (darkPixels > 700 && blueScreen > 25)) Pair("RD985", "ربيتر هيتيرا")
            else Pair("MD785", "جهاز قاعدة / عربة هيتيرا")
        }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if ((req == 300 || req == 301) && res == RESULT_OK) {
            val bitmap: Bitmap? = if (req == 300 && photoUri != null) contentResolver.openInputStream(photoUri!!)?.use { BitmapFactory.decodeStream(it) }
                else data?.extras?.get("data") as? Bitmap
            if (bitmap == null) return
            val image = InputImage.fromBitmap(bitmap, 0)

            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image).addOnSuccessListener { visionText ->
                val cleanText = visionText.text.uppercase().replace("-", "").replace(" ", "").replace("\n", "")
                var detectedModel = ""; var detectedType = ""
                for ((modelKey, equipName) in modelToTypeMap) {
                    if (cleanText.contains(modelKey)) { detectedModel = modelKey; detectedType = equipName; break }
                }
                if (detectedModel.isEmpty()) {
                    when {
                        cleanText.contains("985") -> { detectedModel = "RD985"; detectedType = "ربيتر هيتيرا" }
                        cleanText.contains("982") -> { detectedModel = "RD982"; detectedType = "ربيتر هيتيرا" }
                        cleanText.contains("MD785") || cleanText.contains("M0785") -> { detectedModel = "MD785"; detectedType = "جهاز قاعدة / عربة هيتيرا" }
                        cleanText.contains("PD785") || cleanText.contains("P0785") -> { detectedModel = "PD785"; detectedType = "قبضة لاسلكية هيتيرا" }
                        cleanText.contains("685") -> { detectedModel = "PD685"; detectedType = "قبضة لاسلكية هيتيرا" }
                        cleanText.contains("505") -> { detectedModel = "PD505"; detectedType = "قبضة لاسلكية هيتيرا" }
                        cleanText.contains("485") -> { detectedModel = "PD485"; detectedType = "قبضة لاسلكية هيتيرا" }
                    }
                }
                var isVisualGuess = false
                if (detectedModel.isEmpty() && scanMode == 2) {
                    val vis = classifyDeviceFromVisuals(bitmap)
                    detectedModel = vis.first; detectedType = vis.second; isVisualGuess = true
                }
                if (detectedModel.isNotEmpty()) { etModel.setText(detectedModel); etEquipType.setText(detectedType) }

                BarcodeScanning.getClient().process(image).addOnSuccessListener { barcodes ->
                    val barcodeVal = barcodes.firstOrNull()?.rawValue?.trim()
                    if (!barcodeVal.isNullOrEmpty() && barcodeVal.length >= 6) {
                        etSerial.setText(barcodeVal)
                        Toast.makeText(this, "تم التعرف: $detectedModel | S/N: $barcodeVal", Toast.LENGTH_LONG).show()
                        return@addOnSuccessListener
                    }
                    val snRegex = Regex("[A-Z0-9]{7,16}")
                    val serials = snRegex.findAll(cleanText).map { it.value }
                        .filter { it.count { c -> c.isDigit() } >= 4 && !modelToTypeMap.containsKey(it) && !it.startsWith("HYTERA") }
                        .distinct().toList()
                    if (serials.size == 1) {
                        etSerial.setText(serials[0])
                        Toast.makeText(this, "تم التعرف: $detectedModel | S/N: ${serials[0]}", Toast.LENGTH_LONG).show()
                    } else if (serials.size > 1) {
                        AlertDialog.Builder(this).setTitle("تم العثور على ${serials.size} أرقام تسلسلية")
                            .setMessage("الطراز: $detectedModel\n${serials.joinToString("\n")}")
                            .setPositiveButton("إضافة الكل للجدول") { _, _ ->
                                for (sn in serials) { etSerial.setText(sn); addRecord(silent = true) }
                                Toast.makeText(this, "تمت إضافة ${serials.size} أجهزة!", Toast.LENGTH_LONG).show()
                            }
                            .setNeutralButton("اختيار الأول فقط") { _, _ -> etSerial.setText(serials[0]) }.show()
                    } else if (detectedModel.isNotEmpty()) {
                        val prefix = if (isVisualGuess) "تم التعرف من شكل الجهاز:" else "تم التعرف على الطراز:"
                        Toast.makeText(this, "$prefix $detectedType ($detectedModel) - امسح السيريال من الخلف", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun saveStaffNames() {
        getSharedPreferences("TechCardsDB", MODE_PRIVATE).edit()
            .putString("staff_org", etOrganizer.text.toString().trim())
            .putString("staff_tech", etTechnician.text.toString().trim())
            .putString("staff_insp", etInspector.text.toString().trim()).apply()
    }

    private fun addRecord(silent: Boolean = false) {
        val sn = etSerial.text.toString().trim()
        if (sn.isEmpty()) { if (!silent) Toast.makeText(this, "يرجى كتابة أو مسح الرقم التسلسلي S/N", Toast.LENGTH_SHORT).show(); return }
        saveStaffNames()
        val obj = JSONObject().apply {
            put("cardType", spCardType.selectedItem.toString()); put("cardNo", etCardNo.text.toString().trim())
            put("reqNo", etReqNo.text.toString().trim()); put("reqDate", etReqDate.text.toString().trim())
            put("equipType", etEquipType.text.toString().trim()); put("model", etModel.text.toString().trim())
            put("serial", sn); put("tests", etTests.text.toString().trim())
            put("result", etResult.text.toString().trim()); put("notes", etNotes.text.toString().trim())
        }
        records.add(obj); saveCorpsData(); refreshList(); etSerial.setText("")
        if (!silent) Toast.makeText(this, "تمت إضافة الجهاز ($sn)", Toast.LENGTH_SHORT).show()
    }

    private fun corpsKey() = "corps_${spCorps.selectedItemPosition}"
    private fun saveCorpsData() {
        val arr = JSONArray(); records.forEach { arr.put(it) }
        getSharedPreferences("TechCardsDB", MODE_PRIVATE).edit().putString(corpsKey(), arr.toString()).apply()
    }
    private fun loadCorpsData() {
        records.clear()
        val json = getSharedPreferences("TechCardsDB", MODE_PRIVATE).getString(corpsKey(), "") ?: ""
        if (json.isNotEmpty()) { val arr = JSONArray(json); for (i in 0 until arr.length()) records.add(arr.getJSONObject(i)) }
        refreshList()
    }
    private fun refreshList() {
        displayList.clear()
        for ((idx, r) in records.withIndex()) displayList.add("${idx + 1}. ${r.optString("equipType")} (${r.optString("model")}) | S/N: ${r.optString("serial")}")
        adapter.notifyDataSetChanged()
        tvCounter.text = "إجمالي الأجهزة المسجلة لـ (${spCorps.selectedItem}): ${records.size}"
    }

    private fun exportOfficialExcel() {
        if (records.isEmpty()) { Toast.makeText(this, "الجدول فارغ! أضف جهازاً واحداً على الأقل", Toast.LENGTH_SHORT).show(); return }
        saveStaffNames()
        val corpsName = spCorps.selectedItem.toString()
        val safeCorps = corpsName.replace(" ", "_").replace("/", "-")
        val cardType = spCardType.selectedItem.toString()
        val cardNo = etCardNo.text.toString().trim()
        val reqNo = etReqNo.text.toString().trim()
        val reqDate = etReqDate.text.toString().trim()
        val orgName = etOrganizer.text.toString().trim().ifEmpty { "........................" }
        val techName = etTechnician.text.toString().trim().ifEmpty { "........................" }
        val inspName = etInspector.text.toString().trim().ifEmpty { "........................" }

        val L = "\u003C"
        val file = File(cacheDir, "${cardType}_${safeCorps}.xls")
        val sb = StringBuilder()
        sb.append("${L}html xmlns:x='urn:schemas-microsoft-com:office:excel' dir='rtl' lang='ar'>${L}head>${L}meta charset='UTF-8'>")
        sb.append("${L}xml>${L}x:ExcelWorkbook>${L}x:ExcelWorksheets>${L}x:ExcelWorksheet>${L}x:Name>كشف فني${L}/x:Name>")
        sb.append("${L}x:WorksheetOptions>${L}x:DisplayRightToLeft/>${L}x:PageSetup>${L}x:Layout x:Orientation='Landscape'/>${L}/x:PageSetup>${L}/x:WorksheetOptions>")
        sb.append("${L}/x:ExcelWorksheet>${L}/x:ExcelWorksheets>${L}/x:ExcelWorkbook>${L}/xml>${L}style>")
        sb.append("body{font-family:Arial,sans-serif;direction:rtl;}")
        sb.append("table{border-collapse:collapse;table-layout:fixed;width:960px;direction:rtl;}")
        sb.append("td,th{border:1px solid #000;padding:8px;text-align:center;vertical-align:middle;font-size:12pt;word-wrap:break-word;}")
        sb.append(".hdr{background:#D9E1F2;font-weight:bold;height:38px;}")
        sb.append(".box{border:2px solid #000;font-size:15pt;font-weight:bold;background:#F2F2F2;}")
        sb.append(".nb td{border:none;font-weight:bold;font-size:12pt;}")
        sb.append("${L}/style>${L}/head>${L}body>")

        sb.append("${L}table class='nb'>${L}tr style='height:75px;'>")
        sb.append("${L}td colspan='2' style='text-align:right;line-height:1.5;'>الجمهورية العربية السورية${L}br>وزارة الدفاع${L}br>فرع الصيانة / الرحبة الشمالية${L}/td>")
        sb.append("${L}td colspan='3' class='box' style='border:2px solid #000;'>$cardType${L}br>${L}span style='font-size:13pt;'>رقم البطاقة: ( $cardNo )${L}/span>${L}/td>")
        sb.append("${L}td colspan='2' style='text-align:right;border:1px solid #000;line-height:1.6;'>رقم طلب الإصلاح: $reqNo${L}br>تاريخه: $reqDate${L}/td>")
        sb.append("${L}/tr>${L}tr style='height:38px;'>${L}td colspan='7' style='text-align:right;font-size:13pt;'>الجهة الوارد منها: ${L}u>&nbsp;&nbsp;&nbsp;$corpsName&nbsp;&nbsp;&nbsp;${L}/u>${L}/td>${L}/tr>${L}/table>")

        sb.append("${L}table>${L}tr class='hdr'>")
        sb.append("${L}th style='width:45px;'>م${L}/th>${L}th style='width:165px;'>نوع العتاد${L}/th>${L}th style='width:100px;'>الطراز${L}/th>")
        sb.append("${L}th style='width:140px;'>S/N${L}/th>${L}th style='width:220px;'>الفحوص المجراة / العمل المنفذ${L}/th>")
        sb.append("${L}th style='width:130px;'>نتيجة الفحص${L}/th>${L}th style='width:160px;'>التوصية${L}/th>${L}/tr>")

        val totalRows = maxOf(17, records.size)
        for (i in 0 until totalRows) {
            if (i < records.size) {
                val r = records[i]
                sb.append("${L}tr style='height:30px;'>${L}td>${i + 1}${L}/td>${L}td>${r.optString("equipType")}${L}/td>${L}td>${r.optString("model")}${L}/td>${L}td style='font-weight:bold;'>${r.optString("serial")}${L}/td>${L}td>${r.optString("tests")}${L}/td>${L}td>${r.optString("result")}${L}/td>${L}td>${r.optString("notes")}${L}/td>${L}/tr>")
            } else {
                sb.append("${L}tr style='height:28px;'>${L}td>${i + 1}${L}/td>${L}td>${L}/td>${L}td>${L}/td>${L}td>${L}/td>${L}td>${L}/td>${L}td>${L}/td>${L}td>${L}/td>${L}/tr>")
            }
        }
        sb.append("${L}/table>${L}br>")
        sb.append("${L}table class='nb'>${L}tr style='height:65px;'>")
        sb.append("${L}td colspan='2'>منظم الطلب / البطاقة${L}br>${L}br>$orgName${L}/td>")
        sb.append("${L}td colspan='3'>فني الصيانة${L}br>${L}br>$techName${L}/td>")
        sb.append("${L}td colspan='2'>مسؤول الكشف الفني${L}br>${L}br>$inspName${L}/td>")
        sb.append("${L}/tr>${L}/table>${L}/body>${L}/html>")

        FileOutputStream(file).use { out -> out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())); out.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.ms-excel"; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_SUBJECT, "$cardType - $corpsName"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "فتح أو مشاركة ملف الإكسل ($corpsName)"))
    }
}
