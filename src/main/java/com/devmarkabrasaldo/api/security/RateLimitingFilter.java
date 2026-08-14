package com.devmarkabrasaldo.api.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PURPOSE: This class intercepts all incoming HTTP requests before they reach the Controllers.
 * It acts as an API Gateway / Bouncer to protect against brute-force password hacking.
 */

// @Component tells Spring: "Please create this object automatically on startup!"
// Because this class extends a Spring Filter, Spring will automatically detect it
// and place it in front of our entire application without us having to write any wiring code.
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    // A thread-safe map to store a unique Bucket for every single IP address that visits our app
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    /**
     * This method is triggered automatically by Spring on EVERY single HTTP request.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // We only want to rate-limit the Login endpoint. We don't care if they spam other endpoints right now.
        if (request.getRequestURI().startsWith("/api/auth/login")) {

            // Get the user's IP Address
            String ipAddress = request.getRemoteAddr();

            // Fetch their personal bucket from our Map. If they don't have one, create a brand new one!
            Bucket bucket = buckets.computeIfAbsent(ipAddress, this::createNewBucket);

            // tryConsume(1) attempts to take 1 token out of the bucket.
            // If it returns false, the bucket is EMPTY!
            if (!bucket.tryConsume(1)) {
                // Kick them out! Return HTTP 429 (Too Many Requests)
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.getWriter().write("Too many login attempts. Please wait 12 seconds.");
                return; // Stop the request from going any further into our app
            }
        }

        // If they had a token (or if they are visiting a different URL), let them inside the app!
        filterChain.doFilter(request, response);
    }

    /**
     * Creates a bucket with exactly 5 tokens, which refills at a rate of 5 tokens per 1 minute.
     * (Meaning 1 token drips back in every 12 seconds).
     */
    private Bucket createNewBucket(String ipAddress) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(5)
                .refillGreedy(5, Duration.ofMinutes(1))
                .build();

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }
}
