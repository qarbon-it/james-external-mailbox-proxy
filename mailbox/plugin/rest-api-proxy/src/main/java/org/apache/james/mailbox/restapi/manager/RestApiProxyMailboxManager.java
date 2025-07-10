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

package org.apache.james.mailbox.restapi.manager;

import java.time.Clock;
import java.util.EnumSet;

import jakarta.inject.Inject;

import org.apache.james.events.EventBus;
import org.apache.james.mailbox.MailboxManager;
import org.apache.james.mailbox.MailboxPathLocker;
import org.apache.james.mailbox.MailboxSession;
import org.apache.james.mailbox.SessionProvider;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.restapi.RestApiProxyConfiguration;
import org.apache.james.mailbox.restapi.adapter.RestApiMessageAdapter;
import org.apache.james.mailbox.restapi.client.RestApiClient;
import org.apache.james.mailbox.store.MailboxManagerConfiguration;
import org.apache.james.mailbox.store.MailboxSessionMapperFactory;
import org.apache.james.mailbox.store.PreDeletionHooks;
import org.apache.james.mailbox.store.StoreMailboxAnnotationManager;
import org.apache.james.mailbox.store.StoreMailboxManager;
import org.apache.james.mailbox.store.StoreMessageManager;
import org.apache.james.mailbox.store.StoreRightManager;
import org.apache.james.mailbox.store.mail.ThreadIdGuessingAlgorithm;
import org.apache.james.mailbox.store.mail.model.impl.MessageParser;
import org.apache.james.mailbox.store.quota.QuotaComponents;
import org.apache.james.mailbox.store.search.MessageSearchIndex;

/**
 * REST API Proxy implementation of MailboxManager.
 * This manager delegates mailbox operations to an external REST API.
 */
public class RestApiProxyMailboxManager extends StoreMailboxManager {

    public static final EnumSet<MailboxManager.MailboxCapabilities> MAILBOX_CAPABILITIES = EnumSet.of(
            MailboxManager.MailboxCapabilities.Move,
            MailboxManager.MailboxCapabilities.UserFlag,
            MailboxManager.MailboxCapabilities.Namespace,
            MailboxManager.MailboxCapabilities.Annotation,
            MailboxManager.MailboxCapabilities.ACL,
            MailboxManager.MailboxCapabilities.Quota);

    public static final EnumSet<MailboxManager.MessageCapabilities> MESSAGE_CAPABILITIES = EnumSet.of(
            MailboxManager.MessageCapabilities.UniqueID);

    private final RestApiClient restApiClient;
    private final RestApiMessageAdapter messageAdapter;
    private final RestApiProxyConfiguration configuration;

    @Inject
    public RestApiProxyMailboxManager(MailboxSessionMapperFactory mailboxSessionMapperFactory,
                                      SessionProvider sessionProvider,
                                      MailboxPathLocker locker,
                                      MessageParser messageParser,
                                      MessageId.Factory messageIdFactory,
                                      EventBus eventBus,
                                      StoreMailboxAnnotationManager annotationManager,
                                      StoreRightManager storeRightManager,
                                      QuotaComponents quotaComponents,
                                      MessageSearchIndex searchIndex,
                                      PreDeletionHooks preDeletionHooks,
                                      ThreadIdGuessingAlgorithm threadIdGuessingAlgorithm,
                                      Clock clock,
                                      RestApiClient restApiClient,
                                      RestApiMessageAdapter messageAdapter,
                                      RestApiProxyConfiguration configuration) {
        super(mailboxSessionMapperFactory, sessionProvider, locker, messageParser, messageIdFactory,
                annotationManager, eventBus, storeRightManager, quotaComponents, searchIndex,
                MailboxManagerConfiguration.DEFAULT, preDeletionHooks, threadIdGuessingAlgorithm, clock);

        System.out.println("=== CREATING RestApiProxyMailboxManager ===");
        System.out.println("REST API Client: " + restApiClient.getClass().getSimpleName());
        System.out.println("Configuration base URL: " + configuration.getBaseUrl());


        this.restApiClient = restApiClient;
        this.messageAdapter = messageAdapter;
        this.configuration = configuration;
    }

    @Override
    public EnumSet<MailboxManager.MailboxCapabilities> getSupportedMailboxCapabilities() {
        return MAILBOX_CAPABILITIES;
    }

    @Override
    public EnumSet<MailboxManager.MessageCapabilities> getSupportedMessageCapabilities() {
        return MESSAGE_CAPABILITIES;
    }

    @Override
    protected StoreMessageManager createMessageManager(Mailbox mailbox, MailboxSession session) {
        return new RestApiProxyMessageManager(
                getMapperFactory(),
                getMessageSearchIndex(),
                getEventBus(),
                getLocker(),
                mailbox,
                getQuotaComponents().getQuotaManager(),
                getQuotaComponents().getQuotaRootResolver(),
                getMessageParser(),
                getMessageIdFactory(),
                MailboxManagerConfiguration.DEFAULT.getBatchSizes(),
                getStoreRightManager(),
                getPreDeletionHooks(),
                getThreadIdGuessingAlgorithm(),
                getClock(),
                restApiClient,
                messageAdapter,
                configuration);
    }

    public RestApiClient getRestApiClient() {
        return restApiClient;
    }

    public RestApiMessageAdapter getMessageAdapter() {
        return messageAdapter;
    }

    public RestApiProxyConfiguration getConfiguration() {
        return configuration;
    }
}
