// Histórico local em IndexedDB (somente texto; o áudio nunca é guardado).
const DB_NAME = "uniscribe";
const STORE = "history";
let memory = []; // fallback se IndexedDB estiver indisponível
let dbPromise = null;

function open() {
  if (!dbPromise) {
    dbPromise = new Promise((resolve, reject) => {
      if (!("indexedDB" in window)) return reject(new Error("no-idb"));
      const req = indexedDB.open(DB_NAME, 1);
      req.onupgradeneeded = () => req.result.createObjectStore(STORE, { keyPath: "id" });
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }
  return dbPromise;
}

function run(mode, fn) {
  return open().then(
    (db) =>
      new Promise((resolve, reject) => {
        const tx = db.transaction(STORE, mode);
        const req = fn(tx.objectStore(STORE));
        tx.oncomplete = () => resolve(req ? req.result : undefined);
        tx.onerror = () => reject(tx.error);
      }),
  );
}

export async function saveItem(item) {
  try {
    await run("readwrite", (s) => s.put(item));
  } catch {
    memory = [item, ...memory.filter((m) => m.id !== item.id)];
  }
}

export async function listItems() {
  try {
    const all = await run("readonly", (s) => s.getAll());
    return all.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  } catch {
    return memory;
  }
}

export async function deleteItem(id) {
  try {
    await run("readwrite", (s) => s.delete(id));
  } catch {
    memory = memory.filter((m) => m.id !== id);
  }
}

export async function clearItems() {
  try {
    await run("readwrite", (s) => s.clear());
  } catch {
    memory = [];
  }
}
