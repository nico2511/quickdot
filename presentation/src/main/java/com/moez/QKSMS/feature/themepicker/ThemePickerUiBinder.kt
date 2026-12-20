package dev.octoshrimpy.quik.feature.themepicker

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat
import androidx.gridlayout.widget.GridLayout
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.databinding.AccentSwatchBinding
import dev.octoshrimpy.quik.databinding.ThemePickerControllerBinding
import dev.octoshrimpy.quik.feature.compose.AsymmetricBubbleStyle
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.accentContrastTooLow
import dev.octoshrimpy.quik.util.formatAccentHex
import dev.octoshrimpy.quik.util.parseAccentHex
import dev.octoshrimpy.quik.util.textColorOnAccent
import kotlin.math.roundToInt

/** Shared preview + swatch rendering for [ThemePickerController] and UI screenshots. */
object ThemePickerUiBinder {

    const val SWATCH_COLUMNS = 4

    fun populateSwatches(
        context: Context,
        grid: GridLayout,
        colors: Colors,
        showLocks: Boolean,
        onPresetSelected: (Int) -> Unit,
        onLockedClick: (Int) -> Unit,
    ) {
        grid.removeAllViews()
        val inflater = LayoutInflater.from(context)
        colors.accents.forEachIndexed { index, accent ->
            val swatch = AccentSwatchBinding.inflate(inflater, grid, false)
            swatch.root.tag = accent.color
            swatch.label.text = context.getString(accent.nameRes)
            fitAccentLabel(swatch.label)
            swatch.swatch.setTint(colors.displayAccent(accent.color))
            swatch.lock.visibility = if (showLocks && accent.color != Preferences.DEFAULT_THEME_COLOR) {
                View.VISIBLE
            } else {
                View.GONE
            }
            swatch.root.setOnClickListener {
                if (showLocks && accent.color != Preferences.DEFAULT_THEME_COLOR) {
                    onLockedClick(accent.color)
                } else {
                    onPresetSelected(accent.color)
                }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(index % SWATCH_COLUMNS, 1f)
                rowSpec = GridLayout.spec(index / SWATCH_COLUMNS)
            }
            grid.addView(swatch.root, params)
        }
    }

    fun applyTheme(
        binding: ThemePickerControllerBinding,
        colors: Colors,
        color: Int,
        hexBinding: HexBinding,
    ) {
        val ctx = binding.root.context
        val night = colors.accentNight()
        val snapped = colors.snapAccent(color)
        val paint = colors.displayAccent(snapped)
        val density = ctx.resources.displayMetrics.density
        val avatarBorderPx = AsymmetricBubbleStyle.avatarAccentBorderPx(density)

        binding.previewSend.setBackgroundTint(paint)
        binding.previewSend.setTint(textColorOnAccent(paint))

        val avatarBg = ctx.getColorCompat(
            if (night) R.color.speakerInk0 else R.color.avatarNeutralLight,
        )
        binding.previewAvatar.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(avatarBg)
            setStroke(avatarBorderPx, paint)
        }

        AsymmetricBubbleStyle.apply(
            binding.previewIncoming,
            ctx,
            isOutgoing = false,
            segment = AsymmetricBubbleStyle.Segment.ONLY,
            night = night,
            customOutgoingFill = null,
            threadAccent = paint,
        )

        val outgoingFill = AsymmetricBubbleStyle.defaultOutgoingFill(ctx, night)
        AsymmetricBubbleStyle.apply(
            binding.previewOutgoing,
            ctx,
            isOutgoing = true,
            segment = AsymmetricBubbleStyle.Segment.ONLY,
            night = night,
            customOutgoingFill = outgoingFill,
            threadAccent = null,
        )
        val outgoingInk = if (night) {
            ctx.getColorCompat(R.color.bubbleOutgoingText)
        } else {
            ContextCompat.getColor(ctx, R.color.white)
        }
        binding.previewOutgoing.setTextColor(outgoingInk)

        val preset = colors.isPresetAccent(snapped)
        for (index in 0 until binding.swatches.childCount) {
            val child = binding.swatches.getChildAt(index)
            val childColor = child.tag as Int
            val selected = preset && childColor == snapped
            val frame = child.findViewById<View>(R.id.swatchFrame)
            val label = child.findViewById<TextView>(R.id.label)
            val swatchPaint = colors.displayAccent(childColor)
            frame.elevation = if (selected) 3f else 0f
            if (selected) {
                val borderPx = (1.5f * density).roundToInt().coerceAtLeast(1)
                frame.background = GradientDrawable().apply {
                    cornerRadius = 4f * density
                    setStroke(borderPx, swatchPaint)
                    setColor(ctx.resolveThemeColor(android.R.attr.colorBackground))
                }
            } else {
                frame.elevation = 0f
                frame.setBackgroundResource(R.drawable.square_outline)
            }
            child.findViewById<ImageView>(R.id.swatch).setTint(swatchPaint)
            label.setTextColor(
                ctx.resolveThemeColor(
                    if (selected) android.R.attr.textColorPrimary else android.R.attr.textColorSecondary,
                ),
            )
        }

        val lowContrast = accentContrastTooLow(paint, colors.themeSurfaceColor())
        hexBinding.suppress = true
        binding.hexPicker.hsvPicker.setColor(paint)
        if (preset) {
            setHexField(binding, colors, null, selected = false)
            setHexPreview(binding, colors, snapped, lowContrast)
        } else {
            setHexField(binding, colors, formatAccentHex(snapped), selected = true)
            setHexPreview(binding, colors, snapped, lowContrast)
        }
        hexBinding.suppress = false
    }

    fun setHexField(binding: ThemePickerControllerBinding, colors: Colors, hexBody: String?, selected: Boolean) {
        binding.hexPicker.hexInput.setText(hexBody ?: "")
        if (selected) {
            val parsed = hexBody?.let { parseAccentHex(it) } ?: return
            binding.hexPicker.hexPreviewFrame.setBackgroundTint(colors.displayAccent(parsed))
        } else {
            binding.hexPicker.hexPreviewFrame.backgroundTintList = null
            binding.hexPicker.hexPreviewFrame.setBackgroundResource(R.drawable.square_outline)
        }
    }

    fun setHexPreview(
        binding: ThemePickerControllerBinding,
        colors: Colors,
        color: Int,
        showContrastWarning: Boolean,
    ) {
        val paint = colors.displayAccent(color)
        binding.hexPicker.hexPreview.setBackgroundTint(paint)
        binding.hexPicker.hexContrastWarning.visibility =
            if (showContrastWarning) View.VISIBLE else View.GONE
    }

    fun setAccentLocks(binding: ThemePickerControllerBinding, showLocks: Boolean) {
        for (index in 0 until binding.swatches.childCount) {
            val child = binding.swatches.getChildAt(index)
            val swatchColor = child.tag as Int
            val lock = child.findViewById<ImageView>(R.id.lock)
            lock.visibility = if (showLocks && swatchColor != Preferences.DEFAULT_THEME_COLOR) {
                View.VISIBLE
            } else {
                View.GONE
            }
        }
        binding.hexPicker.hexLock.visibility = if (showLocks) View.VISIBLE else View.GONE
        binding.hexPicker.hexInput.isEnabled = !showLocks
        binding.hexPicker.hexInput.alpha = if (showLocks) 0.5f else 1f
        binding.hexPicker.hsvPicker.isEnabled = !showLocks
        binding.hexPicker.hsvPicker.alpha = if (showLocks) 0.45f else 1f
    }

    private fun fitAccentLabel(label: TextView) {
        val maxSp = (label.textSize / label.resources.displayMetrics.scaledDensity)
            .roundToInt()
            .coerceAtLeast(8)
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            label,
            8,
            maxSp,
            1,
            TypedValue.COMPLEX_UNIT_SP,
        )
    }

    class HexBinding(var suppress: Boolean = false)
}