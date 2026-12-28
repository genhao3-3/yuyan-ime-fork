package com.yuyan.imemodule.application

/**
 * 用户自定义常量类
 */
object CustomConstant {
    var RIME_DICT_PATH = Launcher.instance.context.getExternalFilesDir("rime").toString()
    const val SCHEMA_ZH_T9 = "t9_pinyin" // 拼音九键
    const val SCHEMA_ZH_QWERTY = "pinyin" // 拼音全键
    const val SCHEMA_EN = "english"         // 英语方案
    const val CURRENT_RIME_DICT_DATA_VERSIOM = 20261216
    const val YUYAN_IME_REPO = "https://github.com/genhao3-3/yuyan-ime-fork"
    const val FEEDBACK_TXC_REPO = "https://github.com/genhao3-3/yuyan-ime-fork/issues"
}