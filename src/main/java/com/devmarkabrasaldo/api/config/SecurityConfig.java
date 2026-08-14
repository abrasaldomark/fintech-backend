package com.devmarkabrasaldo.api.config;

import com.devmarkabrasaldo.api.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration // Tells Spring: "Hey, this class contains settings/configurations!"
@EnableWebSecurity // Turns on Spring Security for our entire app
public class SecurityConfig {

    // This tells Spring to inject our custom JwtAuthenticationFilter into this class.
    private final JwtAuthenticationFilter jwtAuthFilter;
    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    // A @Bean is a tool we create and give to Spring Boot so it can use it anywhere in the app.
    // In this case, we are creating a PasswordEncoder using the "BCrypt" algorithm.
    // Whenever we save a user to the database, we will use this to scramble their password!
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // This is the core "Rulebook" for our app's security.
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // CSRF (Cross-Site Request Forgery) is a defense for apps that use standard website cookies.
                // Since our Flutter app will use JWTs instead of cookies, we can safely disable this.
                .csrf(AbstractHttpConfigurer::disable)

                // Here we define the actual rules for who can access which URLs
                .authorizeHttpRequests(auth -> auth
                        // Allow access to auth endpoints AND Swagger documentation
                        .requestMatchers("/api/auth/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Everything else requires a token
                        .anyRequest().authenticated()
                )

                // This tells Spring to use our custom bouncer (JwtAuthenticationFilter) 
                // BEFORE it uses its own default authentication filter. 
                // We do this so we can intercept the token, read it, and tell Spring who is logged in!
                .addFilterBefore(jwtAuthFilter, org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)

                // "Session Management" controls how the server remembers users.
                // "STATELESS" means the server will NOT remember who is logged in.
                // The server forces the Flutter app to send the JWT token with EVERY single request.
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                );

        // Finally, build this rulebook and give it to Spring Security
        return http.build();
    }
}
