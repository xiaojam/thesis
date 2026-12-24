// SPN Telegram Bot (Node.js 18+ built-in fetch, zero external dependencies)
const BOT_TOKEN = process.env.BOT_TOKEN;
const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:18080';
const SPN_API_KEY = process.env.SPN_API_KEY || '53257172-B163-4FBC-8E9E-48DD27E4575C';

if (!BOT_TOKEN) {
  console.error('Error: BOT_TOKEN wajib diisi. Contoh: $env:BOT_TOKEN="123:ABC"; node bot.js');
  process.exit(1);
}

const API_BASE = `https://api.telegram.org/bot${BOT_TOKEN}`;
let offset = 0;

async function sendMessage(chatId, text) {
  await fetch(`${API_BASE}/sendMessage`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ chat_id: chatId, text }),
  });
}

async function handleMessage(msg) {
  const chatId = msg.chat.id;
  const text = (msg.text || '').trim();

  if (text.startsWith('/start')) {
    await sendMessage(
      chatId,
      `Halo ${msg.from?.first_name || 'Calon Pengantin'}!\n\n` +
        `Chat ID Telegram Anda adalah: ${chatId}\n` +
        `Masukkan angka Chat ID ini ke kolom "Chat ID Telegram" saat mengisi Pre-Entry (Preserve) Nikah.\n\n` +
        `Perintah tersedia:\n` +
        `/status <NIK_WANITA> <NIK_PRIA> — Cek progres pendaftaran nikah (tanpa login)`
    );
    return;
  }

  if (text.startsWith('/status')) {
    const parts = text.split(/\s+/);
    if (parts.length < 3) {
      await sendMessage(chatId, 'Format: /status <NIK_WANITA_16_DIGIT> <NIK_PRIA_16_DIGIT>');
      return;
    }
    try {
      const url = `${BACKEND_URL}/v1/application/marriage/status?brideIdentityId=${encodeURIComponent(parts[1])}&groomIdentityId=${encodeURIComponent(parts[2])}`;
      const res = await fetch(url, { headers: { 'spn-key-secret': SPN_API_KEY } });
      if (!res.ok) {
        await sendMessage(chatId, `Data tidak ditemukan (${res.status}).`);
        return;
      }
      const data = await res.json();
      await sendMessage(
        chatId,
        `Status Pendaftaran Nikah:\n` +
          `Pengantin Wanita: ${data.bride_name}\n` +
          `Pengantin Pria: ${data.groom_name}\n` +
          `Status: ${data.status}\n` +
          `Application ID: ${data.application_id}`
      );
    } catch (err) {
      await sendMessage(chatId, `Gagal menghubungi backend: ${err.message}`);
    }
  }
}

async function poll() {
  while (true) {
    try {
      const res = await fetch(`${API_BASE}/getUpdates?offset=${offset}&timeout=25`);
      const data = await res.json();
      if (data.ok && Array.isArray(data.result)) {
        for (const update of data.result) {
          offset = update.update_id + 1;
          if (update.message) {
            await handleMessage(update.message);
          }
        }
      }
    } catch (err) {
      console.error('Polling error:', err.message);
      await new Promise((r) => setTimeout(r, 3000));
    }
  }
}

console.log('SPN Telegram Bot berjalan...');
poll();
