export interface ExternalAttachment {
  id: string;
  filename: string;
  contentType: string;
  size: number;
  downloadUrl: string;
}

export interface ExternalMessage {
  id: string;
  subject: string;
  from: string;
  to: string;
  receivedDate: string; // ISO date string
  content: string;
  attachments: ExternalAttachment[];
}

export interface MessageListQuery {
  limit: number;
  offset: number;
}