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

package org.apache.james.mailbox.restapi.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Date;
import java.util.List;

import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MessageAttachmentMetadata;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.model.TestId;
import org.apache.james.mailbox.model.TestMessageId;
import org.apache.james.mailbox.restapi.model.ExternalAttachment;
import org.apache.james.mailbox.restapi.model.ExternalMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test class for RestApiMessageAdapter.
 */
class RestApiMessageAdapterTest {

    private RestApiMessageAdapter adapter;
    private MessageId testMessageId;
    private MessageId.Factory messageIdFactory;
    private MailboxId.Factory mailboxIdFactory;

    @BeforeEach
    void setUp() {
        messageIdFactory = new TestMessageId.Factory();
        mailboxIdFactory = new TestId.Factory();
        adapter = new RestApiMessageAdapter(messageIdFactory, mailboxIdFactory);
        testMessageId = TestMessageId.of(123L);
    }

    @Test
    void shouldConvertExternalAttachmentToMessageAttachmentMetadata() {
        // Given
        ExternalAttachment externalAttachment = new ExternalAttachment(
                "attachment-123",
                "document.pdf",
                "application/pdf",
                1024L,
                "https://api.example.com/attachments/attachment-123"
        );

        // When
        MessageAttachmentMetadata result = adapter.convertToAttachmentMetadata(externalAttachment, testMessageId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAttachment().getAttachmentId().getId()).isEqualTo("attachment-123");
        assertThat(result.getName()).hasValue("document.pdf");
        assertThat(result.getAttachment().getType().asString()).isEqualTo("application/pdf");
        assertThat(result.getAttachment().getSize()).isEqualTo(1024L);
        assertThat(result.isInline()).isFalse();
    }

    @Test
    void shouldConvertExternalMessageToAttachmentMetadataList() {
        // Given
        ExternalAttachment attachment1 = new ExternalAttachment(
                "att-1", "file1.txt", "text/plain", 100L, "url1"
        );
        ExternalAttachment attachment2 = new ExternalAttachment(
                "att-2", "file2.jpg", "image/jpeg", 200L, "url2"
        );

        ExternalMessage externalMessage = new ExternalMessage(
                "msg-123",
                "Test Subject",
                "sender@example.com",
                "recipient@example.com",
                new Date(),
                "Test content",
                List.of(attachment1, attachment2)
        );

        // When
        List<MessageAttachmentMetadata> result = adapter.convertToAttachmentMetadata(externalMessage, testMessageId);

        // Then
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getAttachment().getAttachmentId().getId()).isEqualTo("att-1");
        assertThat(result.get(1).getAttachment().getAttachmentId().getId()).isEqualTo("att-2");
    }

    @Test
    void shouldHandleExternalMessageWithNoAttachments() {
        // Given
        ExternalMessage externalMessage = new ExternalMessage(
                "msg-123",
                "Test Subject",
                "sender@example.com",
                "recipient@example.com",
                new Date(),
                "Test content",
                null
        );

        // When
        List<MessageAttachmentMetadata> result = adapter.convertToAttachmentMetadata(externalMessage, testMessageId);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void shouldConvertMessageContent() {
        // Given
        Date testDate = new Date();
        ExternalMessage externalMessage = new ExternalMessage(
                "msg-123",
                "Test Subject",
                "sender@example.com",
                "recipient@example.com",
                testDate,
                "This is the message body",
                null
        );

        // When
        String result = adapter.convertMessageContent(externalMessage);

        // Then
        assertThat(result).contains("From: sender@example.com");
        assertThat(result).contains("To: recipient@example.com");
        assertThat(result).contains("Subject: Test Subject");
        assertThat(result).contains("Date: " + testDate);
        assertThat(result).contains("This is the message body");
    }

    @Test
    void shouldCreateMessageIdFromExternalId() {
        // Given
        String externalId = "456";

        // When
        MessageId result = adapter.createMessageId(externalId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.serialize()).isEqualTo(externalId);
    }

    @Test
    void shouldCreateMailboxIdFromExternalId() {
        // Given
        String externalMailboxId = "789";

        // When
        var result = adapter.createMailboxId(externalMailboxId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.serialize()).isEqualTo(externalMailboxId);
    }
}
