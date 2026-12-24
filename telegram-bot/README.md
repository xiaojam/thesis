# Bot Telegram SPN (Sistem Pendaftaran Nikah)

Folder ini berisi bot Telegram mandiri untuk membantu calon pengantin mendapatkan **Chat ID** saat mengajukan **Pre-Entry (Preserve)** dan mengecek status pendaftaran tanpa login, sekaligus menerima notifikasi otomatis (link pendaftaran + username & password sementara berlaku 7 hari) dari backend Spring Boot.

---

## Cara Membuat Bot Telegram Baru

1. Buka aplikasi Telegram dan cari akun resmi **@BotFather**.
2. Kirim perintah `/newbot`.
3. Masukkan **nama bot** (contoh: `SPN Kemenag Bot`).
4. Masukkan **username bot** yang diakhiri `bot` (contoh: `spn_kemenag_bot`).
5. `@BotFather` akan membalas dengan **HTTP API Token** (contoh: `7123456789:AAH...`). Simpan token ini.

---

## Cara Menghubungkan ke Backend Spring Boot

1. Buka `src/main/resources/application.yaml`.
2. Isi token bot pada bagian `telegram`:
   ```yaml
   telegram:
     bot-token: "7123456789:AAH..."
     frontend-base-url: "http://localhost:15173"
   ```
3. Restart backend (`.\mvnw.cmd spring-boot:run`). Saat petugas desa menyetujui Pre-Entry, backend akan otomatis mengirim link + username & password (berlaku 7 hari) ke Chat ID Telegram pendaftar.

---

## Cara Menjalankan Bot (`telegram-bot/bot.js`)

Bot ini memakai `fetch` bawaan Node.js 18+ (tanpa perlu `npm install` dependensi tambahan):

```powershell
cd telegram-bot
$env:BOT_TOKEN="7123456789:AAH..."
node bot.js
```

### Perintah yang Didukung Bot
- `/start` — Menampilkan **Chat ID** pendaftar untuk dimasukkan saat mengisi Pre-Entry Nikah.
- `/status <NIK_WANITA> <NIK_PRIA>` — Mengecek progres pendaftaran nikah langsung dari Telegram tanpa perlu login.
