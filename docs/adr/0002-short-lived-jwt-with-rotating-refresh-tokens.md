# Short-Lived JWT Access Tokens with Rotating Refresh Sessions

**Status**: accepted

We decided to pair 15-minute stateless JWT access tokens with opaque refresh tokens stored as SHA-256 hashes in PostgreSQL, rotating the refresh token on every `/auth/refresh` call and revoking the session on logout or token reuse detection. A single long-lived JWT cannot be revoked cleanly, while rotating refresh sessions protect both API consumers and the installable PWA.
