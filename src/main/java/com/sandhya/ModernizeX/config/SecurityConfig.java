package com.sandhya.ModernizeX.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final String adminPassword;
    private final String analystPassword;
    private final String viewerPassword;

    public SecurityConfig(
            @Value("${APP_ADMIN_PASSWORD:${app.security.admin-password:admin_dev_pass}}") String adminPassword,
            @Value("${APP_ANALYST_PASSWORD:${app.security.analyst-password:analyst_dev_pass}}") String analystPassword,
            @Value("${APP_VIEWER_PASSWORD:${app.security.viewer-password:viewer_dev_pass}}") String viewerPassword) {
        this.adminPassword = adminPassword;
        this.analystPassword = analystPassword;
        this.viewerPassword = viewerPassword;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        UserDetails admin = User.builder()
                .username("admin")
                .password(passwordEncoder.encode(adminPassword))
                .roles("ADMIN", "ANALYST", "VIEWER")
                .build();

        UserDetails analyst = User.builder()
                .username("analyst")
                .password(passwordEncoder.encode(analystPassword))
                .roles("ANALYST", "VIEWER")
                .build();

        UserDetails viewer = User.builder()
                .username("viewer")
                .password(passwordEncoder.encode(viewerPassword))
                .roles("VIEWER")
                .build();

        return new InMemoryUserDetailsManager(admin, analyst, viewer);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                // Public: static UI, health, openapi docs
                .requestMatchers("/", "/index.html", "/favicon.ico", "/*.css", "/*.js").permitAll()
                .requestMatchers("/actuator/**", "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()

                // ADMIN only operations: Project deletion
                .requestMatchers(HttpMethod.DELETE, "/api/v1/projects/**").hasRole("ADMIN")

                // ANALYST / ADMIN write operations
                .requestMatchers(HttpMethod.POST, "/api/v1/projects").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/projects/*/source/upload").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/projects/*/analyses").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/analyses/*/compatibility-tests").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/expenses/**").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/expenses/**").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/expenses/**").hasAnyRole("ANALYST", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/expenses/**").hasAnyRole("ANALYST", "ADMIN")

                // VIEWER+ operations: Read-only access to projects, analyses, findings, reports, modern expenses
                .requestMatchers(HttpMethod.GET, "/api/v1/**").hasAnyRole("VIEWER", "ANALYST", "ADMIN")

                .anyRequest().authenticated()
            );

        return http.build();
    }
}
