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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var tvResult: TextView
    private var cameraImageUri: Uri? = null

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

        val btnPick = findViewById<Button>(R.id.btnPick)
        val btnCamera = findViewById<Button>(R.id.btnCamera)
        tvResult = findViewById(R.id.tvResult)

        btnPick.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnCamera.setOnClickListener {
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
        val allChosen = mutableListOf<String>()

        for (order0 in orders) {

            val cleanedSelections = order0.plusSelections
                .map { it.trim() }
                .filter { it.length >= 2 && it.any { ch -> ch.isLetterOrDigit() } }

            val order = order0.copy(plusSelections = cleanedSelections)
            val result = MenuParser.expand(order)

            // 🔴 1) Missing selection → 致命错误 → 立即停止
            val hasMissingSelection =
                result.warnings.any { it.startsWith("Missing selection for") }

            if (hasMissingSelection) {
                val rv = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvGroups)
                rv.adapter = GroupLineAdapter(emptyList())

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
            allChosen += result.chosenOptions
        }

        // ✅ 汇总原料
        val aggregated = aggregateIngredients(allIngredientLines)
        val uiGroups = toUiGroups(aggregated)

        val rv = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvGroups)
        rv.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        rv.adapter = GroupLineAdapter(uiGroups)

        // ⚠ 显示非致命提示（例如 Unknown menu）
        tvResult.text = if (allWarnings.isNotEmpty())
            allWarnings.joinToString("\n") { "- $it" }
        else
            ""
    }
    private fun aggregateIngredients(allLines: List<String>): List<String> {
        val map = linkedMapOf<String, Int>()

        val rx = Regex("""^\s*(.+?)\s*×\s*(\d+)\s*$""")

        for (line in allLines) {
            val m = rx.find(line) ?: continue
            val name = m.groupValues[1].trim()
            val qty = m.groupValues[2].toInt()
            map[name] = (map[name] ?: 0) + qty
        }

        // 输出格式：原料 × 总数
        return map.entries
            .map { (name, qty) -> "$name × $qty" }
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

}