/*
 * Copyright 2022 EPAM Systems.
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
package com.epam.digital.data.platform.bpms.storage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ExternalApplicationContextStorageIT extends BaseIT {

  @Test
  void testStorageMessages(){
    String id = "testId";
    String key = "key";
    String message = "testMessage";

    applicationContextService.vars().put(id,key,message);

    Assertions.assertEquals(message, applicationContextService.vars().get(id,key).orElse(""));
  }


}
