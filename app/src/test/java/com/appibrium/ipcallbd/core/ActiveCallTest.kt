package com.appibrium.ipcallbd.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveCallTest {

    @Test
    fun `active call defaults to earpiece and not muted`() {
        val call = ActiveCall(
            callId = "call-123",
            remoteNumber = "99992",
            remoteName = "Test User",
            state = CallState.CONNECTED,
            direction = CallDirection.OUTGOING,
        )

        assertEquals("call-123", call.callId)
        assertEquals("99992", call.remoteNumber)
        assertEquals(AppAudioDevice.EARPIECE, call.audioDevice)
        assertFalse(call.muted)
        assertFalse(call.speakerOn)
        assertFalse(call.onHold)
        assertTrue(call.availableAudioDevices.contains(AppAudioDevice.SPEAKER))
        assertTrue(call.availableAudioDevices.contains(AppAudioDevice.EARPIECE))
    }

    @Test
    fun `call quality statistics model holds accurate values`() {
        val quality = CallQuality(
            mos = 4.3f,
            jitterMs = 12.5f,
            packetLossPercent = 0.01f,
            codec = "Opus",
        )

        assertEquals(4.3f, quality.mos, 0.01f)
        assertEquals(12.5f, quality.jitterMs, 0.01f)
        assertEquals("Opus", quality.codec)
    }

    @Test
    fun `active call copy updates audio device and state properly`() {
        val call = ActiveCall(
            callId = "call-123",
            remoteNumber = "99992",
            remoteName = "Test User",
            state = CallState.OUTGOING,
            direction = CallDirection.OUTGOING,
        )

        val updated = call.copy(
            state = CallState.CONNECTED,
            audioDevice = AppAudioDevice.SPEAKER,
            speakerOn = true,
            muted = true,
            quality = CallQuality(mos = 4.4f, codec = "PCMU"),
        )

        assertEquals(CallState.CONNECTED, updated.state)
        assertEquals(AppAudioDevice.SPEAKER, updated.audioDevice)
        assertTrue(updated.speakerOn)
        assertTrue(updated.muted)
        assertNotNull(updated.quality)
        assertEquals("PCMU", updated.quality?.codec)
    }
}
