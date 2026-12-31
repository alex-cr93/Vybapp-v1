package com.example.core

import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Centralized security validation utilities for VYB:
 * - Strict HTTPS URL validation (blocks cleartext http://, javascript:, file://, and malformed URIs)
 * - Public-network SSRF protection (blocks localhost, private/loopback/link-local/CGNAT/ULA IPs)
 * - Document/media upload security (extension/MIME blocklist + binary magic-byte inspection)
 * - Filename sanitization & canonical path containment against path traversal
 * - Progressive rate-limiting / backoff for authentication & password reset attempts
 */
object SecurityValidators {

    private val DANGEROUS_EXTENSIONS = setOf(
        "apk", "aab", "apks", "xapk", "dex", "odex", "vdex", "jar", "war", "ear",
        "so", "dll", "exe", "msi", "msp", "com", "scr", "pif", "bat", "cmd",
        "sh", "bash", "zsh", "ksh", "csh", "ps1", "psm1", "vbs", "vbe", "hta",
        "js", "mjs", "cjs", "jse", "wsf", "wsh", "lnk", "reg",
        "html", "htm", "xhtml", "shtml", "mhtml", "svg", "svgz", "xml",
        "php", "phtml", "jsp", "jspx", "asp", "aspx", "cgi", "pl", "py", "rb",
        "deb", "rpm", "dmg", "pkg", "app", "elf"
    )

    private val DANGEROUS_MIME_SUBSTRINGS = listOf(
        "svg",
        "html",
        "javascript",
        "ecmascript",
        "android.package-archive",
        "java-archive",
        "x-msdownload",
        "x-dosexec",
        "x-executable",
        "x-sharedlib",
        "x-mach-binary",
        "x-elf",
        "x-sh",
        "x-csh",
        "shellscript",
        "x-bat",
        "x-msdos-program",
        "x-httpd-php",
        "x-python",
        "x-ruby",
        "x-perl",
        "hta"
    )

    private val DANGEROUS_MIME_EXACT = setOf(
        "text/xml",
        "application/xml",
        "application/xhtml+xml",
        "image/svg+xml"
    )

    private val SAFE_MEDIA_ID_REGEX = Regex("[^a-zA-Z0-9_-]")
    private val CONTROL_CHAR_REGEX = Regex("[\\p{Cntrl}]")
    private val IPV4_DOTTED_REGEX = Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$")
    private val NUMERIC_IPV4_SHORTHAND_REGEX = Regex("^(?:0x[0-9a-f]+|0[0-7]+|\\d+)(?:\\.(?:0x[0-9a-f]+|0[0-7]+|\\d+)){0,3}$")

    sealed interface DocumentValidationResult {
        data class Valid(
            val safeFileName: String,
            val safeMimeType: String
        ) : DocumentValidationResult

        data class Rejected(val reason: String) : DocumentValidationResult
    }

    /**
     * Returns the trimmed URL only if it is a valid HTTPS URL with a real host and no embedded
     * userInfo credentials or control characters. Rejects http://, javascript:, file://, etc.
     */
    fun requireHttpsUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 2048) return null
        if (CONTROL_CHAR_REGEX.containsMatchIn(trimmed)) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!"https".equals(uri.scheme, ignoreCase = true)) return null
        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty() || host.contains("..") || !uri.userInfo.isNullOrEmpty()) return null
        return trimmed
    }

    private fun isPublicIpv4Bytes(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        return when {
            b0 == 0 -> false // 0.0.0.0/8 ("this" network)
            b0 == 10 -> false // 10.0.0.0/8 RFC1918
            b0 == 100 && b1 in 64..127 -> false // 100.64.0.0/10 CGNAT
            b0 == 127 -> false // 127.0.0.0/8 loopback
            b0 == 169 && b1 == 254 -> false // 169.254.0.0/16 link-local / metadata
            b0 == 172 && b1 in 16..31 -> false // 172.16.0.0/12 RFC1918
            b0 == 192 && b1 == 0 && (bytes[2].toInt() and 0xFF) == 0 -> false // 192.0.0.0/24 IETF protocol
            b0 == 192 && b1 == 168 -> false // 192.168.0.0/16 RFC1918
            b0 == 198 && b1 in 18..19 -> false // 198.18.0.0/15 benchmarking
            b0 >= 224 -> false // multicast & reserved/broadcast
            else -> true
        }
    }

    /**
     * Returns true only when [addr] is a globally routable public IPv4/IPv6 address.
     */
    fun isPublicInetAddress(addr: InetAddress): Boolean {
        if (addr.isLoopbackAddress ||
            addr.isSiteLocalAddress ||
            addr.isLinkLocalAddress ||
            addr.isAnyLocalAddress ||
            addr.isMulticastAddress
        ) {
            return false
        }
        val bytes = addr.address
        return when (addr) {
            is Inet4Address -> isPublicIpv4Bytes(bytes)
            is Inet6Address -> {
                if (bytes.size != 16) return false
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                // Unique Local Addresses fc00::/7
                if ((b0 and 0xFE) == 0xFC) return false
                // Link-local fe80::/10
                if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return false
                // Multicast ff00::/8
                if (b0 == 0xFF) return false
                // IPv4-mapped IPv6 ::ffff:a.b.c.d
                val isIpv4Mapped = (0..9).all { bytes[it] == 0.toByte() } &&
                    (bytes[10].toInt() and 0xFF) == 0xFF &&
                    (bytes[11].toInt() and 0xFF) == 0xFF
                if (isIpv4Mapped) {
                    return isPublicIpv4Bytes(bytes.copyOfRange(12, 16))
                }
                true
            }
            else -> false
        }
    }

    /**
     * Validates that [rawUrl] is a strict HTTPS URL targeting a public internet host (never
     * localhost, private LAN, link-local metadata, CGNAT, or IPv6 ULA).
     *
     * Pass [requireDnsResolution] = true on IO threads before opening a network connection so
     * unresolvable or rebinding hosts fail closed.
     */
    fun isPublicHttpsUrl(
        rawUrl: String?,
        requireDnsResolution: Boolean = false,
        addressResolver: (String) -> Array<InetAddress> = { InetAddress.getAllByName(it) }
    ): Boolean {
        val safeUrl = requireHttpsUrl(rawUrl) ?: return false
        return runCatching {
            val uri = URI(safeUrl)
            val rawHost = uri.host?.trim()?.lowercase(Locale.ROOT) ?: return false
            val host = rawHost.removePrefix("[").removeSuffix("]").trimEnd('.')
            if (host.isEmpty()) return false

            if (host == "localhost" ||
                host.endsWith(".localhost") ||
                host.endsWith(".local") ||
                host.endsWith(".internal") ||
                host.endsWith(".lan") ||
                host.endsWith(".home.arpa")
            ) {
                return false
            }

            // IPv6 literal (contains ':')
            if (host.contains(':')) {
                val literalAddr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return false
                return isPublicInetAddress(literalAddr)
            }

            // Reject non-canonical numeric IPv4 tricks (decimal, hex, octal, shorthand like 127.1)
            if (NUMERIC_IPV4_SHORTHAND_REGEX.matches(host)) {
                if (!IPV4_DOTTED_REGEX.matches(host)) return false
                val octets = host.split('.')
                if (octets.any { it.length > 1 && it.startsWith("0") }) return false
                val parsed = octets.map { it.toIntOrNull() ?: return false }
                if (parsed.any { it !in 0..255 }) return false
                val ipBytes = ByteArray(4) { idx -> parsed[idx].toByte() }
                return isPublicIpv4Bytes(ipBytes)
            }

            // Require a multi-label public DNS name (blocks single-label intranet hostnames)
            if (!host.contains('.')) return false

            val resolved = runCatching { addressResolver(host) }.getOrNull()
            if (resolved == null || resolved.isEmpty()) {
                return !requireDnsResolution
            }
            resolved.all { isPublicInetAddress(it) }
        }.getOrDefault(false)
    }

    /**
     * Strips path separators, traversal sequences, and control characters from any display filename.
     */
    fun sanitizeFileName(raw: String?, fallback: String = "Documento_VYB"): String {
        val base = raw.orEmpty()
            .replace('\\', '/')
            .substringAfterLast('/')
            .replace(CONTROL_CHAR_REGEX, "")
            .replace("..", "_")
            .replace(Regex("[<>:\"|?*]"), "_")
            .trim()
            .trimStart('.')
            .take(180)
        return base.ifBlank { fallback }
    }

    /**
     * Sanitizes media IDs before using them to construct cache filenames.
     */
    fun sanitizeMediaId(raw: String?): String {
        val clean = raw.orEmpty()
            .trim()
            .replace(SAFE_MEDIA_ID_REGEX, "_")
            .take(128)
        return clean.ifBlank { "media" }
    }

    /**
     * Ensures [targetFile] resolves strictly inside [baseDir] after canonicalization, preventing
     * path traversal writes or reads outside the app cache directory.
     */
    fun ensureContainedInDir(baseDir: File, targetFile: File): File {
        val canonicalBase = baseDir.canonicalFile
        val canonicalTarget = targetFile.canonicalFile
        val basePrefix = canonicalBase.path.let {
            if (it.endsWith(File.separator)) it else "$it${File.separator}"
        }
        if (!canonicalTarget.path.startsWith(basePrefix)) {
            throw SecurityException("Ruta de archivo fuera del directorio permitido.")
        }
        return canonicalTarget
    }

    fun isDangerousExtension(extension: String): Boolean {
        val ext = extension.trim().trimStart('.').lowercase(Locale.ROOT)
        return ext.isNotEmpty() && ext in DANGEROUS_EXTENSIONS
    }

    fun isDangerousMimeType(mimeType: String?): Boolean {
        val lower = mimeType.orEmpty().trim().substringBefore(';').lowercase(Locale.ROOT)
        if (lower.isEmpty()) return false
        if (lower in DANGEROUS_MIME_EXACT) return true
        return DANGEROUS_MIME_SUBSTRINGS.any { lower.contains(it) }
    }

    /**
     * Inspects binary file headers (magic bytes) to reject disguised executables, scripts,
     * Android DEX/ELF binaries, and SVG/HTML/PHP payloads.
     */
    fun detectDangerousMagicBytes(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return "El archivo está vacío."

        // ELF executable / shared library (\x7FELF)
        if (bytes.size >= 4 &&
            bytes[0] == 0x7F.toByte() &&
            bytes[1] == 'E'.code.toByte() &&
            bytes[2] == 'L'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            return "Por seguridad no se permiten archivos binarios ejecutables."
        }

        // Android DEX / ODEX bytecode
        if (bytes.size >= 4 &&
            bytes[0] == 'd'.code.toByte() &&
            bytes[1] == 'e'.code.toByte() &&
            (bytes[2] == 'x'.code.toByte() || bytes[2] == 'y'.code.toByte()) &&
            bytes[3] == '\n'.code.toByte()
        ) {
            return "Por seguridad no se permiten archivos ejecutables de Android."
        }

        // Mach-O binary
        if (bytes.size >= 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF
            val isMachO = (b0 == 0xFE && b1 == 0xED && b2 == 0xFA && (b3 == 0xCE || b3 == 0xCF)) ||
                ((b0 == 0xCE || b0 == 0xCF) && b1 == 0xFA && b2 == 0xED && b3 == 0xFE)
            if (isMachO) {
                return "Por seguridad no se permiten archivos binarios ejecutables."
            }
        }

        // Windows PE / DOS executable (MZ header with binary content)
        if (bytes.size >= 64 &&
            bytes[0] == 'M'.code.toByte() &&
            bytes[1] == 'Z'.code.toByte()
        ) {
            val hasNullByteInHeader = bytes.take(64).any { it == 0.toByte() }
            if (hasNullByteInHeader) {
                return "Por seguridad no se permiten archivos ejecutables (.exe/.dll)."
            }
        }

        // Shell script shebang (#!)
        if (bytes.size >= 2 &&
            bytes[0] == '#'.code.toByte() &&
            bytes[1] == '!'.code.toByte()
        ) {
            return "Por seguridad no se permiten scripts ejecutables."
        }

        // Inspect text prefix for HTML / SVG / Script / PHP payloads disguised as safe documents
        val inspectLen = minOf(bytes.size, 512)
        val asciiHead = String(bytes, 0, inspectLen, Charsets.ISO_8859_1)
            .trimStart('\uFEFF', ' ', '\t', '\r', '\n')
            .lowercase(Locale.ROOT)
        if (asciiHead.startsWith("<!doctype html") ||
            asciiHead.startsWith("<html") ||
            asciiHead.startsWith("<svg") ||
            asciiHead.startsWith("<script") ||
            asciiHead.startsWith("<?php") ||
            (asciiHead.startsWith("<?xml") && (asciiHead.contains("<svg") || asciiHead.contains("<!entity") || asciiHead.contains("<script"))) ||
            asciiHead.contains("<script>") ||
            asciiHead.contains("<script ")
        ) {
            return "Por seguridad no se permiten archivos HTML, SVG o con scripts embebidos."
        }

        // APK archive masquerading as a ZIP/document: check for AndroidManifest.xml + classes.dex markers inside ZIP header
        if (bytes.size >= 4 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'K'.code.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
        ) {
            val zipScanLen = minOf(bytes.size, 4096)
            val zipAscii = String(bytes, 0, zipScanLen, Charsets.ISO_8859_1)
            if (zipAscii.contains("AndroidManifest.xml") || zipAscii.contains("classes.dex")) {
                return "Por seguridad no se permiten paquetes APK o instaladores."
            }
        }

        return null
    }

    /**
     * Validates that common declared file formats match their actual binary signature (magic bytes).
     */
    fun validateDeclaredFormatSignature(
        mimeType: String,
        extension: String,
        bytes: ByteArray
    ): String? {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        val ext = extension.lowercase(Locale.ROOT)

        if (ext == "pdf" || lowerMime == "application/pdf") {
            val isPdf = bytes.size >= 5 &&
                bytes[0] == '%'.code.toByte() &&
                bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'D'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[4] == '-'.code.toByte()
            if (!isPdf) return "El archivo no coincide con un documento PDF válido."
        }

        if (ext == "png" || lowerMime == "image/png") {
            val isPng = bytes.size >= 8 &&
                (bytes[0].toInt() and 0xFF) == 0x89 &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte() &&
                bytes[4] == 0x0D.toByte() &&
                bytes[5] == 0x0A.toByte() &&
                bytes[6] == 0x1A.toByte() &&
                bytes[7] == 0x0A.toByte()
            if (!isPng) return "El archivo no coincide con una imagen PNG válida."
        }

        if (ext == "jpg" || ext == "jpeg" || lowerMime == "image/jpeg") {
            val isJpeg = bytes.size >= 3 &&
                (bytes[0].toInt() and 0xFF) == 0xFF &&
                (bytes[1].toInt() and 0xFF) == 0xD8 &&
                (bytes[2].toInt() and 0xFF) == 0xFF
            if (!isJpeg) return "El archivo no coincide con una imagen JPEG válida."
        }

        if (ext == "gif" || lowerMime == "image/gif") {
            val head = if (bytes.size >= 6) String(bytes, 0, 6, Charsets.US_ASCII) else ""
            if (head != "GIF87a" && head != "GIF89a") {
                return "El archivo no coincide con una imagen GIF válida."
            }
        }

        if (ext == "webp" || lowerMime == "image/webp") {
            val isWebp = bytes.size >= 12 &&
                String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP"
            if (!isWebp) return "El archivo no coincide con una imagen WebP válida."
        }

        if (ext == "mp4" || ext == "m4a" || ext == "mov" || lowerMime == "video/mp4" || lowerMime == "audio/mp4") {
            val isIsoBmff = bytes.size >= 12 &&
                String(bytes, 4, 4, Charsets.US_ASCII) == "ftyp"
            if (!isIsoBmff) return "El archivo multimedia no tiene una cabecera MP4 válida."
        }

        if (ext in setOf("zip", "docx", "xlsx", "pptx") ||
            lowerMime.contains("zip") ||
            lowerMime.contains("officedocument")
        ) {
            val isZip = bytes.size >= 4 &&
                bytes[0] == 'P'.code.toByte() &&
                bytes[1] == 'K'.code.toByte() &&
                (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte()) &&
                (bytes[3] == 0x04.toByte() || bytes[3] == 0x06.toByte())
            if (!isZip) return "El archivo comprimido o de Office no tiene una firma válida."
        }

        return null
    }

    /**
     * Full security validation for user-selected documents before uploading to Firestore.
     */
    fun validateDocumentUpload(
        rawFileName: String?,
        rawMimeType: String?,
        bytes: ByteArray,
        maxBytes: Int = MediaUtils.MAX_MEDIA_BYTES
    ): DocumentValidationResult {
        if (bytes.isEmpty()) {
            return DocumentValidationResult.Rejected("El documento seleccionado está vacío.")
        }
        if (bytes.size > maxBytes) {
            return DocumentValidationResult.Rejected("El documento supera el límite de 15 MB.")
        }

        val safeName = sanitizeFileName(rawFileName)
        val ext = safeName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            .takeIf { safeName.contains('.') }.orEmpty()

        // Also inspect double extensions like "factura.pdf.apk" or "nota.html.txt"
        val dotParts = safeName.lowercase(Locale.ROOT).split('.')
        if (isDangerousExtension(ext) ||
            (dotParts.size >= 3 && isDangerousExtension(dotParts[dotParts.size - 2]))
        ) {
            return DocumentValidationResult.Rejected(
                "Por seguridad no se permite enviar archivos con esa extensión (.$ext)."
            )
        }

        val normalizedMime = rawMimeType
            ?.trim()
            ?.substringBefore(';')
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotBlank() }
            ?: "application/octet-stream"

        if (isDangerousMimeType(normalizedMime)) {
            return DocumentValidationResult.Rejected(
                "Por seguridad este tipo de archivo no está permitido en VYB."
            )
        }

        detectDangerousMagicBytes(bytes)?.let { dangerReason ->
            return DocumentValidationResult.Rejected(dangerReason)
        }

        validateDeclaredFormatSignature(normalizedMime, ext, bytes)?.let { mismatchReason ->
            return DocumentValidationResult.Rejected(mismatchReason)
        }

        return DocumentValidationResult.Valid(
            safeFileName = safeName,
            safeMimeType = normalizedMime.take(100)
        )
    }
}

/**
 * Progressive backoff rate limiter for authentication & password reset actions.
 * Prevents rapid brute-force / credential-stuffing loops from the client.
 */
class AuthAttemptThrottle(
    private val nowMsProvider: () -> Long = { System.currentTimeMillis() }
) {
    private data class AttemptBucket(
        val consecutiveFailures: Int = 0,
        val lockedUntilMs: Long = 0L
    )

    private val buckets = ConcurrentHashMap<String, AttemptBucket>()

    private fun normalizeKey(rawKey: String): String =
        rawKey.trim().lowercase(Locale.ROOT).ifBlank { "_global" }

    fun remainingLockSeconds(key: String): Int {
        val now = nowMsProvider()
        val keyRemaining = remainingForBucket(normalizeKey(key), now)
        val globalRemaining = remainingForBucket(GLOBAL_BUCKET, now)
        return maxOf(keyRemaining, globalRemaining)
    }

    private fun remainingForBucket(bucketKey: String, nowMs: Long): Int {
        val bucket = buckets[bucketKey] ?: return 0
        val diff = bucket.lockedUntilMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 999L) / 1000L).toInt()
    }

    fun recordFailure(key: String): Int {
        val now = nowMsProvider()
        val keyLock = bumpBucket(normalizeKey(key), now, perAccount = true)
        val globalLock = bumpBucket(GLOBAL_BUCKET, now, perAccount = false)
        return maxOf(keyLock, globalLock)
    }

    private fun bumpBucket(bucketKey: String, nowMs: Long, perAccount: Boolean): Int {
        val prev = buckets[bucketKey] ?: AttemptBucket()
        val nextCount = prev.consecutiveFailures + 1
        val cooldownSec = computeCooldownSeconds(nextCount, perAccount)
        val lockedUntil = if (cooldownSec > 0) nowMs + cooldownSec * 1000L else prev.lockedUntilMs
        buckets[bucketKey] = AttemptBucket(
            consecutiveFailures = nextCount,
            lockedUntilMs = lockedUntil
        )
        return cooldownSec
    }

    fun recordSuccess(key: String) {
        buckets.remove(normalizeKey(key))
        buckets.remove(GLOBAL_BUCKET)
    }

    companion object {
        private const val GLOBAL_BUCKET = "__global_auth__"

        internal fun computeCooldownSeconds(consecutiveFailures: Int, perAccount: Boolean): Int {
            val threshold = if (perAccount) 5 else 10
            if (consecutiveFailures < threshold) return 0
            val over = consecutiveFailures - threshold
            return when {
                over <= 1 -> 15
                over <= 3 -> 30
                over <= 5 -> 60
                else -> 120
            }
        }
    }
}
