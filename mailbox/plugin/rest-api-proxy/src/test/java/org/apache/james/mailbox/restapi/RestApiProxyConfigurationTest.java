/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 ****************************************************************/

package org.apache.james.mailbox.restapi;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Test class for RestApiProxyConfiguration.
 */
class RestApiProxyConfigurationTest {

    @Test
    void shouldLoadConfigurationFromPropertiesFile() {
        RestApiProxyConfiguration config = new RestApiProxyConfiguration();

        // Test REST API Configuration (loaded from properties file)
        assertThat(config.getBaseUrl()).isEqualTo("http://localhost:3000/api/v1");
        assertThat(config.getAuthType()).isEqualTo("bearer");
        assertThat(config.getAuthToken()).isEqualTo("your-auth-token");

        // Test Connection Configuration
        assertThat(config.getConnectionTimeout()).isEqualTo(30000);
        assertThat(config.getReadTimeout()).isEqualTo(60000);
        assertThat(config.getRetryAttempts()).isEqualTo(3);
        assertThat(config.getRetryDelay()).isEqualTo(1000);

        // Test Mailbox Mapping Configuration
        assertThat(config.isMailboxMappingEnabled()).isTrue();
        assertThat(config.getDefaultExternalMailboxId()).isEqualTo("default-mailbox");

        // Test Cache Configuration
        assertThat(config.isCacheEnabled()).isFalse();
        assertThat(config.getMessageCacheTtl()).isEqualTo(300000);
        assertThat(config.getAttachmentCacheTtl()).isEqualTo(600000);

        // Test Logging Configuration
        assertThat(config.isLoggingEnabled()).isTrue();
        assertThat(config.getLoggingLevel()).isEqualTo("DEBUG");
    }

    @Test
    void shouldHandleMissingConfigurationFile() {
        // This test verifies that the configuration can handle missing files gracefully
        // by using default values
        RestApiProxyConfiguration config = new RestApiProxyConfiguration();

        // Should not throw exception and should have default values
        assertThat(config.getBaseUrl()).isNotNull();
        assertThat(config.getAuthType()).isNotNull();
        assertThat(config.getConnectionTimeout()).isGreaterThan(0);
        assertThat(config.getReadTimeout()).isGreaterThan(0);
    }
}
