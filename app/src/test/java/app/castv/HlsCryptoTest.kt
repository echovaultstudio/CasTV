package app.castv

import app.castv.core.HlsCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class HlsCryptoTest {
    private val key = ByteArray(16) { (it * 7).toByte() }
    private val iv = ByteArray(16) { (it + 1).toByte() }

    private fun encrypt(blocks: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(blocks)
    }

    private fun pad(data: ByteArray): ByteArray = (16 - data.size % 16).let { n -> data + ByteArray(n) { n.toByte() } }

    @Test fun removesPaddingForEveryLength() {
        for (size in 0..64) {
            val plain = ByteArray(size) { (it * 31).toByte() }
            assertArrayEquals(plain, HlsCrypto.decrypt(encrypt(pad(plain)), key, iv))
        }
    }

    @Test fun keepsSegmentsWithoutPadding() {
        val plain = ByteArray(188 * 4) { 0x47 }
        assertArrayEquals(plain, HlsCrypto.decrypt(encrypt(plain), key, iv))
    }

    @Test fun unpaddedTsSegmentEndingInOneKeepsItsLastByte() {
        val plain = ByteArray(188 * 4) { 0x47 }.also { it[it.size - 1] = 1 }
        assertArrayEquals(plain, HlsCrypto.decrypt(encrypt(plain), key, iv))
    }

    @Test fun removesPaddingFromTsSegments() {
        for (packets in 1..8) {
            val plain = ByteArray(188 * packets) { 0x47 }
            assertArrayEquals(plain, HlsCrypto.decrypt(encrypt(pad(plain)), key, iv))
        }
    }

    @Test fun returnsUndecryptableDataUnchanged() {
        val data = ByteArray(17) { 5 }
        assertArrayEquals(data, HlsCrypto.decrypt(data, key, iv))
        assertArrayEquals(ByteArray(16), HlsCrypto.decrypt(ByteArray(16), ByteArray(3), iv))
    }
}
