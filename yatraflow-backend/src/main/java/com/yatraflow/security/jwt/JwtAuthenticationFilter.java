
package com.yatraflow.security.jwt;

import com.yatraflow.user.entity.User;
import com.yatraflow.user.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String ACCESS_TOKEN_COOKIE = "access_token";

    private final JwtService jwtService;
    private final UserService userService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String uri = request.getRequestURI();

        // JWT filter applies only to REST APIs.
        // Preserve OAuth2 authorization and callback flow.
        return !uri.startsWith("/api/")
                || uri.startsWith("/api/v1/auth/")
                || uri.startsWith("/oauth2/")
                || uri.startsWith("/login/oauth2/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String uri = request.getRequestURI();

        log.debug("JWT authentication started | URI={}", uri);

        /*
         * Important:
         * Do not trust an existing HTTP session authentication
         * for REST API requests.
         *
         * Only a valid JWT can authenticate these requests.
         */
        SecurityContextHolder.setContext(
                SecurityContextHolder.createEmptyContext()
        );

        String token = extractTokenFromRequest(request);

        if (token == null || token.isBlank()) {
            log.debug("JWT missing | URI={}", uri);

            // Continue to Spring Security authorization.
            // Public APIs remain accessible.
            // Protected APIs will receive 401.
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String username = jwtService.extractUsername(token);

            User user = userService.getUserByEmail(username);

            if (!Boolean.TRUE.equals(user.getEnabled())
                    || Boolean.TRUE.equals(user.getAccountLocked())
                    || !jwtService.isTokenValid(token, user)) {

                unauthorized(response);
                return;
            }

            List<SimpleGrantedAuthority> authorities =
                    jwtService.extractRoles(token)
                            .stream()
                            .map(SimpleGrantedAuthority::new)
                            .toList();

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            user,
                            null,
                            authorities
                    );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

            log.debug(
                    "JWT authentication successful | userId={} | URI={}",
                    user.getId(),
                    uri
            );

            filterChain.doFilter(request, response);

        } catch (RuntimeException ex) {

            log.debug(
                    "JWT authentication failed | URI={}",
                    uri,
                    ex
            );

            SecurityContextHolder.clearContext();
            unauthorized(response);
        }
    }

    private String extractTokenFromRequest(HttpServletRequest request) {

        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader != null
                && authorizationHeader.startsWith("Bearer ")) {
            return authorizationHeader.substring(7);
        }

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        return Arrays.stream(cookies)
                .filter(cookie -> ACCESS_TOKEN_COOKIE.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private void unauthorized(HttpServletResponse response)
            throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"error\":\"Unauthorized\",\"message\":\"Invalid or expired authentication token.\"}"
        );
    }
}
