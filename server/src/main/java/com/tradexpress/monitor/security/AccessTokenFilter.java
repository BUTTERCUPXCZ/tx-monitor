package com.tradexpress.monitor.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Signs a request in when it carries a valid {@code Authorization: Bearer} token. */
class AccessTokenFilter extends OncePerRequestFilter {
  private static final String PREFIX = "Bearer ";

  private final AccountService accounts;

  AccessTokenFilter(AccountService accounts) {
    this.accounts = accounts;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (header != null && header.startsWith(PREFIX)) {
      accounts.find(header.substring(PREFIX.length())).ifPresent(AccessTokenFilter::signIn);
    }
    chain.doFilter(request, response);
  }

  private static void signIn(SignedIn person) {
    var role = new SimpleGrantedAuthority("ROLE_" + person.role());
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated(person, null, List.of(role)));
    SecurityContextHolder.setContext(context);
  }
}
