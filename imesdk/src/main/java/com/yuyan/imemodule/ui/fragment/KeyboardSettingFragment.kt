package com.yuyan.imemodule.ui.fragment

import com.yuyan.imemodule.R
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.prefs.behavior.HalfWidthSymbolsMode
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.ui.settings.CandidatePreviewView
import com.yuyan.imemodule.ui.settings.InputAssistPreviewView
import com.yuyan.imemodule.ui.settings.KeyPressPreviewView
import com.yuyan.imemodule.ui.settings.SettingsPage
import com.yuyan.imemodule.ui.settings.SettingsPageFragment
import com.yuyan.imemodule.utils.KeyboardLoaderUtil

class KeyboardSettingFragment : SettingsPageFragment() {

    private val prefs = AppPrefs.getInstance().keyboardSetting

    override fun onStop() {
        super.onStop()
        EnvironmentSingleton.instance.initData()
        KeyboardLoaderUtil.instance.clearKeyboardMap()
        KeyboardManager.instance.clearKeyboard()
    }

    override fun onBuildPage(page: SettingsPage) {
        val ctx = requireContext()

        val candidatePreview = CandidatePreviewView(ctx)
        page.sectionTitle(R.string.section_candidates)
        page.previewCard(candidatePreview) {
            listOf(
                chipsRow(
                    R.string.candidate_size_input_setting,
                    prefs.candidateTextSize,
                    listOf(18, 21, 24, 30, 40),
                    listOf(R.string.candidate_size_small, R.string.candidate_size_smaller, R.string.candidate_size_standard,
                        R.string.candidate_size_larger, R.string.candidate_size_large)
                )
            )
        }
        page.addBinding {
            candidatePreview.candidateSizeDp = prefs.candidateTextSize.getValue().toFloat()
        }

        page.sectionTitle(R.string.section_column_width)
        page.card(
            page.sliderRow(R.string.left_column_width, prefs.leftColumnWidth, 8, 20, step = 1, unit = "%"),
            page.sliderRow(R.string.right_column_width, prefs.rightColumnWidth, 8, 20, step = 1, unit = "%"),
            page.sliderRow(R.string.key_horizontal_margin, com.yuyan.imemodule.data.theme.ThemeManager.prefs.keyXMargin, 0, 100, step = 1),
            page.sliderRow(R.string.key_vertical_margin, com.yuyan.imemodule.data.theme.ThemeManager.prefs.keyYMargin, 0, 100, step = 1)
        )

        val keyPreview = KeyPressPreviewView(ctx)
        page.sectionTitle(R.string.section_key)
        page.previewCard(keyPreview) {
            listOf(
                switchRow(
                    R.string.keypopup_input_settings,
                    prefs.keyboardBalloonShow,
                    onAfterChange = { keyPreview.showScenario(KeyPressPreviewView.Scenario.TAP) },
                    onReset = { keyPreview.showScenario(KeyPressPreviewView.Scenario.TAP) }
                ),
                sliderRow(
                    R.string.long_press_timeout,
                    prefs.longPressTimeout, 100, 700, step = 50, unit = "毫秒",
                    defaultLabel = ctx.getString(R.string.number_400_ms),
                    onPreviewStart = { keyPreview.showScenario(KeyPressPreviewView.Scenario.LONG_PRESS) },
                    onPreview = { keyPreview.longPressTimeout = it }
                ),
                switchRow(
                    R.string.engish_full_keyboard,
                    prefs.abcNumberLine,
                    summary = R.string.abc_number_line_summary,
                    onAfterChange = { keyPreview.showScenario(KeyPressPreviewView.Scenario.ALL) },
                    onReset = { keyPreview.showScenario(KeyPressPreviewView.Scenario.ALL) }
                )
            )
        }
        page.addBinding {
            keyPreview.balloonShow = prefs.keyboardBalloonShow.getValue()
            keyPreview.longPressTimeout = prefs.longPressTimeout.getValue()
            keyPreview.numberLineShow = prefs.abcNumberLine.getValue()
        }

        val assistPreview = InputAssistPreviewView(ctx)
        page.sectionTitle(R.string.section_input_assist)
        page.previewCard(assistPreview) {
            listOf(
                switchRow(R.string.space_swipe_move_cursor, prefs.spaceSwipeMoveCursor),
                sliderRow(
                    R.string.swipe_move_cursor_speed,
                    prefs.spaceSwipeMoveCursorSpeed, 1, 50, unit = "px",
                    enableWhen = { prefs.spaceSwipeMoveCursor.getValue() },
                    onPreview = { assistPreview.swipeSpeed = it }
                ),
                chipsRow(
                    R.string.half_width_symbols_tips,
                    prefs.halfWidthSymbolsMode,
                    listOf(HalfWidthSymbolsMode.All, HalfWidthSymbolsMode.OnlyUsed, HalfWidthSymbolsMode.None),
                    listOf(
                        R.string.half_width_symbols_tips_all,
                        R.string.half_width_symbols_tips_only_used,
                        R.string.half_width_symbols_tips_none
                    )
                ),
                switchRow(R.string.keyboard_menu_lock_english, prefs.keyboardLockEnglish)
            )
        }
        page.sectionTitle(R.string.section_decoration_candidates)
        page.card(
            page.switchRow(R.string.usagi_overlay, prefs.usagiOverlay, summary = R.string.usagi_overlay_summary),
            page.stringChoiceRow(R.string.decor_character,
                { prefs.decorCharacter.getValue() },
                { prefs.decorCharacter.setValue(it) },
                listOf("usagi", "blackcat", "chiikawa", "hachiware", "shiba", "hamster", "penguin", "panda", "fox"),
                listOf("乌萨奇", "黑猫", "吉伊", "小八", "柴犬", "仓鼠", "企鹅", "熊猫", "狐狸")),
            page.sliderRow(R.string.usagi_opacity, prefs.usagiOpacity, 10, 100, step = 5, unit = "%"),
            page.stringChoiceRow(R.string.common_chars_only,
                { val v = prefs.commonCharTier.getValue(); if (v.isNotBlank()) v else if (prefs.commonCharsOnly.getValue()) "3" else "0" },
                { prefs.commonCharTier.setValue(it); prefs.commonCharsOnly.setValue(it != "0") },
                listOf("0", "1", "2", "3"),
                listOf("关闭", "一档", "二档", "三档"),
                subtitle = R.string.common_chars_only_summary,
                summaryTexts = listOf(
                    "不排序，候选按引擎原序显示",
                    "只认一级常用字3755个排前面，其余后排。效果最明显，浏览器这类二级字词也会靠后",
                    "一级+二级共6765字排前面，表外生僻字后排。二级里的生僻字不后排",
                    "一级最前、二级中间、表外最后。生僻字后排，浏览器只降到中间不沉底"
                )),
            page.stringChoiceRow(R.string.emoji_tab_order_1,
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.current()[0] },
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.setPosition(0, it) },
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.NAMES,
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.LABELS),
            page.stringChoiceRow(R.string.emoji_tab_order_2,
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.current()[1] },
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.setPosition(1, it) },
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.NAMES,
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.LABELS),
            page.stringChoiceRow(R.string.emoji_tab_order_3,
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.current()[2] },
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.setPosition(2, it) },
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.NAMES,
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.LABELS),
            page.stringChoiceRow(R.string.emoji_tab_order_4,
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.current()[3] },
                { com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.setPosition(3, it) },
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.NAMES,
                com.yuyan.imemodule.prefs.behavior.EmojiTabOrder.LABELS)
        )

        page.addBinding {
            assistPreview.spaceSwipeEnabled = prefs.spaceSwipeMoveCursor.getValue()
            assistPreview.swipeSpeed = prefs.spaceSwipeMoveCursorSpeed.getValue()
            assistPreview.halfWidthMode = prefs.halfWidthSymbolsMode.getValue()
            assistPreview.lockEnglish = prefs.keyboardLockEnglish.getValue()
        }

    }
}
