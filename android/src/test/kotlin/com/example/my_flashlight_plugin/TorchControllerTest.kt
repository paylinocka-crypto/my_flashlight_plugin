package com.example.my_flashlight_plugin

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TorchControllerTest {
    private val port = FakePort()
    private val replies = mutableListOf<String>()
    private val scheduled = mutableSetOf<Runnable>()
    private val controller = TorchController(
        port,
        schedule = { scheduled.add(it) },
        cancel = { scheduled.remove(it) },
    )

    @Test fun noFlashAndInactiveAreControlled() {
        controller.toggle(replies::add)
        port.hasFlash = false
        controller.setForeground(true)
        controller.toggle(replies::add)
        assertEquals(listOf("inactive", "no_flash"), replies)
        assertTrue(port.changes.isEmpty())
    }

    @Test fun waitsForActualStateAndRejectsAnOverlappingRequest() {
        controller.setForeground(true)
        controller.toggle(replies::add)
        controller.toggle(replies::add)
        assertEquals(listOf("busy"), replies)
        assertTrue(port.changes.isEmpty())

        port.emit(false)
        assertEquals(listOf(true), port.changes)
        assertEquals(listOf("busy"), replies)
        port.emit(true)
        controller.toggle(replies::add)
        port.emit(false)
        assertEquals(listOf("busy", "enabled", "disabled"), replies)
        assertEquals(listOf(true, false), port.changes)
        assertTrue(scheduled.isEmpty())
    }

    @Test fun backgroundReleasesOnlyAnOwnedTorchAndDoesNotRestoreIt() {
        controller.setForeground(true)
        controller.toggle(replies::add)
        port.emit(false)
        port.emit(true)
        controller.setForeground(false)
        controller.setForeground(true)
        assertEquals(listOf(true, false), port.changes)
        assertEquals(1, port.closes)
        assertEquals(listOf("enabled"), replies)
    }

    @Test fun anExternallyEnabledTorchIsNotTurnedOffOnPause() {
        controller.setForeground(true)
        controller.toggle(replies::add)
        // This request reaches its timeout before any initial camera callback.
        scheduled.single().run()
        controller.setForeground(true)
        controller.toggle(replies::add)
        port.emit(null)
        port.emit(true)
        controller.setForeground(false)
        assertTrue(port.changes.isEmpty())
        assertEquals(listOf("timeout", "camera_busy"), replies)
    }

    @Test fun aLateCallbackCannotCompleteAfterEngineClose() {
        controller.setForeground(true)
        controller.toggle(replies::add)
        port.emit(false)
        val oldCallback = port.callback!!
        controller.close()
        oldCallback(true)
        assertEquals(listOf(true, false), port.changes)
        assertEquals(listOf("inactive"), replies)
        assertTrue(scheduled.isEmpty())
    }

    @Test fun permissionFailureAndUnavailableStateAreDistinct() {
        controller.setForeground(true)
        controller.toggle(replies::add)
        port.fail = "permission_denied"
        port.emit(false)
        controller.toggle(replies::add)
        port.emit(null)
        assertEquals(listOf("permission_denied", "camera_busy"), replies)
    }

    @Test fun unconfirmedEnableIsReleasedOnTimeout() {
        controller.setForeground(true)
        controller.toggle(replies::add)
        port.emit(false)
        scheduled.single().run()
        assertEquals(listOf(true, false), port.changes)
        assertEquals(listOf("timeout"), replies)
        assertEquals(1, port.closes)
    }

    private class FakePort : TorchPort {
        var hasFlash = true
        var callback: ((Boolean?) -> Unit)? = null
        var fail: String? = null
        var closes = 0
        val changes = mutableListOf<Boolean>()

        override fun open(onMode: (Boolean?) -> Unit): Boolean {
            callback = onMode
            return hasFlash
        }

        override fun set(enabled: Boolean) {
            fail?.let { code ->
                fail = null
                throw TorchFailure(code)
            }
            changes.add(enabled)
        }

        override fun close() {
            closes++
            callback = null
        }

        fun emit(value: Boolean?) = callback?.invoke(value)
    }
}
