/*
 * Copyright 2024-2025 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.epam.digital.data.platform.bpm.observation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpResponse;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.actuate.autoconfigure.tracing.OpenTelemetryAutoConfiguration;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = Application.class)
@ActiveProfiles("test")
@AutoConfigureEmbeddedDatabase(provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@AutoConfigureObservability
@Import(OpenTelemetryAutoConfiguration.class)
public abstract class BaseIT {

  private static final String URI_FORMAT = "http://localhost:%d%s";

  private final HttpClient httpClient;

  @LocalServerPort
  private int port;

  protected BaseIT() {
    this.httpClient = HttpClient.newHttpClient();
  }

  private HttpResponse<String> sendHttpReuquest(HttpRequest request) {
    HttpResponse<String> result = null;
    try {
      result = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (InterruptedException exc) {
      Thread.currentThread().interrupt();
    } catch (IOException exc) {
      throw new IllegalStateException("Network error", exc);
    }
    return result;
  }

  protected String sendGet(String query) {
    var request = HttpRequest.newBuilder().GET()
        .uri(URI.create(String.format(URI_FORMAT, port, query))).build();
    return sendHttpReuquest(request).body();
  }

  protected HttpResponse<String> sendGet(String query, Iterable<Pair<String, String>> headers) {
    var builder =
        HttpRequest.newBuilder().GET().uri(URI.create(String.format(URI_FORMAT, port, query)));
    for (var header : headers) {
      builder = builder.header(header.getLeft(), header.getRight());
    }
    return sendHttpReuquest(builder.build());
  }

  protected HttpResponse<String> sendPost(String query, BodyPublisher body,
      Iterable<Pair<String, String>> headers) {
    var builder =
        HttpRequest.newBuilder().POST(body).uri(URI.create(String.format(URI_FORMAT, port, query)));
    for (var header : headers) {
      builder = builder.header(header.getLeft(), header.getRight());
    }
    return sendHttpReuquest(builder.build());
  }

}
