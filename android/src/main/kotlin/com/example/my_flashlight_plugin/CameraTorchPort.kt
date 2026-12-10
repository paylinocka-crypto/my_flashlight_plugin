package com.example.my_flashlight_plugin

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler

internal class CameraTorchPort(
    private val context: Context,
    private val handler: Handler,
) : TorchPort {
    private val manager by lazy { context.getSystemService(CameraManager::class.java) }
    private var camera: String? = null
    private var callback: CameraManager.TorchCallback? = null

    override fun open(onMode: (Boolean?) -> Unit): Boolean = cameraOperation {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return@cameraOperation false
        }
        val cameras = manager ?: throw TorchFailure("unavailable")
        val id = cameras.cameraIdList.firstOrNull {
            cameras.getCameraCharacteristics(it)[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true
        } ?: return@cameraOperation false
        val listener = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == id) onMode(enabled)
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == id) onMode(null)
            }
        }
        cameras.registerTorchCallback(listener, handler)
        camera = id
        callback = listener
        true
    }

    override fun set(enabled: Boolean) = cameraOperation {
        val id = camera ?: throw TorchFailure("unavailable")
        val cameras = manager ?: throw TorchFailure("unavailable")
        cameras.setTorchMode(id, enabled)
    }

    override fun close() {
        val listener = callback
        callback = null
        camera = null
        if (listener != null) {
            try {
                manager?.unregisterTorchCallback(listener)
            } catch (_: RuntimeException) {
                // The service can disappear during engine shutdown.
            }
        }
    }
}

private inline fun <T> cameraOperation(action: () -> T): T = try {
    action()
} catch (error: CameraAccessException) {
    throw TorchFailure(
        when (error.reason) {
            CameraAccessException.CAMERA_IN_USE,
            CameraAccessException.MAX_CAMERAS_IN_USE -> "camera_busy"
            CameraAccessException.CAMERA_DISABLED -> "permission_denied"
            else -> "unavailable"
        },
    )
} catch (_: SecurityException) {
    throw TorchFailure("permission_denied")
} catch (_: IllegalArgumentException) {
    throw TorchFailure("unavailable")
} catch (_: IllegalStateException) {
    throw TorchFailure("unavailable")
}
