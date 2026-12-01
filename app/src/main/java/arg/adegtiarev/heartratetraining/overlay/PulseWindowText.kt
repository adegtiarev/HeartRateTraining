package arg.adegtiarev.heartratetraining.overlay

import android.content.Context
import android.content.res.Configuration
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.graphics.Region
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.ui.BatteryAlertPhase
import arg.adegtiarev.heartratetraining.ui.contrastingText
import arg.adegtiarev.heartratetraining.ui.opaqueRgb
import arg.adegtiarev.heartratetraining.ui.pulseDescription
import arg.adegtiarev.heartratetraining.ui.pulseNumber
import arg.adegtiarev.heartratetraining.workout.WorkoutReading
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

internal class PulseWindowText(context: Context) : TextView(context) {
    private var reading = WorkoutReading(null, null)
    private var batteryAlert = BatteryAlertPhase.Inactive
    // A display window can have the system locale even when the rider chose an app language.
    private val labels get() = context.applicationContext.resources
    var onWindowFailure: (() -> Unit)? = null
    private val manager = context.getSystemService(WindowManager::class.java)
    private val store = OverlayPlacementStore(context)
    var placement = store.read()
        private set
    val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        // The saved horizontal fraction is measured from the physical left edge in every locale.
        @Suppress("RtlHardcoded")
        gravity = Gravity.TOP or Gravity.LEFT
        if (Build.VERSION.SDK_INT >= 34) setCanPlayMoveAnimation(false)
        if (Build.VERSION.SDK_INT >= 30) {
            fitInsetsTypes = WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            setFitInsetsIgnoringVisibility(true)
        }
    }
    private val gestures = OverlayGestures(this)
    private val surface = GradientDrawable().apply { shape = GradientDrawable.OVAL }
    private val usable = Rect()
    private val lastBounds = Rect()
    private val margin get() = dp(8f)
    private val rimWidth get() = dp(2f * placement.scale).coerceAtLeast(1)
    private val horizontal get() = OverlayTravel(usable.width(), params.width, margin)
    private val vertical get() = OverlayTravel(usable.height(), params.height, margin)

    init {
        id = R.id.overlay_pulse
        gravity = Gravity.CENTER
        typeface = resources.getFont(R.font.ibm_plex_mono_bold)
        includeFontPadding = false
        setSingleLine()
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        background = surface
        refreshConfiguration()
    }

    fun showReading(next: WorkoutReading) {
        if (next == reading) return
        reading = next
        render()
    }

    fun setWindowKeepScreenOn(enabled: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        val flags = if (enabled) params.flags or flag else params.flags and flag.inv()
        if (params.flags == flags) return
        params.flags = flags
        updateWindowLayout()
    }

    fun showBatteryAlert(next: BatteryAlertPhase) {
        if (next == batteryAlert) return
        val warningChanged = batteryAlert == BatteryAlertPhase.Inactive || next == BatteryAlertPhase.Inactive
        batteryAlert = next
        updateColors()
        if (warningChanged) updateDescription()
    }

    fun refreshConfiguration() {
        readUsableSize()
        params.title = context.applicationContext.getString(R.string.overlay_title)
        render()
    }

    private fun render() {
        text = labels.pulseNumber(reading.bpm)
        updateDescription()
        sizeToContent()
        place()
    }

    private fun updateColors() {
        val base = opaqueRgb(reading.zone?.rgb ?: 0)
        val color = when {
            batteryAlert != BatteryAlertPhase.Flash -> base
            base == Color.White -> Color.Black
            else -> Color.White
        }
        val ink = contrastingText(color)
        surface.setColor(color.toArgb())
        surface.setStroke(rimWidth, ink.copy(alpha = .25f).toArgb())
        setTextColor(ink.toArgb())
    }

    private fun updateDescription() {
        val pulse = labels.pulseDescription(reading.bpm, reading.zone)
        contentDescription = if (batteryAlert == BatteryAlertPhase.Inactive) pulse
            else labels.getString(R.string.overlay_low_battery, pulse)
    }

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    @Suppress("DEPRECATION")
    private fun readUsableSize() {
        if (Build.VERSION.SDK_INT >= 30) {
            val metrics = manager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val bounds = metrics.bounds
            usable.set(bounds.left + insets.left, bounds.top + insets.top,
                bounds.right - insets.right, bounds.bottom - insets.bottom)
        } else {
            usable.setEmpty()
            if (isAttachedToWindow) getWindowVisibleDisplayFrame(usable)
            if (usable.isEmpty) {
                val size = Point()
                manager.defaultDisplay.getSize(size)
                usable.set(0, 0, size.x, size.y)
            }
        }
    }

    private fun sizeToContent() {
        val scale = placement.scale
        val maxDiameter = (minOf(usable.width(), usable.height()) - 2 * margin).coerceAtLeast(1)
        val base = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 30f, resources.displayMetrics) * scale
        setTextSize(TypedValue.COMPLEX_UNIT_PX, base)
        // Size the dial for three digits so changing readings never moves its center or edges.
        val threeDigits = ceil(paint.measureText("888")).toInt()
        val diameter = maxOf(dp(48f), threeDigits + 2 * dp(16f * scale)).coerceAtMost(maxDiameter)
        params.width = diameter
        params.height = diameter

        // A centered text rectangle fits inside the rim when its diagonal fits the inner diameter.
        val diagonal = hypot(paint.measureText(text.toString()), paint.descent() - paint.ascent())
        val innerDiameter = (diameter - 2 * rimWidth).coerceAtLeast(1)
        if (diagonal > innerDiameter) setTextSize(TypedValue.COMPLEX_UNIT_PX, base * innerDiameter / diagonal)
        updateColors()
    }

    fun resize(scale: Float) {
        if (placement.scale == scale) return
        placement = placement.copy(scale = scale)
        sizeToContent()
    }

    fun moveOnScreen(left: Float, top: Float) {
        placement = placement.copy(horizontal = horizontal.fraction(left - usable.left, placement.horizontal),
            vertical = vertical.fraction(top - usable.top, placement.vertical))
        place()
    }

    fun requestedBoundsOnScreen(bounds: Rect) {
        bounds.set(lastBounds)
        bounds.offset(usable.left, usable.top)
    }

    private fun place() {
        params.x = horizontal.offset(placement.horizontal)
        params.y = vertical.offset(placement.vertical)
        val right = params.x + params.width
        val bottom = params.y + params.height
        if (lastBounds.left == params.x && lastBounds.top == params.y && lastBounds.right == right && lastBounds.bottom == bottom) return
        lastBounds.set(params.x, params.y, right, bottom)
        updateWindowLayout()
    }

    private fun updateWindowLayout() {
        // WindowManager assigns the root's parent before the first frame attaches it.
        if (parent == null) return
        try {
            manager.updateViewLayout(this, params)
        } catch (_: RuntimeException) {
            onWindowFailure?.invoke()
        }
    }

    fun savePlacement() = store.save(placement)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gestures.onTouch(event)) performClick()
        return true
    }
    override fun performClick() = super.performClick()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (Build.VERSION.SDK_INT >= 33) {
            val circle = Path().apply { addOval(0f, 0f, w.toFloat(), h.toFloat(), Path.Direction.CW) }
            val region = Region().apply { setPath(circle, Region(0, 0, w, h)) }
            rootSurfaceControl?.setTouchableRegion(region)
        }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        // On API 29 the visible display frame becomes available only after attachment.
        post {
            if (isAttachedToWindow) {
                val oldBounds = Rect(usable)
                readUsableSize()
                if (oldBounds != usable) {
                    sizeToContent()
                    place()
                }
            }
        }
        return super.onApplyWindowInsets(insets)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshConfiguration()
    }

    override fun onDetachedFromWindow() {
        gestures.finish()
        super.onDetachedFromWindow()
    }
}
