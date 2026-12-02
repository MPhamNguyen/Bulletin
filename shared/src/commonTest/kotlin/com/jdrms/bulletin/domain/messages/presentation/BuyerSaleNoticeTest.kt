package com.jdrms.bulletin.domain.messages.presentation

import com.jdrms.bulletin.domain.messages.domain.model.Conversation
import com.jdrms.bulletin.domain.messages.domain.model.ConversationId
import com.jdrms.bulletin.domain.messages.domain.model.ConversationParticipant
import com.jdrms.bulletin.domain.messages.domain.model.ListingReferenceId
import com.jdrms.bulletin.domain.messages.domain.model.SenderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BuyerSaleNoticeTest {
    private val buyer = SenderId("buyer")
    private val seller = ConversationParticipant(SenderId("seller"), "Alex")

    @Test
    fun chosenBuyerIsPromptedWithoutAListingPreview() {
        val chat = chat()
        assertEquals(seller, state(chat).buyerRatingSeller(chat))
    }

    @Test
    fun activeOrRestoredListingHasNoNotice() {
        val chat = chat(sold = false)
        assertNull(state(chat).buyerRatingSeller(chat))
    }

    @Test
    fun viewerWithoutAMatchedReviewRequestHasNoNotice() {
        val chat = chat()
        assertNull(state(chat).copy(pendingReviewConversationIds = emptySet()).buyerRatingSeller(chat))
    }

    @Test
    fun signedOutOrUnrelatedViewerHasNoNotice() {
        val chat = chat()
        assertNull(state(chat).copy(viewerId = null).buyerRatingSeller(chat))
        assertNull(state(chat).copy(viewerId = SenderId("other")).buyerRatingSeller(chat))
    }

    @Test
    fun confirmationStaysVisibleAfterThePendingRequestClears() {
        val chat = chat()
        val submitted = state(chat).copy(pendingReviewConversationIds = emptySet())
        assertEquals(seller, submitted.buyerRatingSeller(chat, hasSubmitted = true))
    }

    private fun chat(sold: Boolean = true) = Conversation(
        ConversationId("chat"),
        listOf(ConversationParticipant(buyer, "Buyer"), seller),
        listingId = ListingReferenceId(SALE_LISTING_ID),
        isListingSold = sold
    )

    private fun state(chat: Conversation) = MessagesUiState(
        viewerId = buyer,
        selectedConversationId = chat.id,
        conversations = listOf(chat),
        pendingReviewConversationIds = setOf(chat.id)
    )
}
