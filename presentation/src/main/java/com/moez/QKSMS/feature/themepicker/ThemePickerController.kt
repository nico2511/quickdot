package dev.octoshrimpy.quik.feature.themepicker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import com.jakewharton.rxbinding2.view.clicks
import android.view.inputmethod.EditorInfo
import com.jakewharton.rxbinding2.widget.editorActions
import com.jakewharton.rxbinding2.widget.textChanges
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.common.base.QkController
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.databinding.ThemePickerControllerBinding
import dev.octoshrimpy.quik.feature.themepicker.injection.ThemePickerModule
import dev.octoshrimpy.quik.injection.appComponent
import io.reactivex.Observable
import io.reactivex.disposables.Disposable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject
import javax.inject.Inject

class ThemePickerController(
    val threadId: Long = 0L
) : QkController<ThemePickerControllerBinding, ThemePickerView, ThemePickerState, ThemePickerPresenter>(), ThemePickerView {

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup): ThemePickerControllerBinding =
        ThemePickerControllerBinding.inflate(inflater, container, false)

    @Inject override lateinit var presenter: ThemePickerPresenter
    @Inject lateinit var colors: Colors
    @Inject lateinit var navigator: Navigator

    private val themeSelected: Subject<Int> = PublishSubject.create()
    private val hsvSelected: Subject<Int> = PublishSubject.create()
    private val lockedAccentClicksSubject: Subject<Int> = PublishSubject.create()
    private val hexCommittedSubject: Subject<String> = PublishSubject.create()
    private val hexBinding = ThemePickerUiBinder.HexBinding()
    private var hsvBridgeDisposable: Disposable? = null

    init {
        appComponent
                .themePickerBuilder()
                .themePickerModule(ThemePickerModule(this))
                .build()
                .inject(this)
    }

    override fun onViewCreated() {
        val context = binding.root.context
        ThemePickerUiBinder.populateSwatches(
            context = context,
            grid = binding.swatches,
            colors = colors,
            showLocks = false,
            onPresetSelected = themeSelected::onNext,
            onLockedClick = lockedAccentClicksSubject::onNext,
        )
        hsvBridgeDisposable = binding.hexPicker.hsvPicker.selectedColor.subscribe { color ->
            if (!hexBinding.suppress) {
                hsvSelected.onNext(color)
            }
        }
        binding.hexPicker.hexInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                hexCommittedSubject.onNext(binding.hexPicker.hexInput.text?.toString().orEmpty())
            }
        }
    }

    override fun onDestroyView(view: View) {
        hsvBridgeDisposable?.dispose()
        hsvBridgeDisposable = null
        super.onDestroyView(view)
    }

    override fun onAttach(view: View) {
        super.onAttach(view)
        presenter.bindIntents(this)
        setTitle(if (threadId != 0L) R.string.title_conversation_accent else R.string.title_theme)
        showBackButton(true)
    }

    override fun themeSelected(): Observable<Int> = themeSelected

    override fun hsvColorSelected(): Observable<Int> = hsvSelected

    override fun lockedAccentClicks(): Observable<Int> = lockedAccentClicksSubject

    override fun hexInputChanges(): Observable<String> =
        binding.hexPicker.hexInput.textChanges()
            .filter { !hexBinding.suppress }
            .map { it.toString() }

    override fun hexInputCommitted(): Observable<String> = Observable.merge(
        hexCommittedSubject,
        binding.hexPicker.hexInput.editorActions()
            .filter { action -> action == EditorInfo.IME_ACTION_DONE }
            .map { binding.hexPicker.hexInput.text?.toString().orEmpty() },
    )

    override fun hexPickerClicks(): Observable<*> = Observable.merge(
        binding.hexPicker.hexPreviewFrame.clicks(),
        binding.hexPicker.hexInput.clicks(),
        binding.hexPicker.hsvPicker.clicks(),
    )

    override fun resetAccentClicks(): Observable<*> = binding.resetConversationAccent.clicks()

    override fun requestProPurchase() {
        navigator.showProRecap()
    }

    override fun setAccentLocks(showLocks: Boolean) {
        ThemePickerUiBinder.setAccentLocks(binding, showLocks)
    }

    override fun setCurrentTheme(color: Int) {
        ThemePickerUiBinder.applyTheme(binding, colors, color, hexBinding)
    }

    override fun setHexField(hexBody: String?, selected: Boolean) {
        hexBinding.suppress = true
        ThemePickerUiBinder.setHexField(binding, colors, hexBody, selected)
        hexBinding.suppress = false
    }

    override fun setHexPreview(color: Int, showContrastWarning: Boolean) {
        ThemePickerUiBinder.setHexPreview(binding, colors, color, showContrastWarning)
    }

    override fun setHexInputError(show: Boolean) {
        binding.hexPicker.hexInputError.isVisible = show
    }

    override fun showResetConversationAccent(show: Boolean) {
        binding.resetConversationAccent.isVisible = show && threadId != 0L
    }

    override fun showProNote(show: Boolean) {
        binding.proNote.isVisible = show
    }

    override fun render(state: ThemePickerState) = Unit
}