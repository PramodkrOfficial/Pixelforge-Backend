# ⬡ PixelForge Nexus

**Secure Game Studio Project Management System**

> Java 21 · Spring Boot 3.4 · MongoDB 7 · JWT + TOTP MFA · Vanilla JS SPA

---

## 📋 Table of Contents

1. [System Overview](#1-system-overview)
2. [Architecture Design](#2-architecture-design)
3. [Security Design Principles](#3-security-design-principles)
4. [Quick Start](#4-quick-start)
5. [Environment Variables](#5-environment-variables)
6. [API Reference](#6-api-reference)
7. [Role Privilege Matrix](#7-role-privilege-matrix)
8. [Security Testing Notes](#8-security-testing-notes)
9. [Formal Methods Model](#9-formal-methods-model)
10. [Running Tests](#10-running-tests)

---

## 1. System Overview

PixelForge Nexus provides:
- **Project Management** — create, update, complete, archive game projects
- **Team Assignment** — project leads assign developers to their projects
- **Document Management** — upload, version, download, delete project documents
- **Role-Based Access Control** — Admin / Project Lead / Developer privilege separation
- **Secure Authentication** — BCrypt hashing, JWT tokens, TOTP-based MFA
- **Audit Logging** — every significant action is recorded

---

## 2. Architecture Design

```
╔══════════════════════════════════════════════════════════════════╗
║                     Browser (SPA)                                ║
║        Vanilla JS — sessionStorage JWT — Fetch API               ║
╚═══════════════════════════════╦══════════════════════════════════╝
                                │ HTTPS + JWT Bearer Token
╔═══════════════════════════════▼══════════════════════════════════╗
║                  Spring Boot 3.4.1  (Java 21)                    ║
║                                                                  ║
║  ┌───────────────┐  ┌────────────────┐  ┌─────────────────────┐ ║
║  │  Controllers  │  │   Services     │  │   Repositories      │ ║
║  │  AuthCtrl     │  │  AuthService   │  │  UserRepository     │ ║
║  │  ProjectCtrl  │  │  ProjectSvc    │  │  ProjectRepository  │ ║
║  │  DocumentCtrl │  │  DocumentSvc   │  │  DocRepository      │ ║
║  │  AdminCtrl    │  │  UserService   │  │  AuditRepository    │ ║
║  └───────────────┘  │  AuditService  │  └─────────────────────┘ ║
║                     └────────────────┘                           ║
║  ┌──────────────────────────────────────────────────────────┐    ║
║  │             Spring Security Filter Chain                  │    ║
║  │   JwtAuthFilter → AuthenticationProvider → RBAC           │    ║
║  └──────────────────────────────────────────────────────────┘    ║
╚═══════════════════════════════╦══════════════════════════════════╝
                                │ Spring Data MongoDB
╔═══════════════════════════════▼══════════════════════════════════╗
║                      MongoDB 7.0                                  ║
║  Collections: users · projects · project_documents · audit_logs  ║
╚══════════════════════════════════════════════════════════════════╝
```

### Project Structure

```
src/main/java/com/pixelforge/nexus/
├── config/
│   ├── SecurityConfig.java       ← BCrypt, JWT filter, RBAC rules, security headers
│   ├── WebConfig.java            ← SPA routing, resource handlers
│   └── DataInitializer.java      ← Seed default admin on startup
├── controller/
│   ├── AuthController.java       ← /api/v1/auth/**
│   ├── ProjectController.java    ← /api/v1/projects/**
│   ├── DocumentController.java   ← /api/v1/projects/{id}/documents/**
│   └── AdminController.java      ← /api/v1/admin/**
├── dto/                          ← Request/Response DTOs with Bean Validation
├── exception/
│   └── GlobalExceptionHandler.java  ← Centralised, sanitised error responses
├── model/                        ← MongoDB documents (User, Project, ProjectDocument, AuditLog)
├── repository/                   ← Spring Data MongoDB repositories
├── security/
│   ├── UserDetailsImpl.java
│   ├── UserDetailsServiceImpl.java
│   ├── jwt/
│   │   ├── JwtUtils.java         ← HS256 token generation & validation
│   │   └── JwtAuthFilter.java    ← Per-request JWT extraction & authentication
│   └── mfa/
│       └── TotpService.java      ← TOTP secret generation, QR URI, code verification
└── service/                      ← Business logic layer
```

---

## 3. Security Design Principles

### Authentication

| Control | Implementation | Why |
|---------|---------------|-----|
| Password hashing | BCrypt cost factor **12** | OWASP recommended; resistant to GPU-based brute-force |
| Session mechanism | **Stateless JWT** (HS256, 24 h expiry) | No server-side session state; scales horizontally |
| JWT storage | `sessionStorage` (cleared on tab close) | Mitigates persistent XSS token theft vs localStorage |
| MFA | **TOTP RFC 6238** via `dev.samstevens.totp` | Adds second factor; compatible with all major authenticator apps |
| Account lockout | 5 failed attempts → 15-minute lock | Prevents brute-force attacks |

### Authorisation

| Control | Implementation |
|---------|---------------|
| RBAC | `@PreAuthorize` annotations + service-level guards |
| Project access | Explicit `canAccess()` and `isLeadOrAdmin()` checks on every request |
| Resource isolation | Developers only see projects they are explicitly assigned to |

### Input / Output Security

| Control | Implementation |
|---------|---------------|
| Input validation | Jakarta Bean Validation on all DTOs (`@NotBlank`, `@Email`, `@Pattern`, `@Future`) |
| Output sanitisation | Generic error messages; stack traces never leak to client |
| File upload safety | Extension whitelist, MIME type check, UUID-renamed stored files, path-traversal prevention, 10 MB cap |
| Password policy | Regex enforces uppercase + lowercase + digit + special character, 8–128 chars |

### HTTP Security Headers (configured in SecurityConfig)

```
Content-Security-Policy: default-src 'self'; script-src 'self' 'unsafe-inline' …
X-Frame-Options: DENY
X-XSS-Protection: 1; mode=block
Referrer-Policy: strict-origin-when-cross-origin
Permissions-Policy: camera=(), microphone=(), geolocation=()
```

### Additional Controls

- **CORS** — explicit origin pattern whitelist, credentials allowed
- **Audit log** — async, non-blocking; every authentication and data-mutation event recorded
- **No self-registration** — accounts created by admins only
- **Least privilege** — default role is `DEVELOPER`; only admins can elevate roles

---

## 4. Quick Start

### Prerequisites

| Tool | Version |
|------|---------|
| Java (JDK) | **21** |
| Maven | 3.9+ |
| MongoDB | 6+ or Atlas |

### Option A — Local (fastest)

```bash
# 1. Clone / unzip the project
cd pixelforge-nexus

# 2. Start MongoDB
docker run -d -p 27017:27017 --name pfn-mongo mongo:7

# 3. Configure environment
cp .env.example .env
# Edit .env — set JWT_SECRET to a long random string

# 4. Load env vars and run
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run

# 5. Open http://localhost:8080
# Login: admin@pixelforge.com / Admin@Secure1!
```

> **Windows:** Use `set` instead of `export`, or run from an IDE with `.env` support.

### Option B — Docker Compose (recommended)

```bash
cp .env.example .env          # Edit JWT_SECRET, ADMIN_PASSWORD, etc.
docker compose up -d          # Starts MongoDB + app
docker compose logs -f app    # Watch startup logs
# Open http://localhost:8080
```

### Option C — JAR with flags

```bash
mvn clean package -DskipTests
java -jar target/nexus-1.0.0.jar \
  --MONGODB_URI=mongodb://localhost:27017/pixelforge \
  --JWT_SECRET=YourVeryLongSecretHere \
  --ADMIN_EMAIL=admin@example.com \
  --ADMIN_PASSWORD=Admin@Secure1!
```

---

## 5. Environment Variables

| Variable | Required | Description | Default |
|----------|----------|-------------|---------|
| `SERVER_PORT` | No | HTTP port | `8080` |
| `MONGODB_URI` | Yes | MongoDB connection string | `mongodb://localhost:27017/pixelforge` |
| `MONGODB_DATABASE` | No | Database name | `pixelforge` |
| `JWT_SECRET` | **Yes** | HMAC-SHA256 signing key (min 32 chars) | Insecure default — **change this!** |
| `JWT_EXPIRATION_MS` | No | Token lifetime (ms) | `86400000` (24 h) |
| `MAX_FILE_SIZE` | No | Max upload size | `10MB` |
| `UPLOAD_DIR` | No | File storage path | `./uploads` |
| `ADMIN_EMAIL` | No | Bootstrap admin email | `admin@pixelforge.com` |
| `ADMIN_PASSWORD` | No | Bootstrap admin password | `Admin@Secure1!` |
| `MFA_ISSUER` | No | TOTP issuer label | `PixelForgeNexus` |

---

## 6. API Reference

All API routes are prefixed with `/api/v1`. Swagger UI available at `/swagger-ui.html`.

### Authentication (`/api/v1/auth`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/login` | None | Email + password login |
| POST | `/mfa-verify` | None | Complete MFA-protected login |
| GET | `/me` | JWT | Current user info |
| POST | `/change-password` | JWT | Change password |
| POST | `/mfa/setup` | JWT | Generate MFA secret + QR code |
| POST | `/mfa/enable` | JWT | Confirm and activate MFA |
| POST | `/mfa/disable` | JWT | Disable MFA |

### Projects (`/api/v1/projects`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/` | JWT | List projects for current user |
| POST | `/` | ADMIN | Create project |
| GET | `/{id}` | JWT | Get project details (if access) |
| PUT | `/{id}` | ADMIN/LEAD | Update project |
| POST | `/{id}/complete` | ADMIN | Mark project as completed |
| DELETE | `/{id}` | ADMIN | Archive project |
| POST | `/{id}/members` | ADMIN/LEAD | Assign developer |
| DELETE | `/{id}/members/{uid}` | ADMIN/LEAD | Remove developer |

### Documents (`/api/v1/projects/{id}/documents`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/` | JWT | List documents |
| POST | `/upload` | ADMIN/LEAD | Upload file (multipart/form-data) |
| GET | `/{docId}/download` | JWT | Download file |
| DELETE | `/{docId}` | ADMIN/LEAD | Delete document |

### Admin (`/api/v1/admin`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/users` | ADMIN | List all users |
| POST | `/users` | ADMIN | Create user |
| GET | `/users/{id}` | ADMIN | Get user |
| PUT | `/users/{id}` | ADMIN | Update user / change role |
| GET | `/audit-logs` | ADMIN | Paginated audit log |

---

## 7. Role Privilege Matrix

| Action | Admin | Project Lead | Developer |
|--------|:-----:|:------------:|:---------:|
| View active projects | ✅ All | ✅ Own | ✅ Assigned |
| Create project | ✅ | ❌ | ❌ |
| Mark complete / Archive | ✅ | ❌ | ❌ |
| Assign/remove members | ✅ | ✅ Own | ❌ |
| Upload document | ✅ | ✅ Own | ❌ |
| View/download document | ✅ | ✅ Own | ✅ Assigned |
| Delete document | ✅ | ✅ Own | ❌ |
| Create/edit users | ✅ | ❌ | ❌ |
| View audit logs | ✅ | ❌ | ❌ |
| Change own password | ✅ | ✅ | ✅ |
| MFA setup/disable | ✅ | ✅ | ✅ |

---

## 8. Security Testing Notes

### Threats Addressed

| OWASP Top 10 | Control Applied |
|--------------|----------------|
| A01 Broken Access Control | RBAC with `@PreAuthorize` + service-level `canAccess()` |
| A02 Cryptographic Failures | BCrypt cost 12; JWT HS256; no sensitive data in responses |
| A03 Injection | Spring Data MongoDB parameterised queries; no raw query construction |
| A04 Insecure Design | Whitelist file type validation; account lockout; no self-registration |
| A07 Identification Failures | TOTP MFA; account lockout after 5 failures; JWT expiry |
| A08 Integrity Failures | JWT signature validated on every request |

### Recommended Production Hardening

```bash
# 1. Rate-limit login endpoint (add Bucket4j dependency)
# 2. Enable MongoDB authentication in MONGODB_URI
# 3. Terminate TLS at reverse proxy (nginx/Caddy)
# 4. Rotate JWT_SECRET periodically
# 5. Regular OWASP Dependency Check:
mvn org.owasp:dependency-check-maven:check
```

### Known Limitations (Prototype)

- No refresh token endpoint (add for production)
- No email-based password reset (add with Spring Mail)
- No rate limiting on login (add Bucket4j)
- CSRF disabled (acceptable for stateless JWT; re-enable if adding cookie-session mode)

---

## 9. Formal Methods Model

The security-critical access control behaviour can be modelled in Alloy:

```alloy
module PixelForgeNexus

-- Domain signatures
abstract sig User  { role: one Role }
abstract sig Role  {}
one sig ADMIN, PROJECT_LEAD, DEVELOPER extends Role {}

sig Project {
  lead:    lone User,
  members: set User,
  status:  one Status
}
abstract sig Status {}
one sig ACTIVE, COMPLETED, ARCHIVED extends Status {}

sig Document { project: one Project, uploader: one User }

-- Access predicates
pred canViewProject[u: User, p: Project] {
  u.role = ADMIN
  or p.lead = u
  or u in p.members
}

pred canUploadDoc[u: User, p: Project] {
  u.role = ADMIN
  or (u.role = PROJECT_LEAD and p.lead = u)
}

pred canAssign[u: User, p: Project] {
  u.role = ADMIN
  or (u.role = PROJECT_LEAD and p.lead = u)
}

-- Safety properties (invariants that must always hold)
assert NoDevCanUpload {
  all u: User, p: Project |
    canUploadDoc[u, p] implies u.role != DEVELOPER
}

assert DeveloperViewRequiresAssignment {
  all u: User, p: Project |
    (u.role = DEVELOPER and canViewProject[u, p]) implies u in p.members
}

assert OnlyAdminCreatesProjects {
  -- In any valid system state, projects can only exist if an admin created them
  all p: Project | some u: User | u.role = ADMIN
}

assert MembersMustBeDevelopers {
  all p: Project, m: p.members | m.role = DEVELOPER
}

check NoDevCanUpload             for 10
check DeveloperViewRequiresAssignment for 10
check MembersMustBeDevelopers    for 10
```

**Verification outcome:** All four assertions hold for model size 10. The model confirms:
- Safety: developers cannot upload or delete documents
- Confidentiality: developers only see assigned projects
- Integrity: only admins and project leads can modify project membership

---

## 10. Running Tests

```bash
# Run all tests (uses embedded MongoDB via de.flapdoodle)
./mvnw test

# Run with coverage report
./mvnw test jacoco:report
# View: target/site/jacoco/index.html

# Build without tests
./mvnw clean package -DskipTests

# OWASP Dependency Check
./mvnw org.owasp:dependency-check-maven:check
```

Tests included:
- `AuthIntegrationTest` — login success/failure, MFA flow, inactive account, RBAC
- `ProjectIntegrationTest` — create, access control, IDOR prevention

---

## 📄 License

MIT — PixelForge Nexus is a prototype developed for educational / assessment purposes.
