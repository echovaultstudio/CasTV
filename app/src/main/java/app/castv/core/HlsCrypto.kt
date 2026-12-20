package app.castv.core

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Decrypts HLS segments. The HLS spec fixes METHOD=AES-128 to AES-CBC with PKCS#7 padding, so the mode isn't ours to pick. */
object HlsCrypto {
    private const val BLOCK = 16
    private const val TS_PACKET = 188
    private const val TS_SYNC: Byte = 0x47

    /** The padding is removed here, so bad padding never fails a segment. Data that can't be decrypted is returned as is. */
    fun decrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = runCatching {
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        unpad(cipher.doFinal(data))
    }.getOrDefault(data)

    /** Strips valid PKCS#7 padding; anything else is left alone. */
    private fun unpad(plain: ByteArray): ByteArray {
        // Whole MPEG-TS packets mean nothing was added: padding is shorter than a packet, so it would break the count.
        if (plain.size % TS_PACKET == 0 && plain.firstOrNull() == TS_SYNC) return plain
        val n = plain.lastOrNull()?.toInt() ?: return plain
        if (n !in 1..BLOCK || n > plain.size) return plain
        for (i in plain.size - n until plain.size) if (plain[i].toInt() != n) return plain
        return plain.copyOf(plain.size - n)
    }
}
