package io.github.dzeremi2.softpos.auth.mock

import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationPort
import io.github.dzeremi2.softpos.core.port.AuthorizationRequest

/**
 * Reference mock of [AuthorizationPort] (FR10). It simulates the approval
 * decision and its reason without calling an acquirer.
 *
 * The scenario is configured through [result]; the default approves every
 * request. See `spec/06-api.md`.
 */
class MockAuthorizationAdapter(
    private val result: Outcome<AuthorizationDecision> =
        Outcome.Success(AuthorizationDecision.Approved),
) : AuthorizationPort {
    override fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision> = result
}
