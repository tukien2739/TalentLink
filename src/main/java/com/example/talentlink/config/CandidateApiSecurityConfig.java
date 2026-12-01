package com.example.talentlink.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class CandidateApiSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain candidatesApi(HttpSecurity http, UserDetailsService users,
            @Value("${TALENTLINK_CANDIDATE_API_KEYS:}") String configuration) throws Exception {
        return http.securityMatcher("/api/candidates")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, failure) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"error\":\"MISSING_OR_INVALID_API_KEY\"}");
                }))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/api/candidates").hasRole("PARTNER")
                        .anyRequest().denyAll())
                .addFilterBefore(new PartnerKeyFilter(users, ownersByHash(configuration)), AnonymousAuthenticationFilter.class)
                .build();
    }

    static Map<String, String> ownersByHash(String configuration) {
        Map<String, String> owners = new HashMap<>();
        if (!configuration.isBlank()) {
            for (String entry : configuration.split(",", -1)) {
                String[] pair = entry.strip().split("=", -1);
                if (pair.length != 2 || pair[0].isBlank() || !pair[1].matches("[0-9a-fA-F]{64}")
                        || owners.putIfAbsent(pair[1].toLowerCase(Locale.ROOT), pair[0].strip()) != null) {
                    throw new IllegalArgumentException("Cấu hình API key đối tác không hợp lệ.");
                }
            }
        }
        return Map.copyOf(owners);
    }

    private static final class PartnerKeyFilter extends OncePerRequestFilter {

        private final UserDetailsService users;
        private final Map<String, String> owners;

        private PartnerKeyFilter(UserDetailsService users, Map<String, String> owners) {
            this.users = users;
            this.owners = owners;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            String key = request.getHeader("X-API-Key");
            if (key != null && key.matches("[A-Za-z0-9_-]{43,128}")) {
                String owner = owners.get(hash(key));
                if (owner != null) {
                    authenticate(owner);
                }
            }
            chain.doFilter(request, response);
        }

        private void authenticate(String owner) {
            try {
                var user = users.loadUserByUsername(owner);
                if (user.isAccountNonLocked() && user.isEnabled()
                        && user.getAuthorities().stream().anyMatch(role -> "ROLE_PARTNER".equals(role.getAuthority()))) {
                    var context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                            user.getUsername(), null, user.getAuthorities()));
                    SecurityContextHolder.setContext(context);
                }
            } catch (UsernameNotFoundException ignored) {
                // A revoked or deleted principal is treated like any invalid credential.
            }
        }

        private static String hash(String key) {
            try {
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(key.getBytes(StandardCharsets.US_ASCII)));
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
