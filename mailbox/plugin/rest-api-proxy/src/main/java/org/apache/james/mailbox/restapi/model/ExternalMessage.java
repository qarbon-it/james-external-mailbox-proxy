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

package org.apache.james.mailbox.restapi.model;

import java.util.Date;
import java.util.List;

/**
 * Model class representing an external message from the REST API.
 */
public class ExternalMessage {
    private String id;
    private String subject;
    private String from;
    private String to;
    private Date receivedDate;
    private String content;
    private List<ExternalAttachment> attachments;

    public ExternalMessage() {
    }

    public ExternalMessage(String id, String subject, String from, String to, Date receivedDate, String content, List<ExternalAttachment> attachments) {
        this.id = id;
        this.subject = subject;
        this.from = from;
        this.to = to;
        this.receivedDate = receivedDate;
        this.content = content;
        this.attachments = attachments;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public Date getReceivedDate() {
        return receivedDate;
    }

    public void setReceivedDate(Date receivedDate) {
        this.receivedDate = receivedDate;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<ExternalAttachment> getAttachments() {
        return attachments;
    }

    public void setAttachments(List<ExternalAttachment> attachments) {
        this.attachments = attachments;
    }

    @Override
    public String toString() {
        return "ExternalMessage{" +
                "id='" + id + '\'' +
                ", subject='" + subject + '\'' +
                ", from='" + from + '\'' +
                ", to='" + to + '\'' +
                ", receivedDate=" + receivedDate +
                ", content='" + content + '\'' +
                ", attachments=" + attachments +
                '}';
    }
}
