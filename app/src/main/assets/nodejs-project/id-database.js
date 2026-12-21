const fs = require('fs');
const path = require('path');

const DB_FILE = process.env.ID_DB_PATH || path.join(__dirname, 'permanent_ids.json');
let store = {};

function load() {
  try {
    if (fs.existsSync(DB_FILE)) {
      store = JSON.parse(fs.readFileSync(DB_FILE, 'utf8')) || {};
    }
  } catch (_) {
    store = {};
  }
}

function save() {
  try {
    fs.writeFileSync(DB_FILE, JSON.stringify(store), 'utf8');
  } catch (_) {}
}

load();

module.exports = {
  get(key) {
    const entry = store[String(key)];
    if (!entry) return null;
    entry.lastUsedAt = Date.now();
    return entry.tidalId || null;
  },
  set(key, tidalId, source = 'resolver') {
    if (!key || !tidalId) return;
    store[String(key)] = {
      tidalId: String(tidalId),
      source,
      resolvedAt: Date.now(),
      lastUsedAt: Date.now()
    };
    save();
  },
  count() {
    return Object.keys(store).length;
  },
  clear() {
    store = {};
    save();
  }
};
