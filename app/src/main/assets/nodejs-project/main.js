const fs = require('fs'), path = require('path'), http = require('http'), util = require('util');
const data = path.resolve(__dirname, '..'), log = path.join(data, 'node.log');
fs.writeFileSync(log, '');
const write = (...a) => { try {
  if (fs.statSync(log).size > 200000) fs.writeFileSync(log, '');
  fs.appendFileSync(log, `[${new Date().toTimeString().slice(0, 8)}] ${util.format(...a)}\n`);
} catch {} };
for (const k of ['log', 'info', 'warn', 'error']) console[k] = write;
process.on('uncaughtException', e => { write('CRASH', e.stack); process.exit(1); });
Object.assign(process.env, { HOST: '127.0.0.1', PORT: '8080', HOME: data, CACHE_DIR: path.join(data, 'cache'), FFMPEG_PATH: 'ffmpeg' });
globalThis.File ??= require('buffer').File;
const socks = new Set(); let up = 0, down = 0;
const emit = http.Server.prototype.emit;
http.Server.prototype.emit = function (ev, s, ...r) {
  if (ev === 'connection') { socks.add(s); s.once('close', () => { socks.delete(s); up += s.bytesWritten; down += s.bytesRead; }); }
  return emit.call(this, ev, s, ...r);
};
global.__net = () => { let u = up, d = down; for (const s of socks) { u += s.bytesWritten; d += s.bytesRead; }
  return { up: u, down: d, clients: Math.max(0, socks.size - 1) }; };
write('Node.js ' + process.version + ' starting');
require('./server.js');
