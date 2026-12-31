# ORBIT — Personal Life Management System

> Plan your life. Track your actions. Improve every day.

ORBIT is a unified, offline-capable PWA personal operating system built with **React + TypeScript + Vite + Tailwind CSS** on the frontend and **Java 21 + Spring Boot 3.2 + PostgreSQL + Flyway** on the backend.

## Milestone Status

- [x] **Blueprint Approved** — Architecture, schema, API contract, scheduling algorithm, and design system
- [x] **M1 — Foundation & Auth** *(completed)*
- [x] **M2 — Life Areas, Goals, Activities & Habits** *(completed)*
- [x] **M3 — Roadmaps & Document Import** *(completed)*
- [x] **M4 — Scheduling, Timetable & Calendar** *(completed)*
- [x] **M5 — Time Tracker, Fitness, Sleep & Wellness** *(completed)*
- [x] **M6 — Revision Engine & Smart Intelligence** *(completed)*
- [x] **M7 — Notifications, Web Push & Offline Sync** *(completed)*
- [x] **M8 — Analytics, Reports & Export** *(completed)*
- [x] **M9 — Hardening, Tests & Deployment** *(completed)*

## Documentation
- [Production Deployment Guide (Vercel + Render + Neon + Supabase)](docs/deployment.md)
- [Backup & Recovery Guide](docs/backup-recovery.md)

## Quick Start (Local Development)

### 1. Copy environment config
```powershell
Copy-Item .env.example .env
```

### 2. Start PostgreSQL
```powershell
docker compose up -d postgres
```

### 3. Run the Backend
```powershell
cd backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```
API docs: `http://localhost:8080/swagger-ui.html`  
Health check: `http://localhost:8080/actuator/health`

### 4. Run the Frontend
```powershell
cd frontend
npm install
npm run dev
```
App URL: `http://localhost:5173`

## Architecture Overview

- **Backend (`backend/`)** — Modular Spring Boot 3.2 monolith (Java 21), Spring Security with short-lived JWT access tokens + rotating opaque `HttpOnly` refresh cookies, BCrypt password hashing, Flyway migrations, RFC 7807 `ProblemDetail` errors, OpenAPI/Swagger, and portable `FileStorageService` port (`local` dev adapter / `supabase` prod adapter).
- **Frontend (`frontend/`)** — React, TypeScript, Vite, Tailwind CSS, Lucide icons, TanStack Query, React Hook Form + Zod, `vite-plugin-pwa`, responsive desktop sidebar + mobile bottom navigation, light/dark theme, and timezone-aware clock (`Asia/Kolkata` default).

