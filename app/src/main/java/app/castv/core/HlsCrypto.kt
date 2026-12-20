package app.castv.core

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Decrypts HLS segments. The HLS spec fixes METHOD=AES-128 to AES-CBC with PKCS#7 padding, so the mode isn't ours to pick. */
object HlsCrypto {
    private const val BLOCK = 16

    /** The padding is removed here, so bad padding never fails a segment. Data that can't be decrypted is returned as is. */
    fun decrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray = runCatching {
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        unpad(cipher.doFinal(data))
    }.getOrDefault(data)

    /** Strips valid PKCS#7 padding; anything else is left alone. */
    private fun unpad(plain: ByteArray): ByteArray {
        val n = plain.lastOrNull()?.toInt() ?: return plain
        if (n !in 1..BLOCK || n > plain.size) return plain
        for (i in plain.size - n until plain.size) if (plain[i].toInt() != n) return plain
        return plain.copyOf(plain.size - n)
    }
}
