package com.yuyan.imemodule.sticker

import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity

/**
 * 表情包添加入口：透明 Activity 拉起系统文件选择（OpenDocument，可多选图片/GIF），
 * 选中后复制到 app 私有目录并关闭，回到键盘的「我的表情」页。
 */
class StickerPickerActivity : ComponentActivity() {

    private val picker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        android.util.Log.i("StickerStore", "picker result uris=" + (uris?.size ?: -1))
        if (!uris.isNullOrEmpty()) {
            // 复制可能稍慢，放后台线程，完成后提示
            Thread {
                val count = StickerStore.importUris(applicationContext, uris)
                runOnUiThread {
                    Toast.makeText(
                        this,
                        if (count > 0) "已添加 $count 个表情" else "没有可添加的图片",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }.start()
        } else {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            picker.launch(arrayOf("image/*"))
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开文件选择", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
