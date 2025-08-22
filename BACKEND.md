# Backend API & Sync Design (PostgreSQL)

This document specifies the backend needed by the Android app (Financier) for signup, login, token auth, profile, and optional cloud sync/backup. It aligns with the app’s Retrofit interfaces in `AuthApiService.kt`.

## Overview
- Base URL: `https://<host>/` (dev: `http://localhost:8080/`)
- Auth: JWT access tokens (short-lived) + refresh tokens (long-lived)
- Data at rest: store user financial data as encrypted blobs (the client encrypts; server never sees plaintext)
- Sync model: device-scoped snapshots with optional CRDT operation log for future merging

## Endpoints
- POST `/auth/signup` → { fullName, email, password } → AuthResponse
- POST `/auth/login` → { email, password } → AuthResponse
- POST `/auth/refresh` → { refreshToken } → AuthResponse
- POST `/auth/logout` (Auth) → 204; revokes current refresh token
- POST `/auth/verify-token` (Auth) → { valid, expiresAt, user }
- GET `/user/profile` (Auth) → UserProfile
- PUT `/user/profile` (Auth) → UpdateProfileRequest → UserProfile
- POST `/sync/upload` (Auth) → encrypted snapshot upload
- GET `/sync/download` (Auth, query: `deviceId`, optional `sinceVersion`) → latest snapshot/changes

Authorization header: `Authorization: Bearer <accessToken>`

## Models (as used by the client)
- AuthResponse: { success, message?, user?, accessToken?, refreshToken?, expiresIn }
- UserProfile: { id, fullName, email, profileImageUrl?, createdAt, lastLoginAt?, isEmailVerified, preferences? }
- UpdateProfileRequest: { fullName?, profileImageUrl?, preferences? }
- TokenValidationResponse: { valid, expiresAt?, user? }

## Sync Payloads
- Upload body (JSON):
  {
    "deviceId": "string",
    "dataset": "budgets|transactions|all",
    "version": 123,               // client-monotonic per device/dataset
    "clock": { "<nodeId>": n },  // optional vector clock for CRDT
    "data": "<base64-encrypted-blob>",
    "contentHash": "sha256-hex"   // of ciphertext
  }
- Download response:
  {
    "deviceId": "string",
    "dataset": "...",
    "version": 124,
    "clock": { ... },
    "data": "<base64-encrypted-blob>",
    "contentHash": "sha256-hex",
    "createdAt": "ISO-8601"
  }

## PostgreSQL Schema (SQL)
- Users
  CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name TEXT NOT NULL,
    email CITEXT UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    is_email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    profile_image_url TEXT,
    preferences JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_login_at TIMESTAMPTZ
  );
- Refresh Tokens
  CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash TEXT NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
  );
  CREATE INDEX ON refresh_tokens(user_id);
- Sync Snapshots
  CREATE TABLE sync_snapshots (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_id TEXT NOT NULL,
    dataset TEXT NOT NULL,
    version BIGINT NOT NULL,
    clock JSONB,
    data BYTEA NOT NULL,
    content_hash TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(user_id, device_id, dataset, version)
  );
  CREATE INDEX ON sync_snapshots(user_id, device_id, dataset, created_at DESC);

Notes
- Use `pgcrypto` or app-level hashing (bcrypt for passwords, SHA-256 for refresh tokens).
- Enable `citext` extension for case-insensitive emails.

## Auth Flow
- Signup: hash password with bcrypt (cost 10–12), insert user; issue JWT access (e.g., 15m) and opaque refresh token (e.g., 30d). Store only a hash of refresh token.
- Login: verify bcrypt, update `last_login_at`, issue new tokens, optionally revoke old refresh tokens for that device.
- Refresh: validate refresh token (hash + not expired + not revoked), rotate by issuing new pair and revoking prior refresh token.
- Logout: mark refresh token for this session as revoked.

## Error Model
Return JSON with HTTP status codes:
{ "code": "<STRING>", "message": "<details>", "details": { ... } }
- 400 invalid_request, 401 unauthorized, 403 forbidden, 404 not_found, 409 conflict, 429 too_many_requests, 500 server_error

## Example Requests
- Login
  curl -X POST http://localhost:8080/auth/login \\
    -H 'Content-Type: application/json' \\
    -d '{"email":"a@b.com","password":"secret"}'
- Upload Sync
  curl -X POST http://localhost:8080/sync/upload \\
    -H 'Authorization: Bearer <access>' -H 'Content-Type: application/json' \\
    -d '{"deviceId":"dev1","dataset":"all","version":7,"data":"<b64>","contentHash":"<sha256>"}'

## Implementation Notes
- JWT: HS256 with strong secret or RS256 keypair; include `sub` = user id, `exp`, `iat`.
- CORS: restrict to app/dev domains; rate-limit `/auth/*`.
- Sync semantics: server stores last good snapshot per device/dataset; client merges via its CRDT then uploads new snapshot. Server treats content as opaque ciphertext.
- Migrations: maintain with a tool (e.g., Flyway, Atlas). Create required extensions: `CREATE EXTENSION IF NOT EXISTS citext;` and `pgcrypto` if used.

## Service Layout (suggested)
- `/auth` (controller + service)
- `/user` (controller + service)
- `/sync` (controller + service, blob storage via `BYTEA`)
- `db` (migrations), `middleware` (auth, rate limit), `config` (env), `tests` (integration).

Env Vars
- `DATABASE_URL=postgres://user:pass@host:5432/db`
- `JWT_SECRET` or `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`
- `ACCESS_TOKEN_TTL=15m`, `REFRESH_TOKEN_TTL=30d`
- `SERVER_URL=http://localhost:8080`

This spec matches the app’s Retrofit expectations and adds cloud sync without handling plaintext data on the server.

