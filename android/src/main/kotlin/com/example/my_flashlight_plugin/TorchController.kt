package com.example.my_flashlight_plugin

internal interface TorchPort {
    fun open(onMode: (Boolean?) -> Unit): Boolean
    fun set(enabled: Boolean)
    fun close()
}

internal class TorchFailure(val code: String) : RuntimeException()

/** Called only on the torch handler, including callbacks and the timeout. */
internal class TorchController(
    private val port: TorchPort,
    private val schedule: (Runnable) -> Unit,
    private val cancel: (Runnable) -> Unit,
) {
    private var foreground = false
    private var opened = false
    private var observed = false
    private var mode: Boolean? = null
    private var owned = false
    private var pending: Request? = null
    private var generation = 0

    private class Request(val reply: (String) -> Unit) {
        var target: Boolean? = null
    }

    private val timeout = Runnable {
        if (pending?.target == true) releaseOwned()
        finish("timeout")
        closePort()
    }

    fun setForeground(value: Boolean) {
        foreground = value
        if (!value) {
            finish("inactive")
            releaseOwned()
            closePort()
        }
    }

    fun toggle(reply: (String) -> Unit) {
        if (!foreground) return reply("inactive")
        if (pending != null) return reply("busy")
        pending = Request(reply)
        schedule(timeout)
        try {
            if (!opened) {
                val token = ++generation
                opened = port.open { value ->
                    if (token == generation) update(value)
                }
                if (!opened) return finish("no_flash")
            }
            if (observed) applyToggle()
        } catch (failure: TorchFailure) {
            finish(failure.code)
        }
    }

    private fun update(value: Boolean?) {
        observed = true
        mode = value
        if (value != true) owned = false
        val request = pending ?: return
        when {
            value == null -> finish("camera_busy")
            request.target == null -> applyToggle()
            request.target == value -> finish(if (value) "enabled" else "disabled")
        }
    }

    private fun applyToggle() {
        val current = mode ?: return finish("camera_busy")
        val request = pending ?: return
        if (request.target != null) return
        val target = !current
        request.target = target
        try {
            port.set(target)
            owned = target
        } catch (failure: TorchFailure) {
            finish(failure.code)
        }
    }

    private fun finish(code: String) {
        val request = pending ?: return
        pending = null
        cancel(timeout)
        request.reply(code)
    }

    private fun releaseOwned() {
        if (!owned) return
        try {
            port.set(false)
            owned = false
        } catch (_: TorchFailure) {
            // The platform may already have removed torch access.
        }
    }

    private fun closePort() {
        generation++
        if (opened) port.close()
        opened = false
        observed = false
        mode = null
    }

    fun close() = setForeground(false)
}
