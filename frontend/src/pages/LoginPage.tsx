import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AlertCircle, Eye, EyeOff, LogIn } from 'lucide-react';
import { login } from '../api/client';

export default function LoginPage({ onLogin }: { onLogin: () => void }) {
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await login(username.trim(), password);
      onLogin();
      navigate('/dashboard');
    } catch (err: any) {
      setError(err.message || 'Username atau password salah.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div style={{ maxWidth: 440, margin: '1.5rem auto' }}>
      <div className="card">
        <h2>Portal Petugas Nikah</h2>
        <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: '1.25rem' }}>
          Masuk sebagai Petugas Desa (Registrar), Kepala Desa (Headman), Petugas KUA (Officer), atau
          Kepala KUA (Approver).
        </p>

        {error && (
          <div className="alert alert-error">
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="field" style={{ marginBottom: '1rem' }}>
            <label>Username</label>
            <input
              type="text"
              placeholder="Contoh: 3525152013001"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
            />
          </div>

          <div className="field" style={{ marginBottom: '1.25rem' }}>
            <label>Password</label>
            <div className="password-input-wrap">
              <input
                type={showPassword ? 'text' : 'password'}
                placeholder="Masukkan password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
              <button
                type="button"
                className="password-toggle-btn"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? 'Sembunyikan password' : 'Tampilkan password'}
                title={showPassword ? 'Sembunyikan password' : 'Tampilkan password'}
              >
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
          </div>

          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
            <LogIn size={17} />
            {loading ? 'Masuk...' : 'Masuk ke Portal'}
          </button>
        </form>

        <div
          style={{
            marginTop: '1.25rem',
            padding: '0.85rem',
            borderRadius: '10px',
            background: 'var(--surface-muted)',
            fontSize: '0.8rem',
            color: 'var(--text-muted)',
          }}
        >
          <strong>Format Akun Petugas ([Kode Desa/KUA tanpa titik][001|002], Password: <code>@Nikah123</code>):</strong>
          <div>• Desa Cangkir: <code>3525152013001</code> (Petugas), <code>3525152013002</code> (Kepala Desa)</div>
          <div>• Desa Tenaru: <code>3525152010001</code> (Petugas), <code>3525152010002</code> (Kepala Desa)</div>
          <div>• Desa Sananrejo: <code>3507092014001</code> (Petugas), <code>3507092014002</code> (Kepala Desa)</div>
          <div>• KUA Driyorejo: <code>3525151001</code> (Petugas), <code>3525151002</code> (Kepala KUA)</div>
          <div>• KUA Turen: <code>3507091001</code> (Petugas), <code>3507091002</code> (Kepala KUA)</div>
        </div>
      </div>
    </div>
  );
}
