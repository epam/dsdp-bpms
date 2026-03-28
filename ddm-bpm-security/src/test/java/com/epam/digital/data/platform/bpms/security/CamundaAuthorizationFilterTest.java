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

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
public class CamundaAuthorizationFilterTest {

  @InjectMocks
  private CamundaAuthorizationFilter camundaAuthorizationFilter;
  @Mock
  private CamundaAuthProvider camundaAuthProvider;
  @Mock
  private HttpServletRequest httpServletRequest;
  @Mock
  private HttpServletResponse httpServletResponse;
  @Mock
  private FilterChain filterChain;
  @Mock
  private PrintWriter writer;

  @Test
  public void testAuthFilter() throws ServletException, IOException {
    var auth = new UsernamePasswordAuthenticationToken("user", "access_token");
    SecurityContextHolder.getContext().setAuthentication(auth);
    when(httpServletRequest.getRequestURI()).thenReturn("/some/path");

    camundaAuthorizationFilter.doFilterInternal(httpServletRequest, httpServletResponse,
        filterChain);

    verify(camundaAuthProvider, times(1)).createAuthentication(auth);
    verify(camundaAuthProvider, times(1)).clearAuthentication();
  }

  @Test
  public void testNoRequiredRole() throws ServletException, IOException {
    ReflectionTestUtils.setField(camundaAuthorizationFilter, "externalTaskUserRole", "external-task-fetcher");
    var auth = new UsernamePasswordAuthenticationToken("user", "access_token");
    SecurityContextHolder.getContext().setAuthentication(auth);
    when(httpServletRequest.getRequestURI()).thenReturn("/api/external-task/fetchAndLock");
    when(httpServletResponse.getWriter()).thenReturn(writer);

    camundaAuthorizationFilter.doFilterInternal(httpServletRequest, httpServletResponse,
        filterChain);

    verify(writer, times(1))
        .write("Access denied: This endpoint can only be accessed by users with external-task-fetcher role");
  }
}