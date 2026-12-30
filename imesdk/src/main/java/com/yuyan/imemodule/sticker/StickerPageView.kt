package com.yuyan.imemodule.sticker

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.ImageDecoder
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yuyan.imemodule.data.theme.ThemeManager
import splitties.dimensions.dp
import java.io.File

/**
 * 「我的表情」页：网格显示私有目录里的图片/GIF。
 * 第一格添加入口，点选发送；长按进入管理模式多选，右上角「管理」也可进入，
 * 管理模式点选勾选、底部批量删除。
 */
@SuppressLint("ViewConstructor")
class StickerPageView(
    context: Context,
    private val onStickerClick: (File) -> Unit,
    private val onAddClick: () -> Unit
) : FrameLayout(context) {

    private val recycler = RecyclerView(context)
    private val adapter = StickerGridAdapter()
    private val emptyHint = TextView(context).apply {
        text = "还没有表情，点左上角 + 添加图片/GIF"
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(ThemeManager.activeTheme.keyTextColor)
        visibility = GONE
    }
    private var manageMode = false
    private val selected = mutableSetOf<String>()

    private val manageBtn = TextView(context).apply {
        text = "管理"
        textSize = 13f
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(4), dp(12), dp(4))
        setTextColor(ThemeManager.activeTheme.keyTextColor)
        setBackgroundColor(0x22000000)
        setOnClickListener { setManageMode(true) }
    }
    private val bottomBar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(6), dp(12), dp(6))
        setBackgroundColor(ThemeManager.activeTheme.keyBackgroundColor)
        visibility = GONE
    }
    private val selectedLabel = TextView(context).apply {
        textSize = 14f
        setTextColor(ThemeManager.activeTheme.keyTextColor)
    }

    init {
        recycler.layoutManager = GridLayoutManager(context, 4)
        recycler.adapter = adapter
        recycler.setPadding(dp(8), dp(8), dp(8), dp(8))
        recycler.clipToPadding = false
        addView(recycler, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(emptyHint, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER
        })
        addView(manageBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = dp(4)
            rightMargin = dp(8)
        })
        val cancelBtn = TextView(context).apply {
            text = "取消"
            textSize = 15f
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setTextColor(ThemeManager.activeTheme.keyTextColor)
            setOnClickListener { setManageMode(false) }
        }
        val deleteBtn = TextView(context).apply {
            text = "删除"
            textSize = 15f
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setTextColor(0xFFE53935.toInt())
            setOnClickListener { deleteSelected() }
        }
        bottomBar.addView(cancelBtn)
        bottomBar.addView(selectedLabel, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            gravity = Gravity.CENTER
        })
        selectedLabel.gravity = Gravity.CENTER
        bottomBar.addView(deleteBtn)
        addView(bottomBar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM
        })
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refresh()
    }

    fun refresh() {
        adapter.files = StickerStore.list(context)
        selected.retainAll(adapter.files.map { it.absolutePath }.toSet())
        adapter.notifyDataSetChanged()
        emptyHint.visibility = if (adapter.files.isEmpty()) VISIBLE else GONE
        manageBtn.visibility = if (!manageMode && adapter.files.isNotEmpty()) VISIBLE else GONE
        updateSelectedLabel()
    }

    private fun setManageMode(on: Boolean) {
        manageMode = on
        if (!on) selected.clear()
        bottomBar.visibility = if (on) VISIBLE else GONE
        manageBtn.visibility = if (!on && adapter.files.isNotEmpty()) VISIBLE else GONE
        recycler.setPadding(dp(8), dp(8), dp(8), if (on) dp(52) else dp(8))
        adapter.notifyDataSetChanged()
        updateSelectedLabel()
    }

    private fun updateSelectedLabel() {
        selectedLabel.text = "已选 ${selected.size} 个"
    }

    private fun deleteSelected() {
        if (selected.isEmpty()) {
            Toast.makeText(context, "先点选要删除的表情", Toast.LENGTH_SHORT).show()
            return
        }
        var ok = 0
        for (path in selected.toList()) {
            if (StickerStore.delete(File(path))) ok++
        }
        Toast.makeText(context, "已删除 $ok 个表情", Toast.LENGTH_SHORT).show()
        selected.clear()
        setManageMode(false)
        refresh()
    }

    private inner class StickerGridAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        var files: List<File> = emptyList()

        override fun getItemCount(): Int = files.size + 1

        override fun getItemViewType(position: Int): Int = if (position == 0) TYPE_ADD else TYPE_STICKER

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val cellSize = dp(72)
            return if (viewType == TYPE_ADD) {
                val cell = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, cellSize)
                }
                cell.addView(TextView(context).apply {
                    text = "+"
                    textSize = 30f
                    gravity = Gravity.CENTER
                    setTextColor(ThemeManager.activeTheme.keyTextColor)
                })
                cell.addView(TextView(context).apply {
                    text = "添加"
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(ThemeManager.activeTheme.keyTextColor)
                })
                object : RecyclerView.ViewHolder(cell) {}
            } else {
                val frame = FrameLayout(context).apply {
                    layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, cellSize)
                }
                val image = ImageView(context).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                }
                frame.addView(image, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                val check = TextView(context).apply {
                    text = "✓"
                    textSize = 16f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    setBackgroundColor(0xFF2FA8A0.toInt())
                    visibility = GONE
                }
                frame.addView(check, FrameLayout.LayoutParams(dp(24), dp(24)).apply {
                    gravity = Gravity.TOP or Gravity.END
                    topMargin = dp(2)
                    rightMargin = dp(2)
                })
                object : RecyclerView.ViewHolder(frame) {}
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            if (position == 0) {
                holder.itemView.setOnClickListener { if (!manageMode) onAddClick() }
                holder.itemView.setOnLongClickListener(null)
                holder.itemView.alpha = if (manageMode) 0.35f else 1f
                return
            }
            val file = files[position - 1]
            val frame = holder.itemView as FrameLayout
            val image = frame.getChildAt(0) as ImageView
            val check = frame.getChildAt(1) as TextView
            loadThumb(image, file)
            val isSelected = file.absolutePath in selected
            check.visibility = if (manageMode && isSelected) VISIBLE else GONE
            image.alpha = if (manageMode && !isSelected) 0.55f else 1f
            frame.setOnClickListener {
                if (manageMode) {
                    if (isSelected) selected.remove(file.absolutePath) else selected.add(file.absolutePath)
                    updateSelectedLabel()
                    notifyItemChanged(position)
                } else {
                    onStickerClick(file)
                }
            }
            frame.setOnLongClickListener {
                if (!manageMode) {
                    setManageMode(true)
                    selected.add(file.absolutePath)
                    updateSelectedLabel()
                    notifyDataSetChanged()
                }
                true
            }
        }

        private fun loadThumb(image: ImageView, file: File) {
            try {
                if (file.extension.lowercase() == "gif" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { decoder, _, _ ->
                        decoder.setTargetSize(dp(160), dp(160))
                    }
                    image.setImageDrawable(drawable)
                    (drawable as? AnimatedImageDrawable)?.start()
                    return
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= dp(160) && bounds.outHeight / (sample * 2) >= dp(160)) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts)
                if (bmp != null) image.setImageBitmap(bmp) else image.setImageDrawable(null)
                image.setBackgroundColor(Color.TRANSPARENT)
            } catch (e: Exception) {
                image.setImageDrawable(null)
            }
        }
    }

    private companion object {
        const val TYPE_ADD = 0
        const val TYPE_STICKER = 1
    }
}
