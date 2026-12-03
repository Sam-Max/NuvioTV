package com.nuvio.tv.ui.screens.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow

class GainAudioProcessorTest {

    @Test
    fun `negative dB attenuates float PCM`() {
        val processor = configuredProcessor(-6)

        assertTrue(processor.isGainEnabled())
        val output = process(processor, floatArrayOf(0.5f, -0.5f))
        val expectedScale = 10.0.pow(-6.0 / 20.0).toFloat()

        assertEquals(0.5f * expectedScale, output[0], 0.0001f)
        assertEquals(-0.5f * expectedScale, output[1], 0.0001f)
    }

    @Test
    fun `zero dB is neutral and does not activate the gain processor`() {
        val processor = configuredProcessor(AUDIO_AMPLIFICATION_NEUTRAL_DB)

        assertFalse(processor.isGainEnabled())
        assertFalse(processor.isActive)
    }

    @Test
    fun `gain below the supported range is clamped to minimum attenuation`() {
        val processor = configuredProcessor(AUDIO_AMPLIFICATION_MIN_DB - 5)
        val output = process(processor, floatArrayOf(0.5f))
        val minimumScale = 10.0.pow(AUDIO_AMPLIFICATION_MIN_DB / 20.0).toFloat()

        assertEquals(0.5f * minimumScale, output.single(), 0.0001f)
    }

    private fun configuredProcessor(db: Int): GainAudioProcessor =
        GainAudioProcessor().apply {
            setGainDb(db)
            configure(FLOAT_STEREO)
            flush()
        }

    private fun process(processor: GainAudioProcessor, samples: FloatArray): FloatArray {
        val input = ByteBuffer.allocateDirect(samples.size * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
        for (sample in samples) {
            input.putFloat(sample)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        return FloatArray(output.remaining() / Float.SIZE_BYTES) { output.float }
    }

    private companion object {
        val FLOAT_STEREO = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT)
    }
}
