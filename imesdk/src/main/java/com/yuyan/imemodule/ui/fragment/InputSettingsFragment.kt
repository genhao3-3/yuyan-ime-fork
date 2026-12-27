package com.yuyan.imemodule.ui.fragment

import com.yuyan.imemodule.R
import com.yuyan.imemodule.keyboard.KeyboardManager
import com.yuyan.imemodule.prefs.AppPrefs
import com.yuyan.imemodule.service.InputDispatcher
import com.yuyan.imemodule.singleton.EnvironmentSingleton
import com.yuyan.imemodule.ui.settings.ChineseInputPreviewView
import com.yuyan.imemodule.ui.settings.EmojiInputPreviewView
import com.yuyan.imemodule.ui.settings.EnglishInputPreviewView
import com.yuyan.imemodule.ui.settings.SettingsPage
import com.yuyan.imemodule.ui.settings.SettingsPageFragment
import com.yuyan.imemodule.ui.settings.SymbolPairPreviewView
import com.yuyan.imemodule.utils.KeyboardLoaderUtil
import com.yuyan.imemodule.view.preference.ManagedPreference

class InputSettingsFragment : SettingsPageFragment() {

    private val chinesePrediction = AppPrefs.getInstance().input.chinesePrediction
    private val chinesePredictionDate = AppPrefs.getInstance().input.chinesePredictionDate
    private val cnEnInput = AppPrefs.getInstance().input.cnEnInput
    private val abcSearchEnglishCell = AppPrefs.getInstance().input.abcSearchEnglishCell
    private val abcSpaceAuto = AppPrefs.getInstance().input.abcSpaceAuto
    private val emojiInput = AppPrefs.getInstance().input.emojiInput
    private val symbolPairInput = AppPrefs.getInstance().input.symbolPairInput

    private val switchKeyListener = ManagedPreference.OnChangeListener<Boolean> { _, _ ->
        InputDispatcher.nativeUpdateImeOption()
    }

    override fun onStart() {
        super.onStart()
        cnEnInput.registerOnChangeListener(switchKeyListener)
        emojiInput.registerOnChangeListener(switchKeyListener)
    }

    override fun onStop() {
        super.onStop()
        cnEnInput.unregisterOnChangeListener(switchKeyListener)
        emojiInput.unregisterOnChangeListener(switchKeyListener)
        EnvironmentSingleton.instance.initData()
        KeyboardLoaderUtil.instance.clearKeyboardMap()
        KeyboardManager.instance.clearKeyboard()
    }

    override fun onBuildPage(page: SettingsPage) {
        val ctx = requireContext()

        val chinesePreview = ChineseInputPreviewView(ctx)
        page.sectionTitle(R.string.chinese_input_setting)
        page.previewCard(chinesePreview) {
            listOf(
                switchRow(
                    R.string.chinese_association,
                    chinesePrediction,
                    onAfterChange = { chinesePreview.showScenario(ChineseInputPreviewView.Scenario.SHIJIAN) },
                    onReset = { chinesePreview.showScenario(ChineseInputPreviewView.Scenario.SHIJIAN) }
                ),
                switchRow(
                    R.string.chinese_association_date,
                    chinesePredictionDate,
                    onAfterChange = { chinesePreview.showScenario(ChineseInputPreviewView.Scenario.SHIJIAN) },
                    onReset = { chinesePreview.showScenario(ChineseInputPreviewView.Scenario.SHIJIAN) }
                ),
                switchRow(
                    R.string.cn_en_input,
                    cnEnInput,
                    onAfterChange = { chinesePreview.showScenario(ChineseInputPreviewView.Scenario.HELL) },
                    onReset = { chinesePreview.showScenario(ChineseInputPreviewView.Scenario.HELL) }
                )
            )
        }
        page.addBinding {
            chinesePreview.association = chinesePrediction.getValue()
            chinesePreview.associationDate = chinesePredictionDate.getValue()
            chinesePreview.cnEnInput = cnEnInput.getValue()
        }

        val englishPreview = EnglishInputPreviewView(ctx)
        page.sectionTitle(R.string.EnglishInput)
        page.previewCard(englishPreview) {
            listOf(
                switchRow(R.string.search_english_cell, abcSearchEnglishCell),
                switchRow(
                    R.string.space_auto,
                    abcSpaceAuto,
                    enableWhen = { abcSearchEnglishCell.getValue() }
                )
            )
        }
        page.addBinding {
            englishPreview.completionEnabled = abcSearchEnglishCell.getValue()
            englishPreview.spaceAuto = abcSpaceAuto.getValue()
        }

        val emojiPreview = EmojiInputPreviewView(ctx)
        page.sectionTitle(R.string.emoji_setting)
        page.previewCard(emojiPreview) {
            listOf(switchRow(R.string.emoji_input, emojiInput))
        }
        page.addBinding {
            emojiPreview.showEmoji = emojiInput.getValue()
        }

        val symbolPreview = SymbolPairPreviewView(ctx)
        page.sectionTitle(R.string.symbol_setting)
        page.previewCard(symbolPreview) {
            listOf(switchRow(R.string.symbol_pair_input, symbolPairInput))
        }
        page.addBinding {
            symbolPreview.symbolPair = symbolPairInput.getValue()
        }
    }
}
