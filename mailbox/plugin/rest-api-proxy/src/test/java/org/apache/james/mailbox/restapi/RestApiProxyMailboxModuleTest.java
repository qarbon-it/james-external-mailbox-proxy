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

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.apache.james.mailbox.Authorizator;
import org.apache.james.mailbox.extractor.TextExtractor;
import org.apache.james.metrics.api.MetricFactory;
import org.apache.james.server.core.configuration.ConfigurationProvider;
import org.apache.james.user.api.UsersRepository;
import org.apache.james.utils.GuiceLoader;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;

public class RestApiProxyMailboxModuleTest {

    @Test
    public void shouldCreateInjectorSuccessfully() {
        // This test verifies that the RestApiProxyMailboxModule can be instantiated
        // without Guice dependency injection errors
        // Note: RestApiProxyMailboxModule already installs DefaultEventModule and MemoryDeadLetterModule
        Injector injector = Guice.createInjector(
                new RestApiProxyMailboxModule(),
                new TestDependenciesModule()
        );

        assertNotNull(injector);
        System.out.println("RestApiProxyMailboxModule injector created successfully!");
    }

    /**
     * Test module that provides mock implementations for missing dependencies
     */
    private static class TestDependenciesModule extends AbstractModule {
        @Override
        protected void configure() {
            // Provide mock implementations for missing dependencies
            bind(Authorizator.class).toInstance(Mockito.mock(Authorizator.class));
            bind(TextExtractor.class).toInstance(Mockito.mock(TextExtractor.class));
            bind(MetricFactory.class).toInstance(Mockito.mock(MetricFactory.class));
            bind(UsersRepository.class).toInstance(Mockito.mock(UsersRepository.class));
            bind(ConfigurationProvider.class).toInstance(Mockito.mock(ConfigurationProvider.class));
            bind(GuiceLoader.class).toInstance(Mockito.mock(GuiceLoader.class));
        }
    }
}
