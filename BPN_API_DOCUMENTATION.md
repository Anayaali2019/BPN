# BPN API Documentation

## Ubuntu Backend API (v1)

### Uploads
- `POST /api/v1/upload/document`
- `POST /api/v1/upload/payment-receipt`
- `POST /api/v1/upload/shop-image`
- `POST /api/v1/upload/chat-attachment`

### Files
- `GET /api/v1/files/:fileId`
- `DELETE /api/v1/files/:fileId`

### Health
- `GET /api/v1/health`

## Document Processing
- PDF page counting.
- Office document (DOCX, XLSX, PPTX) page counting via LibreOffice.
