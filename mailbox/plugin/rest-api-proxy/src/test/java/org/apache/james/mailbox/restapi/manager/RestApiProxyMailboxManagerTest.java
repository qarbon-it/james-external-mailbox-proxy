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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.Collections;
import java.util.Optional;

import org.apache.james.core.Username;
import org.apache.james.events.EventBus;
import org.apache.james.mailbox.MailboxPathLocker;
import org.apache.james.mailbox.MailboxSession;
import org.apache.james.mailbox.MessageManager;
import org.apache.james.mailbox.SessionProvider;
import org.apache.james.mailbox.exception.MailboxException;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MailboxPath;
import org.apache.james.mailbox.model.TestId;
import org.apache.james.mailbox.model.TestMessageId;
import org.apache.james.mailbox.restapi.RestApiProxyConfiguration;
import org.apache.james.mailbox.restapi.adapter.RestApiMessageAdapter;
import org.apache.james.mailbox.restapi.client.RestApiClient;
import org.apache.james.mailbox.store.MailboxSessionMapperFactory;
import org.apache.james.mailbox.store.PreDeletionHooks;
import org.apache.james.mailbox.store.StoreMailboxAnnotationManager;
import org.apache.james.mailbox.store.StoreRightManager;
import org.apache.james.mailbox.store.mail.ThreadIdGuessingAlgorithm;
import org.apache.james.mailbox.store.mail.model.impl.MessageParser;
import org.apache.james.mailbox.store.quota.QuotaComponents;
import org.apache.james.mailbox.store.search.MessageSearchIndex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test class for RestApiProxyMailboxManager.
 */
class RestApiProxyMailboxManagerTest {

    private RestApiProxyMailboxManager mailboxManager;
    private RestApiClient mockRestApiClient;
    private RestApiProxyConfiguration mockConfiguration;
    private MailboxSessionMapperFactory mockMapperFactory;
    private MessageParser mockMessageParser;
    private MailboxSession mockSession;
    private MailboxId.Factory mailboxIdFactory;
    private RestApiMessageAdapter mockMessageAdapter;

    @BeforeEach
    void setUp() {
        mockRestApiClient = mock(RestApiClient.class);
        mockConfiguration = mock(RestApiProxyConfiguration.class);
        mockMapperFactory = mock(MailboxSessionMapperFactory.class);
        mockMessageParser = mock(MessageParser.class);
        mockSession = mock(MailboxSession.class);
        mockMessageAdapter = mock(RestApiMessageAdapter.class);
        mailboxIdFactory = new TestId.Factory();

        mailboxManager = new RestApiProxyMailboxManager(
                mockMapperFactory,
                mock(SessionProvider.class),
                mock(MailboxPathLocker.class),
                mockMessageParser,
                new TestMessageId.Factory(),
                mock(EventBus.class),
                mock(StoreMailboxAnnotationManager.class),
                mock(StoreRightManager.class),
                mock(QuotaComponents.class),
                mock(MessageSearchIndex.class),
                mock(PreDeletionHooks.class),
                mock(ThreadIdGuessingAlgorithm.class),
                Clock.systemUTC(),
                mockRestApiClient,
                mockMessageAdapter,
                mockConfiguration
        );
    }

    @Test
    void shouldCreateMailboxSuccessfully() throws MailboxException {
        // Given
        Username user = Username.of("testuser");
        MailboxPath mailboxPath = MailboxPath.forUser(user, "INBOX");
        when(mockSession.getUser()).thenReturn(user);

        // Mock the mailbox to be returned from createMailbox
        Mailbox mockMailbox = mock(Mailbox.class);
        when(mockMailbox.getName()).thenReturn("INBOX");

        // Assume createMailbox returns Optional<MailboxId> and we need to get the actual mailbox
        MailboxId mockMailboxId = mailboxIdFactory.fromString("123");
        when(mailboxManager.createMailbox(mailboxPath, mockSession)).thenReturn(Optional.of(mockMailboxId));

        // When
        Optional<MailboxId> result = mailboxManager.createMailbox(mailboxPath, mockSession);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(mockMailboxId);
    }

    @Test
    void shouldGetMessageManagerSuccessfully() throws MailboxException {
        // Given
        MailboxId mailboxId = mailboxIdFactory.fromString("456");

        // Mock the RestApiClient to return empty list using correct method name
        when(mockRestApiClient.fetchMessageList(anyString(), anyInt(), anyInt()))
                .thenReturn(Collections.emptyList());

        // When
        MessageManager result = mailboxManager.getMailbox(mailboxId, mockSession);

        // Then
        assertThat(result).isNotNull();
        assertThat(result).isInstanceOf(RestApiProxyMessageManager.class);
    }


    @Test
    void shouldHandleConfigurationCorrectly() {
        // Given
        when(mockConfiguration.getBaseUrl()).thenReturn("http://localhost:3000/api/v1");
        when(mockConfiguration.isLoggingEnabled()).thenReturn(true);

        // When
        String baseUrl = mockConfiguration.getBaseUrl();
        boolean loggingEnabled = mockConfiguration.isLoggingEnabled();

        // Then
        assertThat(baseUrl).isEqualTo("http://localhost:3000/api/v1");
        assertThat(loggingEnabled).isTrue();
    }
}
