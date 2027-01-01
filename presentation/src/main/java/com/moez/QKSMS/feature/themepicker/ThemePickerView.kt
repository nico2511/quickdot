package dev.octoshrimpy.quik.feature.themepicker

import dev.octoshrimpy.quik.common.base.QkViewContract
import io.reactivex.Observable

interface ThemePickerView : QkViewContract<ThemePickerState> {

    fun themeSelected(): Observable<Int>

    fun hsvColorSelected(): Observable<Int>

    fun resetAccentClicks(): Observable<*>

    fun hexInputChanges(): Observable<String>

    fun hexInputCommitted(): Observable<String>

    fun hexPickerClicks(): Observable<*>

    fun lockedAccentClicks(): Observable<Int>

    fun setCurrentTheme(color: Int)

    fun setHexField(hexBody: String?, selected: Boolean)

    fun setHexPreview(color: Int, showContrastWarning: Boolean)

    fun setHexInputError(show: Boolean)

    fun setAccentLocks(showLocks: Boolean)

    fun showResetConversationAccent(show: Boolean)

    fun showProNote(show: Boolean)

    fun requestProPurchase()

}
