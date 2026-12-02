package com.epam.digital.data.platform.bpms.storage.config;

import com.epam.digital.data.platform.integration.idm.service.IdmService;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;
import com.epam.digital.data.platform.client.ExternalContextService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class ExternalFormDataStorageServiceConfigTest {

  @Test
  void shouldReturnApplicationContextService() {
    // Arrange
    ExternalContextService externalContextService = mock(ExternalContextService.class);
    IdmService idmService = mock(IdmService.class);

    ExternalContextServiceConfig config = new ExternalContextServiceConfig();

    // Act
    ApplicationContextService actualService =
        config.applicationContextService(externalContextService, idmService);

    // Assert
    assertNotNull(actualService);
  }
}

