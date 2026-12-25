package com.wa.beastclient.domain.backup

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Why a backup file can't be used. The screen turns [kind] into words. */
class BackupException(val kind: Kind, cause: Throwable? = null) : IOException(kind.name, cause) {
    enum class Kind { NOT_A_BACKUP, WRONG_PASSWORD, DAMAGED, TOO_NEW, OTHER_ACCOUNT, NO_ACCESS, NO_SPACE }
}

/**
 * The encryption of a chat backup, with nothing from Android in it.
 *
 * AES-256-GCM, with a key made from the password by PBKDF2-HMAC-SHA256. The file is a header
 * (`TEALOBAK`, version, rounds, salt) and then chunks of up to 1 MB, each `[length][ciphertext]`.
 * A chunk's nonce is its number, and its number, whether it is the last one, and the header are all
 * authenticated: chunks can't be swapped or dropped, and a file that was cut short is noticed.
 */
object BackupCipher {
    private val MAGIC = "TEALOBAK".toByteArray(Charsets.US_ASCII)
    private const val VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val TAG_BYTES = 16
    private const val CHUNK_BYTES = 1 shl 20
    private const val ROUNDS = 600_000
    private const val MAX_ROUNDS = 10_000_000
    private val HEADER_BYTES = MAGIC.size + 1 + 4 + SALT_BYTES
    private const val LAST_FLAG = 1 shl 31

    /** Everything written to the result lands encrypted in [out]. Close it to finish the file. */
    fun encrypt(out: OutputStream, password: CharArray, rounds: Int = ROUNDS): OutputStream {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val header = ByteBuffer.allocate(HEADER_BYTES).put(MAGIC).put(VERSION).putInt(rounds).put(salt).array()
        out.write(header)
        return Encrypting(out, key(password, salt, rounds), header)
    }

    /** The plain content of [input]. Reading it to the end proves that the file is whole. */
    fun decrypt(input: InputStream, password: CharArray): InputStream {
        val header = ByteArray(HEADER_BYTES)
        if (!input.fill(header) || !header.copyOf(MAGIC.size).contentEquals(MAGIC)) {
            throw BackupException(BackupException.Kind.NOT_A_BACKUP)
        }
        val fields = ByteBuffer.wrap(header, MAGIC.size, HEADER_BYTES - MAGIC.size)
        if (fields.get() != VERSION) throw BackupException(BackupException.Kind.TOO_NEW)
        val rounds = fields.getInt()
        if (rounds !in 1..MAX_ROUNDS) throw BackupException(BackupException.Kind.DAMAGED)
        val salt = ByteArray(SALT_BYTES).also { fields.get(it) }
        return Decrypting(input, key(password, salt, rounds), header)
    }

    private fun key(password: CharArray, salt: ByteArray, rounds: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, rounds, 256)
        try {
            return SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun cipher(mode: Int, key: SecretKeySpec, header: ByteArray, number: Long, last: Boolean): Cipher {
        // The key belongs to this one file (random salt), so a counter never repeats a nonce.
        val nonce = ByteBuffer.allocate(12).putInt(0).putLong(number).array()
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BYTES * 8, nonce))
            updateAAD(header)
            updateAAD(byteArrayOf(if (last) 1 else 0))
        }
    }

    private fun InputStream.fill(buffer: ByteArray): Boolean {
        var done = 0
        while (done < buffer.size) {
            val n = read(buffer, done, buffer.size - done)
            if (n < 0) return false
            done += n
        }
        return true
    }

    private class Encrypting(
        private val out: OutputStream,
        private val key: SecretKeySpec,
        private val header: ByteArray
    ) : OutputStream() {
        private val buffer = ByteArray(CHUNK_BYTES)
        private var filled = 0
        private var number = 0L
        private var closed = false

        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

        override fun write(b: ByteArray, off: Int, len: Int) {
            var from = off
            var left = len
            while (left > 0) {
                if (filled == buffer.size) writeChunk(last = false)
                val n = minOf(left, buffer.size - filled)
                System.arraycopy(b, from, buffer, filled, n)
                filled += n
                from += n
                left -= n
            }
        }

        private fun writeChunk(last: Boolean) {
            val body = cipher(Cipher.ENCRYPT_MODE, key, header, number++, last).doFinal(buffer, 0, filled)
            out.write(ByteBuffer.allocate(4).putInt(if (last) body.size or LAST_FLAG else body.size).array())
            out.write(body)
            filled = 0
        }

        override fun close() {
            if (closed) return
            closed = true
            out.use {
                writeChunk(last = true)
                it.flush()
            }
        }
    }

    private class Decrypting(
        private val input: InputStream,
        private val key: SecretKeySpec,
        private val header: ByteArray
    ) : InputStream() {
        private var chunk = ByteArray(0)
        private var at = 0
        private var number = 0L
        private var finished = false

        override fun read(): Int = if (more()) chunk[at++].toInt() and 0xFF else -1

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!more()) return -1
            val n = minOf(len, chunk.size - at)
            System.arraycopy(chunk, at, b, off, n)
            at += n
            return n
        }

        private fun more(): Boolean {
            while (at >= chunk.size) {
                if (finished) return false
                val lengthBytes = ByteArray(4)
                if (!input.fill(lengthBytes)) throw BackupException(BackupException.Kind.DAMAGED)
                val raw = ByteBuffer.wrap(lengthBytes).getInt()
                val last = raw and LAST_FLAG != 0
                val size = raw and LAST_FLAG.inv()
                if (size !in TAG_BYTES..(CHUNK_BYTES + TAG_BYTES)) throw BackupException(BackupException.Kind.DAMAGED)
                val body = ByteArray(size)
                if (!input.fill(body)) throw BackupException(BackupException.Kind.DAMAGED)
                chunk = try {
                    cipher(Cipher.DECRYPT_MODE, key, header, number, last).doFinal(body)
                } catch (e: GeneralSecurityException) {
                    // The first chunk tells whether the password fits; after that it is the file.
                    throw BackupException(
                        if (number == 0L) BackupException.Kind.WRONG_PASSWORD else BackupException.Kind.DAMAGED, e
                    )
                }
                number++
                at = 0
                finished = last
            }
            return true
        }

        override fun close() = input.close()
    }
}
