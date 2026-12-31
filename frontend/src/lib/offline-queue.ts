/**
 * Native IndexedDB offline outbox queue for ORBIT PWA.
 * Uses stable client-generated UUIDs so retries are safely idempotent on /api/v1/sync/push.
 */
import { apiRequest } from '@/lib/api-client'

const DB_NAME = 'orbit_offline_db'
const STORE_NAME = 'sync_queue'
const DB_VERSION = 1

export interface QueuedOperation {
  clientOpId: string
  entityType: string
  entityId?: string
  operation: string
  expectedVersion?: number
  payloadJson: string
  createdAt: string
  retries: number
}

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = window.indexedDB.open(DB_NAME, DB_VERSION)
    req.onupgradeneeded = () => {
      const db = req.result
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'clientOpId' })
      }
    }
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error)
  })
}

export async function enqueueOfflineOperation(
  op: Omit<QueuedOperation, 'clientOpId' | 'createdAt' | 'retries'>,
): Promise<QueuedOperation> {
  const db = await openDb()
  const record: QueuedOperation = {
    ...op,
    clientOpId: crypto.randomUUID(),
    createdAt: new Date().toISOString(),
    retries: 0,
  }
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite')
    tx.objectStore(STORE_NAME).put(record)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
  return record
}

export async function getPendingOperations(): Promise<QueuedOperation[]> {
  try {
    const db = await openDb()
    return await new Promise<QueuedOperation[]>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly')
      const req = tx.objectStore(STORE_NAME).getAll()
      req.onsuccess = () => resolve((req.result as QueuedOperation[]) ?? [])
      req.onerror = () => reject(req.error)
    })
  } catch {
    return []
  }
}

export async function removeOperation(clientOpId: string): Promise<void> {
  const db = await openDb()
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite')
    tx.objectStore(STORE_NAME).delete(clientOpId)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

export async function flushOfflineQueue(): Promise<{ synced: number; conflicts: number; failed: number }> {
  const pending = await getPendingOperations()
  if (pending.length === 0) return { synced: 0, conflicts: 0, failed: 0 }

  try {
    const res = await apiRequest<{
      results: { clientOpId: string; status: 'APPLIED' | 'DUPLICATE' | 'CONFLICT' }[]
    }>('/sync/push', {
      method: 'POST',
      body: { operations: pending },
    })
    let synced = 0
    let conflicts = 0
    for (const r of res.results) {
      if (r.status === 'APPLIED' || r.status === 'DUPLICATE') {
        await removeOperation(r.clientOpId)
        synced++
      } else {
        conflicts++
      }
    }
    return { synced, conflicts, failed: 0 }
  } catch {
    return { synced: 0, conflicts: 0, failed: pending.length }
  }
}

