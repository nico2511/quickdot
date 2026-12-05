/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import io.realm.RealmResults

/**
 * Vignettes PJ du fil (bandeau galerie), plus récentes en premier (à gauche).
 */
object ConversationAttachmentGallery {

    private val SMIL_TYPES = setOf("application/smil", "application/smil+xml")
    private val TEXT_TYPES = setOf("text/plain")
    private val IMAGE_EXT = Regex("(?i)\\.(jpe?g|png|gif|webp|heic|bmp)$")

    private fun isTextPart(part: MmsPart): Boolean =
        part.type.lowercase() in TEXT_TYPES

    private fun isSmilPart(part: MmsPart): Boolean =
        part.type.lowercase() in SMIL_TYPES

    /**
     * Même filtre que [dev.octoshrimpy.quik.feature.compose.part.PartsAdapter] :
     * toutes les parts sauf SMIL et text/plain.
     */
    private fun isAttachablePart(part: MmsPart): Boolean =
        !isSmilPart(part) && !isTextPart(part)

    enum class ThumbKind { IMAGE, VIDEO, AUDIO, VCARD, FILE }

    data class Item(
        val messageId: Long,
        val partId: Long?,
        val kind: ThumbKind,
        val label: String,
        val dateMillis: Long,
        val thumbUri: String? = null,
        val partName: String? = null,
    )

    /**
     * Indexe depuis la même collection Realm que le fil (ordre croissant [date] du dépôt).
     */
    fun fromThreadRealmResults(
        results: RealmResults<Message>,
        threadId: Long = 0L,
        supplementalThreadParts: Iterable<MmsPart> = emptyList(),
    ): List<Item> {
        if (!results.isValid) return emptyList()
        val mmsMessages = ArrayList<Message>(results.size)
        for (i in 0 until results.size) {
            val message = results[i] ?: continue
            if (!message.isValid || !message.isMms()) continue
            mmsMessages.add(message)
        }
        val fromMessages = fromMessages(mmsMessages.sortedByDescending { it.date }, threadId = threadId)
        if (fromMessages.isNotEmpty()) return fromMessages
        return fromSupplementalParts(mmsMessages, supplementalThreadParts, threadId)
    }

    /** Quand [Message.parts] n’est pas encore hydraté mais les lignes [MmsPart] du fil existent. */
    private fun fromSupplementalParts(
        mmsMessages: List<Message>,
        supplementalThreadParts: Iterable<MmsPart>,
        threadId: Long,
    ): List<Item> {
        val byId = mmsMessages.associateBy { it.id }
        val out = mutableListOf<Item>()
        var attachable = 0
        for (part in supplementalThreadParts) {
            if (!part.isValid || !isAttachablePart(part)) continue
            attachable++
            val message = byId[part.messageId] ?: continue
            if (!message.isValid) continue
            out += partToItem(message, part)
        }
        GalleryIndexLog.line(
            messageCount = mmsMessages.size,
            mmsCount = mmsMessages.size,
            attachablePartCount = attachable,
            itemCount = out.size,
            threadId = threadId.takeIf { it > 0 },
        )
        return out.sortedByDescending { it.dateMillis }.distinctBy { it.messageId to (it.partId ?: 0L) }
    }

    fun fromMessages(messagesNewestFirst: List<Message>, threadId: Long = 0L): List<Item> {
        val out = mutableListOf<Item>()
        var mmsCount = 0
        var attachablePartCount = 0
        for (message in messagesNewestFirst) {
            if (!message.isMms()) continue
            mmsCount++
            message.parts
                .filter { part -> isAttachablePart(part) }
                .forEach { part ->
                    attachablePartCount++
                    out += partToItem(message, part)
                }
        }
        GalleryIndexLog.line(
            messageCount = messagesNewestFirst.size,
            mmsCount = mmsCount,
            attachablePartCount = attachablePartCount,
            itemCount = out.size,
            threadId = threadId.takeIf { it > 0 },
        )
        return out.sortedByDescending { it.dateMillis }.distinctBy { it.messageId to (it.partId ?: 0L) }
    }

    /** Comptage logcat (Timber) — pas d’UI. */
    object GalleryIndexLog {
        const val TAG = "QuickdotGallery"

        fun line(
            messageCount: Int,
            mmsCount: Int,
            attachablePartCount: Int,
            itemCount: Int,
            loaded: Boolean? = null,
            threadId: Long? = null,
        ) {
            val extra = buildString {
                threadId?.let { append(" thread=$it") }
                loaded?.let { append(" loaded=$it") }
            }
            timber.log.Timber.tag(TAG).i(
                "gallery_index messages=$messageCount mms=$mmsCount attachParts=$attachablePartCount items=$itemCount$extra",
            )
        }
    }

    private fun isImageLikePart(part: MmsPart): Boolean {
        val mime = part.type.lowercase()
        if (mime.startsWith("image/")) return true
        if (mime == "application/octet-stream" && IMAGE_EXT.containsMatchIn(part.getBestFilename())) {
            return true
        }
        return mime.isBlank() && IMAGE_EXT.containsMatchIn(part.getBestFilename())
    }

    private fun partToItem(message: Message, part: MmsPart): Item {
        val mime = part.type.lowercase()
        val kind = when {
            isImageLikePart(part) -> ThumbKind.IMAGE
            mime.startsWith("video/") -> ThumbKind.VIDEO
            mime.startsWith("audio/") -> ThumbKind.AUDIO
            mime == "text/vcard" || mime == "text/x-vcard" -> ThumbKind.VCARD
            else -> ThumbKind.FILE
        }
        val label = when (kind) {
            ThumbKind.IMAGE -> "photo"
            ThumbKind.VIDEO -> "vidéo"
            ThumbKind.AUDIO -> "audio"
            ThumbKind.VCARD -> "carte"
            ThumbKind.FILE -> part.getBestFilename().substringBefore('.').take(12).ifBlank { "fichier" }
        }
        return Item(
            messageId = message.id,
            partId = part.id,
            kind = kind,
            label = label,
            dateMillis = message.date,
            thumbUri = runCatching { part.getUri().toString() }.getOrNull(),
            partName = part.getBestFilename(),
        )
    }
}