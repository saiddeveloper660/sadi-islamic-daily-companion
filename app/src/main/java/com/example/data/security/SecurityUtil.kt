package com.example.data.security

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class SecurityQuestionCategory(
    val id: Int,
    val titleBangla: String,
    val hintBangla: String
)

object SecurityUtil {
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_LENGTH = 128
    private const val PBKDF2_ITERATIONS = 65536
    private const val KEY_LENGTH = 256
    private val MAGIC_HEADER = "SADI_ENC_V1".toByteArray(Charsets.UTF_8)

    val securityQuestionCategories: List<SecurityQuestionCategory> = listOf(
        SecurityQuestionCategory(
            id = 1,
            titleBangla = "অন্য পাসওয়ার্ড বা ব্যক্তিগত সংকেত",
            hintBangla = "যেকোনো বিকল্প গোপন শব্দ বা কোড যা আপনার মনে থাকবে"
        ),
        SecurityQuestionCategory(
            id = 2,
            titleBangla = "স্কুল বা মাদ্রাসার নাম",
            hintBangla = "আপনার শৈশবের প্রিয় শিক্ষাপ্রতিষ্ঠানের নাম"
        ),
        SecurityQuestionCategory(
            id = 3,
            titleBangla = "পিতার নাম",
            hintBangla = "আপনার বাবার নাম বা ডাকনাম"
        ),
        SecurityQuestionCategory(
            id = 4,
            titleBangla = "আমার প্রিয় জিনিস",
            hintBangla = "আপনার সবচেয়ে পছন্দের কোনো বস্তু বা বই"
        ),
        SecurityQuestionCategory(
            id = 5,
            titleBangla = "প্রিয় রঙ (যেমন লাল, নীল, বা হলুদ)",
            hintBangla = "আপনার প্রিয় রঙের নাম"
        ),
        SecurityQuestionCategory(
            id = 6,
            titleBangla = "পেশা",
            hintBangla = "আপনার পেশা বা ভবিষ্যৎ কাঙ্ক্ষিত কর্মক্ষেত্র"
        ),
        SecurityQuestionCategory(
            id = 7,
            titleBangla = "আমার শহর",
            hintBangla = "আপনার জন্মস্থান বা বর্তমান প্রিয় শহর"
        ),
        SecurityQuestionCategory(
            id = 8,
            titleBangla = "ব্যক্তিগত কোনো বিশেষ স্মৃতি বা অভিজ্ঞতা",
            hintBangla = "স্মরণীয় কোনো ঘটনা বা স্থানের নাম"
        )
    )

    fun generateSalt(): String {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hashPin(pin: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt.toByteArray(Charsets.UTF_8))
        val digest = md.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest)
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (salt.isEmpty() || expectedHash.isEmpty()) return false
        val computed = hashPin(pin, salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Case-insensitive, whitespace-trimmed salted hash for security question answers.
     */
    fun hashSecurityAnswer(answer: String, salt: String): String {
        val normalized = answer.trim().lowercase()
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt.toByteArray(Charsets.UTF_8))
        val digest = md.digest(normalized.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest)
    }

    fun verifySecurityAnswer(answer: String, salt: String, expectedHash: String): Boolean {
        if (salt.isEmpty() || expectedHash.isEmpty() || answer.isBlank()) return false
        val computed = hashSecurityAnswer(answer, salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Compute SHA-256 checksum for backup payload integrity verification.
     */
    fun computeSha256Checksum(content: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(content.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Encrypts plaintext JSON backup string with AES-256-GCM derived from user password.
     */
    fun encryptBackup(plainJson: String, password: CharArray): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)

        val iv = ByteArray(GCM_IV_LENGTH)
        random.nextBytes(iv)

        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val secretKeyBytes = factory.generateSecret(spec).encoded
        val secretKey = SecretKeySpec(secretKeyBytes, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)
        val cipherText = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        // Total byte buffer: MAGIC_HEADER (11) + salt (16) + iv (12) + cipherText (var)
        val buffer = ByteBuffer.allocate(MAGIC_HEADER.size + salt.size + iv.size + cipherText.size)
        buffer.put(MAGIC_HEADER)
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(cipherText)
        return buffer.array()
    }

    /**
     * Checks if given byte array begins with the SADI_ENC_V1 magic header.
     */
    fun isEncryptedBackup(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC_HEADER.size + 16 + GCM_IV_LENGTH) return false
        for (i in MAGIC_HEADER.indices) {
            if (bytes[i] != MAGIC_HEADER[i]) return false
        }
        return true
    }

    /**
     * Decrypts encrypted backup bytes with user password.
     * Throws exception on incorrect password or corrupted ciphertext.
     */
    fun decryptBackup(encryptedBytes: ByteArray, password: CharArray): String {
        if (!isEncryptedBackup(encryptedBytes)) {
            throw IllegalArgumentException("ফাইলের ফরম্যাট বৈধ এসডিআই এনক্রিপ্টেড ব্যাকআপ নয়।")
        }

        val buffer = ByteBuffer.wrap(encryptedBytes)
        val header = ByteArray(MAGIC_HEADER.size)
        buffer.get(header)

        val salt = ByteArray(16)
        buffer.get(salt)

        val iv = ByteArray(GCM_IV_LENGTH)
        buffer.get(iv)

        val cipherText = ByteArray(buffer.remaining())
        buffer.get(cipherText)

        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val secretKeyBytes = factory.generateSecret(spec).encoded
        val secretKey = SecretKeySpec(secretKeyBytes, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

        val plainBytes = cipher.doFinal(cipherText)
        return String(plainBytes, Charsets.UTF_8)
    }
}
