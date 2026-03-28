package com.epam.digital.data.platform.bpms.storage.config;


import com.epam.digital.data.platform.integration.idm.service.IdmService;
import com.epam.digital.data.platform.storage.form.factory.StorageServiceFactory;
import com.epam.digital.data.platform.storage.form.service.ApplicationContextService;
import com.epam.digital.data.platform.storage.form.service.ExternalContextService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class ExternalFormDataStorageServiceConfigTest {

  @Test
  void shouldReturnApplicationContextService() {
    StorageServiceFactory factory = mock(StorageServiceFactory.class);
    ExternalContextService externalContextService = mock(ExternalContextService.class);
    IdmService idmService = mock(IdmService.class);

    ApplicationContextService expectedService = mock(ApplicationContextService.class);
    when(factory.applicationExternalContextService(externalContextService, idmService))
        .thenReturn(expectedService);

    ExternalContextServiceConfig config = new ExternalContextServiceConfig();

    ApplicationContextService actualService =
        config.applicationContextService(factory, externalContextService, idmService);

    assertNotNull(actualService);
    assertNotNull(expectedService);
    verify(factory, times(1)).applicationExternalContextService(externalContextService, idmService);
  }
}

