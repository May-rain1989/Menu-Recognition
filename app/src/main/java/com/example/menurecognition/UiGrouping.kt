package com.example.menurecognition

/**
 * 绑定组：这些原料必须“放在一起显示”，并且作为一个整体与其他项隔开一列/一行。
 * title 只是内部标识，不一定要显示到 UI。
 */
data class BoundGroup(
    val title: String,
    val items: List<String>
)

/**
 * 一个气泡项：气泡文字 + 自己的数量
 * 你要的效果是：即使在同一组里，每个原料也要有自己独立的 “× 数量”
 */
data class UiBubbleItem(
    val name: String,
    val qty: Int
)

/**
 * 一组（绑定在一起显示）：包含多个气泡项
 */
data class UiGroupLine(
    val bubbles: List<UiBubbleItem>
)

/**
 * 你指定的绑定关系（按顺序输出）
 */
val BOUND_GROUPS: List<BoundGroup> = listOf(
    BoundGroup("Wagyu+Enoki", listOf("Wagyu slice", "Enoki mushrooms")),
    BoundGroup("Seafood Set", listOf("King salmon", "Tooth fish", "Green Lip Abalone", "Wakame")),
    BoundGroup("Lobster Set", listOf("Lobster", "Fennel", "Lime")),
    BoundGroup("Rice Mix", listOf("Fried Rice", "Diced prawns", "Beef mince","Chopped Vegetables")),
    BoundGroup("Egg+Foie", listOf("Steamed Egg", "Foie Gras")),
    BoundGroup("Meat Choice", listOf("Teriyaki Chicken", "Angus", "MS 9+", "A5")),
    BoundGroup("Vegetable Choice", listOf("Asparagus and Baby Corn", "Silken Tofu")),

)










