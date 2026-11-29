package com.jdrms.bulletin.domain.listings

import com.jdrms.bulletin.domain.listings.domain.model.ListingUpdateIntent
import com.jdrms.bulletin.domain.listings.infrastructure.dto.SupabaseListingWriteDto
import com.jdrms.bulletin.domain.listings.infrastructure.repository.PostgrestSupabaseListingsTable
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.minimalSettings
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class PostgrestListingPostingTest {
    @Test
    fun onlyPostingUsesPostRpcAndUpdatesOmitCreationTime() = runTest {
        val paths = mutableListOf<String>()
        val client = createSupabaseClient("https://example.supabase.co", "test-anon-key") {
            install(Auth) { minimalSettings() }
            install(Postgrest)
            httpEngine = MockEngine { request ->
                paths += request.url.encodedPath
                val body = Json.parseToJsonElement(assertIs<TextContent>(request.body).text).jsonObject
                assertFalse("created_at" in (body["p_listing"]?.jsonObject ?: body))
                respond("")
            }
        }
        try {
            val table = PostgrestSupabaseListingsTable(client)
            val listing = SupabaseListingWriteDto(
                "listing-id", "Desk", "seller-id", "OTHER", "GOOD", 25.0,
                "Wood desk", "AVAILABLE", null, JsonObject(emptyMap())
            )
            table.insert(listing)
            table.update(listing, ListingUpdateIntent.ROUTINE)
            table.update(listing, ListingUpdateIntent.EDIT)
            assertEquals(
                listOf("/rest/v1/rpc/post_listing", "/rest/v1/listings", "/rest/v1/rpc/edit_listing"),
                paths
            )
        } finally {
            client.close()
        }
    }
}
