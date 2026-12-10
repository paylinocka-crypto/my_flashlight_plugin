package com.example.my_flashlight_plugin

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class MyFlashlightPlugin : FlutterPlugin, ActivityAware, MethodChannel.MethodCallHandler {
    private var channel: MethodChannel? = null
    private var worker: Worker? = null
    private var activity: Activity? = null

    private data class Worker(
        val thread: HandlerThread,
        val handler: Handler,
        val controller: TorchController,
    )

    private val lifecycle = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(host: Activity) {
            if (host === activity) foreground(true)
        }

        override fun onActivityPaused(host: Activity) {
            if (host === activity) foreground(false)
        }

        override fun onActivityCreated(host: Activity, state: Bundle?) = Unit
        override fun onActivityStarted(host: Activity) = Unit
        override fun onActivityStopped(host: Activity) = Unit
        override fun onActivitySaveInstanceState(host: Activity, state: Bundle) = Unit
        override fun onActivityDestroyed(host: Activity) = Unit
    }

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        val thread = HandlerThread("SmartFitTorch").apply { start() }
        val handler = Handler(thread.looper)
        val controller = TorchController(
            CameraTorchPort(binding.applicationContext, handler),
            schedule = { handler.postDelayed(it, 2500) },
            cancel = handler::removeCallbacks,
        )
        worker = Worker(thread, handler, controller)
        channel = MethodChannel(binding.binaryMessenger, "ua.smartfit/flashlight").also {
            it.setMethodCallHandler(this)
        }
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        if (call.method != "toggle") return result.notImplemented()
        val handle = worker
        if (handle == null || !handle.handler.post {
                handle.controller.toggle { result.success(it) }
            }) {
            result.success("unavailable")
        }
    }

    override fun onAttachedToActivity(binding: ActivityPluginBinding) {
        activity = binding.activity
        binding.activity.application.registerActivityLifecycleCallbacks(lifecycle)
        foreground(true)
    }

    override fun onDetachedFromActivity() {
        activity?.application?.unregisterActivityLifecycleCallbacks(lifecycle)
        activity = null
        foreground(false)
    }

    override fun onDetachedFromActivityForConfigChanges() = onDetachedFromActivity()

    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) =
        onAttachedToActivity(binding)

    private fun foreground(value: Boolean) {
        worker?.let { handle ->
            handle.handler.post { handle.controller.setForeground(value) }
        }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel?.setMethodCallHandler(null)
        channel = null
        onDetachedFromActivity()
        val handle = worker
        worker = null
        handle?.let {
            it.handler.post {
                it.controller.close()
                it.thread.quitSafely()
            }
        }
    }
}
