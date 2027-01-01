/**
 * Device-local IndexedDB File Vault for ORBIT PWA.
 *
 * Keeps original uploaded PDF/DOCX/XLSX/CSV/MD/TXT roadmap files strictly on the
 * user's installed device (zero server disk/cloud cost, survives Render restarts).
 * Structured roadmap topics, tasks, and progress remain synced in Neon PostgreSQL.
 */

const DB_NAME = 'orbit_document_vault_db'
const STORE_NAME = 'files'
const DB_VERSION = 1

export interface LocalDocumentRecord {
  documentId: string
  userId: string
  roadmapId: string | null
  filename: string
  mimeType: string
  sizeBytes: number
  savedAt: string
  blob: Blob
}

function normalizeMimeType(filename: string, rawType?: string): string {
  const lower = filename.toLowerCase()
  if (lower.endsWith('.pdf')) return 'application/pdf'
  if (lower.endsWith('.md') || lower.endsWith('.markdown')) return 'text/markdown'
  if (lower.endsWith('.txt')) return 'text/plain'
  if (lower.endsWith('.csv')) return 'text/csv'
  if (lower.endsWith('.docx')) {
    return 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
  }
  if (lower.endsWith('.xlsx')) {
    return 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  }
  if (lower.endsWith('.xls')) return 'application/vnd.ms-excel'
  return rawType && rawType.trim().length > 0 ? rawType : 'application/octet-stream'
}

function openVaultDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = window.indexedDB.open(DB_NAME, DB_VERSION)
    req.onupgradeneeded = () => {
      const db = req.result
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        const store = db.createObjectStore(STORE_NAME, { keyPath: 'documentId' })
        store.createIndex('userId', 'userId', { unique: false })
        store.createIndex('roadmapId', 'roadmapId', { unique: false })
      }
    }
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error)
  })
}

export async function saveLocalDocumentFile(params: {
  documentId: string
  userId: string
  roadmapId?: string | null
  file: File
}): Promise<LocalDocumentRecord> {
  const mimeType = normalizeMimeType(params.file.name, params.file.type)
  const blob =
    params.file.type === mimeType
      ? params.file
      : new Blob([await params.file.arrayBuffer()], { type: mimeType })

  const record: LocalDocumentRecord = {
    documentId: params.documentId,
    userId: params.userId,
    roadmapId: params.roadmapId ?? null,
    filename: params.file.name,
    mimeType,
    sizeBytes: blob.size,
    savedAt: new Date().toISOString(),
    blob,
  }

  const db = await openVaultDb()
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite')
    tx.objectStore(STORE_NAME).put(record)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
  return record
}

export async function linkLocalDocumentToRoadmap(
  documentId: string,
  userId: string,
  roadmapId: string,
): Promise<void> {
  const existing = await getLocalDocumentFile(documentId, userId)
  if (!existing) return
  const db = await openVaultDb()
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite')
    tx.objectStore(STORE_NAME).put({ ...existing, roadmapId })
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

export async function getLocalDocumentFile(
  documentId: string,
  userId: string,
): Promise<LocalDocumentRecord | null> {
  try {
    const db = await openVaultDb()
    return await new Promise<LocalDocumentRecord | null>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly')
      const req = tx.objectStore(STORE_NAME).get(documentId)
      req.onsuccess = () => {
        const rec = req.result as LocalDocumentRecord | undefined
        if (!rec || rec.userId !== userId) {
          resolve(null)
          return
        }
        resolve(rec)
      }
      req.onerror = () => reject(req.error)
    })
  } catch {
    return null
  }
}

export async function getLocalDocumentsForUser(userId: string): Promise<LocalDocumentRecord[]> {
  try {
    const db = await openVaultDb()
    return await new Promise<LocalDocumentRecord[]>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly')
      const idx = tx.objectStore(STORE_NAME).index('userId')
      const req = idx.getAll(userId)
      req.onsuccess = () => {
        const list = (req.result as LocalDocumentRecord[]) ?? []
        list.sort((a, b) => b.savedAt.localeCompare(a.savedAt))
        resolve(list)
      }
      req.onerror = () => reject(req.error)
    })
  } catch {
    return []
  }
}

export async function deleteLocalDocumentFile(documentId: string, userId: string): Promise<void> {
  const existing = await getLocalDocumentFile(documentId, userId)
  if (!existing) return
  const db = await openVaultDb()
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite')
    tx.objectStore(STORE_NAME).delete(documentId)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

export function isPdfDocument(record: Pick<LocalDocumentRecord, 'filename' | 'mimeType'>): boolean {
  return (
    record.mimeType === 'application/pdf' ||
    record.filename.toLowerCase().endsWith('.pdf')
  )
}

export function isTextDocument(record: Pick<LocalDocumentRecord, 'filename' | 'mimeType'>): boolean {
  const lower = record.filename.toLowerCase()
  return (
    record.mimeType.startsWith('text/') ||
    lower.endsWith('.md') ||
    lower.endsWith('.markdown') ||
    lower.endsWith('.txt') ||
    lower.endsWith('.csv')
  )
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

export function downloadLocalDocument(record: LocalDocumentRecord): void {
  const blob = new Blob([record.blob], { type: record.mimeType })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = record.filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
}

export function supportsDirectoryPicker(): boolean {
  return typeof window !== 'undefined' && 'showDirectoryPicker' in window
}

export async function saveDocumentsToPickedFolder(records: LocalDocumentRecord[]): Promise<number> {
  if (!supportsDirectoryPicker()) {
    throw new Error('Folder saving is supported on desktop Chrome/Edge. Use Download on mobile.')
  }
  const picker = (
    window as unknown as {
      showDirectoryPicker: (opts?: { mode?: 'readwrite' }) => Promise<FileSystemDirectoryHandle>
    }
  ).showDirectoryPicker
  const dirHandle = await picker({ mode: 'readwrite' })
  let saved = 0
  for (const record of records) {
    const safeName = record.filename.replace(/[<>:"/\\|?*]/g, '_')
    const fileHandle = await dirHandle.getFileHandle(safeName, { create: true })
    const writable = await fileHandle.createWritable()
    await writable.write(record.blob)
    await writable.close()
    saved++
  }
  return saved
}
