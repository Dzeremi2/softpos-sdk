package io.github.dzeremi2.softpos.core

import io.github.dzeremi2.softpos.core.state.TransactionState

/**
 * Single listener notified when the transaction state changes (FR1).
 *
 * The listener receives the new state as data and returns no value. It is
 * invoked synchronously on the calling thread after the state is replaced. See
 * `spec/06-api.md`.
 */
fun interface StateListener {
    fun onStateChanged(state: TransactionState)
}
