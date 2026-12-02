package com.epam.digital.data.platform.el.juel.it.config;

import com.epam.digital.data.platform.storage.context.model.ApplicationContextType;
import com.epam.digital.data.platform.storage.context.repository.ApplicationContextRepository;
import com.epam.digital.data.platform.storage.context.service.ApplicationContextService;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class ExternalContextConfig {

  @Bean
  @Primary
  public ApplicationContextService createApplicationContextService() {

    var repositories = new EnumMap<ApplicationContextType, ApplicationContextRepository>
        (ApplicationContextType.class);
    repositories.put(ApplicationContextType.VARS, new MockserviceExternalContext());
    repositories.put(ApplicationContextType.STEPS, new MockserviceExternalContext());
    return new ApplicationContextService(repositories);
  }

  public static class MockserviceExternalContext implements ApplicationContextRepository {
    private final Map<String, Object> storage = new HashMap<>();

    @Override
    public <T> void put(@NonNull String contextId, @NonNull String entryName, T value) {
      storage.put(contextId + entryName, value);
    }

    @Override
    public <T> Optional<T> get(@NonNull String contextId, @NonNull String entryName) {
      if (!storage.containsKey(contextId + entryName)) {
        return Optional.empty();
      }
      return Optional.of((T) storage.get(contextId + entryName));
    }

    @Override
    public Map<String, Object> getAll(@NonNull String contextId) {
      return storage;
    }

    @Override
    public boolean delete(@NonNull String contextId, @NonNull String entryName) {
      storage.remove(contextId + entryName);
      return true;
    }

    @Override
    public boolean deleteAll(@NonNull String contextId) {
      storage.keySet().removeIf(key -> key.contains(contextId));
      return true;
    }

    @Override
    public boolean exists(@NonNull String contextId, @NonNull String entryName) {
      return storage.containsKey(contextId + entryName);
    }
  }
}
