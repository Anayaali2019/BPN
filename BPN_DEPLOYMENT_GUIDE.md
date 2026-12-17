# BPN Deployment Guide

## Ubuntu Server Requirements
- Node.js & npm.
- LibreOffice (for document processing).
- Systemd for process management.
- Nginx as reverse proxy.
- SSL Certificate (Let's Encrypt).

## Backend Setup
1. Clone `bpn-backend` repository.
2. Install dependencies: `npm install`.
3. Configure `.env`.
4. Set up Firebase Admin SDK JSON.
5. Create `uploads` directories with correct permissions.
6. Set up cron job for 7-day file deletion.
