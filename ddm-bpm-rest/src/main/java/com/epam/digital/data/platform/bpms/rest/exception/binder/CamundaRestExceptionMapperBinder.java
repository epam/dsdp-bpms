/*
 * Copyright 2024 EPAM Systems.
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

package com.epam.digital.data.platform.bpms.rest.exception.binder;

import com.epam.digital.data.platform.bpms.rest.exception.mapper.CamundaRestExceptionMapper;
import jakarta.inject.Singleton;
import org.camunda.bpm.engine.rest.exception.RestExceptionHandler;
import org.glassfish.jersey.internal.inject.AbstractBinder;

/**
 * JAX-RS binder that forces to use custom {@link RestExceptionHandler} instead standard Camunda
 * {@link RestExceptionHandler}
 */
public class CamundaRestExceptionMapperBinder extends AbstractBinder {

  @Override
  protected void configure() {
    bind(CamundaRestExceptionMapper.class)
        .to(RestExceptionHandler.class)
        .in(Singleton.class);
  }
}
