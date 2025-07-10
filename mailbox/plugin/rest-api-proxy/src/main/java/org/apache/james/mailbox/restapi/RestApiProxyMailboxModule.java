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

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;

import jakarta.inject.Singleton;
import jakarta.mail.Flags;

import org.apache.commons.lang3.NotImplementedException;
import org.apache.james.adapter.mailbox.UserRepositoryAuthenticator;
import org.apache.james.events.Group;
import org.apache.james.jmap.api.change.EmailChangeRepository;
import org.apache.james.jmap.api.change.Limit;
import org.apache.james.jmap.api.change.MailboxChangeRepository;
import org.apache.james.jmap.api.upload.UploadUsageRepository;
import org.apache.james.jmap.memory.change.MemoryEmailChangeRepository;
import org.apache.james.jmap.memory.change.MemoryMailboxChangeRepository;
import org.apache.james.jmap.memory.upload.InMemoryUploadUsageRepository;
import org.apache.james.mailbox.AttachmentContentLoader;
import org.apache.james.mailbox.AttachmentIdFactory;
import org.apache.james.mailbox.AttachmentManager;
import org.apache.james.mailbox.Authenticator;
import org.apache.james.mailbox.MailboxCounterCorrector;
import org.apache.james.mailbox.MailboxManager;
import org.apache.james.mailbox.MailboxPathLocker;
import org.apache.james.mailbox.MessageIdManager;
import org.apache.james.mailbox.MessageUid;
import org.apache.james.mailbox.RightManager;
import org.apache.james.mailbox.SessionProvider;
import org.apache.james.mailbox.StringBackedAttachmentIdFactory;
import org.apache.james.mailbox.SubscriptionManager;
import org.apache.james.mailbox.SystemMailboxesProvider;
import org.apache.james.mailbox.acl.MailboxACLResolver;
import org.apache.james.mailbox.acl.UnionMailboxACLResolver;
import org.apache.james.mailbox.extension.PreDeletionHook;
import org.apache.james.mailbox.inmemory.InMemoryMailboxSessionMapperFactory;
import org.apache.james.mailbox.inmemory.InMemoryMessageId;
import org.apache.james.mailbox.inmemory.quota.InMemoryCurrentQuotaManager;
import org.apache.james.mailbox.model.MailboxId;
import org.apache.james.mailbox.model.MessageId;
import org.apache.james.mailbox.model.MultimailboxesSearchQuery;
import org.apache.james.mailbox.model.SearchQuery;
import org.apache.james.mailbox.model.UpdatedFlags;
import org.apache.james.mailbox.quota.CurrentQuotaManager;
import org.apache.james.mailbox.quota.MaxQuotaManager;
import org.apache.james.mailbox.quota.QuotaManager;
import org.apache.james.mailbox.quota.QuotaRootDeserializer;
import org.apache.james.mailbox.quota.QuotaRootResolver;
import org.apache.james.mailbox.quota.UserQuotaRootResolver;
import org.apache.james.mailbox.restapi.adapter.RestApiMessageAdapter;
import org.apache.james.mailbox.restapi.client.HttpRestApiClient;
import org.apache.james.mailbox.restapi.client.RestApiClient;
import org.apache.james.mailbox.restapi.manager.RestApiProxyMailboxManager;
import org.apache.james.mailbox.searchhighligt.SearchHighlighter;
import org.apache.james.mailbox.searchhighligt.SearchSnippet;
import org.apache.james.mailbox.store.JVMMailboxPathLocker;
import org.apache.james.mailbox.store.MailboxManagerConfiguration;
import org.apache.james.mailbox.store.MailboxSessionMapperFactory;
import org.apache.james.mailbox.store.SessionProviderImpl;
import org.apache.james.mailbox.store.StoreAttachmentManager;
import org.apache.james.mailbox.store.StoreMessageIdManager;
import org.apache.james.mailbox.store.StoreRightManager;
import org.apache.james.mailbox.store.StoreSubscriptionManager;
import org.apache.james.mailbox.store.SystemMailboxesProviderImpl;
import org.apache.james.mailbox.store.mail.AttachmentMapperFactory;
import org.apache.james.mailbox.store.mail.MailboxMapperFactory;
import org.apache.james.mailbox.store.mail.MessageMapperFactory;
import org.apache.james.mailbox.store.mail.SearchThreadIdGuessingAlgorithm;
import org.apache.james.mailbox.store.mail.ThreadIdGuessingAlgorithm;
import org.apache.james.mailbox.store.mail.model.impl.MessageParser;
import org.apache.james.mailbox.store.mail.model.impl.MessageParserImpl;
import org.apache.james.mailbox.store.quota.DefaultUserQuotaRootResolver;
import org.apache.james.mailbox.store.quota.NoMaxQuotaManager;
import org.apache.james.mailbox.store.quota.StoreQuotaManager;
import org.apache.james.mailbox.store.search.ListeningMessageSearchIndex;
import org.apache.james.mailbox.store.search.MessageSearchIndex;
import org.apache.james.mailbox.store.search.SimpleMessageSearchIndex;
import org.apache.james.mailbox.store.user.SubscriptionMapperFactory;
import org.apache.james.modules.mailbox.DefaultEventModule;
import org.apache.james.modules.mailbox.MemoryDeadLetterModule;
import org.apache.james.utils.MailboxManagerDefinition;
import org.reactivestreams.Publisher;

import com.google.inject.AbstractModule;
import com.google.inject.Inject;
import com.google.inject.Scopes;
import com.google.inject.multibindings.Multibinder;
import com.google.inject.name.Names;



/**
 * Guice module for REST API Proxy mailbox implementation.
 */
public class RestApiProxyMailboxModule extends AbstractModule {

    private static final String MAILBOXMANAGER_NAME = "mailboxmanager";

    @Override
    protected void configure() {
        System.out.println("Configuring RestApiProxyMailboxModule...");

        // Install essential modules that provide core dependencies
        install(new DefaultEventModule());
        install(new MemoryDeadLetterModule());

        // Bind Clock
        bind(Clock.class).toInstance(Clock.systemUTC());

        // Bind core mailbox dependencies
        bind(SessionProvider.class).to(SessionProviderImpl.class).in(Scopes.SINGLETON);
        bind(MailboxPathLocker.class).to(JVMMailboxPathLocker.class).in(Scopes.SINGLETON);
        bind(MessageParser.class).toInstance(new MessageParserImpl());
        bind(ThreadIdGuessingAlgorithm.class).to(SearchThreadIdGuessingAlgorithm.class).in(Scopes.SINGLETON);
        bind(MessageSearchIndex.class).to(SimpleMessageSearchIndex.class).in(Scopes.SINGLETON);

        // Bind factories
        bind(MessageId.Factory.class).to(InMemoryMessageId.Factory.class).in(Scopes.SINGLETON);
        bind(MailboxId.Factory.class).to(RestApiProxyMailboxIdFactory.class).in(Scopes.SINGLETON);

        // Bind additional mailbox components
        bind(AttachmentIdFactory.class).to(StringBackedAttachmentIdFactory.class).in(Scopes.SINGLETON);
        bind(AttachmentManager.class).to(StoreAttachmentManager.class).in(Scopes.SINGLETON);
        bind(MessageIdManager.class).to(StoreMessageIdManager.class).in(Scopes.SINGLETON);
        bind(SubscriptionManager.class).to(StoreSubscriptionManager.class).in(Scopes.SINGLETON);
        bind(SystemMailboxesProvider.class).to(SystemMailboxesProviderImpl.class).in(Scopes.SINGLETON);
        bind(MailboxACLResolver.class).to(UnionMailboxACLResolver.class).in(Scopes.SINGLETON);
        bind(MailboxCounterCorrector.class).toInstance(MailboxCounterCorrector.DEFAULT);

        // Bind JMAP change repositories
        bind(EmailChangeRepository.class).to(MemoryEmailChangeRepository.class).in(Scopes.SINGLETON);
        bind(MailboxChangeRepository.class).to(MemoryMailboxChangeRepository.class).in(Scopes.SINGLETON);

        // Bind JMAP change repository limits
        bind(Limit.class).annotatedWith(Names.named("emailChangeDefaultLimit")).toInstance(Limit.of(256));
        bind(Limit.class).annotatedWith(Names.named("mailboxChangeDefaultLimit")).toInstance(Limit.of(256));

        // Bind authentication and authorization components
        bind(Authenticator.class).to(UserRepositoryAuthenticator.class).in(Scopes.SINGLETON);
        bind(RightManager.class).to(StoreRightManager.class).in(Scopes.SINGLETON);
        bind(StoreRightManager.class).in(Scopes.SINGLETON);

        // Bind mapper factories
        bind(InMemoryMailboxSessionMapperFactory.class).in(Scopes.SINGLETON);
        bind(MailboxSessionMapperFactory.class).to(InMemoryMailboxSessionMapperFactory.class);
        bind(MessageMapperFactory.class).to(InMemoryMailboxSessionMapperFactory.class);
        bind(MailboxMapperFactory.class).to(InMemoryMailboxSessionMapperFactory.class);
        bind(AttachmentMapperFactory.class).to(InMemoryMailboxSessionMapperFactory.class);
        bind(SubscriptionMapperFactory.class).to(InMemoryMailboxSessionMapperFactory.class);

        // Bind quota components
        bind(InMemoryCurrentQuotaManager.class).in(Scopes.SINGLETON);
        bind(CurrentQuotaManager.class).to(InMemoryCurrentQuotaManager.class);
        bind(MaxQuotaManager.class).to(NoMaxQuotaManager.class).in(Scopes.SINGLETON);
        bind(QuotaManager.class).to(StoreQuotaManager.class).in(Scopes.SINGLETON);
        bind(StoreQuotaManager.class).in(Scopes.SINGLETON);

        // Bind attachment content loader
        bind(AttachmentContentLoader.class).to(AttachmentManager.class);

        // Bind upload usage repository
        bind(UploadUsageRepository.class).to(InMemoryUploadUsageRepository.class).in(Scopes.SINGLETON);

        // Bind quota root resolvers and deserializer
        bind(DefaultUserQuotaRootResolver.class).in(Scopes.SINGLETON);
        bind(UserQuotaRootResolver.class).to(DefaultUserQuotaRootResolver.class);
        bind(QuotaRootResolver.class).to(DefaultUserQuotaRootResolver.class);
        bind(QuotaRootDeserializer.class).to(DefaultUserQuotaRootResolver.class);

        // Bind missing components with stub implementations
        bind(SearchHighlighter.class).toInstance(new NoOpSearchHighlighter());
        bind(ListeningMessageSearchIndex.class).toInstance(new NoOpListeningMessageSearchIndex());

        // Create stub implementations for classes not available in classpath
        // These will be bound to simple stub implementations that throw NotImplementedException
        // Note: These interfaces are not available in this module's classpath, so we create minimal stubs
        // QuotaSearcher and DeletedMessageMetadataVault will be bound using reflection-based stubs

        // Bind QuotaSearcher using dynamic proxy
        try {
            Class<?> quotaSearcherClass = Class.forName("org.apache.james.quota.search.QuotaSearcher");
            Object quotaSearcherProxy = Proxy.newProxyInstance(
                quotaSearcherClass.getClassLoader(),
                new Class<?>[]{quotaSearcherClass},
                (proxy, method, args) -> {
                    throw new NotImplementedException("QuotaSearcher not implemented in REST API proxy");
                }
            );
            bind((Class<Object>) quotaSearcherClass).toInstance(quotaSearcherProxy);
        } catch (ClassNotFoundException e) {
            // QuotaSearcher not available in classpath, skip binding
        }

        // Bind DeletedMessageMetadataVault using dynamic proxy
        try {
            Class<?> deletedMessageMetadataVaultClass = Class.forName("org.apache.james.vault.metadata.DeletedMessageMetadataVault");
            Object deletedMessageMetadataVaultProxy = Proxy.newProxyInstance(
                deletedMessageMetadataVaultClass.getClassLoader(),
                new Class<?>[]{deletedMessageMetadataVaultClass},
                (proxy, method, args) -> {
                    throw new NotImplementedException("DeletedMessageMetadataVault not implemented in REST API proxy");
                }
            );
            bind((Class<Object>) deletedMessageMetadataVaultClass).toInstance(deletedMessageMetadataVaultProxy);
        } catch (ClassNotFoundException e) {
            // DeletedMessageMetadataVault not available in classpath, skip binding
        }

        // Bind empty sets for required dependencies
        Multibinder.newSetBinder(binder(), PreDeletionHook.class);
        Multibinder.newSetBinder(binder(), org.apache.james.events.EventBus.class);

        // Bind REST API components
        bind(RestApiProxyConfiguration.class).in(Scopes.SINGLETON);
        bind(RestApiClient.class).to(HttpRestApiClient.class).in(Scopes.SINGLETON);
        bind(RestApiMessageAdapter.class).in(Scopes.SINGLETON);

        // Bind mailbox manager
        bind(MailboxManager.class).to(RestApiProxyMailboxManager.class).in(Scopes.SINGLETON);
        bind(RestApiProxyMailboxManager.class).in(Scopes.SINGLETON);

        System.out.println("MailboxManager bound to RestApiProxyMailboxManager");

        // Add mailbox manager definition
        Multibinder.newSetBinder(binder(), MailboxManagerDefinition.class)
                .addBinding()
                .to(RestApiProxyMailboxManagerDefinition.class);

        // Bind named mailbox manager
        bind(MailboxManager.class).annotatedWith(Names.named(MAILBOXMANAGER_NAME)).to(MailboxManager.class);
        bind(MailboxManagerConfiguration.class).toInstance(MailboxManagerConfiguration.DEFAULT);
    }


    @Singleton
    private static class RestApiProxyMailboxManagerDefinition extends MailboxManagerDefinition {
        @Inject
        private RestApiProxyMailboxManagerDefinition(RestApiProxyMailboxManager manager) {
            super("rest-api-proxy-mailboxmanager", manager);
        }
    }

    @Singleton
    private static class RestApiProxyMailboxIdFactory implements MailboxId.Factory {
        @Override
        public MailboxId fromString(String serializedMailboxId) {
            return new RestApiProxyMailboxId(serializedMailboxId);
        }
    }

    private static class RestApiProxyMailboxId implements MailboxId {
        private final String id;

        public RestApiProxyMailboxId(String id) {
            this.id = id;
        }

        @Override
        public String serialize() {
            return id;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj == null || getClass() != obj.getClass()) {
                return false;
            }
            RestApiProxyMailboxId that = (RestApiProxyMailboxId) obj;
            return java.util.Objects.equals(id, that.id);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(id);
        }

        @Override
        public String toString() {
            return id;
        }
    }

    // Stub implementations for missing dependencies
    private static class NoOpSearchHighlighter implements SearchHighlighter {
        @Override
        public Publisher<SearchSnippet> highlightSearch(List<MessageId> messageIds, MultimailboxesSearchQuery expression, org.apache.james.mailbox.MailboxSession session) {
            return reactor.core.publisher.Mono.error(new NotImplementedException("SearchHighlighter not implemented"));
        }
    }

    private static class NoOpListeningMessageSearchIndex extends ListeningMessageSearchIndex {
        public NoOpListeningMessageSearchIndex() {
            super(null, com.google.common.collect.ImmutableSet.of(), null);
        }

        @Override
        public reactor.core.publisher.Mono<Void> add(org.apache.james.mailbox.MailboxSession session, org.apache.james.mailbox.model.Mailbox mailbox, org.apache.james.mailbox.store.mail.model.MailboxMessage message) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public reactor.core.publisher.Mono<Void> delete(org.apache.james.mailbox.MailboxSession session, MailboxId mailboxId, Collection<MessageUid> expungedUids) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public reactor.core.publisher.Mono<Void> deleteAll(org.apache.james.mailbox.MailboxSession session, MailboxId mailboxId) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public reactor.core.publisher.Mono<Void> update(org.apache.james.mailbox.MailboxSession session, MailboxId mailboxId, List<UpdatedFlags> updatedFlagsList) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public reactor.core.publisher.Mono<Flags> retrieveIndexedFlags(org.apache.james.mailbox.model.Mailbox mailbox, MessageUid uid) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public Group getDefaultGroup() {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public void postReindexing() {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public reactor.core.publisher.Flux<MessageUid> doSearch(org.apache.james.mailbox.MailboxSession session, org.apache.james.mailbox.model.Mailbox mailbox, SearchQuery searchQuery) throws org.apache.james.mailbox.exception.MailboxException {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public reactor.core.publisher.Flux<MessageId> search(org.apache.james.mailbox.MailboxSession session, Collection<MailboxId> mailboxIds, SearchQuery searchQuery, long limit) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public EnumSet<MailboxManager.SearchCapabilities> getSupportedCapabilities(EnumSet<MailboxManager.MessageCapabilities> messageCapabilities) {
            throw new NotImplementedException("not implemented");
        }

        @Override
        public ExecutionMode getExecutionMode() {
            throw new NotImplementedException("not implemented");
        }
    }

}
