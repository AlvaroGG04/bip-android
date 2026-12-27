package com.alvarogg.bip.core.model

/**
 * A stop the user saved. It carries all the list needs, so it can be shown without a connection.
 *
 * @property savedAtMillis When it was saved, as epoch milliseconds; favourites are listed in this order.
 */
data class FavoriteStop(
    val stop: Stop,
    val savedAtMillis: Long,
)
