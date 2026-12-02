package com.epam.digital.data.platform.el.juel.utils;

import com.epam.digital.data.platform.bpms.api.dto.enums.PlatformHttpHeader;
import com.epam.digital.data.platform.starter.security.csrf.CsrfUtil;

import java.util.Map;

public final class JuelUtils {

  private JuelUtils() {
  }

  /**
   * Creates HttpHeaders with the specified access token and XSRF token.
   * Adds the XSRF token to the "Cookie" header and sets the X_ACCESS_TOKEN and X_XSRF_TOKEN headers.
   *
   * @param accessToken the access token to add to the X_ACCESS_TOKEN header
   * @return HttpHeaders with the access token and XSRF token headers added
   */
  public static Map<String, String> createHeaders(String accessToken, String csrfSecret) {
    String requestXsrfToken = CsrfUtil.generateCsrf(csrfSecret);
    return Map.of(
        PlatformHttpHeader.X_ACCESS_TOKEN.getName(), accessToken,
        PlatformHttpHeader.X_XSRF_TOKEN.getName(), requestXsrfToken,
        "Cookie", String.format("%s=%s", "XSRF-TOKEN", requestXsrfToken)
    );
  }
}
