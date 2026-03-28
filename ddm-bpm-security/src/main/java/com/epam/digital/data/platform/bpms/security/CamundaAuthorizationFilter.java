/*
 * Copyright 2021 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.bpms.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringEscapeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.HtmlUtils;

/**
 * The class extends {@link OncePerRequestFilter} class and represents a filter that sets camunda
 * authorizations for authenticated user.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "platform.security", name = "enabled", havingValue = "true", matchIfMissing = true)
@Order(1)
public class CamundaAuthorizationFilter extends OncePerRequestFilter {

  private final CamundaAuthProvider camundaAuthProvider;

  @Value("${platform.security.external-task-role:external-task-fetcher}")
  private String externalTaskUserRole;

  @Override
  protected void doFilterInternal(HttpServletRequest httpServletRequest,
                                  HttpServletResponse httpServletResponse, FilterChain filterChain)
      throws ServletException, IOException {
    try {
      Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

      // Handle access restriction for external task endpoint
      if (httpServletRequest.getRequestURI().endsWith("/api/external-task/fetchAndLock")
          && (authentication == null || !hasRole(authentication, externalTaskUserRole))) {
        httpServletResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
        httpServletResponse.getWriter().write(HtmlUtils.htmlEscape(
            "Access denied: This endpoint can only be accessed by users with "
                + externalTaskUserRole + " role"));
        return;
      }

      camundaAuthProvider.createAuthentication(authentication);
      filterChain.doFilter(httpServletRequest, httpServletResponse);
    } finally {
      camundaAuthProvider.clearAuthentication();
    }
  }

  /**
   * Check if authentication has a specific role
   *
   * @param authentication The authentication object
   * @param role           The role to check
   * @return true if the authentication has the role, false otherwise
   */
  private boolean hasRole(Authentication authentication, String role) {
    return authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .anyMatch(authority -> authority.equals(role));
  }
}