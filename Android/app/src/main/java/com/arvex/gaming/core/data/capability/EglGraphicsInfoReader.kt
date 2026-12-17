package com.arvex.gaming.core.data.capability

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Result of an EGL graphics-info read. Each field is independently available or unavailable.
 */
data class EglGraphicsResult(
    val gpuVendor: MetricReading<String>,
    val gpuRenderer: MetricReading<String>,
    val openGlEsVersion: MetricReading<String>,
)

/**
 * Reads GPU vendor/renderer/OpenGL ES version through an offscreen EGL context.
 *
 * All EGL work happens on a background dispatcher. The application's existing rendering context is
 * not touched. Resources are cleaned up in all success and failure paths. Failures become
 * unavailable readings; this method never throws for EGL problems.
 */
open class EglGraphicsInfoReader {

    open suspend fun read(): EglGraphicsResult = withContext(Dispatchers.Default) {
        readSync()
    }

    private suspend fun readSync(): EglGraphicsResult {
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var context: EGLContext = EGL14.EGL_NO_CONTEXT
        var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        return try {
            coroutineContext.ensureActive()
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) {
                return unavailableAll()
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return unavailableAll()
            }
            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) {
                return unavailableAll()
            }
            val config = configs[0] ?: return unavailableAll()
            val contextAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE,
            )
            coroutineContext.ensureActive()
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
            if (context == EGL14.EGL_NO_CONTEXT) {
                return unavailableAll()
            }
            val surfaceAttribs = intArrayOf(
                EGL14.EGL_WIDTH, 1,
                EGL14.EGL_HEIGHT, 1,
                EGL14.EGL_NONE,
            )
            coroutineContext.ensureActive()
            surface = EGL14.eglCreatePbufferSurface(display, config, surfaceAttribs, 0)
            if (surface == EGL14.EGL_NO_SURFACE) {
                return unavailableAll()
            }
            if (!EGL14.eglMakeCurrent(display, surface, surface, context)) {
                return unavailableAll()
            }

            val vendor = GLES20.glGetString(GLES20.GL_VENDOR)
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER)
            val versionStr = GLES20.glGetString(GLES20.GL_VERSION)

            EglGraphicsResult(
                gpuVendor = stringOrUnavailable(vendor),
                gpuRenderer = stringOrUnavailable(renderer),
                openGlEsVersion = stringOrUnavailable(versionStr),
            )
        } catch (error: RuntimeException) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            unavailableAll()
        } finally {
            try {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            } catch (_: RuntimeException) {
                // ignore cleanup errors
            }
            if (surface != EGL14.EGL_NO_SURFACE) {
                try { EGL14.eglDestroySurface(display, surface) } catch (_: RuntimeException) { }
            }
            if (context != EGL14.EGL_NO_CONTEXT) {
                try { EGL14.eglDestroyContext(display, context) } catch (_: RuntimeException) { }
            }
            if (display != EGL14.EGL_NO_DISPLAY) {
                try { EGL14.eglTerminate(display) } catch (_: RuntimeException) { }
            }
        }
    }

    private fun stringOrUnavailable(value: String?): MetricReading<String> =
        if (value.isNullOrBlank()) {
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        } else {
            MetricReading.Available(value)
        }

    private fun unavailableAll(): EglGraphicsResult = EglGraphicsResult(
        gpuVendor = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
        gpuRenderer = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
        openGlEsVersion = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
    )
}