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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.apache.james.events.EventBus;
import org.apache.james.mailbox.MailboxPathLocker;
import org.apache.james.mailbox.MailboxSession;
import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.model.SearchQuery;
import org.apache.james.mailbox.model.TestId;
import org.apache.james.mailbox.model.TestMessageId;
import org.apache.james.mailbox.quota.QuotaManager;
import org.apache.james.mailbox.quota.QuotaRootResolver;
import org.apache.james.mailbox.restapi.RestApiProxyConfiguration;
import org.apache.james.mailbox.restapi.adapter.RestApiMessageAdapter;
import org.apache.james.mailbox.restapi.client.RestApiClient;
import org.apache.james.mailbox.restapi.model.ExternalAttachment;
import org.apache.james.mailbox.restapi.model.ExternalMessage;
import org.apache.james.mailbox.store.BatchSizes;
import org.apache.james.mailbox.store.MailboxSessionMapperFactory;
import org.apache.james.mailbox.store.PreDeletionHooks;
import org.apache.james.mailbox.store.StoreRightManager;
import org.apache.james.mailbox.store.mail.AttachmentMapperFactory;
import org.apache.james.mailbox.store.mail.ThreadIdGuessingAlgorithm;
import org.apache.james.mailbox.store.mail.model.impl.MessageParser;
import org.apache.james.mailbox.store.search.MessageSearchIndex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import reactor.core.publisher.Flux;

/**
 * Test class for RestApiProxyMessageManager.
 */
class RestApiProxyMessageManagerTest {

    private RestApiProxyMessageManager messageManager;
    private RestApiClient mockRestApiClient;
    private RestApiMessageAdapter messageAdapter;
    private MailboxSession mockSession;
    private Mailbox mockMailbox;
    private MailboxId testMailboxId;
    private MailboxSessionMapperFactory mockMapperFactory;
    private AttachmentMapperFactory mockAttachmentMapperFactory;

    @BeforeEach
    void setUp() {
        mockRestApiClient = mock(RestApiClient.class);
        mockSession = mock(MailboxSession.class);
        mockMailbox = mock(Mailbox.class);

        testMailboxId = new TestId.Factory().fromString("1");
        when(mockMailbox.getMailboxId()).thenReturn(testMailboxId);
        when(mockMailbox.getName()).thenReturn("INBOX");

        // Create mocks for mapper factories
        mockMapperFactory = mock(MailboxSessionMapperFactory.class);
        mockAttachmentMapperFactory = mock(AttachmentMapperFactory.class);

        // Create real adapter with proper factories
        MessageId.Factory messageIdFactory = new TestMessageId.Factory();
        MailboxId.Factory mailboxIdFactory = new TestId.Factory();
        messageAdapter = new RestApiMessageAdapter(messageIdFactory, mailboxIdFactory);

        // Create a combined mock that implements both interfaces
        MailboxSessionMapperFactory combinedMapperFactory = mock(MailboxSessionMapperFactory.class, 
            org.mockito.Mockito.withSettings().extraInterfaces(AttachmentMapperFactory.class));

        messageManager = new RestApiProxyMessageManager(
                combinedMapperFactory,
                mock(MessageSearchIndex.class),
                mock(EventBus.class),
                mock(MailboxPathLocker.class),
                mockMailbox,
                mock(QuotaManager.class),
                mock(QuotaRootResolver.class),
                mock(MessageParser.class),
                messageIdFactory,
                mock(BatchSizes.class),
                mock(StoreRightManager.class),
                mock(PreDeletionHooks.class),
                mock(ThreadIdGuessingAlgorithm.class),
                Clock.systemUTC(),
                mockRestApiClient,
                messageAdapter,
                mock(RestApiProxyConfiguration.class)
        );
    }

    @Test
    void shouldHandleMessageIdsWithUnderscoresInSearch() {
        // Given - Create messages with the exact structure from the issue
        List<ExternalMessage> externalMessages = createMessagesFromIssueExample();

        when(mockRestApiClient.fetchMessageList(anyString(), anyInt(), anyInt()))
                .thenReturn(externalMessages);

        // When
        Flux<MessageUid> result = messageManager.search(mock(SearchQuery.class), mockSession);

        // Then - Should not throw NumberFormatException
        List<MessageUid> uids = result.collectList().block();
        assertThat(uids).isNotNull();
        assertThat(uids).hasSize(10); // Should have 10 messages from the example
    }

    @Test
    void shouldConvertMessageIdToUidCorrectly() {
        // Test the specific method that's causing the issue
        String messageId = "msg_000001";

        // This should not throw NumberFormatException
        Long uid = messageAdapter.convertMessageIdToUid(messageId);

        assertThat(uid).isNotNull();
        assertThat(uid).isPositive();

        // Test with different formats
        assertThat(messageAdapter.convertMessageIdToUid("msg_000002")).isEqualTo(2L);
        assertThat(messageAdapter.convertMessageIdToUid("msg_000010")).isEqualTo(10L);

        // Test fallback to hash for non-numeric parts
        Long hashUid = messageAdapter.convertMessageIdToUid("msg_abc123");
        assertThat(hashUid).isNotNull();
        assertThat(hashUid).isPositive();
    }

    @Test
    void shouldHandleNullMessageId() {
        assertThatThrownBy(() -> messageAdapter.convertMessageIdToUid(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("External message ID cannot be null");
    }

    @Test
    void shouldHandleMessageIdWithoutUnderscore() {
        // Test message IDs that don't follow the pattern
        String messageId = "simple123";
        Long uid = messageAdapter.convertMessageIdToUid(messageId);

        assertThat(uid).isNotNull();
        assertThat(uid).isPositive();
    }

    @Test
    void shouldReproduceOriginalError() {
        // Try to reproduce the exact error from the stack trace
        String messageId = "msg_000001";

        // This should fail if we try to parse the entire string as Long
        assertThatThrownBy(() -> Long.parseLong(messageId))
                .isInstanceOf(NumberFormatException.class)
                .hasMessage("For input string: \"msg_000001\"");

        // But our adapter should handle it correctly
        Long uid = messageAdapter.convertMessageIdToUid(messageId);
        assertThat(uid).isEqualTo(1L);
    }

    @Test
    void shouldHandleVariousMessageIdFormats() {
        // Test various message ID formats that might appear in real scenarios

        // Standard format from the issue
        assertThat(messageAdapter.convertMessageIdToUid("msg_000001")).isEqualTo(1L);
        assertThat(messageAdapter.convertMessageIdToUid("msg_000010")).isEqualTo(10L);
        assertThat(messageAdapter.convertMessageIdToUid("msg_123456")).isEqualTo(123456L);

        // Different prefixes
        assertThat(messageAdapter.convertMessageIdToUid("message_000001")).isEqualTo(1L);
        assertThat(messageAdapter.convertMessageIdToUid("email_000001")).isEqualTo(1L);

        // Multiple underscores - should take the last part
        assertThat(messageAdapter.convertMessageIdToUid("prefix_sub_000001")).isEqualTo(1L);

        // Non-numeric suffix - should fall back to hash
        Long hashUid1 = messageAdapter.convertMessageIdToUid("msg_abc123");
        Long hashUid2 = messageAdapter.convertMessageIdToUid("msg_xyz789");
        assertThat(hashUid1).isNotNull().isPositive();
        assertThat(hashUid2).isNotNull().isPositive();
        assertThat(hashUid1).isNotEqualTo(hashUid2); // Different strings should have different hashes

        // Same string should always produce same hash
        assertThat(messageAdapter.convertMessageIdToUid("msg_abc123")).isEqualTo(hashUid1);
    }

    @Test
    void shouldHandleEdgeCaseMessageIds() {
        // Edge cases that might cause issues

        // Empty string after underscore
        Long uid1 = messageAdapter.convertMessageIdToUid("msg_");
        assertThat(uid1).isNotNull().isPositive();

        // Only underscore
        Long uid2 = messageAdapter.convertMessageIdToUid("_");
        assertThat(uid2).isNotNull().isPositive();

        // Multiple consecutive underscores
        assertThat(messageAdapter.convertMessageIdToUid("msg__000001")).isEqualTo(1L);

        // Leading zeros should be handled correctly
        assertThat(messageAdapter.convertMessageIdToUid("msg_000001")).isEqualTo(1L);
        assertThat(messageAdapter.convertMessageIdToUid("msg_001")).isEqualTo(1L);
        assertThat(messageAdapter.convertMessageIdToUid("msg_1")).isEqualTo(1L);

        // Large numbers
        assertThat(messageAdapter.convertMessageIdToUid("msg_999999999")).isEqualTo(999999999L);
    }

    private List<ExternalMessage> createMessagesFromIssueExample() {
        return Arrays.asList(
                createExternalMessage("msg_000001", "Welcome to our service!", "team@startup.com", "user@domain.com",
                        "2025-07-04T13:02:21.071Z", "Dear Customer,\n\nYour invoice #12345 is now due. Please process payment at your earliest convenience.\n\nRegards,\nBilling Team",
                        Arrays.asList(
                                new ExternalAttachment("att_x4oo3t7jq", "report.docx", "application/zip", 4646414L, "https://localhost:3000/api/v1/attachments/att_x4oo3t7jq/download"),
                                new ExternalAttachment("att_1zao1i4y8", "image.jpg", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", 1419145L, "https://localhost:3000/api/v1/attachments/att_1zao1i4y8/download"),
                                new ExternalAttachment("att_uiqa9jcra", "contract.pdf", "application/zip", 1273516L, "https://localhost:3000/api/v1/attachments/att_uiqa9jcra/download")
                        )),
                createExternalMessage("msg_000002", "Welcome to our service!", "notifications@platform.com", "user@domain.com",
                        "2025-06-14T18:58:30.703Z", "Hello,\n\nPlease find attached the Q4 progress report. Let me know if you have any questions.\n\nThanks,\nProject Manager",
                        Arrays.asList(
                                new ExternalAttachment("att_7w5mxzhwz", "spreadsheet.xlsx", "image/jpeg", 3330369L, "https://localhost:3000/api/v1/attachments/att_7w5mxzhwz/download"),
                                new ExternalAttachment("att_xl7mx9yg9", "presentation.pptx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", 1402926L, "https://localhost:3000/api/v1/attachments/att_xl7mx9yg9/download")
                        )),
                createExternalMessage("msg_000003", "Project Update - Q4 Progress Report", "alerts@system.com", "user@domain.com",
                        "2025-07-02T16:16:06.918Z", "Dear Customer,\n\nYour invoice #12345 is now due. Please process payment at your earliest convenience.\n\nRegards,\nBilling Team",
                        Arrays.asList(
                                new ExternalAttachment("att_li7vkpz63", "presentation.pptx", "application/zip", 4201644L, "https://localhost:3000/api/v1/attachments/att_li7vkpz63/download")
                        )),
                createExternalMessage("msg_000004", "Welcome to our service!", "admin@company.com", "member@group.com",
                        "2025-06-21T13:08:42.645Z", "Dear Customer,\n\nYour invoice #12345 is now due. Please process payment at your earliest convenience.\n\nRegards,\nBilling Team",
                        Arrays.asList(
                                new ExternalAttachment("att_a94q7c6rw", "report.docx", "application/zip", 2630038L, "https://localhost:3000/api/v1/attachments/att_a94q7c6rw/download"),
                                new ExternalAttachment("att_7x4h25j25", "report.docx", "application/pdf", 1763100L, "https://localhost:3000/api/v1/attachments/att_7x4h25j25/download"),
                                new ExternalAttachment("att_zytalva5j", "presentation.pptx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 3002317L, "https://localhost:3000/api/v1/attachments/att_zytalva5j/download")
                        )),
                createExternalMessage("msg_000005", "Password Reset Request", "admin@company.com", "user@domain.com",
                        "2025-06-15T13:09:17.534Z", "Dear Customer,\n\nYour invoice #12345 is now due. Please process payment at your earliest convenience.\n\nRegards,\nBilling Team",
                        Arrays.asList(
                                new ExternalAttachment("att_zfq85os5k", "invoice.pdf", "application/pdf", 521958L, "https://localhost:3000/api/v1/attachments/att_zfq85os5k/download")
                        )),
                createExternalMessage("msg_000006", "Thank you for your purchase", "admin@company.com", "member@group.com",
                        "2025-06-12T03:13:15.489Z", "You have requested a password reset. Click the link below to reset your password.\n\nIf you did not request this, please ignore this email.\n\nSecurity Team",
                        Arrays.asList()),
                createExternalMessage("msg_000007", "Project Update - Q4 Progress Report", "team@startup.com", "customer@client.com",
                        "2025-06-24T21:19:02.234Z", "Welcome to our service! We are excited to have you on board.\n\nGet started by exploring our features.\n\nBest,\nSupport Team",
                        Arrays.asList(
                                new ExternalAttachment("att_thgbilznk", "invoice.pdf", "application/pdf", 2619597L, "https://localhost:3000/api/v1/attachments/att_thgbilznk/download"),
                                new ExternalAttachment("att_264tijehp", "invoice.pdf", "application/vnd.openxmlformats-officedocument.presentationml.presentation", 3615046L, "https://localhost:3000/api/v1/attachments/att_264tijehp/download")
                        )),
                createExternalMessage("msg_000008", "Password Reset Request", "team@startup.com", "member@group.com",
                        "2025-06-13T17:06:26.510Z", "Dear Team,\n\nThis is a reminder about our weekly team sync meeting scheduled for tomorrow at 2 PM.\n\nBest regards,\nJohn",
                        Arrays.asList()),
                createExternalMessage("msg_000009", "Monthly Newsletter - December 2023", "admin@company.com", "recipient@email.com",
                        "2025-06-18T08:24:54.280Z", "Dear Team,\n\nThis is a reminder about our weekly team sync meeting scheduled for tomorrow at 2 PM.\n\nBest regards,\nJohn",
                        Arrays.asList(
                                new ExternalAttachment("att_4h3grhrrq", "presentation.pptx", "application/zip", 4338109L, "https://localhost:3000/api/v1/attachments/att_4h3grhrrq/download")
                        )),
                createExternalMessage("msg_000010", "Monthly Newsletter - December 2023", "team@startup.com", "user@domain.com",
                        "2025-06-27T12:16:43.364Z", "Welcome to our service! We are excited to have you on board.\n\nGet started by exploring our features.\n\nBest,\nSupport Team",
                        Arrays.asList())
        );
    }

    private ExternalMessage createExternalMessage(String id, String subject, String from, String to, 
                                                String receivedDateStr, String content, List<ExternalAttachment> attachments) {
        Date receivedDate = Date.from(Instant.parse(receivedDateStr));
        return new ExternalMessage(id, subject, from, to, receivedDate, content, attachments);
    }
}
