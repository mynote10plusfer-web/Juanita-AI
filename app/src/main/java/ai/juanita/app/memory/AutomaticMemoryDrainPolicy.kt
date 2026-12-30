package ai.juanita.app.memory

/**
 * Continue draining only when a successful extraction actually removed a prefix
 * and pending work remains. This keeps retries bounded when a batch fails or the
 * encrypted queue changes unexpectedly.
 */
internal fun shouldContinueAutomaticMemoryDrain(
    pendingBefore: Int,
    pendingAfter: Int,
    batchResult: Int
): Boolean = batchResult >= 0 && pendingAfter > 0 && pendingAfter < pendingBefore
