package com.yuyan.imemodule.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.JustifyContent
import com.yuyan.imemodule.R
import com.yuyan.imemodule.data.emojicon.YuyanEmojiCompat
import com.yuyan.imemodule.database.DataBaseKT
import com.yuyan.imemodule.prefs.behavior.SymbolMode
import com.yuyan.imemodule.manager.layout.CustomFlexboxLayoutManager
import com.yuyan.imemodule.sticker.StickerPageView
import com.yuyan.imemodule.sticker.StickerStore
import java.io.File

/**
 * 表情或符号界面适配器。
 * 表情面板（showStickerPage=true）末尾多一页「我的表情」（自定义图片/GIF）。
 */
class SymbolPagerAdapter(
    context: Context,
    private val mDatas: Map<Int, List<String>>,
    val viewType: SymbolMode,
    private val onClickSymbol: (String, Int) -> Unit,
    private val showStickerPage: Boolean = false,
    private val onStickerClick: (File) -> Unit = {},
    private val onAddSticker: () -> Unit = {},
    private val pageKeys: List<Int>? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val mContext: Context = context
    private var stickerPageView: StickerPageView? = null
    private var recentRv: RecyclerView? = null

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val emojiGroupRv: RecyclerView = view.findViewById(R.id.emojiGroupRv)
    }

    inner class StickerHolder(val page: StickerPageView) : RecyclerView.ViewHolder(page)

    override fun getItemViewType(position: Int): Int =
        if (showStickerPage && pageKeys != null && pageKeys.getOrNull(position) == com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.MINE) TYPE_STICKER else if (showStickerPage && pageKeys == null && position == mDatas.size) TYPE_STICKER else TYPE_SYMBOL

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_STICKER) {
            val page = StickerPageView(mContext, onStickerClick, onAddSticker).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            stickerPageView = page
            StickerHolder(page)
        } else {
            ViewHolder(LayoutInflater.from(mContext).inflate(R.layout.sdk_item_pager_symbols_emoji, parent, false))
        }
    }

    override fun getItemCount(): Int {
        return pageKeys?.size ?: (mDatas.size + if (showStickerPage) 1 else 0)
    }

    /** 添加表情回来后刷新「我的表情」页。
     * 严禁 notifyItemChanged：TabLayoutMediator 的 AdapterDataObserver 会
     * populateTabs->selectTab->onTabSelected->refreshStickerPage 死循环爆栈。
     * 只直接刷新已创建的页面视图；未创建时 onBindViewHolder 会 refresh。 */
    fun refreshStickerPage() {
        if (!showStickerPage) return
        stickerPageView?.refresh()
        recentRv?.let { bindRecent(it) }
    }

    private fun bindRecent(rv: RecyclerView) {
        val stickers = StickerStore.recentFiles(mContext)
        val emojis = if (viewType != SymbolMode.Symbol)
            DataBaseKT.instance.usedSymbolDao().getAllSymbolEmoji().map { it.symbol }
        else DataBaseKT.instance.usedSymbolDao().getAllUsedSymbol().map { it.symbol }
        val manager = CustomFlexboxLayoutManager(mContext)
        manager.flexDirection = FlexDirection.ROW
        manager.flexWrap = FlexWrap.WRAP
        manager.justifyContent = JustifyContent.SPACE_AROUND
        rv.layoutManager = manager
        rv.adapter = if (stickers.isEmpty() && emojis.isEmpty()) {
            SymbolAdapter(mContext, viewType, 0, onClickSymbol).also {
                it.mDatas = mDatas[mDatas.keys.toList()[1]]
            }
        } else {
            RecentMixedAdapter(mContext, stickers, emojis, onStickerClick, onClickSymbol)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is StickerHolder) {
            holder.page.refresh()
            return
        }
        holder as ViewHolder
        if (showStickerPage && (pageKeys?.getOrNull(position) ?: mDatas.keys.toList().getOrNull(position)) == R.drawable.icon_emojibar_recents) {
            recentRv = holder.emojiGroupRv
            bindRecent(holder.emojiGroupRv)
            return
        }
        val item = when (val key = pageKeys?.getOrNull(position) ?: mDatas.keys.toList()[position]) {
            R.drawable.icon_emojibar_recents -> {
                if (viewType != SymbolMode.Symbol) DataBaseKT.instance.usedSymbolDao().getAllSymbolEmoji().map { it.symbol }.takeIf { it.isNotEmpty() } ?: mDatas[mDatas.keys.toList()[1]]
                else DataBaseKT.instance.usedSymbolDao().getAllUsedSymbol().map { it.symbol }.takeIf { it.isNotEmpty() } ?: mDatas[mDatas.keys.toList()[1]]
            }
            else -> mDatas[key]
        }
        val manager = CustomFlexboxLayoutManager(mContext)
        manager.flexDirection = FlexDirection.ROW
        manager.flexWrap = FlexWrap.WRAP
        manager.justifyContent = JustifyContent.SPACE_AROUND
        holder.emojiGroupRv.layoutManager = manager
        val mSymbolAdapter = SymbolAdapter(mContext, viewType, position, onClickSymbol)
        mSymbolAdapter.mDatas = item
        holder.emojiGroupRv.adapter = mSymbolAdapter
    }

    private companion object {
        const val TYPE_SYMBOL = 0
        const val TYPE_STICKER = 1
    }
}
