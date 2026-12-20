package com.example

import com.example.data.TriggerSource
import com.example.service.GestureScheduler
import com.example.service.VolumeKeyEvent
import com.example.service.VolumeTriggerConfig
import com.example.service.VolumeTriggerStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VolumeTriggerStateMachineTest {

    private class FakeScheduler : GestureScheduler {
        private data class ScheduledTask(val executeAt: Long, val action: () -> Unit)

        var nowMs: Long = 0L
        private val tasks = mutableListOf<ScheduledTask>()

        override fun schedule(delayMs: Long, action: () -> Unit): Any {
            val task = ScheduledTask(nowMs + delayMs, action)
            tasks.add(task)
            return task
        }

        override fun cancel(token: Any) {
            tasks.remove(token)
        }

        fun advanceBy(ms: Long) {
            val target = nowMs + ms
            while (true) {
                val next = tasks.filter { it.executeAt <= target }.minByOrNull { it.executeAt }
                    ?: break
                tasks.remove(next)
                nowMs = next.executeAt
                next.action()
            }
            nowMs = target
        }
    }

    private lateinit var scheduler: FakeScheduler
    private lateinit var lockEvents: MutableList<TriggerSource>
    private lateinit var powerMenuEvents: MutableList<TriggerSource>
    private var volDownCount = 0
    private var volUpCount = 0
    private lateinit var machine: VolumeTriggerStateMachine

    private val defaultConfig = VolumeTriggerConfig(
        doublePressEnabled = true,
        doublePressTimeoutMs = 350,
        longPressEnabled = true,
        longPressDurationMs = 650,
        volumeComboEnabled = false,
    )

    @Before
    fun setUp() {
        scheduler = FakeScheduler()
        lockEvents = mutableListOf()
        powerMenuEvents = mutableListOf()
        volDownCount = 0
        volUpCount = 0
        machine = VolumeTriggerStateMachine(
            scheduler = scheduler,
            onLockScreen = { lockEvents.add(it) },
            onPowerMenu = { powerMenuEvents.add(it) },
            onSingleVolumeDown = { volDownCount++ },
            onSingleVolumeUp = { volUpCount++ },
        )
    }

    @Test
    fun doublePressVolumeDown_locksScreenAndSuppressesVolume() {
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, false, defaultConfig))
        scheduler.advanceBy(80)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_UP, false, defaultConfig))
        scheduler.advanceBy(200)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, false, defaultConfig))
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_UP, false, defaultConfig))

        scheduler.advanceBy(1000)
        assertEquals(listOf(TriggerSource.DOUBLE_VOL_DOWN), lockEvents)
        assertTrue(powerMenuEvents.isEmpty())
        assertEquals(0, volDownCount)
    }

    @Test
    fun singleShortPressVolumeDown_passesThroughAfterWindow() {
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, false, defaultConfig))
        scheduler.advanceBy(90)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_UP, false, defaultConfig))

        assertEquals(0, volDownCount)
        scheduler.advanceBy(350)
        assertEquals(1, volDownCount)
        assertTrue(lockEvents.isEmpty())
        assertTrue(powerMenuEvents.isEmpty())
    }

    @Test
    fun longPressVolumeDown_opensPowerMenuAndSuppressesVolume() {
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, false, defaultConfig))
        scheduler.advanceBy(300)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, true, defaultConfig))
        scheduler.advanceBy(350)
        assertEquals(listOf(TriggerSource.LONG_VOL_DOWN), powerMenuEvents)

        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_UP, false, defaultConfig))
        scheduler.advanceBy(600)
        assertEquals(0, volDownCount)
        assertTrue(lockEvents.isEmpty())
    }

    @Test
    fun comboMode_volDownPlusVolUp_locksScreenImmediately() {
        val comboConfig = defaultConfig.copy(volumeComboEnabled = true)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, false, comboConfig))
        scheduler.advanceBy(40)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_UP_DOWN, false, comboConfig))

        assertEquals(listOf(TriggerSource.COMBO_VOL), lockEvents)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_UP_UP, false, comboConfig))
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_UP, false, comboConfig))

        scheduler.advanceBy(1000)
        assertEquals(0, volDownCount)
        assertEquals(0, volUpCount)
        assertTrue(powerMenuEvents.isEmpty())
    }

    @Test
    fun comboMode_quickVolUpTap_passesThroughVolumeUp() {
        val comboConfig = defaultConfig.copy(
            doublePressEnabled = false,
            longPressEnabled = false,
            volumeComboEnabled = true,
        )
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_UP_DOWN, false, comboConfig))
        scheduler.advanceBy(40)
        assertTrue(machine.onKeyEvent(VolumeKeyEvent.VOL_UP_UP, false, comboConfig))

        assertEquals(1, volUpCount)
        assertTrue(lockEvents.isEmpty())
    }

    @Test
    fun allTriggersDisabled_passesAllEventsThroughImmediately() {
        val disabled = defaultConfig.copy(
            doublePressEnabled = false,
            longPressEnabled = false,
            volumeComboEnabled = false,
        )
        assertFalse(machine.onKeyEvent(VolumeKeyEvent.VOL_DOWN_DOWN, false, disabled))
        assertFalse(machine.onKeyEvent(VolumeKeyEvent.VOL_UP_DOWN, false, disabled))
    }
}
