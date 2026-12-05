/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import io.realm.Realm
import io.realm.RealmChangeListener
import io.realm.RealmResults
import timber.log.Timber

/**
 * Rafraîchit la galerie sur les mêmes [RealmResults] que le fil ([MessagesAdapter.data]),
 * y compris quand les parts MMS arrivent après le premier chargement async.
 */
class ConversationGalleryStripCoordinator {

    private var attached: RealmResults<Message>? = null
    private var attachedParts: RealmResults<MmsPart>? = null
    private var partsRealm: Realm? = null
    private var threadId: Long = 0L

    private val messagesListener = RealmChangeListener<RealmResults<Message>> { results ->
        if (results.isValid) {
            logStep("realm_messages_change", results)
            onResultsChanged?.invoke(results)
        }
    }

    private val partsListener = RealmChangeListener<RealmResults<MmsPart>> { parts ->
        if (!parts.isValid) return@RealmChangeListener
        val messages = attached
        if (messages != null && messages.isValid) {
            logStep("realm_thread_parts_change", messages, parts.size)
            onResultsChanged?.invoke(messages)
        }
    }

    var onResultsChanged: ((RealmResults<Message>) -> Unit)? = null

    fun attach(results: RealmResults<Message>?, threadId: Long = 0L) {
        val sameMessages = attached === results
        val sameThread = this.threadId == threadId
        if (sameMessages && sameThread) return
        detach()
        this.threadId = threadId
        attached = results
        results?.addChangeListener(messagesListener)
        attachPartsListener(threadId)
        if (results != null && results.isValid) {
            logStep("attach_initial", results)
            onResultsChanged?.invoke(results)
        }
    }

    private fun attachPartsListener(threadId: Long) {
        if (threadId <= 0L) return
        runCatching {
            val realm = Realm.getDefaultInstance()
            partsRealm = realm
            attachedParts = realm.where(MmsPart::class.java)
                .equalTo("messages.threadId", threadId)
                .findAllAsync()
            attachedParts?.addChangeListener(partsListener)
            Timber.tag(ConversationAttachmentGallery.GalleryIndexLog.TAG).i(
                "gallery_coordinator parts_query thread=$threadId valid=${attachedParts?.isValid == true}",
            )
        }.onFailure { error ->
            Timber.tag(ConversationAttachmentGallery.GalleryIndexLog.TAG).w(
                error,
                "gallery_coordinator parts_query_skipped thread=$threadId",
            )
        }
    }

    fun detach() {
        attached?.removeChangeListener(messagesListener)
        attached = null
        attachedParts?.removeChangeListener(partsListener)
        attachedParts = null
        partsRealm?.close()
        partsRealm = null
        threadId = 0L
    }

    fun threadPartsSnapshot(): List<MmsPart> {
        val parts = attachedParts ?: return emptyList()
        if (!parts.isValid) return emptyList()
        if (!parts.isLoaded) return emptyList()
        return parts.toList().filter { it.isValid }
    }

    private fun logStep(step: String, results: RealmResults<Message>, partRowCount: Int? = null) {
        Timber.tag(ConversationAttachmentGallery.GalleryIndexLog.TAG).i(
            buildString {
                append("gallery_coordinator step=").append(step)
                append(" thread=").append(threadId)
                append(" messages=").append(if (results.isValid) results.size else -1)
                append(" loaded=").append(results.isValid && results.isLoaded)
                partRowCount?.let { append(" threadParts=").append(it) }
            },
        )
    }
}