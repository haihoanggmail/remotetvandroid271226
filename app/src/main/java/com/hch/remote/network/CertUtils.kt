package com.hch.remote.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Generates and stores self-signed X.509 v3 RSA client certificates for Android TV Remote v2 TLS.
 * Chứng chỉ và khóa lưu trong bộ nhớ riêng của app (ghi nguyên tử, kiểm tra khớp cặp khi nạp).
 */
object CertUtils {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val WRAP_KEY_ALIAS = "hch_cert_wrap_key"
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    data class ClientIdentity(
        val cert: X509Certificate,
        val privateKey: PrivateKey
    )

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(WRAP_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        kg.init(
            KeyGenParameterSpec.Builder(
                WRAP_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return kg.generateKey()
    }

    private fun encryptBytes(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val enc = cipher.doFinal(plain)
        return ByteArray(iv.size + enc.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(enc, 0, this, iv.size, enc.size)
        }
    }

    private fun decryptBytes(blob: ByteArray): ByteArray {
        require(blob.size > GCM_IV_LEN) { "Encrypted blob too short" }
        val iv = blob.copyOfRange(0, GCM_IV_LEN)
        val enc = blob.copyOfRange(GCM_IV_LEN, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(enc)
    }

    private fun sanitizeKey(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "default" }

    private fun identityDir(context: Context, certKey: String) = File(context.filesDir, "certs/${sanitizeKey(certKey)}")

    /** Tạo chứng chỉ + khóa mới (chưa lưu). Dùng khi bắt đầu ghép nối. */
    fun generateIdentity(commonName: String = "HCH Smart Remote"): ClientIdentity {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom())
        val kp = kpg.generateKeyPair()
        val certBytes = buildSelfSignedX509Der(kp, commonName)
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
        return ClientIdentity(cert, kp.private)
    }

    /** Ghi chứng chỉ vào bộ nhớ riêng của app (an toàn tương đương dữ liệu app). Ghi khóa trước, chứng chỉ sau. */
    fun saveIdentity(context: Context, certKey: String, identity: ClientIdentity) {
        val dir = identityDir(context, certKey).apply { mkdirs() }
        writeAtomically(File(dir, "key.der"), identity.privateKey.encoded)
        writeAtomically(File(dir, "cert.der"), identity.cert.encoded)
        File(dir, "cert.enc").delete()
        File(dir, "key.enc").delete()
    }

    private fun writeAtomically(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
        }
    }

    /** Nạp chứng chỉ đã lưu; null nếu chưa có hoặc hỏng. Không bao giờ tự tạo mới. */
    fun loadIdentity(context: Context, certKey: String, legacyIp: String? = null): ClientIdentity? {
        // Chuyển chứng chỉ cũ lưu theo IP sang khóa ổn định theo mã thiết bị (đổi IP không mất ghép nối).
        if (!legacyIp.isNullOrBlank() && sanitizeKey(legacyIp) != sanitizeKey(certKey)) {
            val d = identityDir(context, certKey)
            if (!File(d, "cert.der").exists() && !File(d, "cert.enc").exists()) copyIdentity(context, legacyIp, certKey)
        }
        val dir = identityDir(context, certKey)
        val certDer = File(dir, "cert.der")
        val keyDer = File(dir, "key.der")

        // Di chuyển bản mã hóa Android Keystore của phiên bản cũ sang lưu trực tiếp (Keystore hay lỗi ngẫu nhiên trên một số máy).
        val certEnc = File(dir, "cert.enc")
        val keyEnc = File(dir, "key.enc")
        if (!(certDer.exists() && keyDer.exists()) && certEnc.exists() && keyEnc.exists()) {
            try {
                val c = decryptBytes(certEnc.readBytes())
                val k = decryptBytes(keyEnc.readBytes())
                dir.mkdirs()
                writeAtomically(keyDer, k)
                writeAtomically(certDer, c)
            } catch (_: Exception) {
                // Không giải mã được: giữ nguyên file cũ, coi như chưa có chứng chỉ.
            }
        }
        if (!(certDer.exists() && keyDer.exists())) return null
        return try {
            val cert = CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(certDer.readBytes())) as X509Certificate
            val priv = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyDer.readBytes()))
            // Khóa và chứng chỉ phải cùng một cặp.
            val pubMod = (cert.publicKey as java.security.interfaces.RSAPublicKey).modulus
            val privMod = (priv as java.security.interfaces.RSAPrivateKey).modulus
            if (pubMod != privMod) null else ClientIdentity(cert, priv)
        } catch (_: Exception) {
            null
        }
    }

    /** Dùng cho kết nối điều khiển: nạp chứng chỉ đã ghép nối; chưa có thì tạo (TV sẽ từ chối cho tới khi ghép nối). */
    fun loadOrCreateIdentity(context: Context, certKey: String, legacyIp: String? = null): ClientIdentity {
        loadIdentity(context, certKey, legacyIp)?.let { return it }
        val id = generateIdentity()
        saveIdentity(context, certKey, id)
        return id
    }

    fun deleteIdentity(context: Context, certKey: String) {
        runCatching { identityDir(context, certKey).deleteRecursively() }
    }

    fun markPaired(context: Context, certKey: String) {
        val dir = identityDir(context, certKey).apply { mkdirs() }
        File(dir, "paired_at.txt").writeText(System.currentTimeMillis().toString())
    }

    /** Thời điểm ghép nối thành công gần nhất trên máy này, hoặc null nếu chưa từng. */
    fun pairedAtMillis(context: Context, certKey: String): Long? =
        File(identityDir(context, certKey), "paired_at.txt").takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull()

    fun identityCreatedAtMillis(context: Context, certKey: String): Long? =
        File(identityDir(context, certKey), "cert.der").takeIf { it.exists() }?.lastModified()

    fun copyIdentity(context: Context, fromKey: String, toKey: String): Boolean {
        val src = identityDir(context, fromKey)
        if (!File(src, "cert.der").exists() && !File(src, "cert.enc").exists()) return false
        val dst = identityDir(context, toKey).apply { mkdirs() }
        (src.listFiles() ?: emptyArray()).filter { it.isFile }.forEach { it.copyTo(File(dst, it.name), overwrite = true) }
        return true
    }

    fun createSslContext(identity: ClientIdentity): Pair<SSLContext, Array<X509Certificate?>> {
        val serverCertHolder = arrayOfNulls<X509Certificate>(1)
        val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setKeyEntry("client", identity.privateKey, charArrayOf(), arrayOf(identity.cert))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(ks, charArrayOf())
        }
        // LAN-only self-signed TV certificates: capture peer cert for Polo SHA-256 PIN verification.
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                if (chain.isNotEmpty()) serverCertHolder[0] = chain[0]
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        // Android mặc định chỉ gửi chứng chỉ máy khách khi "issuer" khớp danh sách CA của TV -> chứng chỉ tự ký
        // có thể không bao giờ được gửi. Luôn gửi chứng chỉ của mình như các client Remote v2 khác.
        val base = kmf.keyManagers.filterIsInstance<javax.net.ssl.X509KeyManager>().first()
        val alwaysClient = object : javax.net.ssl.X509ExtendedKeyManager() {
            override fun chooseClientAlias(keyType: Array<String>?, issuers: Array<java.security.Principal>?, socket: java.net.Socket?): String? = "client"
            override fun chooseEngineClientAlias(keyType: Array<String>?, issuers: Array<java.security.Principal>?, engine: javax.net.ssl.SSLEngine?): String? = "client"
            override fun getClientAliases(keyType: String?, issuers: Array<java.security.Principal>?): Array<String>? = arrayOf("client")
            override fun getServerAliases(keyType: String?, issuers: Array<java.security.Principal>?): Array<String>? = null
            override fun chooseServerAlias(keyType: String?, issuers: Array<java.security.Principal>?, socket: java.net.Socket?): String? = null
            override fun getCertificateChain(alias: String?): Array<X509Certificate>? = base.getCertificateChain(alias)
            override fun getPrivateKey(alias: String?): PrivateKey? = base.getPrivateKey(alias)
        }
        val ctx = SSLContext.getInstance("TLS")
        ctx.init(arrayOf<javax.net.ssl.KeyManager>(alwaysClient), trustAll, SecureRandom())
        return ctx to serverCertHolder
    }

    // ---- Minimal ASN.1 DER encoder ----
    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 0x80 -> out.write(len)
            len <= 0xFF -> { out.write(0x81); out.write(len) }
            len <= 0xFFFF -> { out.write(0x82); out.write((len ushr 8) and 0xFF); out.write(len and 0xFF) }
            else -> {
                out.write(0x83)
                out.write((len ushr 16) and 0xFF)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun derSeq(vararg items: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        items.forEach { out.write(it) }
        return derTag(0x30, out.toByteArray())
    }

    private fun derSet(vararg items: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        items.forEach { out.write(it) }
        return derTag(0x31, out.toByteArray())
    }

    private fun derInt(value: BigInteger): ByteArray = derTag(0x02, value.toByteArray())

    private fun derBitString(bytes: ByteArray): ByteArray {
        val wrapped = ByteArray(bytes.size + 1)
        wrapped[0] = 0
        System.arraycopy(bytes, 0, wrapped, 1, bytes.size)
        return derTag(0x03, wrapped)
    }

    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)

    private fun derBool(v: Boolean): ByteArray = derTag(0x01, byteArrayOf(if (v) 0xFF.toByte() else 0x00))

    private fun derExtension(oid: ByteArray, value: ByteArray): ByteArray = derSeq(oid, derTag(0x04, value))

    private fun derOid(vararg arcs: Int): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val enc = mutableListOf<Int>()
            enc.add(v and 0x7F)
            v = v ushr 7
            while (v > 0) {
                enc.add((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            for (j in enc.indices.reversed()) out.write(enc[j])
        }
        return derTag(0x06, out.toByteArray())
    }

    private fun derUtcTime(date: Date): ByteArray {
        val sdf = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return derTag(0x17, sdf.format(date).toByteArray(Charsets.US_ASCII))
    }

    private fun buildSelfSignedX509Der(kp: KeyPair, commonName: String): ByteArray {
        val serial = BigInteger(63, SecureRandom()).abs().add(BigInteger.ONE)
        val sha256WithRsa = derSeq(derOid(1, 2, 840, 113549, 1, 1, 11), derNull())
        val cnAttr = derSeq(
            derOid(2, 5, 4, 3),
            derTag(0x0C, commonName.toByteArray(Charsets.UTF_8))
        )
        val name = derSeq(derSet(cnAttr))

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val notBefore = cal.time
        cal.add(Calendar.YEAR, 10)
        val notAfter = cal.time
        val validity = derSeq(derUtcTime(notBefore), derUtcTime(notAfter))

        val version = derTag(0xA0, derInt(BigInteger.valueOf(2)))
        val spki = kp.public.encoded
        // Giống các client Remote v2 đang chạy tốt: BasicConstraints (CA, pathLen 0) và SubjectAltName (DNS).
        val dns = commonName.lowercase(Locale.US).replace(Regex("[^a-z0-9-]"), "").ifEmpty { "smartremote" }
        val basicConstraints = derExtension(derOid(2, 5, 29, 19), derSeq(derBool(true), derInt(BigInteger.ZERO)))
        val altNames = derExtension(derOid(2, 5, 29, 17), derSeq(derTag(0x82, dns.toByteArray(Charsets.US_ASCII))))
        val extensions = derTag(0xA3, derSeq(basicConstraints, altNames))
        val tbs = derSeq(version, derInt(serial), sha256WithRsa, name, validity, name, spki, extensions)

        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(kp.private)
        signer.update(tbs)
        val sigBytes = signer.sign()

        return derSeq(tbs, sha256WithRsa, derBitString(sigBytes))
    }
}
