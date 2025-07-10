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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import jakarta.mail.Flags;

import org.apache.james.events.EventBus;
import org.apache.james.mailbox.MailboxPathLocker;
import org.apache.james.mailbox.MailboxSession;
import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.exception.MailboxException;
import org.apache.james.mailbox.model.ComposedMessageIdWithMetaData;
import org.apache.james.mailbox.model.Content;
import org.apache.james.mailbox.model.FetchGroup;
import org.apache.james.mailbox.model.Header;
import org.apache.james.mailbox.model.Mailbox;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.model.MessageMetaData;
import org.apache.james.mailbox.model.MessageRange;
import org.apache.james.mailbox.model.MessageResult;
import org.apache.james.mailbox.model.MessageResultIterator;
import org.apache.james.mailbox.model.SearchQuery;
import org.apache.james.mailbox.quota.QuotaManager;
import org.apache.james.mailbox.quota.QuotaRootResolver;
import org.apache.james.mailbox.restapi.RestApiProxyConfiguration;
import org.apache.james.mailbox.restapi.adapter.RestApiMessageAdapter;
import org.apache.james.mailbox.restapi.client.RestApiClient;
import org.apache.james.mailbox.restapi.model.ExternalMessage;
import org.apache.james.mailbox.store.BatchSizes;
import org.apache.james.mailbox.store.MailboxSessionMapperFactory;
import org.apache.james.mailbox.store.MessageFactory;
import org.apache.james.mailbox.store.MessageStorer;
import org.apache.james.mailbox.store.PreDeletionHooks;
import org.apache.james.mailbox.store.StoreMessageManager;
import org.apache.james.mailbox.store.StoreRightManager;
import org.apache.james.mailbox.store.mail.AttachmentMapperFactory;
import org.apache.james.mailbox.store.mail.ThreadIdGuessingAlgorithm;
import org.apache.james.mailbox.store.mail.model.impl.MessageParser;
import org.apache.james.mailbox.store.search.MessageSearchIndex;
import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import reactor.core.publisher.Flux;

/**
 * REST API Proxy implementation of MessageManager.
 * This manager delegates message operations to an external REST API.
 */
public class RestApiProxyMessageManager extends StoreMessageManager {

    private final RestApiClient restApiClient;
    private final RestApiMessageAdapter messageAdapter;
    private final RestApiProxyConfiguration configuration;

    public RestApiProxyMessageManager(MailboxSessionMapperFactory mapperFactory,
                                      MessageSearchIndex index,
                                      EventBus eventBus,
                                      MailboxPathLocker locker,
                                      Mailbox mailbox,
                                      QuotaManager quotaManager,
                                      QuotaRootResolver quotaRootResolver,
                                      MessageParser messageParser,
                                      MessageId.Factory messageIdFactory,
                                      BatchSizes batchSizes,
                                      StoreRightManager storeRightManager,
                                      PreDeletionHooks preDeletionHooks,
                                      ThreadIdGuessingAlgorithm threadIdGuessingAlgorithm,
                                      Clock clock,
                                      RestApiClient restApiClient,
                                      RestApiMessageAdapter messageAdapter,
                                      RestApiProxyConfiguration configuration) {

        super(RestApiProxyMailboxManager.MESSAGE_CAPABILITIES, mapperFactory, index, eventBus, locker, mailbox,
                quotaManager, quotaRootResolver, batchSizes, storeRightManager, preDeletionHooks,
                new MessageStorer.WithAttachment(mapperFactory, messageIdFactory,
                        new MessageFactory.StoreMessageFactory(), (AttachmentMapperFactory) mapperFactory, messageParser,
                        threadIdGuessingAlgorithm, clock));

        System.out.println("=== REST API PROXY MESSAGE MANAGER INITIATED ===");
        this.restApiClient = restApiClient;
        this.messageAdapter = messageAdapter;
        this.configuration = configuration;
    }

    @Override
    public Flags getPermanentFlags(MailboxSession session) {
        Flags permanentFlags = new Flags(super.getPermanentFlags(session));
        permanentFlags.add(Flags.Flag.USER);
        return permanentFlags;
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

    private static final Logger LOGGER = LoggerFactory.getLogger(RestApiProxyMessageManager.class);

    @Override
    public long getMessageCount(MailboxSession mailboxSession) {
        LOGGER.info("=== GET MESSAGE COUNT CALLED ===");
        LOGGER.info("Mailbox: {}", getMailboxEntity().getName());
        LOGGER.info("Session user: {}", mailboxSession.getUser().asString());

        try {
            String mailboxId = getMailboxEntity().getMailboxId().serialize();
            List<ExternalMessage> messages = restApiClient.fetchMessageList(mailboxId, Integer.MAX_VALUE, 0);
            return messages.size();
        } catch (Exception e) {
            LOGGER.error("Failed to get message count for mailbox: {}", getMailboxEntity().getMailboxId(), e);
            return 0;
        }
    }

    @Override
    public MessageResultIterator getMessages(MessageRange set, FetchGroup fetchGroup, MailboxSession mailboxSession) {
        LOGGER.info("=== GET MESSAGES CALLED ===");
        try {
            String mailboxId = getMailboxEntity().getMailboxId().serialize();
            List<ExternalMessage> externalMessages = restApiClient.fetchMessageList(mailboxId, Integer.MAX_VALUE, 0);

            List<MessageResult> messageResults = externalMessages.stream()
                .map(externalMessage -> convertToMessageResult(externalMessage, fetchGroup))
                .collect(Collectors.toList());

            return new MessageResultIterator() {
                private final Iterator<MessageResult> iterator = messageResults.iterator();

                @Override
                public boolean hasNext() {
                    return iterator.hasNext();
                }

                @Override
                public MessageResult next() {
                    return iterator.next();
                }

                @Override
                public void remove() {
                    throw new UnsupportedOperationException("Remove not supported");
                }

                @Override
                public org.apache.james.mailbox.exception.MailboxException getException() {
                    return null;
                }
            };
        } catch (Exception e) {
            LOGGER.error("Failed to get messages for mailbox: {}", getMailboxEntity().getMailboxId(), e);
            return new MessageResultIterator() {
                @Override
                public boolean hasNext() {
                    return false;
                }

                @Override
                public MessageResult next() {
                    return null;
                }

                @Override
                public void remove() {
                    throw new UnsupportedOperationException("Remove not supported");
                }

                @Override
                public org.apache.james.mailbox.exception.MailboxException getException() {
                    return null;
                }
            };
        }
    }

    @Override
    public Publisher<MessageResult> getMessagesReactive(MessageRange set, FetchGroup fetchGroup, MailboxSession mailboxSession) {
        return Flux.fromIterable(() -> getMessages(set, fetchGroup, mailboxSession));
    }

    @Override
    public Publisher<ComposedMessageIdWithMetaData> listMessagesMetadata(MessageRange set, MailboxSession session) {
        try {
            String mailboxId = getMailboxEntity().getMailboxId().serialize();
            List<ExternalMessage> externalMessages = restApiClient.fetchMessageList(mailboxId, Integer.MAX_VALUE, 0);

            return Flux.fromIterable(externalMessages)
                .map(externalMessage -> convertToComposedMessageIdWithMetaData(externalMessage));
        } catch (Exception e) {
            LOGGER.error("Failed to list messages metadata for mailbox: {}", getMailboxEntity().getMailboxId(), e);
            return Flux.empty();
        }
    }

    @Override
    public Flux<MessageUid> search(SearchQuery query, MailboxSession mailboxSession) {
        try {
            String mailboxId = getMailboxEntity().getMailboxId().serialize();
            List<ExternalMessage> externalMessages = restApiClient.fetchMessageList(mailboxId, Integer.MAX_VALUE, 0);

            // For Phase 1, return all message UIDs (no actual search filtering)
            return Flux.fromIterable(externalMessages)
                .map(externalMessage -> MessageUid.of(messageAdapter.convertMessageIdToUid(externalMessage.getId())));
        } catch (Exception e) {
            LOGGER.error("Failed to search messages for mailbox: {}", getMailboxEntity().getMailboxId(), e);
            return Flux.empty();
        }
    }

    private MessageResult convertToMessageResult(ExternalMessage externalMessage, FetchGroup fetchGroup) {
        try {
            MessageId messageId = messageAdapter.createMessageId(externalMessage.getId());
            MessageMetaData metaData = messageAdapter.convertToMessageMetaData(
                externalMessage, messageId, getMailboxEntity().getMailboxId());

            return new MessageResult() {
                @Override
                public MessageUid getUid() {
                    return metaData.getUid();
                }

                @Override
                public MessageId getMessageId() {
                    return messageId;
                }

                @Override
                public Flags getFlags() {
                    return metaData.getFlags();
                }

                @Override
                public long getSize() {
                    return metaData.getSize();
                }

                @Override
                public Content getBody() {
                    String content = messageAdapter.convertMessageContent(externalMessage);
                    return new Content() {
                        @Override
                        public InputStream getInputStream() {
                            return new ByteArrayInputStream(content.getBytes());
                        }

                        @Override
                        public long size() {
                            return content.length();
                        }
                    };
                }

                @Override
                public Content getFullContent() {
                    return getBody();
                }

                @Override
                public java.util.Date getInternalDate() {
                    return metaData.getInternalDate();
                }

                @Override
                public java.util.Optional<java.util.Date> getSaveDate() {
                    return metaData.getSaveDate();
                }

                @Override
                public org.apache.james.mailbox.model.ThreadId getThreadId() {
                    return metaData.getThreadId();
                }

                @Override
                public MessageMetaData messageMetaData() {
                    return metaData;
                }

                @Override
                public org.apache.james.mailbox.ModSeq getModSeq() {
                    return metaData.getModSeq();
                }

                @Override
                public org.apache.james.mailbox.model.MailboxId getMailboxId() {
                    return getMailboxEntity().getMailboxId();
                }

                @Override
                public org.apache.james.mailbox.model.MimeDescriptor getMimeDescriptor() {
                    throw new UnsupportedOperationException("getMimeDescriptor not implemented for REST API proxy");
                }

                @Override
                public java.util.Iterator<org.apache.james.mailbox.model.Header> iterateHeaders(org.apache.james.mailbox.model.MimePath path) {
                    throw new UnsupportedOperationException("iterateHeaders not implemented for REST API proxy");
                }

                @Override
                public java.util.Iterator<org.apache.james.mailbox.model.Header> iterateMimeHeaders(org.apache.james.mailbox.model.MimePath path) {
                    throw new UnsupportedOperationException("iterateMimeHeaders not implemented for REST API proxy");
                }

                @Override
                public Content getFullContent(org.apache.james.mailbox.model.MimePath path) {
                    throw new UnsupportedOperationException("getFullContent with path not implemented for REST API proxy");
                }

                @Override
                public Content getBody(org.apache.james.mailbox.model.MimePath path) {
                    throw new UnsupportedOperationException("getBody with path not implemented for REST API proxy");
                }

                @Override
                public Content getMimeBody(org.apache.james.mailbox.model.MimePath path) {
                    throw new UnsupportedOperationException("getMimeBody not implemented for REST API proxy");
                }

                @Override
                public org.apache.james.mailbox.model.Headers getHeaders() {
                    return new org.apache.james.mailbox.model.Headers() {
                        private List<Header> headerList;

                        @Override
                        public Iterator<Header> headers() throws MailboxException {
                            if (headerList == null) {
                                headerList = messageAdapter.extractHeaders(externalMessage);
                            }
                            return headerList.iterator();
                        }

                        @Override
                        public InputStream getInputStream() {
                            try {
                                StringBuilder headerContent = new StringBuilder();
                                Iterator<Header> headerIterator = headers();
                                while (headerIterator.hasNext()) {
                                    Header header = headerIterator.next();
                                    headerContent.append(header.getName()).append(": ").append(header.getValue()).append("\r\n");
                                }
                                return new ByteArrayInputStream(headerContent.toString().getBytes());
                            } catch (MailboxException e) {
                                return new ByteArrayInputStream(new byte[0]);
                            }
                        }

                        @Override
                        public long size() {
                            try {
                                long totalSize = 0;
                                Iterator<Header> headerIterator = headers();
                                while (headerIterator.hasNext()) {
                                    Header header = headerIterator.next();
                                    totalSize += header.size();
                                }
                                return totalSize;
                            } catch (MailboxException e) {
                                return 0;
                            }
                        }

                        @Override
                        public org.reactivestreams.Publisher<ByteBuffer> reactiveBytes() {
                            try {
                                StringBuilder headerContent = new StringBuilder();
                                Iterator<Header> headerIterator = headers();
                                while (headerIterator.hasNext()) {
                                    Header header = headerIterator.next();
                                    headerContent.append(header.getName()).append(": ").append(header.getValue()).append("\r\n");
                                }
                                return reactor.core.publisher.Flux.just(ByteBuffer.wrap(headerContent.toString().getBytes()));
                            } catch (MailboxException e) {
                                return reactor.core.publisher.Flux.just(ByteBuffer.wrap(new byte[0]));
                            }
                        }

                        @Override
                        public Optional<byte[][]> asBytesSequence() {
                            return Optional.empty();
                        }
                    };
                }

                @Override
                public java.util.List<org.apache.james.mailbox.model.MessageAttachmentMetadata> getLoadedAttachments() {
                    return messageAdapter.convertToAttachmentMetadata(externalMessage, messageId);
                }

                @Override
                public int compareTo(MessageResult other) {
                    return getUid().compareTo(other.getUid());
                }
            };
        } catch (Exception e) {
            LOGGER.error("Failed to convert external message to MessageResult: {}", externalMessage.getId(), e);
            throw new RuntimeException("Failed to convert message result", e);
        }
    }

    private ComposedMessageIdWithMetaData convertToComposedMessageIdWithMetaData(ExternalMessage externalMessage) {
        try {
            MessageId messageId = messageAdapter.createMessageId(externalMessage.getId());
            MessageMetaData metaData = messageAdapter.convertToMessageMetaData(
                externalMessage, messageId, getMailboxEntity().getMailboxId());

            return ComposedMessageIdWithMetaData.builder()
                .composedMessageId(new org.apache.james.mailbox.model.ComposedMessageId(
                    getMailboxEntity().getMailboxId(), messageId, metaData.getUid()))
                .flags(metaData.getFlags())
                .modSeq(metaData.getModSeq())
                .threadId(metaData.getThreadId())
                .build();
        } catch (Exception e) {
            LOGGER.error("Failed to convert external message to ComposedMessageIdWithMetaData: {}", externalMessage.getId(), e);
            throw new RuntimeException("Failed to convert message metadata", e);
        }
    }
}
