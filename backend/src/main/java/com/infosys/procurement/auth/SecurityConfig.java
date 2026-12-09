package com.infosys.procurement.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;
    private final ObjectMapper objectMapper;

    @Value("${cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
    private String allowedOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthFilter,
            AuthenticationProvider authenticationProvider,
            ObjectMapper objectMapper
    ) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.authenticationProvider = authenticationProvider;
        this.objectMapper = objectMapper;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(response.getOutputStream(), Map.of(
                        "error", "Unauthorized",
                        "message", authException.getMessage() != null ? authException.getMessage() : "Full authentication is required to access this resource",
                        "status", 401
                    ));
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(response.getOutputStream(), Map.of(
                        "error", "Forbidden",
                        "message", "You do not have permission to access this resource",
                        "status", 403
                    ));
                })
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/api/health", "/error").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Suppliers: Procurement & Admin can modify; Authenticated roles can view
                .requestMatchers(HttpMethod.GET, "/api/suppliers/**").hasAnyRole("EMPLOYEE", "APPROVER", "PROCUREMENT", "ADMIN")
                .requestMatchers("/api/suppliers/**").hasAnyRole("PROCUREMENT", "ADMIN")

                // Requisitions:
                // Approvals restricted to APPROVER and ADMIN
                .requestMatchers(HttpMethod.POST, "/api/requisitions/*/approve", "/api/requisitions/*/reject").hasAnyRole("APPROVER", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/requisitions/*/escalate").authenticated()
                // Requisition creation and submission permitted for EMPLOYEE, PROCUREMENT, and ADMIN
                .requestMatchers(HttpMethod.POST, "/api/requisitions", "/api/requisitions/*/submit").hasAnyRole("EMPLOYEE", "PROCUREMENT", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/requisitions/**").hasAnyRole("EMPLOYEE", "PROCUREMENT", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/requisitions/**").hasAnyRole("EMPLOYEE", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/requisitions/**").authenticated()

                // Purchase Orders: Procurement and Admin can create & modify; Authenticated roles can view
                .requestMatchers(HttpMethod.GET, "/api/purchase-orders/**").authenticated()
                .requestMatchers("/api/purchase-orders/**").hasAnyRole("PROCUREMENT", "ADMIN")

                // Reports & Analytics: Authenticated roles can view and export reports
                .requestMatchers("/api/reports/**").hasAnyRole("EMPLOYEE", "APPROVER", "PROCUREMENT", "ADMIN")

                // Master Data: Departments, Categories, and Workflow Settings
                .requestMatchers(HttpMethod.GET, "/api/departments/**", "/api/categories/**", "/api/settings/**").authenticated()
                .requestMatchers("/api/departments/**", "/api/categories/**").hasAnyRole("PROCUREMENT", "ADMIN")
                .requestMatchers("/api/settings/**").hasRole("ADMIN")

                // User & Access Management + Audit Logs + Notifications
                .requestMatchers("/api/users/**").hasRole("ADMIN")
                .requestMatchers("/api/audit-logs/**").hasAnyRole("ADMIN", "APPROVER", "PROCUREMENT")
                .requestMatchers("/api/notifications/**").authenticated()

                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());

        if (origins.contains("*")) {
            configuration.setAllowedOriginPatterns(List.of("*"));
        } else {
            configuration.setAllowedOrigins(origins);
        }

        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
