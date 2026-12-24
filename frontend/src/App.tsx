import { useState } from 'react';
import { BrowserRouter, NavLink, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import {
  ClipboardList,
  HeartHandshake,
  Home,
  KeyRound,
  LayoutDashboard,
  LogIn,
  LogOut,
  Search,
} from 'lucide-react';
import { getStoredUsername, getToken, logout } from './api/client';
import HomePage from './pages/HomePage';
import PreservePage from './pages/PreservePage';
import RegisterMarriagePage from './pages/RegisterMarriagePage';
import CheckStatusPage from './pages/CheckStatusPage';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';

function AppRoutes({
  authenticated,
  setAuthenticated,
  onLogout,
}: {
  authenticated: boolean;
  setAuthenticated: (val: boolean) => void;
  onLogout: () => Promise<void>;
}) {
  const location = useLocation();
  const isDashboard = location.pathname.startsWith('/dashboard');
  const username = getStoredUsername();

  if (isDashboard) {
    return (
      <Routes>
        <Route
          path="/dashboard"
          element={
            authenticated ? (
              <DashboardPage onLogout={onLogout} />
            ) : (
              <Navigate to="/login" replace />
            )
          }
        />
      </Routes>
    );
  }

  return (
    <div className="app-shell">
      <header className="navbar">
        <div className="navbar-inner">
          <NavLink to="/" className="brand">
            <div className="brand-badge">
              <HeartHandshake size={20} />
            </div>
            <div>
              <span>SPN Kemenag</span>
              <span className="brand-sub">Sistem Pendaftaran Nikah Terpadu</span>
            </div>
          </NavLink>

          <nav className="nav-links">
            <NavLink to="/" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <Home size={16} />
              Beranda
            </NavLink>
            <NavLink to="/preserve" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <ClipboardList size={16} />
              Pre-Entry Nikah
            </NavLink>
            <NavLink to="/daftar" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <KeyRound size={16} />
              Login Catin
            </NavLink>
            <NavLink to="/status" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <Search size={16} />
              Cek Status
            </NavLink>
            {authenticated ? (
              <>
                <NavLink to="/dashboard" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
                  <LayoutDashboard size={16} />
                  Dashboard ({username})
                </NavLink>
                <button className="btn btn-outline btn-sm" onClick={onLogout}>
                  <LogOut size={15} />
                  Keluar
                </button>
              </>
            ) : (
              <NavLink to="/login" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
                <LogIn size={16} />
                Portal Petugas
              </NavLink>
            )}
          </nav>
        </div>
      </header>

      <main className="main-content">
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/preserve" element={<PreservePage />} />
          <Route path="/daftar" element={<RegisterMarriagePage />} />
          <Route path="/catin/login" element={<RegisterMarriagePage />} />
          <Route path="/status" element={<CheckStatusPage />} />
          <Route path="/login" element={<LoginPage onLogin={() => setAuthenticated(true)} />} />
        </Routes>
      </main>

      <footer className="footer">
        Sistem Pendaftaran Nikah (SPN) — Spring Boot + Temporal.io + React Vite
      </footer>
    </div>
  );
}

export default function App() {
  const [authenticated, setAuthenticated] = useState(Boolean(getToken()));

  async function handleLogout() {
    await logout();
    setAuthenticated(false);
  }

  return (
    <BrowserRouter>
      <AppRoutes
        authenticated={authenticated}
        setAuthenticated={setAuthenticated}
        onLogout={handleLogout}
      />
    </BrowserRouter>
  );
}
