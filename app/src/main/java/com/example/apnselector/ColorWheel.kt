package com.example.apnselector
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.MotionEvent
import kotlin.math.*
class ColorWheel(context:Context,initial:Int):View(context) {
    private val hsv=FloatArray(3).also { Color.colorToHSV(initial,it) }
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    var changed:((Int,Boolean)->Unit)?=null
    var brightness:Float
        get()=hsv[2]
        set(v){ hsv[2]=v.coerceIn(0f,1f); invalidate() }
    fun color()=Color.HSVToColor(hsv)
    private fun radius()= (min(width,height)/2f-12f).coerceAtLeast(1f)
    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        val x=width/2f; val y=height/2f; val r=radius()
        val colors=IntArray(7){Color.HSVToColor(floatArrayOf((it%6)*60f,1f,brightness))}
        val sweep=SweepGradient(x,y,colors,null)
        val gray=Color.HSVToColor(floatArrayOf(0f,0f,brightness))
        val radial=RadialGradient(x,y,r,gray,gray and 0xffffff,Shader.TileMode.CLAMP)
        paint.shader=ComposeShader(sweep,radial,PorterDuff.Mode.SRC_OVER)
        paint.style=Paint.Style.FILL
        canvas.drawCircle(x,y,r,paint)
        paint.shader=null
        val angle=hsv[0]*PI/180
        val px=x+(cos(angle)*r*hsv[1]).toFloat(); val py=y+(sin(angle)*r*hsv[1]).toFloat()
        paint.style=Paint.Style.STROKE; paint.strokeWidth=5f; paint.color=Color.BLACK
        canvas.drawCircle(px,py,9f,paint)
        paint.strokeWidth=2f; paint.color=Color.WHITE; canvas.drawCircle(px,py,9f,paint)
    }
    override fun onTouchEvent(event:MotionEvent):Boolean {
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP -> {
                parent.requestDisallowInterceptTouchEvent(event.actionMasked!=MotionEvent.ACTION_UP)
                val x=event.x-width/2f; val y=event.y-height/2f
                hsv[0]=((atan2(y.toDouble(),x.toDouble())*180/PI+360)%360).toFloat()
                hsv[1]=(hypot(x,y)/radius()).coerceIn(0f,1f)
                invalidate(); changed?.invoke(color(),event.actionMasked==MotionEvent.ACTION_UP)
                if(event.actionMasked==MotionEvent.ACTION_UP) performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {parent.requestDisallowInterceptTouchEvent(false);return true}
        }
        return super.onTouchEvent(event)
    }
    override fun performClick():Boolean {super.performClick();return true}
}
