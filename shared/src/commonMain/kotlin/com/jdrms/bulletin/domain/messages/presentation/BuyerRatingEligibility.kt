package com.jdrms.bulletin.domain.messages.presentation

import com.jdrms.bulletin.domain.messages.domain.model.Conversation
import com.jdrms.bulletin.domain.messages.domain.model.ConversationLockReason
import com.jdrms.bulletin.domain.messages.domain.model.ConversationParticipant

/** Inbox review requests are already matched to the signed-in buyer, listing, and seller. */
internal fun MessagesUiState.buyerRatingSeller(
    conversation: Conversation,
    hasSubmitted: Boolean = false
): ConversationParticipant? {
    if (conversation.id != selectedConversationId || conversation.listingId == null ||
        selectedConversationLockReason != ConversationLockReason.LISTING_SOLD
    ) {
        return null
    }
    if (!hasSubmitted && conversation.id !in pendingReviewConversationIds) return null
    return conversation.counterpart(viewerId)
}
