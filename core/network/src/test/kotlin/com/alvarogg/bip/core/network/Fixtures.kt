package com.alvarogg.bip.core.network

import okhttp3.MediaType.Companion.toMediaType

/**
 * Reads `src/test/resources/emt/[name]`. Those files are official EMT examples (api_data.json)
 * or answers seen on the live API, with tokens and personal data replaced by fake values.
 * Cases without an official example are written inline in each test instead.
 */
internal fun readFixture(name: String): String =
    checkNotNull(object {}.javaClass.getResource("/emt/$name")) { "Missing fixture emt/$name" }.readText()

/** Fake token that replaces the real one in both login fixtures (EMT returned the same token). */
internal const val FIXTURE_TOKEN = "00000000-0000-4000-8000-000000000000"

internal val JSON_MEDIA_TYPE = "application/json".toMediaType()
