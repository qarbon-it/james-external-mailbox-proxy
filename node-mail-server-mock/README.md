# Node Mail Server Mock

A mock REST API server for testing the Apache James `rest-api-proxy` plugin. This server implements the necessary endpoints that the plugin expects and returns realistic mock data for development and testing purposes.

## Features

- **TypeScript + Express + Vite** - Modern Node.js stack
- **Bearer Token Authentication** - Matches the plugin's authentication requirements
- **Realistic Mock Data** - Generates random but realistic email messages and attachments
- **Three Main Endpoints** - All endpoints required by the rest-api-proxy plugin
- **Debug Logging** - Comprehensive logging for debugging
- **CORS Support** - Cross-origin requests enabled
- **Security Headers** - Helmet.js for security

## API Endpoints

The server implements the following endpoints that match the `rest-api-proxy` plugin expectations:

### 1. Get Messages List
```
GET /api/v1/mailboxes/{mailboxId}/messages?limit={limit}&offset={offset}
```
- **Description**: Fetches a paginated list of messages from a mailbox
- **Parameters**:
  - `mailboxId` (path): The mailbox identifier
  - `limit` (query): Number of messages to return (default: 10)
  - `offset` (query): Pagination offset (default: 0)
- **Response**: Array of `ExternalMessage` objects

### 2. Get Message Details
```
GET /api/v1/messages/{messageId}
```
- **Description**: Fetches detailed information about a specific message
- **Parameters**:
  - `messageId` (path): The message identifier
- **Response**: Single `ExternalMessage` object

### 3. Get Message Attachments
```
GET /api/v1/messages/{messageId}/attachments
```
- **Description**: Fetches attachments for a specific message
- **Parameters**:
  - `messageId` (path): The message identifier
- **Response**: Array of `ExternalAttachment` objects

### 4. Health Check (Bonus)
```
GET /health
```
- **Description**: Health check endpoint (no authentication required)
- **Response**: Server status information

### 5. Download Attachment (Bonus)
```
GET /api/v1/attachments/{attachmentId}/download
```
- **Description**: Downloads an attachment file
- **Parameters**:
  - `attachmentId` (path): The attachment identifier
- **Response**: File download

## Data Models

### ExternalMessage
```typescript
interface ExternalMessage {
  id: string;
  subject: string;
  from: string;
  to: string;
  receivedDate: string; // ISO date string
  content: string;
  attachments: ExternalAttachment[];
}
```

### ExternalAttachment
```typescript
interface ExternalAttachment {
  id: string;
  filename: string;
  contentType: string;
  size: number;
  downloadUrl: string;
}
```

## Authentication

All API endpoints (except `/health`) require Bearer token authentication:

```
Authorization: Bearer your-auth-token
```

For testing purposes, any token that starts with `your-auth-token` will be accepted.

## Installation

1. Install dependencies:
```bash
npm install
```

## Usage

### Development Mode
Start the server in development mode with hot reload:
```bash
npm run dev:server
```

### Production Mode
Build and start the server:
```bash
npm run build
npm start
```

The server will start on `http://localhost:3000` by default.

## Configuration

The server can be configured using environment variables:

- `PORT` - Server port (default: 3000)

## Testing the API

### Using curl

1. **Health Check** (no auth required):
```bash
curl http://localhost:3000/health
```

2. **Get Messages List**:
```bash
curl -H "Authorization: Bearer your-auth-token" \
     "http://localhost:3000/api/v1/mailboxes/inbox/messages?limit=5&offset=0"
```

3. **Get Message Details**:
```bash
curl -H "Authorization: Bearer your-auth-token" \
     "http://localhost:3000/api/v1/messages/msg_000001"
```

4. **Get Message Attachments**:
```bash
curl -H "Authorization: Bearer your-auth-token" \
     "http://localhost:3000/api/v1/messages/msg_000001/attachments"
```

### Integration with James

To use this mock server with the Apache James `rest-api-proxy` plugin, update your `rest-api-proxy.properties` file:

```properties
rest.api.base.url=http://localhost:3000/api/v1
rest.api.auth.type=bearer
rest.api.auth.token=your-auth-token
```

## Project Structure

```
node-mail-server-mock/
├── src/
│   ├── index.ts          # Main server file
│   ├── types.ts          # TypeScript interfaces
│   └── mockData.ts       # Mock data generators
├── package.json          # Dependencies and scripts
├── tsconfig.json         # TypeScript configuration
├── vite.config.ts        # Vite configuration
└── README.md            # This file
```

## Development

The mock server generates realistic random data including:

- **Email subjects** - Various business and personal email subjects
- **Senders/Recipients** - Realistic email addresses
- **Content** - Sample email content
- **Attachments** - Random file types with realistic sizes
- **Dates** - Recent dates within the last 30 days

All data is generated on-the-fly for each request, providing variety for testing.

## Logging

The server includes comprehensive debug logging with `[DEBUG_LOG]` prefix for easy filtering:

- Request details
- Generated data information
- Error messages
- Server startup information

## License

MIT