package com.yuyan.imemodule.prefs.behavior

import com.yuyan.imemodule.R
import com.yuyan.imemodule.prefs.AppPrefs

/** 表情底部页签顺序：最近/热门/笑脸/我的，设置里逐位选，重复自动交换。 */
object EmojiTabOrder {
    val NAMES = listOf("recent", "hot", "smileys", "mine")
    val LABELS = listOf("最近", "热门", "笑脸", "我的表情")
    const val MINE = -1

    fun current(): List<String> {
        val raw = AppPrefs.getInstance().keyboardSetting.emojiTabOrder.getValue()
            .split(",").map { it.trim() }.filter { it in NAMES }.distinct()
        return raw + NAMES.filter { it !in raw }
    }

    fun setPosition(position: Int, name: String) {
        val order = current().toMutableList()
        val old = order.indexOf(name)
        if (old >= 0 && old != position) {
            val tmp = order[position]; order[position] = name; order[old] = tmp
        }
        AppPrefs.getInstance().keyboardSetting.emojiTabOrder.setValue(order.joinToString(","))
    }

    /** 页签 key 顺序：mine 用 -1 哨兵，其余为 drawable id；只保留 available 里的。 */
    fun pageKeys(available: Set<Int>): List<Int> {
        val idOf = mapOf(
            "recent" to R.drawable.icon_emojibar_recents,
            "hot" to R.drawable.icon_emojibar_hot,
            "smileys" to R.drawable.icon_emojibar_smileys
        )
        return current().mapNotNull { name ->
            if (name == "mine") MINE else idOf[name]?.takeIf { it in available }
        }
    }
}
