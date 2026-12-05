/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.constraintlayout.widget.ConstraintLayout
import dev.octoshrimpy.quik.databinding.ConversationAttachmentGalleryStripBinding
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.Message
import io.realm.RealmResults

/** Chemin unique utilisé par [ComposeActivity.applyAttachmentGalleryStrip]. */
object ComposeAttachmentGalleryStripApplier {

    fun apply(
        content: ConstraintLayout,
        strip: ConversationAttachmentGalleryStripBinding,
        galleryBinder: ConversationAttachmentGalleryBinder,
        coordinator: ConversationGalleryStripCoordinator,
        state: ComposeState,
        results: RealmResults<Message>?,
        onGalleryItemClick: (ConversationAttachmentGallery.Item) -> Unit,
        sendAsGroupBarVisible: Boolean,
    ): ConversationAttachmentGalleryStrip.BindResult {
        val stripBind = ConversationAttachmentGalleryStrip.bindFromResults(
            strip = strip,
            galleryBinder = galleryBinder,
            threadId = state.threadId,
            results = results,
            loading = state.loading,
            onGalleryItemClick = onGalleryItemClick,
            supplementalThreadParts = coordinator.threadPartsSnapshot(),
        )
        ComposeAttachmentGalleryStripChrome.applyMessageListTop(
            content = content,
            showGalleryStrip = stripBind.show,
            showSendAsGroupBar = sendAsGroupBarVisible,
        )
        return stripBind
    }
}