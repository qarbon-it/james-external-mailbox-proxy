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

package org.apache.james.mailbox.restapi.client;

import java.io.IOException;
import java.util.List;

import jakarta.inject.Inject;

import org.apache.http.HttpEntity;
import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.apache.james.mailbox.restapi.RestApiProxyConfiguration;
import org.apache.james.mailbox.restapi.model.ExternalAttachment;
import org.apache.james.mailbox.restapi.model.ExternalMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * HTTP implementation of RestApiClient using Apache HttpComponents.
 */
public class HttpRestApiClient implements RestApiClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(HttpRestApiClient.class);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String authToken;

    @Inject
    public HttpRestApiClient(RestApiProxyConfiguration configuration) {
        this.httpClient = HttpClients.createDefault();
        this.objectMapper = new ObjectMapper();
        this.baseUrl = configuration.getBaseUrl();
        this.authToken = configuration.getAuthToken();
    }

    // Constructor for testing with custom HttpClient
    public HttpRestApiClient(HttpClient httpClient, RestApiProxyConfiguration configuration) {
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
        this.baseUrl = configuration.getBaseUrl();
        this.authToken = configuration.getAuthToken();
    }

    @Override
    public List<ExternalMessage> fetchMessageList(String mailboxId, int limit, int offset) {
        String url = String.format("%s/mailboxes/%s/messages?limit=%d&offset=%d",
                baseUrl, mailboxId, limit, offset);

        try {
            String response = executeGetRequest(url);
            return objectMapper.readValue(response, new TypeReference<List<ExternalMessage>>() {
            });
        } catch (Exception e) {
            LOGGER.error("Failed to fetch message list for mailbox: {}", mailboxId, e);
            throw new RuntimeException("Failed to fetch message list", e);
        }
    }

    @Override
    public ExternalMessage fetchMessageDetails(String messageId) {
        String url = String.format("%s/messages/%s", baseUrl, messageId);

        try {
            String response = executeGetRequest(url);
            return objectMapper.readValue(response, ExternalMessage.class);
        } catch (Exception e) {
            LOGGER.error("Failed to fetch message details for message: {}", messageId, e);
            throw new RuntimeException("Failed to fetch message details", e);
        }
    }

    @Override
    public List<ExternalAttachment> fetchMessageAttachments(String messageId) {
        String url = String.format("%s/messages/%s/attachments", baseUrl, messageId);

        try {
            String response = executeGetRequest(url);
            return objectMapper.readValue(response, new TypeReference<List<ExternalAttachment>>() {
            });
        } catch (Exception e) {
            LOGGER.error("Failed to fetch attachments for message: {}", messageId, e);
            throw new RuntimeException("Failed to fetch message attachments", e);
        }
    }

    private String executeGetRequest(String url) throws IOException {
        HttpGet httpGet = new HttpGet(url);

        // Add authorization header if token is provided
        if (authToken != null && !authToken.isEmpty()) {
            httpGet.setHeader("Authorization", "Bearer " + authToken);
        }

        // Add content type header
        httpGet.setHeader("Content-Type", "application/json");
        httpGet.setHeader("Accept", "application/json");

        LOGGER.debug("Executing GET request to: {}", url);

        HttpResponse response = httpClient.execute(httpGet);
        HttpEntity entity = response.getEntity();

        if (response.getStatusLine().getStatusCode() != 200) {
            String errorMessage = String.format("HTTP request failed with status: %d, reason: %s",
                    response.getStatusLine().getStatusCode(),
                    response.getStatusLine().getReasonPhrase());
            LOGGER.error(errorMessage);
            throw new RuntimeException(errorMessage);
        }

        if (entity != null) {
            String result = EntityUtils.toString(entity);
            LOGGER.debug("Received response: {}", result);
            return result;
        } else {
            throw new RuntimeException("Empty response received from REST API");
        }
    }
}
