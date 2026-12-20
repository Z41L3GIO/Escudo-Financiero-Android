/**
 * EscudoVault — Bóveda Local Cifrada (Web Crypto AES-GCM 256-bit + PBKDF2 + IndexedDB)
 * Almacenamiento 100% en navegador con expiración automática a 7 días y borrado en Panic Exit.
 */
(function (global) {
  'use strict';

  const DB_NAME = 'EscudoFinancieroVaultDB';
  const DB_VERSION = 1;
  const STORE_NAME = 'vault_records';
  const TTL_DAYS = 7;
  const TTL_MS = TTL_DAYS * 24 * 60 * 60 * 1000;

  let dbAvailable = typeof indexedDB !== 'undefined' && Boolean(global.crypto && global.crypto.subtle);
  const memoryFallback = new Map();

  function openDb() {
    return new Promise((resolve, reject) => {
      if (typeof indexedDB === 'undefined') {
        reject(new Error('IndexedDB_UNAVAILABLE'));
        return;
      }
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = (ev) => {
        const db = ev.target.result;
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME, { keyPath: 'id' });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error || new Error('IndexedDB_ERROR'));
    });
  }

  async function deriveAesKey(passphrase, saltBytes) {
    const enc = new TextEncoder();
    const keyMaterial = await global.crypto.subtle.importKey(
      'raw',
      enc.encode(String(passphrase)),
      { name: 'PBKDF2' },
      false,
      ['deriveKey']
    );
    return global.crypto.subtle.deriveKey(
      {
        name: 'PBKDF2',
        salt: saltBytes,
        iterations: 120000,
        hash: 'SHA-256'
      },
      keyMaterial,
      { name: 'AES-GCM', length: 256 },
      false,
      ['encrypt', 'decrypt']
    );
  }

  function bytesToBase64(bytes) {
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin);
  }

  function base64ToBytes(b64) {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  async function saveEncrypted(id, passphrase, dataObj, meta = {}) {
    if (!passphrase || String(passphrase).length < 4) {
      throw new Error('Define una frase o PIN de cifrado de al menos 4 caracteres.');
    }
    if (!global.crypto || !global.crypto.subtle) {
      throw new Error('Web Crypto API no disponible en este contexto.');
    }

    const salt = global.crypto.getRandomValues(new Uint8Array(16));
    const iv = global.crypto.getRandomValues(new Uint8Array(12));
    const key = await deriveAesKey(passphrase, salt);
    const plaintext = new TextEncoder().encode(JSON.stringify(dataObj));
    const cipherBuf = await global.crypto.subtle.encrypt(
      { name: 'AES-GCM', iv },
      key,
      plaintext
    );

    const now = Date.now();
    const record = {
      id: String(id),
      kind: meta.kind || 'expediente',
      label: meta.label || id,
      createdAt: now,
      expiresAt: now + TTL_MS,
      salt: bytesToBase64(salt),
      iv: bytesToBase64(iv),
      ciphertext: bytesToBase64(new Uint8Array(cipherBuf))
    };

    try {
      const db = await openDb();
      await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).put(record);
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => reject(tx.error);
      });
      db.close();
      return { stored: 'indexeddb', id: record.id, expiresAt: record.expiresAt };
    } catch (err) {
      dbAvailable = false;
      memoryFallback.set(record.id, record);
      return { stored: 'memory-incognito', id: record.id, expiresAt: record.expiresAt };
    }
  }

  async function purgeExpired() {
    const now = Date.now();
    for (const [k, rec] of memoryFallback.entries()) {
      if (rec.expiresAt && rec.expiresAt < now) memoryFallback.delete(k);
    }
    try {
      const db = await openDb();
      await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        const store = tx.objectStore(STORE_NAME);
        const req = store.getAll();
        req.onsuccess = () => {
          const rows = req.result || [];
          rows.forEach((r) => {
            if (r.expiresAt && r.expiresAt < now) {
              store.delete(r.id);
            }
          });
        };
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => reject(tx.error);
      });
      db.close();
    } catch (e) {}
  }

  async function listMetadata() {
    await purgeExpired();
    const out = [];
    memoryFallback.forEach((r) => {
      out.push({ id: r.id, kind: r.kind, label: r.label, createdAt: r.createdAt, expiresAt: r.expiresAt });
    });
    try {
      const db = await openDb();
      const rows = await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readonly');
        const req = tx.objectStore(STORE_NAME).getAll();
        req.onsuccess = () => resolve(req.result || []);
        req.onerror = () => reject(req.error);
      });
      db.close();
      rows.forEach((r) => {
        if (!out.some((x) => x.id === r.id)) {
          out.push({ id: r.id, kind: r.kind, label: r.label, createdAt: r.createdAt, expiresAt: r.expiresAt });
        }
      });
    } catch (e) {}
    return out.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  }

  async function loadEncrypted(id, passphrase) {
    await purgeExpired();
    let rec = memoryFallback.get(String(id)) || null;
    if (!rec) {
      try {
        const db = await openDb();
        rec = await new Promise((resolve, reject) => {
          const tx = db.transaction(STORE_NAME, 'readonly');
          const req = tx.objectStore(STORE_NAME).get(String(id));
          req.onsuccess = () => resolve(req.result || null);
          req.onerror = () => reject(req.error);
        });
        db.close();
      } catch (e) {}
    }
    if (!rec) {
      throw new Error('Registro cifrado no encontrado o expirado (vigencia máxima 7 días).');
    }
    const salt = base64ToBytes(rec.salt);
    const iv = base64ToBytes(rec.iv);
    const ciphertext = base64ToBytes(rec.ciphertext);
    const key = await deriveAesKey(passphrase, salt);
    try {
      const plainBuf = await global.crypto.subtle.decrypt(
        { name: 'AES-GCM', iv },
        key,
        ciphertext
      );
      const jsonStr = new TextDecoder().decode(plainBuf);
      return JSON.parse(jsonStr);
    } catch (err) {
      throw new Error('PIN o frase secreta incorrecta para descifrar el expediente.');
    }
  }

  async function deleteRecord(id) {
    memoryFallback.delete(String(id));
    try {
      const db = await openDb();
      await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).delete(String(id));
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => reject(tx.error);
      });
      db.close();
    } catch (e) {}
  }

  async function wipeAll() {
    memoryFallback.clear();
    try {
      const db = await openDb();
      await new Promise((resolve) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).clear();
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => resolve(true);
      });
      db.close();
    } catch (e) {}
    try {
      if (typeof indexedDB !== 'undefined') {
        await new Promise((resolve) => {
          const req = indexedDB.deleteDatabase(DB_NAME);
          req.onsuccess = () => resolve(true);
          req.onerror = () => resolve(true);
          req.onblocked = () => resolve(true);
        });
      }
    } catch (e) {}
    return true;
  }

  async function exportAllEncrypted() {
    await purgeExpired();
    const byId = new Map();
    memoryFallback.forEach((rec) => {
      if (rec && rec.id) byId.set(String(rec.id), rec);
    });
    try {
      const db = await openDb();
      const rows = await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readonly');
        const req = tx.objectStore(STORE_NAME).getAll();
        req.onsuccess = () => resolve(req.result || []);
        req.onerror = () => reject(req.error);
      });
      db.close();
      rows.forEach((rec) => {
        if (rec && rec.id && !byId.has(String(rec.id))) byId.set(String(rec.id), rec);
      });
    } catch (e) {}

    return {
      format: 'escudo-vault-backup',
      version: 1,
      exportedAt: Date.now(),
      cipher: 'PBKDF2-SHA256-AES-GCM-256',
      records: Array.from(byId.values())
    };
  }

  async function importEncryptedBundle(jsonInput) {
    const parsed = typeof jsonInput === 'string' ? JSON.parse(jsonInput) : jsonInput;
    if (!parsed || parsed.format !== 'escudo-vault-backup' || !Array.isArray(parsed.records)) {
      throw new Error('Archivo de respaldo .escudo.json inválido o incompatible.');
    }
    const now = Date.now();
    const maxExp = now + TTL_MS;
    const validRecords = [];
    for (const r of parsed.records) {
      if (!r || typeof r !== 'object') continue;
      if (!r.id || typeof r.salt !== 'string' || typeof r.iv !== 'string' || typeof r.ciphertext !== 'string') continue;
      const exp = Number(r.expiresAt);
      const safeExp = (Number.isFinite(exp) && exp > now) ? Math.min(exp, maxExp) : maxExp;
      validRecords.push({
        id: String(r.id),
        kind: r.kind === 'radar' ? 'radar' : (r.kind === 'queja' ? 'queja' : 'expediente'),
        label: String(r.label || r.id).slice(0, 120),
        createdAt: Number.isFinite(Number(r.createdAt)) ? Number(r.createdAt) : now,
        expiresAt: safeExp,
        salt: r.salt,
        iv: r.iv,
        ciphertext: r.ciphertext
      });
    }
    if (!validRecords.length) {
      throw new Error('El archivo no contiene registros cifrados válidos.');
    }
    let storedMode = 'memory-incognito';
    try {
      const db = await openDb();
      await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        const store = tx.objectStore(STORE_NAME);
        validRecords.forEach((rec) => store.put(rec));
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => reject(tx.error);
      });
      db.close();
      storedMode = 'indexeddb';
    } catch (e) {
      dbAvailable = false;
      validRecords.forEach((rec) => memoryFallback.set(rec.id, rec));
    }
    return { imported: validRecords.length, stored: storedMode };
  }

  global.EscudoVault = {
    TTL_DAYS,
    isIndexedDbAvailable: () => dbAvailable,
    saveEncrypted,
    loadEncrypted,
    listMetadata,
    deleteRecord,
    purgeExpired,
    wipeAll,
    exportAllEncrypted,
    importEncryptedBundle
  };
})(window);
