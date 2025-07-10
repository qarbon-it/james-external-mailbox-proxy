import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import morgan from 'morgan';
import { generateRandomMessage, generateMessageList, generateAttachmentsForMessage } from './mockData';
import { ExternalMessage, ExternalAttachment } from './types';

const app = express();
const PORT = process.env.PORT || 3000;

// Middleware
app.use(helmet());
app.use(cors());
app.use(morgan('combined'));
app.use(express.json());

// Authentication middleware
const authenticateToken = (req: express.Request, res: express.Response, next: express.NextFunction) => {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1]; // Bearer TOKEN

  if (!token) {
    return res.status(401).json({ error: 'Access token required' });
  }

  // For mock purposes, we accept any token that starts with 'your-auth-token'
  // In a real implementation, you would validate the token properly
  if (!token.startsWith('your-auth-token')) {
    return res.status(403).json({ error: 'Invalid token' });
  }

  next();
};

// Apply authentication to all API routes
app.use('/api/v1', authenticateToken);

// Health check endpoint (no auth required)
app.get('/health', (req, res) => {
  res.json({ 
    status: 'OK', 
    timestamp: new Date().toISOString(),
    service: 'node-mail-server-mock'
  });
});

// API Routes

/**
 * GET /api/v1/mailboxes/{mailboxId}/messages?limit={limit}&offset={offset}
 * Fetches a list of messages from the specified mailbox
 */
app.get('/api/v1/mailboxes/:mailboxId/messages', (req, res) => {
  const { mailboxId } = req.params;
  // const limit = parseInt(req.query.limit as string) || 10;
  const offset = parseInt(req.query.offset as string) || 0;
  const limit = 10;

  console.log(`[DEBUG_LOG] Fetching messages for mailbox: ${mailboxId}, limit: ${limit}, offset: ${offset}`);

  try {
    const messages = generateMessageList(limit, offset);
    
    console.log(`[DEBUG_LOG] Generated ${messages.length} messages for mailbox ${mailboxId}`);
    
    res.json(messages);
  } catch (error) {
    console.error(`[DEBUG_LOG] Error generating message list:`, error);
    res.status(500).json({ error: 'Internal server error' });
  }
});

/**
 * GET /api/v1/messages/{messageId}
 * Fetches detailed information about a specific message
 */
app.get('/api/v1/messages/:messageId', (req, res) => {
  const { messageId } = req.params;

  console.log(`[DEBUG_LOG] Fetching message details for: ${messageId}`);

  try {
    const message = generateRandomMessage(messageId);
    
    console.log(`[DEBUG_LOG] Generated message details for ${messageId}: ${message.subject}`);
    
    res.json(message);
  } catch (error) {
    console.error(`[DEBUG_LOG] Error generating message details:`, error);
    res.status(500).json({ error: 'Internal server error' });
  }
});

/**
 * GET /api/v1/messages/{messageId}/attachments
 * Fetches attachments for a specific message
 */
app.get('/api/v1/messages/:messageId/attachments', (req, res) => {
  const { messageId } = req.params;

  console.log(`[DEBUG_LOG] Fetching attachments for message: ${messageId}`);

  try {
    const attachments = generateAttachmentsForMessage(messageId);
    
    console.log(`[DEBUG_LOG] Generated ${attachments.length} attachments for message ${messageId}`);
    
    res.json(attachments);
  } catch (error) {
    console.error(`[DEBUG_LOG] Error generating attachments:`, error);
    res.status(500).json({ error: 'Internal server error' });
  }
});

// Bonus endpoint for attachment download (referenced in downloadUrl)
app.get('/api/v1/attachments/:attachmentId/download', (req, res) => {
  const { attachmentId } = req.params;
  
  console.log(`[DEBUG_LOG] Download request for attachment: ${attachmentId}`);
  
  // Return a simple text file for demo purposes
  res.setHeader('Content-Type', 'text/plain');
  res.setHeader('Content-Disposition', `attachment; filename="attachment_${attachmentId}.txt"`);
  res.send(`This is a mock attachment file for attachment ID: ${attachmentId}\n\nGenerated at: ${new Date().toISOString()}`);
});

// Error handling middleware
app.use((err: Error, req: express.Request, res: express.Response, next: express.NextFunction) => {
  console.error(`[DEBUG_LOG] Unhandled error:`, err);
  res.status(500).json({ error: 'Internal server error' });
});

// 404 handler
app.use('*', (req, res) => {
  res.status(404).json({ error: 'Endpoint not found' });
});

// Start server
app.listen(PORT, () => {
  console.log(`[DEBUG_LOG] Mock mail server running on http://localhost:${PORT}`);
  console.log(`[DEBUG_LOG] Health check available at: http://localhost:${PORT}/health`);
  console.log(`[DEBUG_LOG] API base URL: http://localhost:${PORT}/api/v1`);
  console.log(`[DEBUG_LOG] Available endpoints:`);
  console.log(`[DEBUG_LOG]   GET /api/v1/mailboxes/{mailboxId}/messages?limit={limit}&offset={offset}`);
  console.log(`[DEBUG_LOG]   GET /api/v1/messages/{messageId}`);
  console.log(`[DEBUG_LOG]   GET /api/v1/messages/{messageId}/attachments`);
  console.log(`[DEBUG_LOG] Authentication: Bearer token required (use 'your-auth-token' or similar)`);
});

export default app;