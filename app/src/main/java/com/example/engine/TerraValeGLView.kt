package com.example.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Build
import android.view.Surface
import android.view.SurfaceHolder
import com.example.domain.TargetFpsMode

class TerraValeGLView(
    context: Context,
    val renderer: TerraValeRenderer,
) : GLSurfaceView(context) {

    private var currentFpsMode: TargetFpsMode = TargetFpsMode.UNLIMITED

    init {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun applyTargetFpsMode(mode: TargetFpsMode) {
        if (currentFpsMode == mode) return
        currentFpsMode = mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val surface = holder.surface
            if (surface != null && surface.isValid) {
                val hz = when (mode) {
                    TargetFpsMode.FPS_30 -> 30f
                    TargetFpsMode.FPS_60 -> 60f
                    TargetFpsMode.HIGH_REFRESH -> 120f
                    TargetFpsMode.UNLIMITED -> 0f
                }
                try {
                    surface.setFrameRate(hz, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
                } catch (_: Throwable) {}
            }
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
        super.surfaceChanged(holder, format, w, h)
        applyTargetFpsMode(currentFpsMode)
    }
}
