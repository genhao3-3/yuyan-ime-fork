package com.yuyan.imemodule.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

/**
 * 乌萨奇扒键盘装饰层：头固定在键盘右上角（候选栏右端），长臂爪子伸向当前按下的按键，
 * 松开回位。纯装饰：不消费触摸、不抢焦点，触摸全部透传给下层键盘/候选栏。
 */
@SuppressLint("ViewConstructor")
class UsagiOverlayView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    // 装饰角色：key -> (素材 drawable 名, 臂爪填充色)。素材不随仓库分发，
    // 缺失时只画臂爪不崩（公开线可选加载，同乌萨奇原逻辑）。
    private data class DecorChar(val drawableName: String, val armColor: Int)
    private val characters = mapOf(
        "usagi" to DecorChar("usagi_head", Color.rgb(255, 246, 220)),
        "blackcat" to DecorChar("decor_blackcat", Color.rgb(45, 45, 52)),
        "chiikawa" to DecorChar("decor_chiikawa", Color.rgb(255, 255, 255)),
        "hachiware" to DecorChar("decor_hachiware", Color.rgb(255, 255, 255)),
        "shiba" to DecorChar("decor_shiba", Color.rgb(250, 195, 130)),
        "hamster" to DecorChar("decor_hamster", Color.rgb(250, 205, 140)),
        "penguin" to DecorChar("decor_penguin", Color.rgb(72, 84, 100)),
        "panda" to DecorChar("decor_panda", Color.rgb(255, 255, 255)),
        "fox" to DecorChar("decor_fox", Color.rgb(245, 145, 65))
    )
    private val bitmapCache = mutableMapOf<String, Bitmap?>()
    private var headBitmap: Bitmap? = loadBitmap("usagi")

    private fun loadBitmap(key: String): Bitmap? {
        if (bitmapCache.containsKey(key)) return bitmapCache[key]
        val bmp = try {
            val name = characters[key]?.drawableName
            val id = if (name == null) 0 else resources.getIdentifier(name, "drawable", context.packageName)
            if (id == 0) null else BitmapFactory.decodeResource(resources, id)
        } catch (e: Exception) {
            null
        }
        bitmapCache[key] = bmp
        return bmp
    }

    /** 当前装饰角色 key，切换时换头图与臂爪颜色 */
    var character: String = "usagi"
        set(value) {
            val key = if (characters.containsKey(value)) value else "usagi"
            if (field == key && headBitmap != null) return
            field = key
            headBitmap = loadBitmap(key)
            val arm = characters[key]?.armColor ?: Color.rgb(255, 246, 220)
            armFillPaint.color = arm
            pawFillPaint.color = arm
            invalidate()
        }

    private val armOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.rgb(35, 32, 30)
    }
    private val armFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.rgb(255, 246, 220) // 奶油色，与乌萨奇一致
    }
    private val pawFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.rgb(255, 246, 220)
    }
    private val pawOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.rgb(35, 32, 30)
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // 爪子当前/目标位置（本 View 坐标系）；pressed=false 时目标为回位点
    private val pawCurrent = PointF(-1f, -1f)
    private var pawTarget: PointF? = null
    private var animStartTime = 0L
    private var animFrom = PointF()
    private var animTo = PointF()
    private var pressed = false

    /** 不透明度百分比 0-100，默认 100；自绘时整层 alpha */
    var opacityPercent: Int = 100
        set(value) {
            field = value.coerceIn(0, 100)
            invalidate()
        }

    init {
        isClickable = false
        isFocusable = false
        isFocusableInTouchMode = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        // 装饰层不参与无障碍与触摸
        setWillNotDraw(false)
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    override fun dispatchTouchEvent(event: MotionEvent?): Boolean = false

    /** 头部矩形：右上角，宽约 58dp，按素材比例高约 77dp，底边压住候选栏下缘/首行右键 */
    private fun headRect(): RectF {
        val w = dp(58f)
        val bmp = headBitmap
        val h = if (bmp != null && bmp.width > 0) w * bmp.height / bmp.width else dp(77f)
        val right = width - dp(2f)
        return RectF(right - w, 0f, right, h)
    }

    private fun shoulder(): PointF {
        val r = headRect()
        // 肩膀在头左下侧
        return PointF(r.left + r.width() * 0.18f, r.top + r.height() * 0.78f)
    }

    private fun restPaw(): PointF {
        val s = shoulder()
        return PointF(s.x - dp(14f), s.y + dp(16f))
    }

    /** 按键按下/滑动：爪子伸向 (x,y)（本 View 坐标） */
    fun pawTo(x: Float, y: Float) {
        if (width == 0 || height == 0) return
        // 同一按键的 MOVE 重复通知不重启动画，避免爪子永远追不上键心
        val t = pawTarget
        if (pressed && t != null && kotlin.math.abs(t.x - x) < 1f && kotlin.math.abs(t.y - y) < 1f) return
        if (pressed && t == null && kotlin.math.abs(pawCurrent.x - x) < 1f && kotlin.math.abs(pawCurrent.y - y) < 1f) return
        pressed = true
        startAnim(PointF(x, y))
    }

    /** 松开：爪子回位 */
    fun pawRelease() {
        if (!pressed && pawTarget == null) return
        pressed = false
        if (width == 0) return
        startAnim(restPaw())
    }

    private fun startAnim(to: PointF) {
        if (pawCurrent.x < 0) {
            val rest = restPaw()
            pawCurrent.set(rest)
        }
        animFrom = PointF(pawCurrent.x, pawCurrent.y)
        animTo = to
        pawTarget = to
        animStartTime = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return
        if (opacityPercent < 100) {
            val layer = canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), opacityPercent * 255 / 100)
            drawUsagi(canvas)
            canvas.restoreToCount(layer)
            return
        }
        drawUsagi(canvas)
    }

    private fun drawUsagi(canvas: Canvas) {
        val head = headRect()
        val shoulder = shoulder()
        if (pawCurrent.x < 0) pawCurrent.set(restPaw())

        // 动画推进：伸出快（110ms）、回位稍慢（180ms），ease-out
        val target = pawTarget
        if (target != null) {
            val duration = if (pressed) 60f else 160f
            val t = min(1f, (SystemClock.uptimeMillis() - animStartTime) / duration)
            val eased = 1f - (1f - t) * (1f - t)
            pawCurrent.set(
                animFrom.x + (animTo.x - animFrom.x) * eased,
                animFrom.y + (animTo.y - animFrom.y) * eased
            )
            if (t < 1f) postInvalidateOnAnimation() else {
                // 精确落到键心，不留动画残差
                pawCurrent.set(animTo.x, animTo.y)
                pawTarget = null
            }
        }

        val paw = pawCurrent
        val dist = hypot(paw.x - shoulder.x, paw.y - shoulder.y)
        // 手臂：二次贝塞尔，控制点取中点并向下垂一点，长臂有弧度
        if (dist > dp(6f)) {
            val midX = (shoulder.x + paw.x) / 2f
            val midY = (shoulder.y + paw.y) / 2f + min(dp(36f), dist * 0.18f)
            val path = Path().apply {
                moveTo(shoulder.x, shoulder.y)
                quadTo(midX, midY, paw.x, paw.y)
            }
            armOutlinePaint.strokeWidth = dp(13f)
            canvas.drawPath(path, armOutlinePaint)
            armFillPaint.strokeWidth = dp(9f)
            canvas.drawPath(path, armFillPaint)
        }

        // 头（盖住肩膀连接处）
        headBitmap?.let { canvas.drawBitmap(it, null, head, bitmapPaint) }

        // 爪子画在最上层：奶油圆爪 + 黑描边 + 两道趾线
        val r = dp(10f)
        canvas.drawCircle(paw.x, paw.y, r, pawFillPaint)
        pawOutlinePaint.strokeWidth = dp(2.2f)
        canvas.drawCircle(paw.x, paw.y, r, pawOutlinePaint)
        pawOutlinePaint.strokeWidth = dp(1.8f)
        canvas.drawLine(paw.x - r * 0.38f, paw.y - r * 0.55f, paw.x - r * 0.38f, paw.y - r * 0.05f, pawOutlinePaint)
        canvas.drawLine(paw.x + r * 0.38f, paw.y - r * 0.55f, paw.x + r * 0.38f, paw.y - r * 0.05f, pawOutlinePaint)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // 尺寸变化（旋转/单手模式）后爪子重置到回位点，避免停在旧坐标
        pawTarget = null
        pressed = false
        if (w > 0) pawCurrent.set(restPaw())
        invalidate()
    }
}
