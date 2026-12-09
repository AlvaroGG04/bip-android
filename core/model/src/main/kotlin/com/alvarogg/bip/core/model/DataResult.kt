package com.alvarogg.bip.core.model

/**
 * Result of a data operation. Repositories return this instead of throwing, so the
 * UI layer can map every [DataError] to a friendly message.
 */
sealed interface DataResult<out T> {
    data class Success<out T>(val data: T) : DataResult<T>
    data class Error(val error: DataError, val cause: Throwable? = null) : DataResult<Nothing>
}

/** Kinds of failure the UI knows how to explain to the user. */
enum class DataError {
    /** No connection, timeout or DNS failure. */
    NETWORK,

    /** Credentials rejected or session expired and could not be renewed. */
    UNAUTHORIZED,

    /** The requested resource (e.g. a stop id) does not exist. */
    NOT_FOUND,

    /** The server answered with an error or a response we could not read. */
    SERVER,

    /** Anything else. */
    UNKNOWN,
}

inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R> = when (this) {
    is DataResult.Success -> DataResult.Success(transform(data))
    is DataResult.Error -> this
}

inline fun <T> DataResult<T>.onSuccess(action: (T) -> Unit): DataResult<T> {
    if (this is DataResult.Success) action(data)
    return this
}

inline fun <T> DataResult<T>.onError(action: (DataError) -> Unit): DataResult<T> {
    if (this is DataResult.Error) action(error)
    return this
}
