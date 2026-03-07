// MenuParser.kt
package com.example.menurecognition

import com.example.menurecognition.Group


data class ParseResult(
    val lines: List<String>,
    val chosenOptions: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

sealed class Group {
    data class AllOf(val items: List<String>) : Group()
    data class OneOf(val options: List<String>, val groupName: String) : Group()
}

data class MenuTemplate(
    val name: String,
    val groups: List<Group>
)

data class OrderLine(
    val qty: Int,
    val menuName: String,
    val plusSelections: List<String>
)

object MenuParser {

    // 你给的 Classic 模板
    val classic = MenuTemplate(
        name = "Classic",
        groups = listOf(
            Group.AllOf(listOf("Wagyu slice", "Enoki mushrooms")),
            Group.OneOf(listOf("King salmon", "Tooth fish"), groupName = "Fish Choice"),
            Group.OneOf(listOf("Teriyaki Chicken", "Angus", "MS 9+", "A5"), groupName = "Meat Choice"),
            Group.AllOf(listOf("Fried Rice", "Beef mince"))
        )
    )
    val meatLover = MenuTemplate(
        name = "Meat Lover",
        groups = listOf(
            Group.AllOf(listOf("Wagyu slice", "Enoki mushrooms")),
            Group.AllOf(listOf("Teriyaki Chicken")),
            Group.OneOf(listOf("Angus", "MS 9+", "A5"), groupName = "Meat Choice"),
            Group.AllOf(listOf("Fried Rice", "Beef mince"))
        )
    )

    val seafoodLover = MenuTemplate(
        name = "Seafood Lover",
        groups = listOf(
            Group.AllOf(listOf("Green Lip Abalone", "Wakame")),
            Group.OneOf(listOf("King salmon", "Tooth fish"), groupName = "Fish Choice"),
            Group.AllOf(listOf("Lobster", "Fennel", "Lime")),
            Group.AllOf(listOf("Fried Rice", "Diced prawns"))
        )
    )

    val signature = MenuTemplate(
        name = "Signature",
        groups = listOf(
            Group.AllOf(listOf("Steamed Egg", "Foie Gras")),
            Group.AllOf(listOf("Green Lip Abalone", "Wakame")),
            Group.AllOf(listOf("Lobster", "Fennel", "Lime")),
            Group.OneOf(listOf("MS 9+", "A5"), groupName = "Meat Choice") ,
            Group.AllOf(listOf("Fried Rice", "Beef mince"))
        )
    )
    val KidsMenu = MenuTemplate(
        name = "Kid s Menu",
        groups = listOf(
            Group.AllOf(listOf("Wagyu slice", "Enoki mushrooms")),
            Group.AllOf(listOf("Potstick Gyoza")),
            Group.AllOf(listOf("Steamed Egg", "Foie Gras")),
            Group.OneOf(listOf("King salmon", "Teriyaki Chicken","Angus"), groupName = "Meat Choice"),
            Group.AllOf(listOf("Fried Rice", "Beef mince"))
        )
    )
    val Vegetarian = MenuTemplate(
        name = "Vegetarian",
        groups = listOf(
            Group.AllOf(listOf("Potstick Gyoza")),
            Group.AllOf(listOf("Silken Tofu","Asparagus and Baby Corn")),
            Group.AllOf(listOf("Fried Rice", "Chopped Vegetables"))
        )
    )


    private val templates = listOf(
        classic, meatLover, seafoodLover, signature, KidsMenu, Vegetarian
    ).associateBy { key(it.name) }

    /**
     * 解析类似： "5× Classic +King salmon +MS 9+"
     * 支持：x × * ✕
     * 支持 OCR 可能出现的： "5\\times  Classic" 这种字符串
     * 支持全角＋
     */
    fun parseOrderLine(raw: String): OrderLine? {
        // 1) 统一符号与空白（关键：处理 5XClassic / 5 X Classic / 5×Classic / 5\times Classic）
        val s = raw
            .replace("＋", "+")
            .replace("\n", " ")
            .replace("\r", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            // 把 “5 X …” “5×…” “5*…” 统一成 “5x …”
            .replace(Regex("""(\d+)\s*(\\times|[xX×✕*])\s*"""), "$1x ")

        // 2) 提取 + 选项（允许 + 后面有空格）
        val plusSelections = Regex("""\+\s*([^\+]+)""")
            .findAll(s)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .toList()

        // 3) 主体部分：取第一个 '+' 之前（比 replace 更稳）
        val mainPart = s.substringBefore("+").trim()   // 例如 "5x Classic"

        // 4) 解析 qty 与 menuName（menuName 放宽到任意字符，再清洗）
        val m = Regex("""^\s*(\d+)\s*x\s*(.+?)\s*$""").find(mainPart) ?: return null
        val qty = m.groupValues[1].toInt()
        val menuNameRaw = m.groupValues[2].trim()

        // 5) 清洗 menuName：只保留字母和空格（避免 OCR 混入奇怪字符）
        val menuName = menuNameRaw.replace(Regex("""[^A-Za-z\s]"""), "").trim()
        if (menuName.isEmpty()) return null

        return OrderLine(qty = qty, menuName = menuName, plusSelections = plusSelections)
    }


    fun parseOrders(rawText: String): List<OrderLine> {
        val lines = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")

        val orders = mutableListOf<OrderLine>()

        var currentHeader: String? = null
        val currentPlus = mutableListOf<String>()

        fun flush() {
            val header = currentHeader ?: return
            // 组装成 parseOrderLine 能吃的“单条订单格式”
            val combined = buildString {
                append(header.trim())
                for (p in currentPlus) {
                    append(" +")
                    append(p.trim())
                }
            }
            parseOrderLine(combined)?.let { orders += it }

            currentHeader = null
            currentPlus.clear()
        }

        val headerRegex = Regex("""^\s*\d+\s*(\\times|[xX×✕*])\s*.+$""")

        for (line in lines) {
            val t = line.trim()
            if (t.isBlank()) continue

            when {
                headerRegex.matches(t) -> {
                    // 新订单开始，先把上一单存起来
                    flush()
                    currentHeader = t
                }
                t.startsWith("+") || t.startsWith("＋") -> {
                    // 只存内容，不带 +
                    currentPlus += t.removePrefix("+").removePrefix("＋").trim()
                }
                else -> {
                    // 容错：如果 OCR 有时候漏了 '+'
                    // 你也可以改成忽略：什么都不做
                    currentPlus += t
                }
            }
        }

        flush()
        return orders
    }

    fun expand(order: OrderLine): ParseResult {
        val chosenOptions = mutableListOf<String>()

        val template = templates[key(order.menuName)]
            ?: return ParseResult(
                lines = emptyList(),
                chosenOptions = emptyList(),
                warnings = listOf("Unknown menu: ${order.menuName}")
            )

        // 用 key() 做抗 OCR 匹配
        val selectionKeys = order.plusSelections.map { key(it) }.toSet()

        val out = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        for (g in template.groups) {
            when (g) {
                is Group.AllOf -> {
                    g.items.forEach { item ->
                        out += "${item} × ${order.qty}"
                    }
                }

                is Group.OneOf -> {
                    val chosen = g.options.firstOrNull { opt ->
                        selectionKeys.contains(key(opt))
                    }

                    if (chosen == null) {
                        // ❌ 不再默认选择，直接返回失败：不输出任何结果，提示重拍
                        return ParseResult(
                            lines = emptyList(),
                            chosenOptions = emptyList(),
                            warnings = listOf(
                                "Missing selection for '${g.groupName}' in ${order.qty} × ${order.menuName}. Please retake the photo."
                            )
                        )
                    }

                    // ✅ 有选到才输出
                    chosenOptions += "${g.groupName}: $chosen"
                    out += "${chosen} × ${order.qty}"
                }
            }
        }

        return ParseResult(
            lines = out,
            chosenOptions = chosenOptions,
            warnings = warnings
        )
    }
    private fun key(s: String): String {
        // 只保留字母数字，去掉空格和符号（+ 也会去掉）
        return s.lowercase().replace(Regex("[^a-z0-9]"), "")
    }
}