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

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Configuration class for REST API Proxy settings.
 */
public class RestApiProxyConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestApiProxyConfiguration.class);

    private static final String CONFIG_FILE = "rest-api-proxy.properties";

    // REST API Configuration
    private final String baseUrl;
    private final String authType;
    private final String authToken;

    // Connection Configuration
    private final int connectionTimeout;
    private final int readTimeout;
    private final int retryAttempts;
    private final long retryDelay;

    // Mailbox Mapping Configuration
    private final boolean mailboxMappingEnabled;
    private final String defaultExternalMailboxId;

    // Cache Configuration
    private final boolean cacheEnabled;
    private final long messageCacheTtl;
    private final long attachmentCacheTtl;

    // Logging Configuration
    private final boolean loggingEnabled;
    private final String loggingLevel;

    public RestApiProxyConfiguration() {
        LOGGER.info("=== INITIALIZING REST API PROXY CONFIGURATION ===");

        Properties properties = loadProperties();

        // Initialize REST API Configuration
        this.baseUrl = properties.getProperty("rest.api.base.url", "https://external-api.example.com/api/v1");
        this.authType = properties.getProperty("rest.api.auth.type", "bearer");
        this.authToken = properties.getProperty("rest.api.auth.token", "");

        // Initialize Connection Configuration
        this.connectionTimeout = Integer.parseInt(properties.getProperty("rest.api.timeout.connection", "30000"));
        this.readTimeout = Integer.parseInt(properties.getProperty("rest.api.timeout.read", "60000"));
        this.retryAttempts = Integer.parseInt(properties.getProperty("rest.api.retry.attempts", "3"));
        this.retryDelay = Long.parseLong(properties.getProperty("rest.api.retry.delay", "1000"));

        // Initialize Mailbox Mapping Configuration
        this.mailboxMappingEnabled = Boolean.parseBoolean(properties.getProperty("mailbox.mapping.enabled", "true"));
        this.defaultExternalMailboxId = properties.getProperty("mailbox.mapping.default.external.id", "default-mailbox");

        // Initialize Cache Configuration
        this.cacheEnabled = Boolean.parseBoolean(properties.getProperty("rest.api.cache.enabled", "false"));
        this.messageCacheTtl = Long.parseLong(properties.getProperty("rest.api.cache.message.ttl", "300000"));
        this.attachmentCacheTtl = Long.parseLong(properties.getProperty("rest.api.cache.attachment.ttl", "600000"));

        // Initialize Logging Configuration
        this.loggingEnabled = Boolean.parseBoolean(properties.getProperty("rest.api.logging.enabled", "true"));
        this.loggingLevel = properties.getProperty("rest.api.logging.level", "INFO");

        LOGGER.info("REST API Proxy Configuration loaded successfully");
        LOGGER.info("Base URL: {}, Auth Type: {}, Cache Enabled: {}", baseUrl, authType, cacheEnabled);
    }

    private Properties loadProperties() {
        Properties properties = new Properties();

        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (inputStream != null) {
                properties.load(inputStream);
                LOGGER.info("Loaded configuration from {}", CONFIG_FILE);
            } else {
                LOGGER.warn("Configuration file {} not found, using default values", CONFIG_FILE);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to load configuration file {}, using default values", CONFIG_FILE, e);
        }

        return properties;
    }

    // Getters for REST API Configuration
    public String getBaseUrl() {
        return baseUrl;
    }

    public String getAuthType() {
        return authType;
    }

    public String getAuthToken() {
        return authToken;
    }

    // Getters for Connection Configuration
    public int getConnectionTimeout() {
        return connectionTimeout;
    }

    public int getReadTimeout() {
        return readTimeout;
    }

    public int getRetryAttempts() {
        return retryAttempts;
    }

    public long getRetryDelay() {
        return retryDelay;
    }

    // Getters for Mailbox Mapping Configuration
    public boolean isMailboxMappingEnabled() {
        return mailboxMappingEnabled;
    }

    public String getDefaultExternalMailboxId() {
        return defaultExternalMailboxId;
    }

    // Getters for Cache Configuration
    public boolean isCacheEnabled() {
        return cacheEnabled;
    }

    public long getMessageCacheTtl() {
        return messageCacheTtl;
    }

    public long getAttachmentCacheTtl() {
        return attachmentCacheTtl;
    }

    // Getters for Logging Configuration
    public boolean isLoggingEnabled() {
        return loggingEnabled;
    }

    public String getLoggingLevel() {
        return loggingLevel;
    }
}
