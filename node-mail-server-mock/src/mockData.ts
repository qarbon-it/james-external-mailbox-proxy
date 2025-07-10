import { ExternalMessage, ExternalAttachment } from './types';

const sampleSubjects = [
  'Meeting Reminder: Weekly Team Sync',
  'Project Update - Q4 Progress Report',
  'Invoice #12345 - Payment Due',
  'Welcome to our service!',
  'Password Reset Request',
  'New Feature Release Announcement',
  'System Maintenance Scheduled',
  'Monthly Newsletter - December 2023',
  'Urgent: Security Update Required',
  'Thank you for your purchase'
];

const sampleSenders = [
  'john.doe@example.com',
  'admin@company.com',
  'support@service.com',
  'notifications@platform.com',
  'billing@business.com',
  'team@startup.com',
  'info@organization.org',
  'alerts@system.com'
];

const sampleRecipients = [
  'user@domain.com',
  'recipient@email.com',
  'customer@client.com',
  'member@group.com'
];

const sampleContent = [
  'Dear Team,\n\nThis is a reminder about our weekly team sync meeting scheduled for tomorrow at 2 PM.\n\nBest regards,\nJohn',
  'Hello,\n\nPlease find attached the Q4 progress report. Let me know if you have any questions.\n\nThanks,\nProject Manager',
  'Dear Customer,\n\nYour invoice #12345 is now due. Please process payment at your earliest convenience.\n\nRegards,\nBilling Team',
  'Welcome to our service! We are excited to have you on board.\n\nGet started by exploring our features.\n\nBest,\nSupport Team',
  'You have requested a password reset. Click the link below to reset your password.\n\nIf you did not request this, please ignore this email.\n\nSecurity Team'
];

const sampleAttachmentNames = [
  'document.pdf',
  'report.docx',
  'presentation.pptx',
  'spreadsheet.xlsx',
  'image.jpg',
  'archive.zip',
  'invoice.pdf',
  'contract.pdf'
];

const sampleContentTypes = [
  'application/pdf',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'application/vnd.openxmlformats-officedocument.presentationml.presentation',
  'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  'image/jpeg',
  'application/zip',
  'text/plain'
];

function getRandomElement<T>(array: T[]): T {
  return array[Math.floor(Math.random() * array.length)];
}

function generateRandomAttachment(messageId: string): ExternalAttachment {
  const id = `att_${Math.random().toString(36).substr(2, 9)}`;
  const filename = getRandomElement(sampleAttachmentNames);
  const contentType = getRandomElement(sampleContentTypes);
  const size = Math.floor(Math.random() * 5000000) + 1000; // 1KB to 5MB
  
  return {
    id,
    filename,
    contentType,
    size,
    downloadUrl: `https://localhost:3000/api/v1/attachments/${id}/download`
  };
}

export function generateRandomMessage(id?: string): ExternalMessage {
  const messageId = id || `msg_${Math.random().toString(36).substr(2, 9)}`;
  const subject = getRandomElement(sampleSubjects);
  const from = getRandomElement(sampleSenders);
  const to = getRandomElement(sampleRecipients);
  const receivedDate = new Date(Date.now() - Math.floor(Math.random() * 30 * 24 * 60 * 60 * 1000)).toISOString();
  const content = getRandomElement(sampleContent);
  
  // Generate 0-3 random attachments
  const attachmentCount = Math.floor(Math.random() * 4);
  const attachments: ExternalAttachment[] = [];
  for (let i = 0; i < attachmentCount; i++) {
    attachments.push(generateRandomAttachment(messageId));
  }
  
  return {
    id: messageId,
    subject,
    from,
    to,
    receivedDate,
    content,
    attachments
  };
}

export function generateMessageList(count: number, offset: number = 0): ExternalMessage[] {
  const messages: ExternalMessage[] = [];
  for (let i = 0; i < count; i++) {
    const messageId = `msg_${(offset + i + 1).toString().padStart(6, '0')}`;
    messages.push(generateRandomMessage(messageId));
  }
  return messages;
}

export function generateAttachmentsForMessage(messageId: string, count?: number): ExternalAttachment[] {
  const attachmentCount = count || Math.floor(Math.random() * 3) + 1;
  const attachments: ExternalAttachment[] = [];
  for (let i = 0; i < attachmentCount; i++) {
    attachments.push(generateRandomAttachment(messageId));
  }
  return attachments;
}