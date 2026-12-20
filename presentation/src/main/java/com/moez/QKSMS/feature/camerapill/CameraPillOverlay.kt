/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.view.HapticFeedbackConstants
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.TextClock
import android.widget.TextView
import android.content.res.Configuration
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.material.snackbar.Snackbar
import com.uber.autodispose.ScopeProvider
import com.uber.autodispose.autoDisposable
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacement
import dev.octoshrimpy.quik.camerapill.CameraCutoutPlacementCalculator
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.camerapill.CameraPillController
import dev.octoshrimpy.quik.camerapill.CameraPillEvent
import dev.octoshrimpy.quik.camerapill.CutoutPathBounds
import dev.octoshrimpy.quik.camerapill.CutoutRect
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.FontProvider
import dev.octoshrimpy.quik.databinding.CameraPillOverlayBinding
import kotlin.math.abs
import io.reactivex.Observable
import io.reactivex.android.schedulers.AndroidSchedulers
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class CameraPillOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    data class PillLayoutMetrics(
        val widthPx: Int,
        val heightPx: Int,
        val topPx: Int,
        val centerXInOverlay: Float,
        val centerYInOverlay: Float,
        val ringDiameterPx: Int,
        val primaryTextVisible: Boolean,
    )

    private val binding = CameraPillOverlayBinding.inflate(LayoutInflater.from(context), this, true)
    private var bridge: CameraPillBridge? = null
    private var latestPlacement: CameraCutoutPlacement? = null
    private var openThread: ((Long) -> Unit)? = null
    private var replyThread: ((Long) -> Unit)? = null
    private var contentGuard: ((Int) -> Unit)? = null
    private var onOtpCopied: ((Long) -> Unit)? = null
    private var latest: CameraPillController.UiModel = CameraPillController.UiModel()
    private var snackbarAnchor: View? = null
    private var islandColors: Colors? = null
    private var islandFonts: FontProvider? = null
    private var hostWidthPx = 0
    private var hostHeightPx = 0
    var calibrationPreferences: CameraPillCalibrationPreferences? = null
    private var latestStatusBarInsetTopPx = 0

    private var committedHostRect: HostRect? = null
    private var compactRelayoutGuard = false
    private var compactLayoutKeyApplied: Int = Int.MIN_VALUE
    private var committedCornerRadiusPx: Float = 0f
    private var previousPhase: CameraPillController.Phase = CameraPillController.Phase.REST
    private lateinit var springMorph: CameraPillSpringMorph
    private lateinit var morphContent: CameraPillMorphContentTransition
    private var morphLayoutFrozenWidthPx: Int? = null
    private var morphSuppressIncomingLayout = false
    private var compactLayoutDuringMorph = false

    private fun ensureSpringMorph() {
        if (::springMorph.isInitialized) return
        morphContent = CameraPillMorphContentTransition(
            translationEnterDp = 4f,
            density = resources.displayMetrics.density,
        )
        springMorph = CameraPillSpringMorph(
            hostView = binding.cameraPillTouch,
            onUpdate = { frame, scaleY ->
                val placement = latestPlacement ?: return@CameraPillSpringMorph
                committedCornerRadiusPx = frame.cornerRadiusPx
                morphLayoutFrozenWidthPx = frame.width
                applyHostLayout(frame.toHostRect(), placement, latest.phase, requestLayoutPass = false)
                binding.cameraPillTouch.pivotY = binding.cameraPillTouch.height / 2f
                binding.cameraPillTouch.scaleY = scaleY
                morphContent.onWidthMorphProgress(springMorph.widthMorphProgress())
                applyMorphContentLayerAlpha()
            },
            onEnd = { frame ->
                morphLayoutFrozenWidthPx = null
                morphSuppressIncomingLayout = false
                morphContent.snapVisible()
                applyMorphContentLayerAlpha()
                committedHostRect = frame.toHostRect()
                committedCornerRadiusPx = frame.cornerRadiusPx
            },
        )
    }

    private fun applyMorphContentLayerAlpha() {
        contentContainerForPhase(latest.phase)?.let { incoming ->
            morphContent.applyToContentContainer(incoming, isIncomingLayer = true)
        }
        if (previousPhase != latest.phase) {
            contentContainerForPhase(previousPhase)?.let { outgoing ->
                if (outgoing !== contentContainerForPhase(latest.phase)) {
                    morphContent.applyToContentContainer(outgoing, isIncomingLayer = false)
                }
            }
        }
    }

    private fun contentContainerForPhase(phase: CameraPillController.Phase): View? = when {
        CameraPillIslandGeometry.isCompactPhase(phase) -> binding.cameraPillCompactRow
        phase == CameraPillController.Phase.INCOMING_EXPAND ||
            phase == CameraPillController.Phase.EXPANDED_CARD ||
            phase == CameraPillController.Phase.OTP
        -> binding.cameraPillIslandColumn
        phase == CameraPillController.Phase.OTP_COPIED ||
            phase == CameraPillController.Phase.SENDING ||
            phase == CameraPillController.Phase.SENT ||
            phase == CameraPillController.Phase.SEND_FAILED
        -> if (CameraPillIslandGeometry.isCompactPhase(phase)) {
            binding.cameraPillCompactRow
        } else {
            binding.cameraPillSurface
        }
        else -> null
    }

    internal data class HostRect(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
    )

    private val layoutChangeListener =
        View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> refreshPlacement() }

    private val placementListener =
        androidx.core.view.OnApplyWindowInsetsListener { _, insets ->
            refreshPlacement(insets)
            insets
        }

    init {
        binding.root.layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        clipChildren = false
        clipToPadding = false
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setOnTouchListener { _, _ -> false }

        binding.cameraPillTouch.clipChildren = false
        binding.cameraPillTouch.clipToPadding = false
        binding.cameraPillTouch.alpha = 1f
        binding.cameraPillIslandInk.alpha = 1f
        binding.cameraPillIslandColumn.alpha = 1f

        binding.cameraPillDismissScrim.setOnClickListener {
            bridge?.dispatch(CameraPillEvent.OutsideTap)
        }

        val swipe = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float,
                ): Boolean {
                    if (e2.y - (e1?.y ?: 0f) < -120 && velocityY < -500) {
                        bridge?.dispatch(CameraPillEvent.OutsideTap)
                        return true
                    }
                    return false
                }
            },
        )
        binding.cameraPillCard.setOnTouchListener { _, event ->
            swipe.onTouchEvent(event)
            false
        }

        binding.cameraPillReply.setOnClickListener {
            val threadId = latest.threadId
            if (threadId != 0L) {
                replyThread?.invoke(threadId)
                bridge?.dispatch(CameraPillEvent.Dismiss)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(this, placementListener)
        ensureSpringMorph()
        applyStatusClockTheme()
        binding.cameraPillStatusClock.alpha = 1f
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        layoutStatusClock(latestPlacement)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        snackbarAnchor = (parent as? View)?.rootView?.findViewById(android.R.id.content)
        rootView.addOnLayoutChangeListener(layoutChangeListener)
        ViewCompat.requestApplyInsets(rootView)
    }

    override fun onDetachedFromWindow() {
        rootView.removeOnLayoutChangeListener(layoutChangeListener)
        ViewCompat.setOnApplyWindowInsetsListener(this, null)
        if (::springMorph.isInitialized) springMorph.cancel()
        super.onDetachedFromWindow()
    }

    fun onCalibrationChanged() {
        refreshPlacement(forceRelayout = true)
    }

    fun requestPlacementUpdate() {
        refreshPlacement(ViewCompat.getRootWindowInsets(this))
        ViewCompat.requestApplyInsets(rootView)
    }

    internal fun applyWindowInsetsForPlacement(insets: WindowInsetsCompat) {
        refreshPlacement(insets)
    }

    internal fun applyPlacementForTest(
        cutoutRects: List<CutoutRect>,
        cutoutPathBounds: CutoutPathBounds?,
        statusBarInsetTop: Int,
        cutoutSource: String = "test",
    ) {
        val decor = rootView
        val location = IntArray(2)
        getLocationOnScreen(location)
        val decorWidth = when {
            decor.width > 0 -> decor.width
            width > 0 -> width
            else -> resources.displayMetrics.widthPixels
        }
        val density = resources.displayMetrics.density
        val margin6Px = (6f * density).roundToInt()
        val margin4Px = (4f * density).roundToInt()
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = cutoutRects,
            overlayOriginScreenX = location[0],
            overlayOriginScreenY = location[1],
            overlayWidthPx = decorWidth,
            cutoutPathBounds = cutoutPathBounds,
            statusBarInsetTop = statusBarInsetTop,
            ringMarginPerSidePx = margin6Px,
            ringMarginMinPerSidePx = margin4Px,
            cutoutSource = cutoutSource,
        )
        latestStatusBarInsetTopPx = statusBarInsetTop
        latestPlacement = applyCalibration(placement)
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(latestPlacement!!)
        }
        render(latest, animate = false)
        layoutAfterPlacement()
    }

    fun currentPlacement(): CameraCutoutPlacement? = latestPlacement

    internal fun committedHostRectForTest(): HostRect? = committedHostRect

    internal fun computeHostRectForTest(
        model: CameraPillController.UiModel,
    ): HostRect? = latestPlacement?.let { computeHostRect(it, model) }

    internal fun applyMorphProgressForTest(
        progress: Float,
        from: HostRect,
        to: HostRect,
        phase: CameraPillController.Phase,
    ) {
        ensureSpringMorph()
        springMorph.cancel()
        morphContent.cancel()
        morphContent.snapVisible()
        val placement = latestPlacement ?: return
        val t = progress.coerceIn(0f, 1f)
        val rect = lerpHostRect(from, to, t)
        compactLayoutDuringMorph = true
        val fromFrame = computeIslandFrame(placement, latest.copy(phase = previousPhase))
        val toFrame = computeIslandFrame(placement, latest.copy(phase = phase))
        committedCornerRadiusPx = fromFrame.cornerRadiusPx + (toFrame.cornerRadiusPx - fromFrame.cornerRadiusPx) * t
        latest = latest.copy(phase = phase)
        applyPhaseContent(latest)
        committedHostRect = rect
        applyHostLayout(rect, placement, phase, requestLayoutPass = false)
        compactLayoutDuringMorph = false
        binding.cameraPillIslandColumn.alpha = if (phase == CameraPillController.Phase.REST) 1f else 1f
        val w = if (width > 0) width else resources.displayMetrics.widthPixels
        val h = if (height > 0) height else resources.displayMetrics.heightPixels
        measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
        layout(0, 0, w, h)
    }

    internal fun renderModelForTest(model: CameraPillController.UiModel, animate: Boolean = false) {
        latest = model
        render(model, animate = animate)
    }

    internal fun resetPhaseAnimationStateForTest() {
        previousPhase = CameraPillController.Phase.REST
        committedHostRect = null
        committedCornerRadiusPx = 0f
        morphLayoutFrozenWidthPx = null
        ensureSpringMorph()
        springMorph.cancel()
        morphContent.cancel()
    }

    internal fun widthMorphProgressForTest(): Float {
        ensureSpringMorph()
        return springMorph.widthMorphProgress()
    }

    internal fun incomingContentAlphaForTest(): Float {
        ensureSpringMorph()
        return morphContent.incomingAlpha
    }

    internal fun outgoingContentAlphaForTest(): Float {
        ensureSpringMorph()
        return morphContent.outgoingAlpha
    }

    internal fun morphSpringProfileForTest(): CameraPillMorphSpringConfig.Profile {
        ensureSpringMorph()
        return springMorph.profileForTest()
    }

    internal fun morphSpringStiffnessForTest(): Float {
        ensureSpringMorph()
        return springMorph.stiffnessForTest()
    }

    internal fun morphSpringDampingForTest(): Float {
        ensureSpringMorph()
        return springMorph.dampingRatioForTest()
    }

    internal fun committedCornerRadiusPxForTest(): Float = committedCornerRadiusPx

    internal fun holeSafeZoneInOverlay(): RectF {
        val placement = latestPlacement ?: return RectF()
        val hole = placement.holeRectInOverlay ?: return RectF()
        val margin = HOLE_CLEARANCE_DP.dp.toFloat()
        return RectF(
            hole.left - margin,
            hole.top - margin,
            hole.right + margin,
            hole.bottom + margin,
        )
    }

    internal fun phaseTextViews(): List<TextView> = collectPillTextViews(binding.cameraPillTouch)

    private fun collectPillTextViews(root: View): List<TextView> {
        if (!root.isShown) return emptyList()
        if (root is TextView && root.width > 0 && root.height > 0) return listOf(root)
        if (root !is ViewGroup) return emptyList()
        return (0 until root.childCount).flatMap { collectPillTextViews(root.getChildAt(it)) }
    }

    internal fun islandInkView(): View = binding.cameraPillTouch

    internal fun phaseIconView(): View? = when (latest.phase) {
        CameraPillController.Phase.SENDING -> binding.cameraPillSendingIcon
        CameraPillController.Phase.SENT -> binding.cameraPillSentCheck
        CameraPillController.Phase.SEND_FAILED -> binding.cameraPillSendFailedIcon
        CameraPillController.Phase.OTP_COPIED -> binding.cameraPillOtpCopiedIcon
        CameraPillController.Phase.OTP -> binding.cameraPillCopyIcon
        else -> null
    }

    internal fun statusClockForTest(): TextClock = binding.cameraPillStatusClock

    internal fun statusClockAlphaForTest(): Float = binding.cameraPillStatusClock.alpha

    internal fun pillLayoutMetrics(): PillLayoutMetrics? {
        val placement = latestPlacement ?: return null
        val host = binding.cameraPillTouch
        if (host.width <= 0 || host.height <= 0) return null
        val loc = IntArray(2)
        host.getLocationInWindow(loc)
        val overlayLoc = IntArray(2)
        getLocationInWindow(overlayLoc)
        val topPx = loc[1] - overlayLoc[1]
        val cx = loc[0] - overlayLoc[0] + host.width / 2f
        val cy = topPx + host.height / 2f
        val textView = primaryTextView()
        val textVisible = textView != null &&
            textView.isVisible &&
            textView.alpha > 0.01f &&
            textView.width > 0
        return PillLayoutMetrics(
            widthPx = host.width,
            heightPx = host.height,
            topPx = topPx,
            centerXInOverlay = cx,
            centerYInOverlay = cy,
            ringDiameterPx = placement.ringDiameterPx,
            primaryTextVisible = textVisible,
        )
    }

    internal fun diagnosticText(): String {
        val decor = rootView
        val decorInsets = ViewCompat.getRootWindowInsets(decor)
        val overlayInsets = ViewCompat.getRootWindowInsets(this)
        val snap = DisplayCutoutSource.snapshot(decor, decorInsets, overlayInsets)
        val placement = latestPlacement
        val touch = binding.cameraPillTouch
        val onScreen = IntArray(2)
        val inWindow = IntArray(2)
        touch.getLocationOnScreen(onScreen)
        touch.getLocationInWindow(inWindow)
        val ringCx = onScreen[0] + touch.width / 2f
        val ringCy = onScreen[1] + touch.height / 2f
        val overlayLoc = IntArray(2)
        getLocationOnScreen(overlayLoc)
        val overlayWin = IntArray(2)
        getLocationInWindow(overlayWin)
        return CameraCutoutDiagnostics.diagnosticHeader(decor, snap) +
            buildString {
                appendLine("overlayOnScreen=(${overlayLoc[0]},${overlayLoc[1]}) size=${width}x${height}")
                appendLine("overlayInWindow=(${overlayWin[0]},${overlayWin[1]})")
                appendLine("touchOnScreen=(${onScreen[0]},${onScreen[1]}) size=${touch.width}x${touch.height}")
                appendLine("touchInWindow=(${inWindow[0]},${inWindow[1]})")
                appendLine("pillCenterOnScreen=($ringCx,$ringCy)")
                val ring = binding.cameraPillRing
                val ringOnScreen = IntArray(2)
                val ringInWindow = IntArray(2)
                ring.getLocationOnScreen(ringOnScreen)
                ring.getLocationInWindow(ringInWindow)
                appendLine(
                    "ringViewOnScreen=(" +
                        "${ringOnScreen[0]},${ringOnScreen[1]}.." +
                        "${ringOnScreen[0] + ring.width},${ringOnScreen[1] + ring.height})",
                )
                appendLine(
                    "ringViewInWindow=(" +
                        "${ringInWindow[0]},${ringInWindow[1]}.." +
                        "${ringInWindow[0] + ring.width},${ringInWindow[1] + ring.height})",
                )
                calibrationPreferences?.let { prefs ->
                    appendLine("holeCalibrationOffsetPx=(${prefs.offsetX},${prefs.offsetY})")
                }
                if (placement != null) {
                    appendLine("computedOverlayCenter=(${placement.centerXInOverlay},${placement.centerYInOverlay})")
                    appendLine(
                        "holeCenterWindow=(${placement.holeCenterWindowX},${placement.holeCenterWindowY})",
                    )
                    appendLine("ringDiameterPx=${placement.ringDiameterPx} showRing=${placement.showRing}")
                    appendLine("pillHost=${hostWidthPx}x${hostHeightPx} phase=${latest.phase}")
                    appendLine("cutoutUsed=${placement.cutout}")
                    appendLine("placementSource=${placement.cutoutSource}")
                } else {
                    appendLine("computedPlacement=null")
                }
            }
    }

    private fun applyCalibration(placement: CameraCutoutPlacement): CameraCutoutPlacement {
        val prefs = calibrationPreferences ?: return placement
        return placement.withCalibrationOffset(prefs.offsetX, prefs.offsetY)
    }

    private fun refreshPlacement(
        overlayInsets: WindowInsetsCompat? = null,
        forceRelayout: Boolean = false,
    ) {
        if (!isAttachedToWindow) return
        ensureSpringMorph()
        if (
            !forceRelayout &&
            (springMorph.isRunning() || morphContent.isAnimating())
        ) {
            return
        }
        val decor = rootView
        val decorInsets = ViewCompat.getRootWindowInsets(decor)
        val ownInsets = ViewCompat.getRootWindowInsets(this)
        val snapshot = DisplayCutoutSource.snapshot(
            decor,
            decorInsets,
            overlayInsets ?: ownInsets,
        )
        val location = IntArray(2)
        getLocationOnScreen(location)
        val overlayWidth = when {
            decor.width > 0 -> decor.width
            width > 0 -> width
            else -> resources.displayMetrics.widthPixels
        }
        val density = resources.displayMetrics.density
        val margin6Px = (6f * density).roundToInt()
        val margin4Px = (4f * density).roundToInt()
        val placement = CameraCutoutPlacementCalculator.compute(
            cutoutRects = snapshot.rectsUsed,
            overlayOriginScreenX = location[0],
            overlayOriginScreenY = location[1],
            overlayWidthPx = overlayWidth,
            cutoutPathBounds = snapshot.cutoutPathBoundsDomain,
            statusBarInsetTop = snapshot.statusBarInsetTop,
            ringMarginPerSidePx = margin6Px,
            ringMarginMinPerSidePx = margin4Px,
            cutoutSource = snapshot.source,
        )
        DisplayCutoutSource.logCutoutAndPlacement(
            snapshot,
            location[0],
            location[1],
            overlayWidth,
            placement,
        )
        latestStatusBarInsetTopPx = snapshot.statusBarInsetTop
        latestPlacement = applyCalibration(placement)
        contentGuard?.invoke(placement.contentPaddingHorizontal)
        if (latest.phase == CameraPillController.Phase.REST) {
            applyRestVisibility(latestPlacement!!)
        }
        render(latest, animate = false)
        layoutAfterPlacement()
    }

    private fun applyRestVisibility(placement: CameraCutoutPlacement) {
        val visible = placement.showRing
        binding.cameraPillTouch.isVisible = visible
        binding.cameraPillRing.isVisible = visible
    }

    fun bindIslandTheme(colors: Colors, fontProvider: FontProvider) {
        islandColors = colors
        islandFonts = fontProvider
        applyStatusClockTheme()
        applyIslandTheme(latest)
        val placement = latestPlacement
        val rect = committedHostRect
        if (placement != null && rect != null && latest.phase != CameraPillController.Phase.REST) {
            updateIslandChrome(latest.phase, placement, rect)
        }
    }

    internal fun bindIslandThemeForTest(colors: Colors, fontProvider: FontProvider) {
        bindIslandTheme(colors, fontProvider)
    }

    fun bind(
        bridge: CameraPillBridge,
        scopeProvider: ScopeProvider,
        onOpenThread: (Long) -> Unit,
        onReply: (Long) -> Unit,
        onOtpCopied: (Long) -> Unit,
        onContentPadding: (Int) -> Unit,
    ) {
        this.bridge = bridge
        openThread = onOpenThread
        replyThread = onReply
        this.onOtpCopied = onOtpCopied
        contentGuard = onContentPadding

        bridge.setHostActive(true)

        bridge.state
            .distinctUntilChanged()
            .observeOn(AndroidSchedulers.mainThread())
            .autoDisposable(scopeProvider)
            .subscribe { model ->
                latest = model
                render(model, animate = true)
            }

        Observable.interval(250, TimeUnit.MILLISECONDS)
            .observeOn(AndroidSchedulers.mainThread())
            .autoDisposable(scopeProvider)
            .subscribe { bridge.tick() }

        binding.cameraPillTouch.setOnClickListener {
            when (latest.phase) {
                CameraPillController.Phase.OTP,
                -> if (latest.otpCode.isNotBlank()) copyOtp(latest.otpCode)
                CameraPillController.Phase.INCOMING_HOLD ->
                    bridge?.dispatch(CameraPillEvent.CompactTap)
                CameraPillController.Phase.INCOMING_EXPAND ->
                    if (latest.threadId != 0L) openThread?.invoke(latest.threadId)
                else -> Unit
            }
        }

        binding.cameraPillTouch.setOnLongClickListener {
            if (latest.phase == CameraPillController.Phase.REST) {
                CameraCutoutDiagnostics.copyFromOverlay(context, this@CameraPillOverlay)
                return@setOnLongClickListener true
            }
            if (latest.threadId == 0L || latest.preview.isBlank()) return@setOnLongClickListener false
            bridge.dispatch(
                CameraPillEvent.LongPress(
                    threadId = latest.threadId,
                    preview = latest.preview,
                    replyLabel = context.getString(R.string.camera_pill_reply),
                ),
            )
            true
        }

        requestPlacementUpdate()
    }

    fun unbind() {
        bridge?.setHostActive(false)
        bridge = null
    }

    private fun copyOtp(code: String) {
        binding.cameraPillTouch.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("otp", code))
        val anchor = snackbarAnchor?.takeIf { it.isAttachedToWindow } ?: this
        Snackbar.make(anchor, R.string.camera_pill_copied_cd, Snackbar.LENGTH_SHORT).show()
        bridge?.dispatch(CameraPillEvent.OtpCopied)
        latest.threadId.takeIf { it != 0L }?.let { onOtpCopied?.invoke(it) }
    }

    private fun layoutAfterPlacement() {
        val w = if (width > 0) width else resources.displayMetrics.widthPixels
        val h = if (height > 0) height else resources.displayMetrics.heightPixels
        measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
        layout(0, 0, w, h)
    }

    private fun sideMarginPx(): Int = SIDE_MARGIN_DP.dp

    private var animatorScaleOverrideForTest: Float? = null
    private var slowAnimationsOverrideForTest: Boolean? = null

    internal fun setAnimatorScaleOverrideForTest(scale: Float?) {
        animatorScaleOverrideForTest = scale
    }

    internal fun setSlowAnimationsOverrideForTest(enabled: Boolean?) {
        slowAnimationsOverrideForTest = enabled
    }

    private fun slowAnimationsEnabled(): Boolean =
        slowAnimationsOverrideForTest == true

    private fun systemAnimatorScale(): Float = animatorScaleOverrideForTest ?: Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )

    private fun animSpeedMultiplier(): Float = if (slowAnimationsEnabled()) 5f else 1f

    private fun morphDurationMs(kind: CameraPillMorphSpringConfig.MorphKind): Long {
        if (kind == CameraPillMorphSpringConfig.MorphKind.NONE || systemAnimatorScale() == 0f) return 0L
        val base = when (kind) {
            CameraPillMorphSpringConfig.MorphKind.OPEN -> OPEN_MORPH_MS
            CameraPillMorphSpringConfig.MorphKind.CLOSE -> CLOSE_MORPH_MS
            CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE -> PHASE_MORPH_MS
            CameraPillMorphSpringConfig.MorphKind.NONE -> 0L
        }
        return (base * animSpeedMultiplier()).toLong()
    }

    private fun morphKind(
        from: CameraPillController.Phase,
        to: CameraPillController.Phase,
    ): CameraPillMorphSpringConfig.MorphKind = when {
        from == CameraPillController.Phase.REST && to != CameraPillController.Phase.REST ->
            CameraPillMorphSpringConfig.MorphKind.OPEN
        from != CameraPillController.Phase.REST && to == CameraPillController.Phase.REST ->
            CameraPillMorphSpringConfig.MorphKind.CLOSE
        from != to -> CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE
        else -> CameraPillMorphSpringConfig.MorphKind.NONE
    }

    private fun layoutPillForCurrentPhase(
        placement: CameraCutoutPlacement,
        animate: Boolean,
        kind: CameraPillMorphSpringConfig.MorphKind,
        fromPhase: CameraPillController.Phase,
    ) {
        val targetFrame = islandFrameForPhase(placement, latest.phase, latest)
        val target = targetFrame.toHostRect()
        val fromFrame = committedHostRect?.let { rect ->
            IslandFrame(rect.left, rect.top, rect.width, rect.height, committedCornerRadiusPx)
        } ?: targetFrame
        val from = fromFrame.toHostRect()
        ensureSpringMorph()
        val morphBusy = springMorph.isRunning() || morphContent.isAnimating()
        if (morphBusy) {
            if (kind == CameraPillMorphSpringConfig.MorphKind.NONE) {
                layoutPillPreservedMorphForTest = true
                val committedFrame = committedHostRect?.let { rect ->
                    IslandFrame(rect.left, rect.top, rect.width, rect.height, committedCornerRadiusPx)
                } ?: fromFrame
                if (springMorph.isRunning() && !islandFramesClose(targetFrame, committedFrame)) {
                    updateLayoutDuringActiveMorph(
                        placement = placement,
                        targetFrame = targetFrame,
                        fromFrame = fromFrame,
                        kind = kind,
                    )
                } else {
                    applyMorphContentLayerAlpha()
                }
                return
            }
            if (!animate && kind == CameraPillMorphSpringConfig.MorphKind.NONE) {
                applyMorphContentLayerAlpha()
                return
            }
        }
        val instant = !animate ||
            kind == CameraPillMorphSpringConfig.MorphKind.NONE ||
            systemAnimatorScale() == 0f
        springMorph.cancel()
        morphContent.cancel()
        if (
            instant ||
            (from == target && kind != CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE &&
                !isSendingToSentCompact(fromPhase, latest.phase, fromFrame, targetFrame))
        ) {
            springMorph.snapTo(targetFrame)
            morphContent.snapVisible()
            applyHostLayout(target, placement, latest.phase)
            committedHostRect = target
            committedCornerRadiusPx = targetFrame.cornerRadiusPx
            binding.cameraPillCompactRow.alpha = 1f
            binding.cameraPillIslandColumn.alpha = 1f
            binding.cameraPillCompactRow.translationY = 0f
            binding.cameraPillCompactRow.scaleX = 1f
            binding.cameraPillCompactRow.scaleY = 1f
            return
        }
        if (isSendingToSentCompact(fromPhase, latest.phase, fromFrame, targetFrame)) {
            runSendingToSentCrossfade(placement, targetFrame, fromFrame)
            maybeHapticForPhase(latest.phase)
            return
        }
        val profile = CameraPillMorphSpringConfig.profile(kind, from.width, target.width)
        springMorph.setProfileForTest(profile)
        val expand = kind == CameraPillMorphSpringConfig.MorphKind.OPEN ||
            (kind == CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE && target.width >= from.width)
        val slow = slowAnimationsEnabled()
        val scaleZero = systemAnimatorScale() == 0f
        if (
            kind == CameraPillMorphSpringConfig.MorphKind.CLOSE ||
            (kind == CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE && target.width < from.width)
        ) {
            springMorph.setProfileForTest(profile)
            morphContent.prepareOutgoingVisible()
            applyPhaseContent(latest.copy(phase = fromPhase))
            morphSuppressIncomingLayout = true
            morphContent.fadeOutOutgoing(CameraPillMorphSpringConfig.CONTENT_EXIT_DURATION_MS) {
                morphSuppressIncomingLayout = false
                applyPhaseContent(latest)
                morphContent.prepareIncomingHidden()
                if (kind == CameraPillMorphSpringConfig.MorphKind.CLOSE &&
                    latest.phase == CameraPillController.Phase.REST
                ) {
                    applyRestVisibility(placement)
                }
                startSpringMorph(
                    fromFrame,
                    targetFrame,
                    profile,
                    expand = false,
                    slow = slow,
                    scaleZero = scaleZero,
                )
            }
            applyMorphContentLayerAlpha()
            maybeHapticForPhase(latest.phase)
            return
        }
        morphContent.prepareIncomingHidden()
        applyMorphContentLayerAlpha()
        startSpringMorph(fromFrame, targetFrame, profile, expand, slow, scaleZero)
        if (kind == CameraPillMorphSpringConfig.MorphKind.CLOSE &&
            latest.phase == CameraPillController.Phase.REST
        ) {
            applyRestVisibility(placement)
        }
        maybeHapticForPhase(latest.phase)
    }

    private fun islandFramesClose(a: IslandFrame, b: IslandFrame): Boolean =
        a.left == b.left && a.top == b.top && a.width == b.width && a.height == b.height &&
            abs(a.cornerRadiusPx - b.cornerRadiusPx) <= 0.5f

    private fun updateLayoutDuringActiveMorph(
        placement: CameraCutoutPlacement,
        targetFrame: IslandFrame,
        fromFrame: IslandFrame,
        kind: CameraPillMorphSpringConfig.MorphKind,
    ) {
        val committedFrame = committedHostRect?.let { rect ->
            IslandFrame(rect.left, rect.top, rect.width, rect.height, committedCornerRadiusPx)
        } ?: fromFrame
        if (springMorph.isRunning() && !islandFramesClose(targetFrame, committedFrame)) {
            val fromRect = committedFrame.toHostRect()
            val morphKind = if (kind != CameraPillMorphSpringConfig.MorphKind.NONE) {
                kind
            } else if (targetFrame.width > fromRect.width) {
                CameraPillMorphSpringConfig.MorphKind.OPEN
            } else if (targetFrame.width < fromRect.width) {
                CameraPillMorphSpringConfig.MorphKind.CLOSE
            } else {
                CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE
            }
            val profile = CameraPillMorphSpringConfig.profile(
                morphKind,
                fromRect.width,
                targetFrame.width,
            )
            val expand = targetFrame.width >= fromRect.width
            val slow = slowAnimationsEnabled()
            val scaleZero = systemAnimatorScale() == 0f
            startSpringMorph(fromFrame, targetFrame, profile, expand, slow, scaleZero)
        }
        if (morphContent.isAnimating()) {
            applyMorphContentLayerAlpha()
            return
        }
        applyMorphContentLayerAlpha()
    }

    private fun islandFrameForPhase(
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
        model: CameraPillController.UiModel,
    ): IslandFrame = if (CameraPillIslandGeometry.isCompactPhase(phase)) {
        compactIslandFrame(placement, model)
    } else {
        computeIslandFrame(placement, model)
    }

    private fun startSpringMorph(
        fromFrame: IslandFrame,
        targetFrame: IslandFrame,
        profile: CameraPillMorphSpringConfig.Profile,
        expand: Boolean,
        slow: Boolean,
        scaleZero: Boolean,
    ) {
        if (springMorph.isRunning()) {
            springMorph.retarget(targetFrame, profile, expand, slow)
        } else {
            springMorph.animateTo(
                fromFrame,
                targetFrame,
                profile,
                expand,
                slow,
                scaleZero,
            )
        }
    }

    private fun isSendingToSentCompact(
        fromPhase: CameraPillController.Phase,
        toPhase: CameraPillController.Phase,
        from: IslandFrame,
        to: IslandFrame,
    ): Boolean =
        fromPhase == CameraPillController.Phase.SENDING &&
            toPhase == CameraPillController.Phase.SENT &&
            kotlin.math.abs(from.width - to.width) <= 2

    private fun runSendingToSentCrossfade(
        placement: CameraCutoutPlacement,
        targetFrame: IslandFrame,
        fromFrame: IslandFrame,
    ) {
        morphLayoutFrozenWidthPx = fromFrame.width
        springMorph.snapTo(fromFrame)
        applyHostLayout(fromFrame.toHostRect(), placement, latest.phase)
        committedHostRect = fromFrame.toHostRect()
        committedCornerRadiusPx = fromFrame.cornerRadiusPx
        binding.cameraPillSendingIcon.isVisible = true
        binding.cameraPillSentCheck.isVisible = true
        binding.cameraPillSendingIcon.alpha = 1f
        binding.cameraPillSentCheck.alpha = 0f
        morphContent.crossfadeViews(
            binding.cameraPillSendingIcon,
            binding.cameraPillSentCheck,
            CameraPillMorphSpringConfig.SENDING_SENT_CROSSFADE_MS,
        ) {
            morphLayoutFrozenWidthPx = null
            applyPhaseContent(latest)
            springMorph.snapTo(targetFrame)
            applyHostLayout(targetFrame.toHostRect(), placement, latest.phase)
            committedHostRect = targetFrame.toHostRect()
            committedCornerRadiusPx = targetFrame.cornerRadiusPx
            morphContent.snapVisible()
        }
    }

    private fun lerpHostRect(from: HostRect, to: HostRect, t: Float): HostRect = HostRect(
        left = (from.left + (to.left - from.left) * t).roundToInt(),
        top = (from.top + (to.top - from.top) * t).roundToInt(),
        width = (from.width + (to.width - from.width) * t).roundToInt().coerceAtLeast(1),
        height = (from.height + (to.height - from.height) * t).roundToInt().coerceAtLeast(1),
    )

    private fun computeHostRect(
        placement: CameraCutoutPlacement,
        model: CameraPillController.UiModel,
    ): HostRect = computeIslandFrame(placement, model).toHostRect()

    private fun computeIslandFrame(
        placement: CameraCutoutPlacement,
        model: CameraPillController.UiModel,
    ): IslandFrame {
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        val density = resources.displayMetrics.density
        val maxW = maxContentWidth()
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        val compactH = CameraPillIslandGeometry.compactHeightPx(ringPx, density)
        val (compactW, _) = if (CameraPillIslandGeometry.isCompactPhase(model.phase)) {
            measureCompactContentSize(model, placement)
        } else {
            0 to 0
        }
        val (expandedW, expandedH) = if (CameraPillIslandGeometry.isExpandedCardPhase(model.phase)) {
            measureExpandedContentSize(model, maxW, placement)
        } else {
            0 to 0
        }
        return CameraPillIslandGeometry.computeFrame(
            placement = placement,
            phase = model.phase,
            overlayWidthPx = overlayW,
            density = density,
            compactWidthPx = compactW,
            compactHeightPx = compactH,
            expandedWidthPx = expandedW,
            expandedHeightPx = expandedH,
            expandProgress = model.expandProgress,
        )
    }

    private fun IslandFrame.toHostRect() = HostRect(left, top, width, height)

    private fun applyHostLayout(
        rect: HostRect,
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
        requestLayoutPass: Boolean = true,
    ) {
        hostWidthPx = rect.width
        hostHeightPx = rect.height
        binding.cameraPillTouch.updateLayoutParams<LayoutParams> {
            width = rect.width
            height = rect.height
            gravity = Gravity.TOP or Gravity.START
            leftMargin = rect.left.coerceAtLeast(0)
            topMargin = rect.top.coerceAtLeast(0)
        }
        val ringPx = placement.ringDiameterPx.coerceAtLeast(1)
        binding.cameraPillRing.updateLayoutParams<LayoutParams> {
            width = ringPx
            height = ringPx
            gravity = Gravity.CENTER
            topMargin = 0
        }
        val gapMin = CameraPillIslandGeometry.holeGapWidthPx(placement, resources.displayMetrics.density)
        binding.cameraPillHoleGap.minimumWidth = gapMin
        val wellH = if (CameraPillIslandGeometry.isExpandedCardPhase(phase)) {
            expandedHoleReservePx(placement, rect.top)
        } else {
            0
        }
        binding.cameraPillHoleWell.updateLayoutParams<LinearLayout.LayoutParams> {
            height = wellH
        }
        applyContentSlotLayout(phase)
        updateIslandChrome(phase, placement, rect)
        if (CameraPillIslandGeometry.isCompactPhase(phase)) {
            compactLayoutKeyApplied = Int.MIN_VALUE
            layoutCompactHostIfNeeded(rect, placement, phase)
            return
        }
        if (requestLayoutPass) {
            binding.cameraPillTouch.requestLayout()
        } else {
            layoutCameraPillTouchMeasured(rect)
        }
    }

    private fun layoutCompactHostIfNeeded(
        rect: HostRect,
        placement: CameraCutoutPlacement,
        phase: CameraPillController.Phase,
    ) {
        var current = rect
        layoutCameraPillTouchMeasured(current)
        layoutCompactChildrenDeduped(current, placement)
        if (compactLayoutDuringMorph) return
        if (compactRelayoutGuard) return
        val slots = measureCompactSlotsForFrame()
        var needed = compactWidthForHoleAlignedLayout(placement, slots)
            .coerceAtMost(COMPACT_DEFAULT_MAX_WIDTH_PX + 1)
        if (needed <= current.width) return
        compactRelayoutGuard = true
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        val frame = CameraPillIslandGeometry.computeFrame(
            placement = placement,
            phase = phase,
            overlayWidthPx = overlayW,
            density = resources.displayMetrics.density,
            compactWidthPx = needed,
            compactHeightPx = current.height,
            expandedWidthPx = 0,
            expandedHeightPx = 0,
            expandProgress = latest.expandProgress,
        )
        current = frame.toHostRect()
        hostWidthPx = current.width
        hostHeightPx = current.height
        committedHostRect = current
        committedCornerRadiusPx = frame.cornerRadiusPx
        binding.cameraPillTouch.updateLayoutParams<LayoutParams> {
            width = current.width
            height = current.height
            leftMargin = current.left.coerceAtLeast(0)
            topMargin = current.top.coerceAtLeast(0)
        }
        compactLayoutKeyApplied = Int.MIN_VALUE
        layoutCameraPillTouchMeasured(current)
        layoutCompactChildrenDeduped(current, placement)
        compactRelayoutGuard = false
    }

    private fun layoutCameraPillTouchMeasured(rect: HostRect) {
        val touch = binding.cameraPillTouch
        val lp = touch.layoutParams as? LayoutParams ?: return
        val wSpec = MeasureSpec.makeMeasureSpec(rect.width, MeasureSpec.EXACTLY)
        val hSpec = MeasureSpec.makeMeasureSpec(rect.height, MeasureSpec.EXACTLY)
        touch.measure(wSpec, hSpec)
        val left = lp.leftMargin.coerceAtLeast(0)
        val top = lp.topMargin.coerceAtLeast(0)
        touch.layout(left, top, left + rect.width, top + rect.height)
    }

    private fun compactLayoutKey(rect: HostRect, phase: CameraPillController.Phase): Int =
        rect.left * 31 + rect.top * 17 + rect.width * 13 + rect.height * 7 + phase.ordinal

    private fun layoutCompactChildrenDeduped(rect: HostRect, placement: CameraCutoutPlacement) {
        val key = compactLayoutKey(rect, latest.phase)
        if (key == compactLayoutKeyApplied) return
        layoutCompactChildren(rect, placement)
        compactLayoutKeyApplied = key
    }

    private fun updateIslandChrome(
        phase: CameraPillController.Phase,
        placement: CameraCutoutPlacement,
        rect: HostRect,
    ) {
        val compact = CameraPillIslandGeometry.isCompactPhase(phase)
        val expanded = CameraPillIslandGeometry.isExpandedCardPhase(phase)
        binding.cameraPillCompactRow.isVisible = compact
        binding.cameraPillIslandColumn.isVisible = expanded
        binding.cameraPillRing.isVisible = phase == CameraPillController.Phase.REST && placement.showRing
        if (phase == CameraPillController.Phase.REST) {
            binding.cameraPillIslandInk.isVisible = false
            binding.cameraPillTouch.background = null
            binding.cameraPillTouch.clipToOutline = false
            binding.cameraPillTouch.elevation = 0f
            return
        }
        binding.cameraPillTouch.alpha = 1f
        binding.cameraPillTouch.foreground = null
        binding.cameraPillTouch.elevation = 0f
        val radius = if (committedCornerRadiusPx > 0f) {
            committedCornerRadiusPx
        } else {
            if (compact) rect.height / 2f else EXPANDED_CORNER_DP.dp.toFloat()
        }
        val ink = islandInkDrawable(radius, min(rect.width, rect.height))
        binding.cameraPillTouch.background = ink
        binding.cameraPillIslandInk.background = ink.constantState?.newDrawable()?.mutate() ?: ink
        binding.cameraPillIslandInk.isVisible = true
        binding.cameraPillTouch.clipToOutline = true
        binding.cameraPillTouch.clipChildren = true
        binding.cameraPillRing.isVisible = false
    }

    private fun islandInkDrawable(cornerRadiusPx: Float, maxSidePx: Int): GradientDrawable {
        val night = islandColors?.accentNight() == true
        return CameraPillIslandGeometry.buildInkDrawable(
            night = night,
            cornerRadiusPx = cornerRadiusPx,
            maxSidePx = maxSidePx,
            density = resources.displayMetrics.density,
        )
    }

    private fun expandedHoleReservePx(placement: CameraCutoutPlacement, islandTop: Int): Int {
        val hole = placement.holeRectInOverlay ?: return 0
        val below = (hole.bottom - islandTop + EXPANDED_CONTENT_BELOW_HOLE_DP.dp).coerceAtLeast(0)
        return below
    }

    private val EXPANDED_CONTENT_BELOW_HOLE_DP = 8
    private val EXPANDED_CORNER_DP = 30

    private fun applyContentSlotLayout(phase: CameraPillController.Phase) {
        val wideCard = phase == CameraPillController.Phase.EXPANDED_CARD ||
            phase == CameraPillController.Phase.INCOMING_EXPAND
        val expandRowW = min(maxContentWidth(), INCOMING_EXPAND_MAX_WIDTH_DP.dp)
        binding.cameraPillContentSlot.updateLayoutParams<LinearLayout.LayoutParams> {
            width = if (wideCard) LayoutParams.MATCH_PARENT else LayoutParams.WRAP_CONTENT
            gravity = if (wideCard) Gravity.FILL_HORIZONTAL else Gravity.CENTER_HORIZONTAL
        }
        binding.cameraPillCard.updateLayoutParams<FrameLayout.LayoutParams> {
            width = if (wideCard) LayoutParams.MATCH_PARENT else LayoutParams.WRAP_CONTENT
            gravity = if (wideCard) Gravity.FILL_HORIZONTAL else Gravity.START
        }
        binding.cameraPillIncomingExpand.updateLayoutParams<FrameLayout.LayoutParams> {
            width = if (phase == CameraPillController.Phase.INCOMING_EXPAND) expandRowW else LayoutParams.WRAP_CONTENT
        }
    }

    private fun measureCompactContentSize(
        model: CameraPillController.UiModel,
        placement: CameraCutoutPlacement,
    ): Pair<Int, Int> {
        val frame = compactIslandFrame(placement, model)
        return frame.width to frame.height
    }

    private fun compactIslandFrame(
        placement: CameraCutoutPlacement,
        model: CameraPillController.UiModel,
    ): IslandFrame {
        syncCompactChrome(model)
        val gap = holeZoneWidthPx(placement)
        val slots = measureCompactSlotsForFrame()
        val w = compactWidthForHoleAlignedLayout(placement, slots)
        val h = CameraPillIslandGeometry.compactHeightPx(
            placement.ringDiameterPx,
            resources.displayMetrics.density,
        )
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        val frame = CameraPillIslandGeometry.computeFrame(
            placement = placement,
            phase = model.phase,
            overlayWidthPx = overlayW,
            density = resources.displayMetrics.density,
            compactWidthPx = w,
            compactHeightPx = h,
            expandedWidthPx = 0,
            expandedHeightPx = 0,
            expandProgress = model.expandProgress,
        )
        val frozen = morphLayoutFrozenWidthPx
        return if (frozen != null && frozen > 0) frame.copy(width = frozen) else frame
    }

    private fun measureExpandedContentSize(
        model: CameraPillController.UiModel,
        maxWidth: Int,
        placement: CameraCutoutPlacement,
    ): Pair<Int, Int> {
        val density = resources.displayMetrics.density
        val islandTop = CameraPillIslandGeometry.expandedIslandTopPx(
            placement,
            placement.ringDiameterPx,
            density,
        )
        val reserve = expandedHoleReservePx(placement, islandTop)
        val content = measureExpandedBodyHeight(model, maxWidth)
        val w = (maxWidth - expandedSideMarginPx(model.phase) * 2).coerceAtLeast(placement.ringDiameterPx + 80.dp)
        return w to (reserve + content)
    }

    private fun measureExpandedBodyHeight(model: CameraPillController.UiModel, maxWidth: Int): Int {
        applyPhaseContent(model)
        applyContentSlotLayout(model.phase)
        return measureContentSize(model, maxWidth).second
    }

    private fun expandedSideMarginPx(phase: CameraPillController.Phase): Int =
        if (
            phase == CameraPillController.Phase.EXPANDED_CARD ||
            phase == CameraPillController.Phase.INCOMING_EXPAND
        ) {
            CameraPillIslandGeometry.EXPANDED_CARD_SIDE_MARGIN_DP.dp
        } else {
            CameraPillIslandGeometry.EXPANDED_SIDE_MARGIN_DP.dp
        }

    private fun syncCompactChrome(model: CameraPillController.UiModel) {
        applyPhaseIconVisibility(model)
        binding.cameraPillSurface.isVisible = false
        hideAllSurfaceChildren()
        when (model.phase) {
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sending_label)
                applyCompactStatusLabelStyle()
                attachCompact(binding.cameraPillSendingIcon, binding.cameraPillStatusLabel)
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillStatusLabel.text = context.getString(R.string.camera_pill_sent_label)
                applyCompactStatusLabelStyle()
                attachCompact(binding.cameraPillSentCheck, binding.cameraPillStatusLabel)
            }
            CameraPillController.Phase.SEND_FAILED -> {
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_send_failed_label)
                applyCompactStatusLabelStyle()
                attachCompact(binding.cameraPillSendFailedIcon, binding.cameraPillStatusLabel)
                currentPlacement()?.let { applySendFailedCompactLabelIfNeeded(it) }
            }
            CameraPillController.Phase.INCOMING_HOLD -> {
                binding.cameraPillInitials.text = model.initials
                binding.cameraPillFirstName.text = model.firstName
                applyCompactFirstNameStyle()
                attachCompact(binding.cameraPillCompactAvatar, binding.cameraPillFirstName)
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillOtpCopiedLabel.text =
                    context.getString(R.string.camera_pill_code_copied_label)
                attachCompact(binding.cameraPillOtpCopiedIcon, binding.cameraPillOtpCopiedLabel)
                currentPlacement()?.let { applyOtpCopiedCompactLabelIfNeeded(it) }
            }
            else -> Unit
        }
    }

    private fun applyCompactStatusLabelStyle() {
        binding.cameraPillStatusLabel.apply {
            isSingleLine = true
            ellipsize = android.text.TextUtils.TruncateAt.END
            maxWidth = Int.MAX_VALUE
            updateLayoutParams<ViewGroup.MarginLayoutParams> {
                leftMargin = 0
                rightMargin = 0
            }
        }
    }

    private fun applyCompactFirstNameStyle() {
        binding.cameraPillFirstName.apply {
            isSingleLine = true
            ellipsize = null
            includeFontPadding = false
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
        }
    }

    private fun compactChildLayoutParams(view: View): FrameLayout.LayoutParams {
        val prior = view.layoutParams
        val w = if (prior != null && prior.width > 0) prior.width else ViewGroup.LayoutParams.WRAP_CONTENT
        val h = if (prior != null && prior.height > 0) prior.height else ViewGroup.LayoutParams.WRAP_CONTENT
        return FrameLayout.LayoutParams(w, h)
    }

    private fun attachCompact(leading: View, trailing: View) {
        binding.cameraPillLeading.removeAllViews()
        binding.cameraPillTrailing.removeAllViews()
        (leading.parent as? ViewGroup)?.removeView(leading)
        (trailing.parent as? ViewGroup)?.removeView(trailing)
        leading.layoutParams = if (leading.id == R.id.cameraPillCompactAvatar) {
            FrameLayout.LayoutParams(compactAvatarSizePx(), compactAvatarSizePx())
        } else {
            compactChildLayoutParams(leading)
        }
        trailing.layoutParams = compactChildLayoutParams(trailing)
        binding.cameraPillLeading.addView(leading)
        binding.cameraPillTrailing.addView(trailing)
        leading.isVisible = true
        trailing.isVisible = true
        leading.updateLayoutParams<FrameLayout.LayoutParams> {
            leftMargin = 0
            topMargin = if (leading.id == R.id.cameraPillCompactAvatar) 2.dp else 0
            rightMargin = 0
            bottomMargin = if (leading.id == R.id.cameraPillCompactAvatar) 2.dp else 0
        }
        trailing.updateLayoutParams<FrameLayout.LayoutParams> {
            leftMargin = 0
            topMargin = 0
            rightMargin = 0
            bottomMargin = 0
        }
    }

    private fun compactAvatarSizePx(): Int = COMPACT_AVATAR_DP.dp

    private fun compactLobeOuterPadPx(): Int = COMPACT_LOBE_OUTER_PAD_DP.dp

    private fun compactLobeHoleGapPx(): Int = COMPACT_LOBE_HOLE_GAP_DP.dp

    private fun compactTightWidthPx(
        leadW: Int,
        trailW: Int,
        holeZoneWidthPx: Int,
    ): Int {
        val outer = compactLobeOuterPadPx()
        val holeGap = compactLobeHoleGapPx()
        val rowPadL = binding.cameraPillCompactRow.paddingLeft
        val rowPadR = binding.cameraPillCompactRow.paddingRight
        return outer + leadW + holeGap + holeZoneWidthPx + holeGap + trailW + outer + rowPadL + rowPadR
    }

    private fun compactWidthForHoleAlignedLayout(
        placement: CameraCutoutPlacement,
        slots: CompactSlotMeasure,
    ): Int {
        val gapW = holeZoneWidthPx(placement)
        val symmetric = compactTightWidthPx(slots.leadW, slots.trailW, gapW)
        val hole = placement.holeRectInOverlay
        if (hole == null) return symmetric
        val cx = placement.centerXInOverlay.roundToInt()
        val clearance = CameraPillIslandGeometry.HOLE_SIDE_CLEARANCE_DP.dp
        val holeGap = compactLobeHoleGapPx()
        val outer = compactLobeOuterPadPx()
        val rowPadL = binding.cameraPillCompactRow.paddingLeft
        val rowPadR = binding.cameraPillCompactRow.paddingRight
        val trailMinHalf =
            rowPadL + hole.left - clearance - cx + gapW + holeGap + slots.trailW + outer + rowPadR
        val leadMinHalf =
            rowPadL + outer + slots.leadW + holeGap - hole.left + clearance + cx
        val holeAligned = (max(trailMinHalf, leadMinHalf) * 2).coerceAtLeast(symmetric)
        val holeFit = max(symmetric, holeAligned)
        val trailFitAt = holeFit
        val rectLeft = cx - trailFitAt / 2
        val gapLeftAt =
            hole.left - clearance - rectLeft - rowPadL
        val trailLeftAt = gapLeftAt + gapW + holeGap
        val trailEdge = rowPadL + trailLeftAt + slots.trailW + outer + rowPadR
        val widthForText = max(holeFit, trailEdge).coerceAtMost(COMPACT_DEFAULT_MAX_WIDTH_PX + 1)
        return widthForText
    }

    private fun compactIslandWidthPx(
        leadW: Int,
        trailW: Int,
        holeZoneWidthPx: Int,
    ): Int = compactTightWidthPx(leadW, trailW, holeZoneWidthPx)

    private data class CompactSlotMeasure(
        val leadW: Int,
        val leadH: Int,
        val trailW: Int,
        val trailH: Int,
    )

    private fun applyOtpCopiedCompactLabelIfNeeded(placement: CameraCutoutPlacement) {
        val holeZone = holeZoneWidthPx(placement)
        remeasureCompactSlots(rectHeightForMeasure())
        val slots = measureCompactSlots(rectHeightForMeasure())
        val w = compactWidthForHoleAlignedLayout(placement, slots)
        if (w <= COMPACT_DEFAULT_MAX_WIDTH_PX) return
        binding.cameraPillOtpCopiedLabel.text = context.getString(R.string.camera_pill_copied_cd)
        remeasureCompactSlots(rectHeightForMeasure())
    }

    private fun applySendFailedCompactLabelIfNeeded(placement: CameraCutoutPlacement) {
        val full = context.getString(R.string.camera_pill_send_failed_label)
        binding.cameraPillStatusLabel.text = full
        val holeZone = holeZoneWidthPx(placement)
        remeasureCompactSlots(rectHeightForMeasure())
        val slots = measureCompactSlots(rectHeightForMeasure())
        val fullW = compactWidthForHoleAlignedLayout(placement, slots)
        if (fullW <= COMPACT_DEFAULT_MAX_WIDTH_PX) return
        binding.cameraPillStatusLabel.text =
            context.getString(R.string.camera_pill_send_failed_compact_label)
        remeasureCompactSlots(rectHeightForMeasure())
    }

    private fun holeZoneWidthPx(placement: CameraCutoutPlacement): Int {
        val clearancePx = CameraPillIslandGeometry.HOLE_SIDE_CLEARANCE_DP.dp
        val hole = placement.holeRectInOverlay
        return hole?.let { it.width + clearancePx * 2 }
            ?: CameraPillIslandGeometry.holeGapWidthPx(placement, resources.displayMetrics.density)
    }

    private fun rectHeightForMeasure(): Int =
        if (hostHeightPx > 0) hostHeightPx else CameraPillIslandGeometry.compactHeightPx(
            currentPlacement()?.ringDiameterPx ?: 71,
            resources.displayMetrics.density,
        )

    private fun measureCompactSlotsForFrame(): CompactSlotMeasure {
        val heightPx = rectHeightForMeasure()
        val widthUnspec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val heightSpec = MeasureSpec.makeMeasureSpec(heightPx, MeasureSpec.AT_MOST)
        var leadW = 0
        var leadH = 0
        var trailW = 0
        var trailH = 0
        for (i in 0 until binding.cameraPillLeading.childCount) {
            val child = binding.cameraPillLeading.getChildAt(i)
            child.measure(widthUnspec, heightSpec)
            leadW = max(leadW, compactChildWidthPx(child))
            leadH = max(leadH, child.measuredHeight)
        }
        for (i in 0 until binding.cameraPillTrailing.childCount) {
            val child = binding.cameraPillTrailing.getChildAt(i)
            if (child is TextView) {
                child.maxWidth = Int.MAX_VALUE
            }
            child.measure(widthUnspec, heightSpec)
            trailW = max(trailW, compactChildWidthPx(child))
            trailH = max(trailH, child.measuredHeight)
        }
        return CompactSlotMeasure(leadW, leadH, trailW, trailH)
    }

    private fun measureCompactSlots(heightPx: Int): CompactSlotMeasure {
        val widthSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val heightSpec = MeasureSpec.makeMeasureSpec(heightPx, MeasureSpec.AT_MOST)
        var leadW = 0
        var leadH = 0
        var trailW = 0
        var trailH = 0
        for (i in 0 until binding.cameraPillLeading.childCount) {
            val child = binding.cameraPillLeading.getChildAt(i)
            child.measure(widthSpec, heightSpec)
            leadW = max(leadW, compactChildWidthPx(child))
            leadH = max(leadH, child.measuredHeight)
        }
        for (i in 0 until binding.cameraPillTrailing.childCount) {
            val child = binding.cameraPillTrailing.getChildAt(i)
            child.measure(widthSpec, heightSpec)
            trailW = max(trailW, compactChildWidthPx(child))
            trailH = max(trailH, child.measuredHeight)
        }
        return CompactSlotMeasure(leadW, leadH, trailW, trailH)
    }

    private fun remeasureCompactSlots(heightPx: Int) {
        measureCompactSlots(heightPx)
    }

    private fun compactChildWidthPx(child: View): Int {
        if (child.id == R.id.cameraPillCompactAvatar) return compactAvatarSizePx()
        val lp = child.layoutParams
        if (lp != null && lp.width > 0) return lp.width
        var w = child.measuredWidth
        if (child is TextView) {
            val text = child.text
            val layoutW = if (text.isNotEmpty()) {
                android.text.Layout.getDesiredWidth(text, 0, text.length, child.paint)
                    .toInt()
            } else {
                0
            }
            val intrinsic = layoutW + child.paddingLeft + child.paddingRight
            w = max(max(w, intrinsic), child.measuredWidth)
        }
        return w
    }

    private fun layoutCompactSlot(
        slot: FrameLayout,
        left: Int,
        top: Int,
        widthPx: Int,
        heightPx: Int,
    ) {
        val w = widthPx.coerceAtLeast(1)
        val h = heightPx.coerceAtLeast(1)
        val widthSpec = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY)
        val heightSpec = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
        slot.measure(widthSpec, heightSpec)
        slot.layout(left, top, left + w, top + h)
        for (i in 0 until slot.childCount) {
            val child = slot.getChildAt(i)
            val avatarPx = if (child.id == R.id.cameraPillCompactAvatar) compactAvatarSizePx() else 0
            val cw = if (avatarPx > 0) avatarPx else compactChildWidthPx(child).coerceAtMost(w)
            val ch = if (avatarPx > 0) {
                avatarPx
            } else {
                child.measuredHeight.coerceAtMost(h).coerceAtLeast(1)
            }
            child.measure(
                MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY),
            )
            child.layout(0, 0, cw, ch)
        }
    }

    private fun layoutCompactChildren(rect: HostRect, placement: CameraCutoutPlacement) {
        syncCompactChrome(latest)
        val outerPad = compactLobeOuterPadPx()
        binding.cameraPillCompactRow.setPadding(outerPad, 0, outerPad, 0)
        binding.cameraPillCompactRow.clipChildren = false
        binding.cameraPillLeading.clipChildren = false
        binding.cameraPillTrailing.clipChildren = false
        val clearance = CameraPillIslandGeometry.HOLE_SIDE_CLEARANCE_DP.dp
        val rowPadL = binding.cameraPillCompactRow.paddingLeft
        var slots = measureCompactSlots(rect.height)
        var leadW = slots.leadW
        val leadH = slots.leadH
        var trailW = slots.trailW
        var trailH = slots.trailH
        val baseX = rowPadL
        val hole = placement.holeRectInOverlay
        val gapW = if (hole != null) {
            hole.width + clearance * 2
        } else {
            CameraPillIslandGeometry.holeGapWidthPx(placement, resources.displayMetrics.density)
        }
        val holeGap = compactLobeHoleGapPx()
        val gapLeft = if (hole != null) {
            hole.left - clearance - rect.left - baseX
        } else {
            outerPad + leadW + holeGap
        }
        val leadLeft = (gapLeft - holeGap - leadW).coerceAtLeast(outerPad)
        val trailLeft = gapLeft + gapW + holeGap
        val trailAvail = (rect.width - outerPad - baseX - trailLeft).coerceAtLeast(1)
        val widthUnspec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val heightSpec = MeasureSpec.makeMeasureSpec(rect.height, MeasureSpec.AT_MOST)
        for (i in 0 until binding.cameraPillTrailing.childCount) {
            val child = binding.cameraPillTrailing.getChildAt(i)
            if (child is TextView) {
                val intrinsic = compactChildWidthPx(child)
                if (intrinsic > trailAvail) {
                    child.maxWidth = trailAvail
                    child.measure(
                        MeasureSpec.makeMeasureSpec(trailAvail, MeasureSpec.AT_MOST),
                        heightSpec,
                    )
                } else {
                    child.maxWidth = Int.MAX_VALUE
                    child.measure(widthUnspec, heightSpec)
                }
                trailW = max(trailW, child.measuredWidth)
                trailH = max(trailH, child.measuredHeight)
            }
        }
        for (i in 0 until binding.cameraPillLeading.childCount) {
            val child = binding.cameraPillLeading.getChildAt(i)
            child.measure(widthUnspec, heightSpec)
            leadW = max(leadW, compactChildWidthPx(child))
        }
        slots = CompactSlotMeasure(leadW, leadH, trailW, trailH)
        val yLead = ((rect.height - leadH) / 2f).roundToInt()
        val yTrail = ((rect.height - trailH) / 2f).roundToInt()
        if (binding.cameraPillCompactRow.width != rect.width || binding.cameraPillCompactRow.height != rect.height) {
            binding.cameraPillCompactRow.layout(0, 0, rect.width, rect.height)
        }
        layoutCompactSlot(binding.cameraPillLeading, baseX + leadLeft, yLead, slots.leadW, leadH)
        layoutCompactSlot(binding.cameraPillTrailing, baseX + trailLeft, yTrail, slots.trailW, trailH)
        binding.cameraPillHoleGap.layout(
            baseX + gapLeft,
            0,
            baseX + gapLeft + gapW,
            rect.height,
        )
    }

    private fun maybeHapticForPhase(phase: CameraPillController.Phase) {
        if (previousPhase == phase) return
        if (phase != CameraPillController.Phase.SEND_FAILED) return
        if (!binding.cameraPillTouch.isHapticFeedbackEnabled) return
        binding.cameraPillTouch.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    private fun measureContentSize(
        model: CameraPillController.UiModel,
        maxWidth: Int,
    ): Pair<Int, Int> {
        applyPhaseContent(model)
        applyPhaseIconVisibility(model)
        applyContentSlotLayout(model.phase)
        if (
            model.phase == CameraPillController.Phase.EXPANDED_CARD ||
            model.phase == CameraPillController.Phase.INCOMING_EXPAND
        ) {
            binding.cameraPillContentSlot.measure(
                MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            binding.cameraPillCard.measure(
                MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
            return maxWidth to binding.cameraPillContentSlot.measuredHeight
        }
        val widthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST)
        val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        binding.cameraPillSurface.measure(widthSpec, heightSpec)
        return binding.cameraPillSurface.measuredWidth to binding.cameraPillSurface.measuredHeight
    }

    private fun maxContentWidth(): Int {
        val overlayW = if (width > 0) width else resources.displayMetrics.widthPixels
        return max(ringFallback(), overlayW - sideMarginPx() * 2)
    }

    private fun ringFallback(): Int = latestPlacement?.ringDiameterPx?.coerceAtLeast(1) ?: 48

    private fun showSurfaceContent() {
        binding.cameraPillSurface.isVisible = true
        binding.cameraPillSurface.setBackgroundColor(Color.TRANSPARENT)
    }

    private fun hideAllSurfaceChildren() {
        binding.cameraPillIncomingCompact.isVisible = false
        binding.cameraPillIncomingExpand.isVisible = false
        binding.cameraPillOtpRow.isVisible = false
        binding.cameraPillStatusRow.isVisible = false
        binding.cameraPillOtpCopiedRow.isVisible = false
        binding.cameraPillSendingIcon.isVisible = false
        binding.cameraPillSentCheck.isVisible = false
        binding.cameraPillSendFailedIcon.isVisible = false
    }

    private fun contentViewForPhase(phase: CameraPillController.Phase): View? = when (phase) {
        CameraPillController.Phase.INCOMING_HOLD -> binding.cameraPillIncomingCompact
        CameraPillController.Phase.INCOMING_EXPAND -> binding.cameraPillIncomingExpand
        CameraPillController.Phase.OTP -> binding.cameraPillOtpRow
        CameraPillController.Phase.OTP_COPIED -> binding.cameraPillOtpCopiedRow
        CameraPillController.Phase.SENDING,
        CameraPillController.Phase.SENT,
        CameraPillController.Phase.SEND_FAILED,
        -> binding.cameraPillStatusRow
        else -> null
    }

    private fun primaryTextView(): View? = when (latest.phase) {
        CameraPillController.Phase.INCOMING_HOLD -> binding.cameraPillFirstName
        CameraPillController.Phase.INCOMING_EXPAND -> binding.cameraPillPreview
        CameraPillController.Phase.OTP -> binding.cameraPillOtpCode
        CameraPillController.Phase.OTP_COPIED -> binding.cameraPillOtpCopiedLabel
        CameraPillController.Phase.SENDING,
        CameraPillController.Phase.SENT,
        CameraPillController.Phase.SEND_FAILED,
        -> binding.cameraPillStatusLabel
        CameraPillController.Phase.EXPANDED_CARD -> binding.cameraPillPreview
        else -> null
    }

    private fun expandContactTitle(model: CameraPillController.UiModel): String =
        model.firstName.ifBlank { model.initials }

    internal fun advanceSpringFrameForTest(frameTimeNanos: Long) {
        ensureSpringMorph()
        if (springMorph.isRunning()) {
            springMorph.doAnimationFrame(frameTimeNanos)
        }
        binding.cameraPillTouch.scaleY = 1f
        val w = if (width > 0) width else resources.displayMetrics.widthPixels
        val h = if (height > 0) height else resources.displayMetrics.heightPixels
        measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
        layout(0, 0, w, h)
    }

    internal fun springsRunningForTest(): Boolean {
        ensureSpringMorph()
        return springMorph.isRunning()
    }

    internal fun morphContentAnimatingForTest(): Boolean = morphContent.isAnimating()

    internal fun currentPhaseForTest(): CameraPillController.Phase = latest.phase

    internal fun pillHostWidthPxForTest(): Int = binding.cameraPillTouch.width

    /** Same render path as bridge.state subscription after an unchanged [CameraPillController.UiModel] publish. */
    internal var layoutPillPreservedMorphForTest: Boolean = false

    internal fun replayIdenticalUiModelPublishForTest() {
        layoutPillPreservedMorphForTest = false
        render(latest, animate = true)
    }

    internal fun simulateCompactTapForTest(previewForExpand: String) {
        check(latest.phase == CameraPillController.Phase.INCOMING_HOLD) {
            "compact tap only from INCOMING_HOLD, was ${latest.phase}"
        }
        renderModelAnimatedForTest(
            latest.copy(
                phase = CameraPillController.Phase.INCOMING_EXPAND,
                firstName = expandContactTitle(latest),
                preview = previewForExpand,
                expandProgress = 1f,
            ),
        )
    }

    internal fun renderModelAnimatedForTest(model: CameraPillController.UiModel) {
        latest = model
        render(model, animate = true)
        val w = if (width > 0) width else resources.displayMetrics.widthPixels
        val h = if (height > 0) height else resources.displayMetrics.heightPixels
        measure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
        layout(0, 0, w, h)
    }

    internal fun avatarViewForPhase(phase: CameraPillController.Phase): View? = when (phase) {
        CameraPillController.Phase.INCOMING_HOLD -> binding.cameraPillCompactAvatar
        CameraPillController.Phase.INCOMING_EXPAND -> binding.cameraPillCardAvatar
        CameraPillController.Phase.EXPANDED_CARD -> binding.cameraPillCardAvatar
        else -> null
    }

    internal fun replyButtonView(): View = binding.cameraPillReply

    internal fun otpTapHintView(): TextView = binding.cameraPillOtpTapHint

    private fun render(model: CameraPillController.UiModel, animate: Boolean) {
        binding.cameraPillDismissScrim.isVisible =
            model.phase == CameraPillController.Phase.EXPANDED_CARD
        val fromPhase = previousPhase
        val kind = if (animate) morphKind(fromPhase, model.phase) else CameraPillMorphSpringConfig.MorphKind.NONE
        latest = model
        if (!animate || kind == CameraPillMorphSpringConfig.MorphKind.NONE) {
            applyPhaseContent(model)
        } else if (fromPhase == CameraPillController.Phase.SENDING &&
            model.phase == CameraPillController.Phase.SENT
        ) {
            applyPhaseContent(model)
        } else if (kind == CameraPillMorphSpringConfig.MorphKind.CLOSE ||
            (kind == CameraPillMorphSpringConfig.MorphKind.PHASE_CHANGE && islandShrinks(fromPhase, model))
        ) {
            // outgoing content kept until fade completes inside layoutPillForCurrentPhase
        } else {
            applyPhaseContent(model)
        }
        val placement = latestPlacement
        if (placement != null) {
            ensureSpringMorph()
            if (
                animate &&
                kind == CameraPillMorphSpringConfig.MorphKind.NONE &&
                springMorph.isRunning()
            ) {
                val targetFrame = islandFrameForPhase(placement, model.phase, model)
                val committedFrame = committedHostRect?.let { rect ->
                    IslandFrame(rect.left, rect.top, rect.width, rect.height, committedCornerRadiusPx)
                }
                if (committedFrame != null && islandFramesClose(targetFrame, committedFrame)) {
                    layoutPillPreservedMorphForTest = true
                    applyMorphContentLayerAlpha()
                    previousPhase = model.phase
                    return
                }
            }
            layoutPillForCurrentPhase(placement, animate, kind, fromPhase)
        }
        applyStatusClockAlpha(model.phase, animate)
        previousPhase = model.phase
    }

    private fun applyStatusClockTheme() {
        val night =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val color = if (night) STATUS_CLOCK_COLOR_DARK_THEME else STATUS_CLOCK_COLOR_LIGHT_THEME
        binding.cameraPillStatusClock.setTextColor(color)
    }

    private fun applyStatusClockAlpha(phase: CameraPillController.Phase, animate: Boolean) {
        val clock = binding.cameraPillStatusClock
        val target = if (phase == CameraPillController.Phase.REST) 1f else 0f
        clock.animate().cancel()
        if (!animate || systemAnimatorScale() == 0f) {
            clock.alpha = target
            return
        }
        val duration = if (target == 0f) CLOCK_FADE_OUT_MS else CLOCK_FADE_IN_MS
        clock.animate().alpha(target).setDuration(duration).start()
    }

    private fun layoutStatusClock(placement: CameraCutoutPlacement?) {
        val clock = binding.cameraPillStatusClock
        if (placement == null || width <= 0 || height <= 0) {
            clock.isVisible = false
            return
        }
        clock.isVisible = true
        val marginStart = STATUS_CLOCK_MARGIN_START_DP.dp
        val widthSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        clock.measure(widthSpec, heightSpec)
        val clockH = clock.measuredHeight.coerceAtLeast(1)
        val clockW = clock.measuredWidth.coerceAtLeast(1)
        val cy = placement.centerYInOverlay
        val top = (cy - clockH / 2f).roundToInt().coerceIn(0, (height - clockH).coerceAtLeast(0))
        val left = marginStart
        clock.layout(left, top, left + clockW, top + clockH)
    }

    private fun islandShrinks(
        fromPhase: CameraPillController.Phase,
        model: CameraPillController.UiModel,
    ): Boolean {
        val placement = latestPlacement ?: return false
        val from = committedHostRect ?: return false
        val to = islandFrameForPhase(placement, model.phase, model).toHostRect()
        return to.width < from.width
    }

    private fun applyPhaseContent(model: CameraPillController.UiModel) {
        hideAllSurfaceChildren()
        binding.cameraPillSurface.isVisible = false
        binding.cameraPillSurface.setBackgroundColor(Color.TRANSPARENT)
        binding.cameraPillCard.isVisible = false
        binding.cameraPillRing.isVisible = false
        binding.cameraPillIslandInk.isVisible = false
        binding.cameraPillIslandColumn.isVisible = false

        when (model.phase) {
            CameraPillController.Phase.REST -> {
                val visible = latestPlacement?.showRing == true
                binding.cameraPillTouch.isVisible = visible
                binding.cameraPillRing.isVisible = visible
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_rest_cd)
            }
            CameraPillController.Phase.INCOMING_HOLD -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillIncomingCompact.isVisible = true
                binding.cameraPillInitials.text = model.initials
                binding.cameraPillFirstName.text = model.firstName
                binding.cameraPillDot.isVisible = false
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
            }
            CameraPillController.Phase.INCOMING_EXPAND -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillCard.isVisible = true
                binding.cameraPillSurface.isVisible = false
                val title = expandContactTitle(model)
                binding.cameraPillCardName.isVisible = title.isNotBlank()
                binding.cameraPillCardName.text = title
                binding.cameraPillCardAvatarInitials.text = model.initials
                binding.cameraPillPreview.text = model.preview
                binding.cameraPillReply.isVisible = false
                applyContentSlotLayout(model.phase)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_incoming_cd, model.firstName)
            }
            CameraPillController.Phase.OTP -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillOtpRow.isVisible = true
                binding.cameraPillOtpCode.text = model.otpCode
                binding.cameraPillOtpTapHint.isVisible = true
                binding.cameraPillCopyIcon.isVisible = false
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_otp_cd, model.otpCode)
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillOtpCopiedRow.isVisible = true
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_copied_cd)
            }
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sending_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_sending_cd)
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_sent_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_sent_cd)
            }
            CameraPillController.Phase.SEND_FAILED -> {
                binding.cameraPillTouch.isVisible = true
                showSurfaceContent()
                binding.cameraPillStatusRow.isVisible = true
                binding.cameraPillStatusLabel.text =
                    context.getString(R.string.camera_pill_send_failed_label)
                binding.cameraPillTouch.contentDescription =
                    context.getString(R.string.camera_pill_send_failed_cd)
            }
            CameraPillController.Phase.EXPANDED_CARD -> {
                binding.cameraPillTouch.isVisible = true
                binding.cameraPillCard.isVisible = true
                binding.cameraPillSurface.isVisible = false
                val title = expandContactTitle(model)
                val showName = title.isNotBlank()
                binding.cameraPillCardName.isVisible = showName
                binding.cameraPillCardName.text = title
                binding.cameraPillCardAvatarInitials.text = model.initials
                binding.cameraPillPreview.text = model.preview
                binding.cameraPillReply.isVisible = true
                binding.cameraPillReply.text = model.replyLabel
                applyContentSlotLayout(model.phase)
            }
        }
        if (CameraPillIslandGeometry.isCompactPhase(model.phase)) {
            syncCompactChrome(model)
        } else if (model.phase != CameraPillController.Phase.REST) {
            applyPhaseIconVisibility(model)
        }
        applyIslandTheme(model)
    }

    private fun applyIslandTheme(model: CameraPillController.UiModel) {
        val colors = islandColors ?: return
        val fonts = islandFonts ?: return
        CameraPillIslandTheme.apply(binding, colors, fonts, model.threadId)
    }

    private fun applyPhaseIconVisibility(model: CameraPillController.UiModel) {
        binding.cameraPillSendingIcon.isVisible = false
        binding.cameraPillSentCheck.isVisible = false
        binding.cameraPillSendFailedIcon.isVisible = false
        when (model.phase) {
            CameraPillController.Phase.SENDING -> {
                binding.cameraPillSendingIcon.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.qd_notif_send),
                )
                binding.cameraPillSendingIcon.isVisible = true
            }
            CameraPillController.Phase.SENT -> {
                binding.cameraPillSentCheck.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.qd_check),
                )
                binding.cameraPillSentCheck.isVisible = true
            }
            CameraPillController.Phase.SEND_FAILED -> {
                binding.cameraPillSendFailedIcon.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.qd_notif_failed),
                )
                binding.cameraPillSendFailedIcon.isVisible = true
            }
            CameraPillController.Phase.OTP_COPIED -> {
                binding.cameraPillOtpCopiedIcon.setImageDrawable(
                    AppCompatResources.getDrawable(context, R.drawable.qd_check),
                )
            }
            else -> Unit
        }
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val OPEN_MORPH_MS = 350L
        private const val CLOSE_MORPH_MS = 280L
        private const val PHASE_MORPH_MS = 300L
        private const val OPEN_CONTENT_FADE_DELAY_MS = 120L
        private const val SIDE_MARGIN_DP = 12
        private const val COMPACT_LOBE_OUTER_PAD_DP = 14
        private const val COMPACT_LOBE_HOLE_GAP_DP = 8
        private const val COMPACT_AVATAR_DP = 20
        const val COMPACT_DEFAULT_MAX_WIDTH_PX = 460
        private const val INCOMING_EXPAND_MAX_WIDTH_DP = 320
        val INK_COLOR_LIGHT: Int = CameraPillIslandGeometry.INK_COLOR_LIGHT
        val PAPER_COLOR_LIGHT: Int = Color.parseColor("#FFF7F6F2")
        const val HOLE_CLEARANCE_DP = CameraPillIslandGeometry.HOLE_SIDE_CLEARANCE_DP
        private const val STATUS_CLOCK_MARGIN_START_DP = 19
        private const val STATUS_CLOCK_COLOR_DARK_THEME = 0xE6FFFFFF.toInt()
        private const val STATUS_CLOCK_COLOR_LIGHT_THEME = 0xD9000000.toInt()
        private const val CLOCK_FADE_OUT_MS = 140L
        private const val CLOCK_FADE_IN_MS = 165L
    }
}