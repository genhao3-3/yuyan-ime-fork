package com.yuyan.imemodule.view

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.OnScrollListener
import com.yuyan.imemodule.R
import com.yuyan.imemodule.adapter.CandidatesBarAdapter
import com.yuyan.imemodule.adapter.CandidatesMenuAdapter
import com.yuyan.imemodule.callback.CandidateViewListener
import com.yuyan.imemodule.data.menuSkbFunsPreset
import com.yuyan.imemodule.data.theme.ThemeManager
import com.yuyan.imemodule.entity.SkbFunItem
import com.yuyan.imemodule.prefs.InputFeedbacks
import com.yuyan.imemodule.prefs.behavior.SkbMenuMode
import com.yuyan.imemodule.service.DictDecoder
import com.yuyan.imemodule.singleton.EnvironmentSingleton.Companion.instance
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.keyboard.container.BaseContainer
import com.yuyan.imemodule.keyboard.container.CandidatesContainer
import com.yuyan.imemodule.keyboard.container.ClipBoardContainer
import com.yuyan.imemodule.keyboard.container.InputBaseContainer
import com.yuyan.imemodule.keyboard.container.SettingsContainer
import com.yuyan.imemodule.manager.InputModeSwitcher
import com.yuyan.imemodule.manager.SkbMenuOrderManager
import com.yuyan.imemodule.manager.layout.CustomLinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import splitties.dimensions.dp

/**
 * 候选词集装箱
 */
class CandidatesBar(context: Context?, attrs: AttributeSet?) : RelativeLayout(context, attrs) {

    private lateinit var mCvListener: CandidateViewListener // 候选词视图监听器
    private lateinit var mRightArrowBtn: ImageView // 右边箭头按钮
    private lateinit var mMenuRightArrowBtn: ImageView
    private lateinit var mCandidatesDataContainer: LinearLayout //候选词视图
    private lateinit var mCandidatesMenuContainer: LinearLayout //控制菜单视图
    private lateinit var mComposingView: TextView // 组成字符串的View，用于显示输入的拼音。
    private lateinit var mRVCandidates: RecyclerView    //候选词列表
    private lateinit var mIvMenuSetting: ImageView
    private lateinit var mHeaderContainer: LinearLayout
    private lateinit var mHeaderBackBtn: ImageView
    private lateinit var mHeaderTitle: TextView
    private lateinit var mLlContainer: LinearLayout
    private lateinit var mWatermark: View
    private lateinit var mCandidatesAdapter: CandidatesBarAdapter
    private lateinit var mRVContainerMenu:RecyclerView   // 候选词栏菜单
    private lateinit var mCandidatesMenuAdapter: CandidatesMenuAdapter
    private lateinit var candidatesData: LinearLayout //候选词视图
    private var activeCandNo:Int = 0
    private var mBarMenuTouchHelper: ItemTouchHelper? = null
    private var isBarMenuEditMode: Boolean = false
    private var isBarMenuDragging: Boolean = false
    private var isMenuSettingActive: Boolean = false
    private var isMenuState: Boolean = true // 菜单态工具栏压窄，候选态保持原高

    fun initialize(cvListener: CandidateViewListener) {
        mCvListener = cvListener
        initMenuView()
        initCandidateView()
    }

    // 初始化候选词界面
    private fun initCandidateView() {
        if(!::mCandidatesDataContainer.isInitialized) {
            mCandidatesDataContainer = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                visibility = GONE
            }
            mComposingView = TextView(context).apply {
                includeFontPadding = false
                setPadding(dp(10), 0, dp(10), 0)
                // 拼音串独立一栏：宽度随字母数伸缩，不挤候选词
                isSingleLine = true
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_VERTICAL
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dp(8).toFloat()
                    setColor(ThemeManager.activeTheme.functionKeyBackgroundColor)
                }
            }
            candidatesData = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            mRightArrowBtn = ImageView(context).apply {
                isClickable = true
                isEnabled = true
                setImageResource(R.drawable.sdk_level_list_candidates_display)
            }
            mRVCandidates = RecyclerView(context).apply {
                setItemAnimator(null)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                layoutManager =
                    CustomLinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
                // batch6: 第一候选别贴左边缘，左内边距加大右移一点；右端留白与展开箭头分隔
                setPadding(dp(8), 0, dp(4), 0)
                clipToPadding = true
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> hidePartialCandidates() }
            }
            mCandidatesAdapter = CandidatesBarAdapter(context)
            mCandidatesAdapter.setOnItemClickLitener { _: RecyclerView.Adapter<*>?, _: View?, position: Int ->
                mCvListener.onClickChoice(position)
            }
            mCandidatesAdapter.setOnItemLongClickLitener { _: RecyclerView.Adapter<*>?, _: View?, position: Int ->
                mCvListener.onLongClickChoice(position)
            }
            mRVCandidates.setAdapter(mCandidatesAdapter)
            mRVCandidates.addOnScrollListener(object : OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    hidePartialCandidates()
                }

                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                        DictDecoder.activeCandidateBar =
                            layoutManager.findLastVisibleItemPosition()
                        val itemCount = recyclerView.adapter?.itemCount
                        if (KeyboardManager.instance.currentContainer !is CandidatesContainer && itemCount != null && DictDecoder.activeCandidateBar >= itemCount - 1) {
                            DictDecoder.nextPageCandidates
                        }
                    }
                }
            })
            // 拼音串零占位悬浮：挂候选栏 ViewOverlay，布局在栏上方，不参与 measure/layout，
            // 组字时键盘高度不变（上方透明区由 InputView 预留，insets 仍以键盘顶为准）
            clipChildren = false
            overlay.add(mComposingView)
            mCandidatesDataContainer.addView(candidatesData)
            this.addView(mCandidatesDataContainer, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        } else {
            (mRightArrowBtn.parent as ViewGroup).removeView(mRightArrowBtn)
            (mRVCandidates.parent as ViewGroup).removeView(mRVCandidates)
        }
        var candidatesHeight = instance.heightForCandidates
        mComposingView.maxWidth = instance.skbWidth
        // batch6: 展开箭头固定宽度预留（candidatesHeight 方块），与候选区留间隔不粘连
        mRightArrowBtn.layoutParams = LinearLayout.LayoutParams(candidatesHeight, candidatesHeight, 0f).apply {
            marginStart = dp(4)
            marginEnd = dp(10)
        }
        // 候选行填满统一栏高，候选字号/行高与原来一致
        candidatesData.layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, instance.heightForCandidatesBar)
        mRightArrowBtn.setOnClickListener { view: View ->
            when (val level = (view as ImageView).drawable.level) {
                2 -> mCvListener.onClickClearCandidate()
                else -> {
                    mCvListener.onClickMore(level)
                    view.drawable.setLevel(1 - level)
                }
            }
        }
        if (instance.isOneHandedEnabled && instance.keyboardOffsetRatio < 0f) {
            candidatesData.addView(mRightArrowBtn)
            candidatesData.addView(mRVCandidates, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, candidatesHeight, 1f))
        } else {
            candidatesData.addView(mRVCandidates, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, candidatesHeight, 1f))
            candidatesData.addView(mRightArrowBtn)
        }
        mComposingView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, instance.composingTextSize)
        layoutComposingOverlay()
        mCandidatesAdapter.notifyChanged()
    }

    //初始化标题栏
    fun initMenuView() {
        if(!::mCandidatesMenuContainer.isInitialized) {
            this.removeAllViews()
            mCandidatesMenuContainer = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            mIvMenuSetting = ImageView(context).apply {
                setImageResource(R.drawable.ic_menu_yuyan_normal)
                isClickable = true
                isEnabled = true
                setOnClickListener { mCvListener.onClickMenu(SkbMenuMode.SettingsMenu) }
            }
            mHeaderContainer = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                visibility = GONE
            }
            mHeaderBackBtn = ImageView(context).apply {
                setImageResource(R.drawable.ic_menu_back)
                isClickable = true
                isEnabled = true
                setOnClickListener { mCvListener.onHeaderBack() }
            }
            mHeaderTitle = TextView(context).apply {
                setTextColor(ThemeManager.activeTheme.keyTextColor)
                includeFontPadding = false
            }
            mHeaderContainer.addView(mHeaderBackBtn)
            mHeaderContainer.addView(mHeaderTitle)
            mLlContainer = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }
            mRVContainerMenu = RecyclerView(context).apply {
                itemAnimator = DefaultItemAnimator().apply {
                    supportsChangeAnimations = false
                    addDuration = 120L
                    removeDuration = 120L
                    moveDuration = 120L
                    changeDuration = 120L
                }
                layoutManager = CustomLinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, true)
            }
            mCandidatesMenuAdapter = CandidatesMenuAdapter(context)
            mCandidatesMenuAdapter.setOnItemClickLitener { _: RecyclerView.Adapter<*>?, view: View?, position: Int ->
                val skbMenuMode = mCandidatesMenuAdapter.getMenuMode(position)
                if (skbMenuMode != null) onClickMenu(skbMenuMode, view)
            }
            mCandidatesMenuAdapter.onRemoveListener = { item: SkbFunItem, position: Int ->
                removeBarMenuItem(item, position)
            }
            mRVContainerMenu.setAdapter(mCandidatesMenuAdapter)
            mMenuRightArrowBtn = ImageView(context).apply {
                isClickable = true
                isEnabled = true
                setImageResource(R.drawable.ic_menu_hide_keyboard)
            }
            mMenuRightArrowBtn.setOnClickListener { _: View ->
                mCvListener.onClickMenu(if (isBarMenuEditMode) SkbMenuMode.SettingsMenu else SkbMenuMode.CloseSKB)
            }
            mWatermark = View(context) // 通用版无水印，空白占位保持工具栏布局
            mCandidatesMenuContainer.addView(mHeaderContainer)
            mCandidatesMenuContainer.addView(mIvMenuSetting)
            mCandidatesMenuContainer.addView(mLlContainer)
            mCandidatesMenuContainer.addView(mWatermark)
            mCandidatesMenuContainer.addView(mRVContainerMenu)
            mCandidatesMenuContainer.addView(mMenuRightArrowBtn)
            this.addView(
                mCandidatesMenuContainer,
                LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            )
        }
        val menuHeight = instance.toolbarIconSize
        mIvMenuSetting.layoutParams = LinearLayout.LayoutParams(menuHeight, menuHeight, 0f).apply { marginStart = dp(10) }
        mHeaderContainer.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, menuHeight, 0f).apply { marginStart = dp(10) }
        mHeaderBackBtn.layoutParams = LinearLayout.LayoutParams(menuHeight, menuHeight, 0f)
        mHeaderBackBtn.setPadding(dp(9), dp(9), dp(9), dp(9))
        mHeaderTitle.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, 0f).apply { marginStart = dp(2) }
        mHeaderTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
        mMenuRightArrowBtn.layoutParams = LinearLayout.LayoutParams(menuHeight, menuHeight, 0f).apply { marginEnd = dp(10) }
        mLlContainer.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, menuHeight,0f)
        mWatermark.layoutParams = LinearLayout.LayoutParams(0, menuHeight, 1f)
        mRVContainerMenu.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, menuHeight, 0f)
        updateBarMenuArrowIcon()
        mCandidatesMenuAdapter.notifyChanged()  // 点击下拉菜单后，需要刷新菜单栏
    }

    /**
     * 定制工具栏编辑态
     */
    fun setBarMenuEditMode(enable: Boolean) {
        if (!::mCandidatesMenuAdapter.isInitialized || isBarMenuEditMode == enable) return
        isBarMenuEditMode = enable
        isBarMenuDragging = false
        mCandidatesMenuAdapter.editMode = enable
        if (enable) {
            ensureBarMenuTouchHelper().attachToRecyclerView(mRVContainerMenu)
        } else {
            mBarMenuTouchHelper?.attachToRecyclerView(null)
        }
        updateBarMenuArrowIcon()
        scheduleShowCandidates()
    }

    private fun updateBarMenuArrowIcon() {
        mMenuRightArrowBtn.setImageResource(if (isBarMenuEditMode) R.drawable.ic_menu_done else R.drawable.ic_menu_hide_keyboard)
        mMenuRightArrowBtn.drawable.setTint(ThemeManager.activeTheme.keyTextColor)
    }

    private fun updateMenuSettingIcon(textColor: Int = ThemeManager.activeTheme.keyTextColor) {
        if (!::mIvMenuSetting.isInitialized) return
        if (mIvMenuSetting.tag != isMenuSettingActive) {
            mIvMenuSetting.setImageResource(
                if (isMenuSettingActive) R.drawable.ic_menu_yuyan_active else R.drawable.ic_menu_yuyan_normal
            )
            mIvMenuSetting.tag = isMenuSettingActive
        }
        mIvMenuSetting.drawable?.let { drawable ->
            if (isMenuSettingActive) drawable.setTintList(null) else drawable.setTint(textColor)
        }
    }

    private fun resolveHeaderTitle(container: BaseContainer?): String? {
        if (InputModeSwitcher.isPhrasesEditing) return context.getString(R.string.phrases)
        return when (container) {
            is ClipBoardContainer -> context.getString(
                if (container.getMenuMode() == SkbMenuMode.Phrases) R.string.phrases else R.string.clipboard
            )
            is SettingsContainer -> when (container.currentMenuMode) {
                SkbMenuMode.SwitchKeyboard -> context.getString(R.string.change_keyboard)
                SkbMenuMode.Custom -> context.getString(R.string.skb_item_custom)
                else -> null
            }
            is BaseContainer -> if (container.isAdjustingKeyboardHeight) context.getString(R.string.setting_ime_keyboard_height) else null
            else -> null
        }
    }

    private fun updateHeader(title: String?) {
        if (!::mHeaderContainer.isInitialized) return
        val show = !title.isNullOrEmpty()
        mHeaderContainer.visibility = if (show) VISIBLE else GONE
        mIvMenuSetting.visibility = if (show) GONE else VISIBLE
        if (show && mHeaderTitle.text != title) mHeaderTitle.text = title
    }

    private fun ensureBarMenuTouchHelper(): ItemTouchHelper {
        mBarMenuTouchHelper?.let { return it }
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.Callback() {
            override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
                return makeMovementFlags(ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT, 0)
            }

            override fun isLongPressDragEnabled(): Boolean = true

            override fun onMove(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                val fromPosition = viewHolder.bindingAdapterPosition
                val toPosition = target.bindingAdapterPosition
                if (fromPosition == RecyclerView.NO_POSITION || toPosition == RecyclerView.NO_POSITION) return false
                return mCandidatesMenuAdapter.moveItem(fromPosition, toPosition)
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

            override fun canDropOver(recyclerView: RecyclerView, current: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder) = true

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                isBarMenuDragging = actionState == ItemTouchHelper.ACTION_STATE_DRAG
                if (actionState != ItemTouchHelper.ACTION_STATE_DRAG) return
                viewHolder?.itemView?.let { view ->
                    view.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120L).start()
                    view.alpha = 0.9f
                }
                InputFeedbacks.hapticFeedback(this@CandidatesBar)
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                isBarMenuDragging = false
                viewHolder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                viewHolder.itemView.alpha = 1f
                SkbMenuOrderManager.persistBarMenus(mCandidatesMenuAdapter.snapshot())
            }
        })
        mBarMenuTouchHelper = itemTouchHelper
        return itemTouchHelper
    }

    private fun removeBarMenuItem(item: SkbFunItem, position: Int) {
        if (!SkbMenuOrderManager.removeBarMenu(item.skbMenuMode)) return
        InputFeedbacks.hapticFeedback(this)
        mCandidatesMenuAdapter.removeItem(position)
        mCvListener.onBarMenuChanged()
    }

    private fun onClickMenu(skbMenuMode: SkbMenuMode, view: View?) {
        InputFeedbacks.hapticFeedback(this)
        if(skbMenuMode == SkbMenuMode.ClearClipBoard){
            val contextWrapper = ContextThemeWrapper(context, R.style.Theme_AppTheme)
            val popupMenu = PopupMenu(contextWrapper, view).apply {
                menuInflater.inflate(R.menu.clear_clipboard, menu)
                setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        R.id.clear -> {
                            mCvListener.onClickClearClipBoard()
                        }
                    }
                    false
                }
            }
            popupMenu.show()
        } else {
            mCvListener.onClickMenu(skbMenuMode)
        }
    }

    // 增加窗口防抖机制
    private var pendingMenuJob: Job? = null
    private val serviceScope = MainScope()
    fun scheduleShowCandidates() {
        if (!DictDecoder.isCandidatesEmpty) {
            pendingMenuJob?.cancel()
            pendingMenuJob = null
            showCandidates()
            return
        }
        if (pendingMenuJob?.isActive == true) return
        pendingMenuJob = serviceScope.launch {
            delay(CANDIDATES_EMPTY_DELAY)
            if (!isCandidatesRefreshPending()) showCandidates()
            pendingMenuJob = null
        }
    }

    private fun isCandidatesRefreshPending(): Boolean = ::mCvListener.isInitialized && mCvListener.isCandidatesRefreshPending()

    /**
     * 显示候选词
     */
    fun showCandidates() {
        mComposingView.text = DictDecoder.composingStrForDisplay
        val container = KeyboardManager.instance.currentContainer
        isMenuSettingActive = container !is InputBaseContainer
        updateMenuSettingIcon()
        updateHeader(resolveHeaderTitle(container))
        if (isBarMenuEditMode) {
            showViewVisibility(mCandidatesMenuContainer)
            if (!isBarMenuDragging) mCandidatesMenuAdapter.items = SkbMenuOrderManager.barMenus()
            return
        }
        if (InputModeSwitcher.isPhrasesEditing && DictDecoder.isCandidatesEmpty) {
            mRightArrowBtn.drawable.setLevel(0)
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = emptyList()
        } else if (container is ClipBoardContainer) {
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = if(container.getMenuMode() == SkbMenuMode.ClipBoard) {
                listOf(menuSkbFunsPreset[SkbMenuMode.ClearClipBoard]!!, menuSkbFunsPreset[SkbMenuMode.LockClipBoard]!!)
            } else {
                listOf(menuSkbFunsPreset[SkbMenuMode.AddPhrases]!!)
            }
        } else if (container is SettingsContainer && container.currentMenuMode == SkbMenuMode.SwitchKeyboard) {
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = emptyList()
        } else if (container?.isAdjustingKeyboardHeight == true) {
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = emptyList()
        } else if (DictDecoder.isCandidatesEmpty) {
            mRightArrowBtn.drawable.setLevel(0)
            showViewVisibility(mCandidatesMenuContainer)
            mCandidatesMenuAdapter.items = SkbMenuOrderManager.barMenus()
        } else {
            if (DictDecoder.candidateSize > DictDecoder.activeCandidateBar) mRVCandidates.layoutManager?.scrollToPosition(DictDecoder.activeCandidateBar)
            showViewVisibility(mCandidatesDataContainer)
            mRightArrowBtn.drawable.setLevel(if (DictDecoder.isAssociate) 2 else if (KeyboardManager.instance.currentContainer is CandidatesContainer) 1 else 0)
        }
        activeCandNo = 0
        mCandidatesAdapter.activeCandidates(activeCandNo)
        mCandidatesAdapter.notifyChanged()
        mCandidatesMenuAdapter.notifyChanged()
        if (::mRVCandidates.isInitialized) mRVCandidates.post { hidePartialCandidates() }
    }

    /**
     * 显示表情
     */
    fun showEmoji() {
        showViewVisibility(mCandidatesMenuContainer)
        updateHeader(null)
        mCandidatesMenuAdapter.items = listOf(menuSkbFunsPreset[SkbMenuMode.Emojicon]!!,menuSkbFunsPreset[SkbMenuMode.Emoticon]!!)
        activeCandNo = 0
        mCandidatesAdapter.activeCandidates(activeCandNo)
        mCandidatesAdapter.notifyChanged()
        mCandidatesMenuAdapter.notifyChanged()
    }

    /**
     * 获取激活的候选词
     */
    fun getActiveCandNo():Int {
        // 常用字优先开启时，空格/回车默认选排序后第一个候选（映射回原下标）
        return if(activeCandNo > 0) activeCandNo -1 else com.yuyan.imemodule.service.CommonCharFilter.firstOriginalIndex()
    }

    /**
     * 是否操作选词
     */
    fun isActiveCand():Boolean {
        return activeCandNo > 0
    }

    /**
     * batch6: 右端只排能完整显示的候选。被列表右边缘截半的末候选直接隐藏且不可点，
     * 不与展开箭头粘连/显示不全；横向滑动后完整进入视野即恢复显示。
     */
    private fun hidePartialCandidates() {
        if (!::mRVCandidates.isInitialized) return
        val limit = mRVCandidates.width - mRVCandidates.paddingEnd
        if (limit <= 0) return
        for (i in 0 until mRVCandidates.childCount) {
            val child = mRVCandidates.getChildAt(i)
            val partial = child.right > limit && child.left < limit
            child.alpha = if (partial) 0f else 1f
            child.isEnabled = !partial
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // 菜单态/候选态同高（拼音悬浮不占位），组字与否键盘高度一致不跳动
        val barHeight = instance.heightForCandidatesBar
        val heightMeasure = MeasureSpec.makeMeasureSpec(barHeight, MeasureSpec.EXACTLY)
        val widthMeasure = MeasureSpec.makeMeasureSpec(instance.skbWidth, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasure, heightMeasure)
    }

    // 拼音悬浮层手动 measure/layout：宽随拼音长度（上限键盘宽），底边贴候选栏顶边；
    // 无拼音（联想候选）或菜单态不显示，不留空药丸
    private fun layoutComposingOverlay() {
        if (!::mComposingView.isInitialized) return
        val h = instance.heightForcomposing
        val show = !isMenuState && mComposingView.text.isNotEmpty()
        mComposingView.visibility = if (show) VISIBLE else GONE
        if (show) {
            mComposingView.measure(
                MeasureSpec.makeMeasureSpec(instance.skbWidth, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
            )
            mComposingView.layout(0, -h, mComposingView.measuredWidth, 0)
        }
        // 脏区扩到栏上方悬浮区，否则旧拼音像素清不掉/新拼音画不出
        invalidate(0, -h, instance.skbWidth, height)
    }

    private fun showViewVisibility(candidatesContainer: View) {
        val menu = candidatesContainer === mCandidatesMenuContainer
        if (menu != isMenuState) {
            isMenuState = menu
            requestLayout()
        }
        if(menu){
            mCandidatesMenuContainer.visibility = VISIBLE
            mCandidatesDataContainer.visibility = GONE
        } else {
            mCandidatesMenuContainer.visibility = GONE
            mCandidatesDataContainer.visibility = VISIBLE
        }
        layoutComposingOverlay()
    }

    // 刷新主题
    fun updateTheme(textColor: Int) {
        initMenuView()
        initCandidateView()
        updateMenuSettingIcon(textColor)
        mHeaderTitle.setTextColor(textColor)
        mHeaderBackBtn.drawable?.setTint(textColor)
        mComposingView.setTextColor(textColor)
        mComposingView.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(ThemeManager.activeTheme.functionKeyBackgroundColor)
        }
        mRightArrowBtn.drawable.setTint(textColor)
        mMenuRightArrowBtn.drawable.setTint(textColor)
        mCandidatesAdapter.notifyChanged()
        mCandidatesMenuAdapter.notifyChanged()
    }

    private companion object {
        private const val CANDIDATES_EMPTY_DELAY = 100L
    }
}
