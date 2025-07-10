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

import java.util.List;

import org.apache.james.mailbox.restapi.model.ExternalAttachment;
import org.apache.james.mailbox.restapi.model.ExternalMessage;

/**
 * Interface for REST API Client to communicate with external REST API
 * for fetching messages and attachments.
 */
public interface RestApiClient {

    /**
     * Fetches a list of messages from the external REST API.
     *
     * @param mailboxId the ID of the mailbox to fetch messages from
     * @param limit     the maximum number of messages to fetch
     * @param offset    the offset for pagination
     * @return list of external messages
     */
    List<ExternalMessage> fetchMessageList(String mailboxId, int limit, int offset);

    /**
     * Fetches detailed information about a specific message.
     *
     * @param messageId the ID of the message to fetch details for
     * @return the external message with full details
     */
    ExternalMessage fetchMessageDetails(String messageId);

    /**
     * Fetches attachments for a specific message.
     *
     * @param messageId the ID of the message to fetch attachments for
     * @return list of external attachments
     */
    List<ExternalAttachment> fetchMessageAttachments(String messageId);
}
