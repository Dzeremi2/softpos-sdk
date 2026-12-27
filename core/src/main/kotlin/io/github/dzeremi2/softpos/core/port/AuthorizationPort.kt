package io.github.dzeremi2.softpos.core.port

import io.github.dzeremi2.softpos.core.Outcome

/**
 * Port for obtaining the authorization decision (FR10). The implementation is
 * chosen by the application; the reference implementation is a mock. See
 * `spec/03-architecture.md`.
 */
interface AuthorizationPort {
    /**
     * Authorizes the transaction described by [request]. A technical failure
     * is returned as [Outcome.Failure]; a refusal is
     * `Outcome.Success(AuthorizationDecision.Declined)`.
     */
    fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision>
}
