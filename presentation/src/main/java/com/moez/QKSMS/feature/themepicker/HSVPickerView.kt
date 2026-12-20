package dev.octoshrimpy.quik.feature.themepicker

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.doOnLayout
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.within
import dev.octoshrimpy.quik.databinding.HsvPickerViewBinding
import io.reactivex.subjects.BehaviorSubject
import io.reactivex.subjects.Subject

class HSVPickerView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

    val selectedColor: Subject<Int> = BehaviorSubject.create()

    private var suppressEmit = false

    private val hues = arrayOf(0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000)
            .map { it.toInt() }.toIntArray()

    private var hue = 0f
        set(value) {
            field = value
            binding.saturation.hue = value
        }

    private val binding: HsvPickerViewBinding

    init {
        binding = HsvPickerViewBinding.inflate(LayoutInflater.from(context), this)
        clipChildren = true
        clipToPadding = true

        binding.saturation.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> disallowParentIntercept(true)
                MotionEvent.ACTION_MOVE -> {
                    val panel = view as SaturationValuePanel
                    val x = event.x.within(0f, panel.width.toFloat())
                    val y = event.y.within(0f, panel.height.toFloat())
                    placeSwatchOnPanel(x, y)
                    updateSelectedColor(
                        hue,
                        x / panel.width,
                        1f - y / panel.height,
                    )
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> disallowParentIntercept(false)
                else -> return@setOnTouchListener false
            }
            true
        }

        binding.hueGroup.setOnTouchListener { _, event ->
            val track = binding.hueTrack
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> disallowParentIntercept(true)
                MotionEvent.ACTION_MOVE -> {
                    val x = (event.x - track.left).within(0f, track.width.toFloat())
                    binding.hueThumb.x = track.x + x - binding.hueThumb.width / 2f
                    hue = x / track.width * 360f
                    updateSelectedColorFromSwatch()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> disallowParentIntercept(false)
                else -> return@setOnTouchListener false
            }
            true
        }

        binding.hueTrack.clipToOutline = true
        binding.hueTrack.setImageDrawable(
            GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, hues).apply {
                cornerRadius = 6f * resources.displayMetrics.density
            },
        )
    }

    private fun disallowParentIntercept(disallow: Boolean) {
        var parent = parent
        while (parent != null) {
            parent.requestDisallowInterceptTouchEvent(disallow)
            parent = parent.parent
        }
    }

    private fun placeSwatchOnPanel(x: Float, y: Float) {
        val panel = binding.saturation
        binding.swatch.x = panel.x + x - binding.swatch.width / 2f
        binding.swatch.y = panel.y + y - binding.swatch.height / 2f
    }

    private fun panelFractionsFromSwatch(): FloatArray {
        val panel = binding.saturation
        val cx = binding.swatch.x + binding.swatch.width / 2f - panel.x
        val cy = binding.swatch.y + binding.swatch.height / 2f - panel.y
        val sat = (cx / panel.width).within(0f, 1f)
        val value = 1f - (cy / panel.height).within(0f, 1f)
        return floatArrayOf(sat, value)
    }

    private fun updateSelectedColorFromSwatch() {
        val (sat, value) = panelFractionsFromSwatch()
        updateSelectedColor(hue, sat, value)
    }

    private fun updateSelectedColor(h: Float, sat: Float, value: Float) {
        val color = Color.HSVToColor(floatArrayOf(h, sat, value))
        binding.swatch.setTint(color)
        if (!suppressEmit) {
            selectedColor.onNext(color)
        }
    }

    fun setColor(color: Int) {
        val hsv = FloatArray(3).apply { Color.colorToHSV(color, this) }

        binding.saturation.doOnLayout {
            suppressEmit = true
            hue = hsv[0]

            val track = binding.hueTrack
            if (track.width > 0) {
                val thumbX = hsv[0] / 360f * track.width
                binding.hueThumb.x = track.x + thumbX - binding.hueThumb.width / 2f
            }

            val panel = binding.saturation
            if (panel.width > 0 && panel.height > 0) {
                val px = hsv[1] * panel.width
                val py = (1f - hsv[2]) * panel.height
                placeSwatchOnPanel(px, py)
            }

            updateSelectedColor(hsv[0], hsv[1], hsv[2])
            suppressEmit = false
        }
    }
}