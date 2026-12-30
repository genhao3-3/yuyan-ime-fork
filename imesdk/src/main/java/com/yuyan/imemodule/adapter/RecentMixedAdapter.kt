package com.yuyan.imemodule.adapter

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.ImageDecoder
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayoutManager
import com.yuyan.imemodule.data.theme.ThemeManager
import java.io.File

/** 最近页混排：发过的自定义表情在前，最近 emoji 在后，都可点发。 */
class RecentMixedAdapter(
    private val context: Context,
    private val stickers: List<File>,
    private val emojis: List<String>,
    private val onStickerClick: (File) -> Unit,
    private val onClickSymbol: (String, Int) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    override fun getItemCount(): Int = stickers.size + emojis.size
    override fun getItemViewType(position: Int): Int = if (position < stickers.size) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == 0) {
            val image = ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = FlexboxLayoutManager.LayoutParams(px(56), px(56))
                setPadding(px(4), px(4), px(4), px(4))
            }
            object : RecyclerView.ViewHolder(image) {}
        } else {
            val text = TextView(context).apply {
                textSize = 24f
                gravity = Gravity.CENTER
                setTextColor(ThemeManager.activeTheme.keyTextColor)
                layoutParams = FlexboxLayoutManager.LayoutParams(px(56), px(56))
            }
            object : RecyclerView.ViewHolder(text) {}
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (position < stickers.size) {
            val file = stickers[position]
            val image = holder.itemView as ImageView
            loadThumb(image, file)
            image.setOnClickListener { onStickerClick(file) }
        } else {
            val emoji = emojis[position - stickers.size]
            val text = holder.itemView as TextView
            text.text = emoji
            text.setOnClickListener { onClickSymbol(emoji, position) }
        }
    }

    private fun px(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()

    private fun loadThumb(image: ImageView, file: File) {
        try {
            if (file.extension.lowercase() == "gif" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { decoder, _, _ ->
                    decoder.setTargetSize(px(160), px(160))
                }
                image.setImageDrawable(drawable)
                (drawable as? AnimatedImageDrawable)?.start()
                return
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= px(160) && bounds.outHeight / (sample * 2) >= px(160)) sample *= 2
            val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            image.setImageBitmap(bmp)
        } catch (e: Exception) {
            image.setImageDrawable(null)
        }
    }
}
