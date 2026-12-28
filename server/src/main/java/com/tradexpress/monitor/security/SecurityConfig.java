package com.tradexpress.monitor.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Everything is for the admin, except health, signing in, connecting an app, and ingest, which
 * checks project keys itself.
 */
@Configuration
public class SecurityConfig {
  @Bean
  SecurityFilterChain security(HttpSecurity http, AccountService accounts) {
    return http.authorizeHttpRequests(requests ->
            requests
                .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR)
                .permitAll()
                // The setup command and the React package hold nothing private.
                .requestMatchers(HttpMethod.GET, "/connect.sh", "/connect/tx-monitor-react.tgz")
                .permitAll()
                .requestMatchers("/health/**", "/v1/logs", "/v1/traces", "/v1/metrics")
                .permitAll()
                .requestMatchers(
                    "/api/v1/account/setup",
                    "/api/v1/account/sign-in",
                    "/api/v1/account/reset-password")
                .permitAll()
                .anyRequest()
                .hasRole("ADMIN"))
        .addFilterBefore(
            new AccessTokenFilter(accounts), UsernamePasswordAuthenticationFilter.class)
        .exceptionHandling(errors ->
            errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
        // No cookies are used, so there is no session to protect against forged requests.
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
        .build();
  }

  /**
   * Passwords are checked in {@link AccountService}; this stops Spring from creating a default one.
   */
  @Bean
  UserDetailsService noUsers() {
    return name -> {
      throw new UsernameNotFoundException("Not used");
    };
  }
}
