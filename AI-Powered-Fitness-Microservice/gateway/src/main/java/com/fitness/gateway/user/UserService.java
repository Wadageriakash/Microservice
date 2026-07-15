package com.fitness.gateway.user;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    // 1. Changed to private final (Best practice)
    private final WebClient userServiceWebClient;
    private static final String USER_SERVICE_CB ="userService";

//    Introduced in Spring WebFlux, WebClient is a modern, non-blocking HTTP client.
//    Even though it's built for reactive programming, you can easily use it synchronously by calling .block().
//    It is slated to fully replace the older RestTemplate.

    @Retry(name=USER_SERVICE_CB, fallbackMethod="validateUserFallback")
    @CircuitBreaker(name=USER_SERVICE_CB, fallbackMethod="validateUserFallback")
    public Mono<Boolean> validateUser(String userId) {
//        try {
            // Your URI appending here is perfect since baseUrl is already http://USER-SERVICE
        // Return the reactive chain directly
        return userServiceWebClient.get()
                .uri("/api/users/{userId}/validate", userId)
                .retrieve()
                .bodyToMono(Boolean.class)
                .onErrorResume(WebClientResponseException.class, e -> {
                    if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                        log.error("User not found: {}", userId);
                        return Mono.error(new RuntimeException("User not found: " + userId));
                    } else if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                        log.error("Invalid Request for userId: {}", userId);
                        return Mono.error(new RuntimeException("Invalid Request: " + userId));
                    }
                    // For other HTTP errors, propagate the error to trigger fallback
                    return Mono.error(new RuntimeException("Unexpected error from User Service", e));
                })
                // Handle null safety cleanly within the reactive stream
                .defaultIfEmpty(false);

            // Handle null safety in case the server returns an empty body
//            return Mono.just(result != null && result);
//
//        } catch (WebClientResponseException e) {
//            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
//                throw new RuntimeException("User not found: " + userId);
//            } else if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
//                throw new RuntimeException("Invalid Request: " + userId);
//            }
//
//            // 2. CRITICAL FIX: Rethrow the exception if it's any other HTTP status code (like 500)
//            throw e;
//        } catch (Exception e) {
//            // 3. Catch generic network/timeout issues
//            throw new RuntimeException("Failed to communicate with User Service", e);
//        }
    }

    // FALLBACK METHOD
    // Must have the exact same return type and parameters, plus a Throwable at the end
    public boolean validateUserFallback(String userId, Throwable throwable) {
        log.error("UserService is unreachable. Fallback triggered for userId: {}. Reason: {}",
                userId, throwable.getMessage());

        // Fail-Safe Approach: If we cannot reach the UserService to validate them,
        // we assume the user is invalid to prevent unauthorized activity tracking.
        return false;
    }

    public Mono<UserResponse> registerUser(RegisterRequest request) {
        return userServiceWebClient.post()
                .uri("/api/users/register")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(UserResponse.class)
                .onErrorResume(WebClientResponseException.class, e -> {
                    if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                        return Mono.error(new RuntimeException("Bad Request: " + e.getMessage()));
                    } else if (e.getStatusCode() == HttpStatus.INTERNAL_SERVER_ERROR) {
                        return Mono.error(new RuntimeException("Internal server error: " + e.getMessage()));
                    }
                    // For other HTTP errors, propagate the error to trigger fallback
                    return Mono.error(new RuntimeException("Unexpected error from User Service", e));
                });
    }
}