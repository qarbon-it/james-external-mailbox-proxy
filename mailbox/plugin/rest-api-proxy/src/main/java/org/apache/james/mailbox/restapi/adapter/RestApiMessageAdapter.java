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

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import jakarta.inject.Inject;

import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.ModSeq;
import org.apache.james.mailbox.model.AttachmentId;
import org.apache.james.mailbox.model.AttachmentMetadata;
import org.apache.james.mailbox.model.Header;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MessageAttachmentMetadata;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.model.MessageMetaData;
import org.apache.james.mailbox.model.StringBackedAttachmentId;
import org.apache.james.mailbox.model.ThreadId;
import org.apache.james.mailbox.restapi.model.ExternalAttachment;
import org.apache.james.mailbox.restapi.model.ExternalMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter for converting external REST API data to Apache James mailbox format.
 */
public class RestApiMessageAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestApiMessageAdapter.class);

    private final MessageId.Factory messageIdFactory;
    private final MailboxId.Factory mailboxIdFactory;

    @Inject
    public RestApiMessageAdapter(MessageId.Factory messageIdFactory, MailboxId.Factory mailboxIdFactory) {
        this.messageIdFactory = messageIdFactory;
        this.mailboxIdFactory = mailboxIdFactory;
    }

    /**
     * Converts an ExternalMessage to MessageAttachmentMetadata list.
     * This is a simplified conversion for Phase 1.
     *
     * @param externalMessage the external message
     * @param messageId       the James MessageId
     * @return list of MessageAttachmentMetadata
     */
    public List<MessageAttachmentMetadata> convertToAttachmentMetadata(ExternalMessage externalMessage, MessageId messageId) {
        if (externalMessage.getAttachments() == null) {
            return List.of();
        }

        return externalMessage.getAttachments().stream()
                .map(attachment -> convertToAttachmentMetadata(attachment, messageId))
                .collect(Collectors.toList());
    }

    /**
     * Converts an ExternalAttachment to MessageAttachmentMetadata.
     *
     * @param externalAttachment the external attachment
     * @param messageId          the James MessageId
     * @return MessageAttachmentMetadata
     */
    public MessageAttachmentMetadata convertToAttachmentMetadata(ExternalAttachment externalAttachment, MessageId messageId) {
        try {
            // Create AttachmentId from external attachment ID
            AttachmentId attachmentId = StringBackedAttachmentId.from(externalAttachment.getId());

            // Create AttachmentMetadata
            AttachmentMetadata attachmentMetadata = AttachmentMetadata.builder()
                    .attachmentId(attachmentId)
                    .messageId(messageId)
                    .type(externalAttachment.getContentType())
                    .size(externalAttachment.getSize())
                    .build();

            // Create MessageAttachmentMetadata
            return MessageAttachmentMetadata.builder()
                    .attachment(attachmentMetadata)
                    .name(externalAttachment.getFilename())
                    .isInline(false) // Default to false for Phase 1
                    .build();

        } catch (Exception e) {
            LOGGER.error("Failed to convert external attachment to MessageAttachmentMetadata: {}",
                    externalAttachment.getId(), e);
            throw new RuntimeException("Failed to convert attachment metadata", e);
        }
    }

    /**
     * Creates a basic MessageMetaData from ExternalMessage.
     * This is a simplified implementation for Phase 1.
     *
     * @param externalMessage the external message
     * @param messageId       the James MessageId
     * @param mailboxId       the James MailboxId
     * @return MessageMetaData
     */
    public MessageMetaData convertToMessageMetaData(ExternalMessage externalMessage, MessageId messageId, MailboxId mailboxId) {
        try {
            // For Phase 1, we'll create basic metadata
            // In a real implementation, you'd need to parse the message content properly

            // Create ThreadId from messageId for Phase 1
            ThreadId threadId = ThreadId.fromBaseMessageId(messageId);

            return new MessageMetaData(
                    MessageUid.of(convertMessageIdToUid(externalMessage.getId())), // Use helper method for UID conversion
                    ModSeq.first(), // Default ModSeq for Phase 1
                    new jakarta.mail.Flags(), // Empty flags for Phase 1
                    externalMessage.getContent() != null ? externalMessage.getContent().length() : 0,
                    externalMessage.getReceivedDate(),
                    Optional.<Date>empty(), // No save date for Phase 1
                    messageId,
                    threadId);

        } catch (Exception e) {
            LOGGER.error("Failed to convert external message to MessageMetaData: {}",
                    externalMessage.getId(), e);
            throw new RuntimeException("Failed to convert message metadata", e);
        }
    }

    /**
     * Converts message content to a simple text format.
     * This is a basic implementation for Phase 1.
     *
     * @param externalMessage the external message
     * @return message content as string
     */
    public String convertMessageContent(ExternalMessage externalMessage) {
        StringBuilder content = new StringBuilder();

        // Add basic headers
        content.append("From: ").append(externalMessage.getFrom()).append("\r\n");
        content.append("To: ").append(externalMessage.getTo()).append("\r\n");
        content.append("Subject: ").append(externalMessage.getSubject()).append("\r\n");
        content.append("Date: ").append(externalMessage.getReceivedDate()).append("\r\n");
        content.append("\r\n");

        // Add body content
        if (externalMessage.getContent() != null) {
            content.append(externalMessage.getContent());
        }

        return content.toString();
    }

    /**
     * Creates a MessageId from external message ID.
     * This handles both numeric IDs and complex formats like "msg_000001".
     *
     * @param externalMessageId the external message ID
     * @return James MessageId
     */
    public MessageId createMessageId(String externalMessageId) {
        // If the external ID is already a valid numeric string, use it directly
        try {
            Long.parseLong(externalMessageId);
            return messageIdFactory.fromString(externalMessageId);
        } catch (NumberFormatException e) {
            // For non-numeric IDs (like "msg_000001"), convert to numeric format
            Long numericId = convertMessageIdToUid(externalMessageId);
            return messageIdFactory.fromString(numericId.toString());
        }
    }

    /**
     * Creates a MailboxId from external mailbox ID.
     * This is a simplified implementation for Phase 1.
     *
     * @param externalMailboxId the external mailbox ID
     * @return James MailboxId
     */
    public MailboxId createMailboxId(String externalMailboxId) {
        // For Phase 1, we'll use a simple string-based MailboxId
        // Using the injected MailboxId factory
        return mailboxIdFactory.fromString(externalMailboxId);
    }

    /**
     * Converts a string message ID to a Long value for MessageUid.
     * This handles string IDs like "msg_000001" by extracting the numeric part
     * or using a hash function for non-numeric suffixes.
     *
     * @param externalMessageId the external message ID string
     * @return Long value for MessageUid
     */
    public Long convertMessageIdToUid(String externalMessageId) {
        System.out.println("convertMessageIdToUid: " + externalMessageId);
        if (externalMessageId == null) {
            throw new IllegalArgumentException("External message ID cannot be null");
        }

        // Try to extract numeric part after the last underscore
        int lastUnderscoreIndex = externalMessageId.lastIndexOf('_');
        if (lastUnderscoreIndex != -1 && lastUnderscoreIndex < externalMessageId.length() - 1) {
            String numericPart = externalMessageId.substring(lastUnderscoreIndex + 1);
            try {
                return Long.parseLong(numericPart);
            } catch (NumberFormatException e) {
                // If the part after underscore is not numeric, fall back to hash
                LOGGER.debug("Non-numeric suffix in message ID: {}, using hash", externalMessageId);
            }
        }

        // Fallback: use hash of the entire string to ensure uniqueness
        // Use absolute value to ensure positive UID
        return Math.abs((long) externalMessageId.hashCode());
    }

    /**
     * Extracts headers from an ExternalMessage.
     * Creates basic email headers from the available fields.
     *
     * @param externalMessage the external message
     * @return List of Header objects
     */
    public List<Header> extractHeaders(ExternalMessage externalMessage) {
        List<Header> headers = new ArrayList<>();

        if (externalMessage.getFrom() != null) {
            headers.add(new Header("From", externalMessage.getFrom()));
        }

        if (externalMessage.getTo() != null) {
            headers.add(new Header("To", externalMessage.getTo()));
        }

        if (externalMessage.getSubject() != null) {
            headers.add(new Header("Subject", externalMessage.getSubject()));
        }

        if (externalMessage.getReceivedDate() != null) {
            headers.add(new Header("Date", externalMessage.getReceivedDate().toString()));
        }

        return headers;
    }
}
