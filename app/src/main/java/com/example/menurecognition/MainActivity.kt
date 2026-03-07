package com.example.menurecognition

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelLazy
import android.widget.ImageButton
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var tvResult: TextView
    private var cameraImageUri: Uri? = null

    private val ingredientTotals: MutableMap<String, Int> = linkedMapOf()

    private val warningMessages: MutableList<String> = mutableListOf()

    private lateinit var groupLineAdapter: GroupLineAdapter

    // 1) 相册选图
    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                tvResult.text = "Processing OCR..."
                runOcr(uri)
            }
        }

    // 2) 系统相机拍照（写入 Uri）
    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                cameraImageUri?.let { uri ->
                    tvResult.text = "Processing OCR..."
                    runOcr(uri)
                }
            } else {
                tvResult.text = "Camera canceled."
            }
        }

    // 3) 运行时请求相机权限（修复 revoked permission 闪退）
    private val requestCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                openCamera()
            } else {
                tvResult.text = "Camera permission denied. Please allow it in Settings."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnPick = findViewById<ImageButton>(R.id.btnPick)
        val btnAdd = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.btnAdd)
        val btnClear = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.btnClear)
        tvResult = findViewById(R.id.tvResult)


        btnPick.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnAdd.setOnClickListener {
            try {
                tvResult.text = "Opening camera..."

                val granted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (granted) {
                    openCamera()
                } else {
                    // 触发系统权限弹窗
                    requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }

            } catch (e: Exception) {
                tvResult.text = "Camera error: ${e.javaClass.simpleName}\n${e.message}"
                android.util.Log.e("MenuOCR", "Camera button crashed", e)
            }
        }
        btnClear.setOnClickListener {
            clearAllData()
        }
        val rv = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvGroups)
        rv.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)

        groupLineAdapter = GroupLineAdapter(emptyList())
        rv.adapter = groupLineAdapter
    }

    // 把“创建 Uri + 启动相机”集中在这里
    private fun openCamera() {
        val uri = createImageUri()
        cameraImageUri = uri
        takePictureLauncher.launch(uri)
    }

    /**
     * 创建临时图片 Uri（FileProvider + cacheDir）
     * 注意：Manifest 里的 provider authorities 要与这里完全一致
     */
    private fun createImageUri(): Uri {
        val imageFile = File.createTempFile("menu_", ".jpg", cacheDir)
        return FileProvider.getUriForFile(
            this,
            "com.example.menurecognition.fileprovider",
            imageFile
        )
    }

    private fun runOcr(uri: Uri) {
        val image = InputImage.fromFilePath(this, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        recognizer.process(image)
            .addOnSuccessListener { result ->
                handleOcrText(result.text)
            }
            .addOnFailureListener { e ->
                tvResult.text = "OCR failed: ${e.message ?: "unknown error"}"
            }
    }
    private fun handleOcrText(ocrText: String) {

        val normalizedText = ocrText
            .replace("＋", "+")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        val orders = MenuParser.parseOrders(normalizedText)

        if (orders.isEmpty()) {
            tvResult.text = "Could not parse any orders.\n\nRAW:\n$ocrText"
            return
        }

        val allIngredientLines = mutableListOf<String>()
        val allWarnings = mutableListOf<String>()

        for (order0 in orders) {

            val cleanedSelections = order0.plusSelections
                .map { it.trim() }
                .filter { it.length >= 2 && it.any { ch -> ch.isLetterOrDigit() } }

            val order = order0.copy(plusSelections = cleanedSelections)
            val result = MenuParser.expand(order)

            // 🔴 1) Missing selection → 致命错误 → 不加入累计，只提示重拍
            val hasMissingSelection =
                result.warnings.any { it.startsWith("Missing selection for") }

            if (hasMissingSelection) {
                tvResult.text = result.warnings.joinToString("\n")
                return
            }

            // 🟡 2) Unknown menu → 非致命 → 只提示，跳过该单
            val hasUnknownMenu =
                result.warnings.any { it.startsWith("Unknown menu:") }

            if (hasUnknownMenu) {
                allWarnings += result.warnings
                continue
            }

            // 🟢 3) 正常订单
            allIngredientLines += result.lines
            allWarnings += result.warnings
        }

        // 如果这次没有任何有效原料可加入
        if (allIngredientLines.isEmpty()) {
            tvResult.text = if (allWarnings.isNotEmpty()) {
                allWarnings.joinToString("\n") { "- $it" }
            } else {
                "No valid ingredients were added."
            }
            return
        }

        // ✅ 本次扫描结果 -> totals
        val scanTotals = linesToTotals(allIngredientLines)

        // ✅ 合并到常驻 totals
        mergeIntoTotals(scanTotals)

        // ✅ 刷新累计显示
        renderCurrentTotals()

        // ✅ 保存非致命 warning
        warningMessages.clear()
        warningMessages.addAll(allWarnings)

        // ✅ 底部提示
        tvResult.text = buildString {
            appendLine("Added successfully.")
            if (allWarnings.isNotEmpty()) {
                appendLine()
                allWarnings.forEach { appendLine("- $it") }
            }
        }.trim()
    }
    private fun toUiGroups(aggregatedLines: List<String>): List<UiGroupLine> {

        val rx = Regex("""^\s*(.+?)\s*×\s*(\d+)\s*$""")
        val nameToQty = mutableMapOf<String, Int>()

        for (line in aggregatedLines) {
            val m = rx.find(line) ?: continue
            val name = m.groupValues[1].trim()
            val qty = m.groupValues[2].toInt()
            nameToQty[name] = qty
        }

        val used = mutableSetOf<String>()
        val result = mutableListOf<UiGroupLine>()

        // 1) 绑定组：组内每个原料都带自己的 qty
        for (group in BOUND_GROUPS) {
            val present: List<UiBubbleItem> = group.items
                .filter { nameToQty.containsKey(it) }
                .map { itemName ->
                    UiBubbleItem(name = itemName, qty = nameToQty[itemName]!!)
                }

            if (present.isEmpty()) continue

            result += UiGroupLine(bubbles = present)
            used.addAll(present.map { it.name })
        }

        // 2) 剩余项：单独成组（一个气泡）
        val leftovers = nameToQty.keys.filter { it !in used }.sorted()
        for (name in leftovers) {
            result += UiGroupLine(
                bubbles = listOf(UiBubbleItem(name = name, qty = nameToQty[name]!!))
            )
        }

        return result
    }
    private fun clearAllData() {
        ingredientTotals.clear()
        warningMessages.clear()
        groupLineAdapter.updateData(emptyList())
        tvResult.text = "Cleared."
    }
    private fun linesToTotals(lines: List<String>): Map<String, Int> {
        val rx = Regex("""^\s*(.+?)\s*×\s*(\d+)\s*$""")
        val totals = linkedMapOf<String, Int>()

        for (line in lines) {
            val m = rx.find(line) ?: continue
            val name = m.groupValues[1].trim()
            val qty = m.groupValues[2].toInt()

            totals[name] = (totals[name] ?: 0) + qty
        }

        return totals
    }
    private fun mergeIntoTotals(scanTotals: Map<String, Int>) {
        for ((name, qty) in scanTotals) {
            ingredientTotals[name] = (ingredientTotals[name] ?: 0) + qty
        }
    }
    private fun renderCurrentTotals() {
        val aggregatedLines = ingredientTotals.map { (name, qty) ->
            "$name × $qty"
        }

        val uiGroups = toUiGroups(aggregatedLines)
        groupLineAdapter.updateData(uiGroups)
    }

}