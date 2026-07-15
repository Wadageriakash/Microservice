package com.fitness.gateway;

import com.fitness.gateway.user.RegisterRequest;
import com.fitness.gateway.user.UserService;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
public class KeycloakUserSyncFilter implements WebFilter {

    private final UserService userService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");

        RegisterRequest registerRequest = getUserDetailsFromToken(token);

        if(userId == null ){
            userId = registerRequest.getKeyCloakId();
        }
        // 1. If headers are present, trigger the validation flow
        if (userId != null && token != null) {
            String finalUserId = userId;
            return userService.validateUser(userId)
                    .flatMap(exists -> {
                        if (!exists) {
                            // TODO: User does not exist, Register user into the table
                            log.info("User {} does not exist, triggering registration...", finalUserId);


                            if(registerRequest != null){
                                return  userService.registerUser(registerRequest)
                                        .then(Mono.empty());
                            } else {
                                // 2. CRITICAL FIX: You must return a Mono here.
                                // If registration is a reactive call, return that call here.
                                // For now, we return Mono.empty() to allow the chain to continue.
                                return Mono.empty();
                            }

                        } else {
                            log.info("User exists in the table, proceeding with the request");
                            return Mono.empty();
                        }
                    })
                    .then(Mono.defer(() -> {
                        // Note: You are setting "X-User-Id" to the exact same value you just read from it.
                        // If you intend to overwrite it or ensure it's standardized, this is fine.
                        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                                .header("X-User-Id", finalUserId)
                                .build();

                        return chain.filter(exchange.mutate().request(mutatedRequest).build());
                    })); // 3. Added missing semicolon
        }

        // 4. CRITICAL FIX: If headers are missing, you MUST still continue the filter chain.
        // Otherwise, the request will hang indefinitely.
        return chain.filter(exchange);
    }

    private RegisterRequest getUserDetailsFromToken(String token) {
        // Implementation for extracting user details from the token
        try {
            String tokenWithoutBearer = token.replace("Bearer ", "").trim();
            SignedJWT signedJWT = SignedJWT.parse(tokenWithoutBearer);
            JWTClaimsSet   claims = signedJWT.getJWTClaimsSet();

            RegisterRequest registerRequest = new RegisterRequest();
            registerRequest.setEmail(claims.getStringClaim("email"));
            registerRequest.setFirstName(claims.getStringClaim("given_name"));
            registerRequest.setLastName(claims.getStringClaim("family_name"));
            registerRequest.setKeyCloakId(claims.getStringClaim("sub"));
            registerRequest.setPassword("dummy@123");
            return registerRequest;

        } catch (Exception e) {
            log.error("Error extracting user details from token: {}", e.getMessage());
        }
        return new RegisterRequest();
    }
}