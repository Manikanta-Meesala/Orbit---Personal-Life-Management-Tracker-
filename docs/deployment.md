# ORBIT Production Deployment Guide

Portable stack: **Vercel (Frontend PWA) · Render (Spring Boot Docker API) · Neon (PostgreSQL 16) · Supabase Storage (Private Documents)**

## 1. Database — Neon PostgreSQL
1. Create a project and database named `orbit` on [Neon](https://neon.tech).
2. Copy the JDBC connection string:
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://<host>/orbit?sslmode=require`
   - `SPRING_DATASOURCE_USERNAME=<user>`
   - `SPRING_DATASOURCE_PASSWORD=<password>`
3. Flyway runs `V1__...` through `V9__...` automatically on backend startup (`ddl-auto=validate`).

## 2. File Storage — Supabase Storage
1. Create a **private** bucket named `orbit-documents`.
2. Set on Render:
   - `ORBIT_STORAGE_PROVIDER=supabase`
   - `SUPABASE_URL=https://<project>.supabase.co`
   - `SUPABASE_SERVICE_ROLE_KEY=<service-role-key>`
   - `SUPABASE_STORAGE_BUCKET=orbit-documents`
3. Never commit service-role keys to Git or store binary files in PostgreSQL tables.

## 3. Backend — Render
1. Connect the repository to [Render](https://render.com) using [render.yaml](../render.yaml).
2. Provide the `sync: false` environment variables above.
3. Verify health check: `GET https://<your-api>.onrender.com/actuator/health` → `{"status":"UP"}`.

## 4. Frontend PWA — Vercel
1. Import `frontend/` into [Vercel](https://vercel.com) (`vercel.json` is preconfigured).
2. Set `VITE_API_BASE_URL=https://<your-api>.onrender.com/api/v1`.
3. Add the Vercel domain to Render's `ORBIT_CORS_ALLOWED_ORIGINS`.
4. Open on Android Chrome / iPhone Safari and choose **Add to Home Screen** to install ORBIT as a PWA.

