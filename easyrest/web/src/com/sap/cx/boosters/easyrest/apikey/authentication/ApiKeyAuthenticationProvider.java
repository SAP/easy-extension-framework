/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easyrest.apikey.authentication;

import com.sap.cx.boosters.easyrest.enums.AuthenticationMethod;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import com.sap.cx.boosters.easyrest.security.data.ApiKeyData;
import com.sap.cx.boosters.easyrest.service.EasyApiKeyService;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang3.StringUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Spring Security {@link AuthenticationProvider} that authenticates requests carrying
 * an API key in {@link ApiKeyAuthenticationToken}.
 *
 * <p>Rate limiting is applied per client ID before the (expensive) Argon2 hash comparison
 * is attempted. After {@value #MAX_FAILURES} failures within a {@value #LOCKOUT_WINDOW_MS}-ms
 * window the client is locked out for the remainder of that window.
 *
 * <p><b>Cluster note:</b> the failure tracker is in-memory and not shared across nodes.
 * An attacker who distributes probes across the cluster can exceed {@value #MAX_FAILURES}
 * total attempts before triggering a lockout on any single node. This is a known limitation
 * and is acceptable given the Argon2 work-factor cost per attempt.
 */
public class ApiKeyAuthenticationProvider implements AuthenticationProvider {

    private static final Logger LOG = LoggerFactory.getLogger(ApiKeyAuthenticationProvider.class);

    private static final String ROLE_TRUSTED_CLIENT = "ROLE_TRUSTED_CLIENT";

    private static final String ROLE_EMPLOYEE_GROUP = "ROLE_EMPLOYEEGROUP";

    private static final int MAX_FAILURES = 10;
    private static final long LOCKOUT_WINDOW_MS = 15 * 60 * 1000L; // 15 minutes
    private static final int MAX_TRACKED_CLIENTS = 10_000;
    // Probabilistic sweep: on 1-in-N recordFailure() calls, evict all expired entries so
    // stale state drains even when the map stays below MAX_TRACKED_CLIENTS.
    private static final int EVICTION_SAMPLE_RATE = 500;

    /**
     * Immutable snapshot of per-client failure state stored behind an {@link AtomicReference}.
     * Using a record guarantees that {@link #isLockedOut} reads both {@code count} and
     * {@code windowStart} from the same consistent snapshot — eliminating a TOCTOU window
     * that would exist if the two values were stored in separate {@code AtomicLong} fields.
     */
    private record FailureState(long count, long windowStart) {
        static FailureState fresh(long now) { return new FailureState(1, now); }
        FailureState increment() { return new FailureState(count + 1, windowStart); }
        FailureState reset(long now) { return new FailureState(1, now); }
    }

    private final ConcurrentHashMap<String, AtomicReference<FailureState>> failureTracker = new ConcurrentHashMap<>();

    private EasyApiKeyService easyApiKeyService;

    private UserService userService;

    /**
     * Authenticates an {@link ApiKeyAuthenticationToken}.
     *
     * <ol>
     *   <li>Rejects blank client IDs before any map lookup.
     *   <li>Checks the in-memory rate-limiter; throws immediately if locked out.
     *   <li>Guards against misconfigured endpoints (wrong {@code authenticationMethod}) without
     *       recording a failure — a config error must not burn the client's failure budget.
     *   <li>Delegates key validation to {@link EasyApiKeyService}; records a failure on any
     *       exception.
     *   <li>Sets the SAP Commerce thread-local user after successful validation.
     * </ol>
     *
     * @throws BadCredentialsException for all failure modes; the message is intentionally
     *                                 generic to avoid revealing the specific reason
     */
    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        ApiKeyData apiKeyData = new ApiKeyData();
        if (authentication.getPrincipal() != null) {
            apiKeyData.setClient(authentication.getPrincipal().toString());
        }
        if (authentication.getCredentials() != null) {
            apiKeyData.setApiKey(authentication.getCredentials().toString());
        }

        // Guard defensively — the converter enforces this, but a direct bean call or alternate
        // chain would otherwise let all null-client requests share a single rate-limiter bucket.
        if (StringUtils.isBlank(apiKeyData.getClient())) {
            throw new BadCredentialsException("Invalid API key or client credentials");
        }

        // Use the raw client ID (length-capped) as the rate-limiter key so distinct clients
        // never share a failure bucket due to sanitization collisions.
        // The sanitized form is used only for log output.
        String rawClientId = capClientId(apiKeyData.getClient());
        String safeClientId = sanitizeClientId(apiKeyData.getClient());

        if (isLockedOut(rawClientId)) {
            LOG.warn("API key authentication blocked — client locked out after repeated failures: {}", safeClientId);
            throw new BadCredentialsException("Invalid API key or client credentials");
        }

        if (!(authentication.getDetails() instanceof EasyRestModel easyRest)) {
            throw new BadCredentialsException("Invalid API key or client credentials");
        }

        // Guard against a misconfigured endpoint before calling the service — a wrong
        // authenticationMethod in the model is a backoffice config error, not a credential
        // failure, and must not burn through the client's failure budget.
        if (easyRest.getAuthenticationMethod() != AuthenticationMethod.API_KEY) {
            LOG.warn("API key authentication skipped — endpoint [{}] is not configured for API_KEY auth", easyRest.getName());
            throw new BadCredentialsException("Invalid API key or client credentials");
        }

        UserModel apiClientUser;
        try {
            // validateApiKey returns the matched user without touching thread-local state.
            apiClientUser = easyApiKeyService.validateApiKey(easyRest, apiKeyData);
        } catch (Exception exception) {
            recordFailure(rawClientId);
            LOG.warn("API key validation failed for client: {} — {}", safeClientId, exception.getMessage());
            throw new BadCredentialsException("Invalid API key or client credentials");
        }

        // Set the current user only after full validation succeeds.
        // Check admin status against the returned model directly — reading getCurrentUser()
        // here would race with thread-pool reuse and could return a stale (possibly admin)
        // user from a prior request on the same thread.
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(ROLE_TRUSTED_CLIENT));
        if (apiClientUser != null) {
            userService.setCurrentUser(apiClientUser);
            if (userService.isAdmin(apiClientUser)) {
                authorities.add(new SimpleGrantedAuthority(ROLE_EMPLOYEE_GROUP));
            }
        } else {
            // No user associated with this client — reset to anonymous so the thread-local
            // is never inherited from a prior request on the same pooled thread.
            userService.setCurrentUser(userService.getAnonymousUser());
        }

        // Do not clear the failure counter on success — clearing allows an attacker who
        // possesses one valid key to reset the lockout and probe other keys indefinitely.

        return new ApiKeyAuthenticationToken(authorities, apiKeyData);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return (ApiKeyAuthenticationToken.class.isAssignableFrom(authentication));
    }

    // Cap the raw client ID to the same length enforced by DefaultApiKeyDataResolver so the
    // rate-limiter key space is bounded. This is a defensive backstop for direct bean calls
    // that bypass the resolver; the resolver rejects oversized IDs first under normal flow.
    // Length-only cap preserves distinct client IDs that share the same sanitized form.
    private static String capClientId(String clientId) {
        return clientId.length() > 128 ? clientId.substring(0, 128) : clientId;
    }

    // Strip non-alphanumeric characters before the client ID touches any log sink.
    private static String sanitizeClientId(String clientId) {
        String sanitized = clientId.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        return sanitized.length() > 64 ? sanitized.substring(0, 64) : sanitized;
    }

    /**
     * Returns {@code true} if the client has exceeded {@value #MAX_FAILURES} failures within
     * the current {@value #LOCKOUT_WINDOW_MS}-ms window.
     *
     * <p>Reads both {@code count} and {@code windowStart} from a single atomic snapshot to
     * avoid a TOCTOU race between the two fields.
     */
    private boolean isLockedOut(String clientId) {
        // Eviction sweep (probabilistic) runs only on the failure path via recordFailure(),
        // not here — so the check itself does not add sweep overhead to legitimate traffic.
        AtomicReference<FailureState> ref = failureTracker.get(clientId);
        if (ref == null) { return false; }
        // Single get() reads count and windowStart from the same immutable record — no TOCTOU.
        FailureState state = ref.get();
        long now = System.currentTimeMillis();
        if (now - state.windowStart() > LOCKOUT_WINDOW_MS) { return false; }
        return state.count() >= MAX_FAILURES;
    }

    /**
     * Records a failed authentication attempt for {@code clientId}.
     *
     * <p>Eviction of expired entries is performed before modifying the map so that the
     * eviction lambda never runs inside a {@code compute()} lambda — calling
     * {@code removeIf} inside {@code compute} is a {@link ConcurrentHashMap} spec violation
     * that can deadlock or corrupt the map under concurrent load.
     *
     * <p>Eviction runs unconditionally when the map is at capacity, and probabilistically
     * (1-in-{@value #EVICTION_SAMPLE_RATE}) otherwise, so stale entries drain during an
     * attack without imposing sweep overhead on every failure call.
     */
    private void recordFailure(String clientId) {
        long now = System.currentTimeMillis();
        if (failureTracker.size() >= MAX_TRACKED_CLIENTS
                || ThreadLocalRandom.current().nextInt(EVICTION_SAMPLE_RATE) == 0) {
            failureTracker.entrySet().removeIf(e -> now - e.getValue().get().windowStart() > LOCKOUT_WINDOW_MS);
        }
        // compute() is atomic on the entry. updateAndGet() inside it replaces the immutable
        // record via a CAS loop so concurrent increments are never lost.
        failureTracker.compute(clientId, (k, ref) -> {
            if (ref == null) {
                if (failureTracker.size() >= MAX_TRACKED_CLIENTS) {
                    // Still full after eviction — drop this entry rather than growing unboundedly.
                    return null;
                }
                return new AtomicReference<>(FailureState.fresh(now));
            }
            ref.updateAndGet(s -> now - s.windowStart() > LOCKOUT_WINDOW_MS ? s.reset(now) : s.increment());
            return ref;
        });
    }

    /** Spring setter injection for the API key validation service. */
    public void setEasyApiKeyService(EasyApiKeyService easyApiKeyService) {
        this.easyApiKeyService = easyApiKeyService;
    }

    /** Spring setter injection for the SAP Commerce user service. */
    public void setUserService(UserService userService) {
        this.userService = userService;
    }
}
