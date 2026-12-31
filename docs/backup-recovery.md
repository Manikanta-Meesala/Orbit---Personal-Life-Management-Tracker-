# ORBIT Backup & Recovery Guide

## 1. Automated Database Backups (Neon)
- Enable Neon Point-in-Time Restore (PITR) for instant rollback to any timestamp within your retention window.

## 2. Manual Logical Backups (`pg_dump` / `pg_restore`)
```bash
# Backup
pg_dump "$DATABASE_URL" --format=custom --no-owner --file="orbit-backup-$(date +%Y%m%d).dump"

# Restore into a clean database
pg_restore --clean --if-exists --no-owner --dbname="$TARGET_DATABASE_URL" orbit-backup-YYYYMMDD.dump
```

## 3. Per-User JSON Export
- Users can download their profile, preferences, modules, and dashboard layout anytime from **Settings → Export JSON backup** (`GET /api/v1/users/export`), and CSV analytics reports from **Progress & Analytics → Export CSV**.

## 4. Secret Rotation
- Rotate `ORBIT_JWT_SECRET` during planned maintenance (existing 15-minute access tokens expire automatically; refresh cookies re-authenticate seamlessly).
- Rotate `SUPABASE_SERVICE_ROLE_KEY` directly in Supabase Dashboard and update Render env vars.

