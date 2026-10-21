import { NavLink, Route, Routes } from 'react-router-dom';
import Reservations from './pages/Reservations.jsx';
import Places from './pages/Places.jsx';
import Chat from './pages/Chat.jsx';
import System from './pages/System.jsx';

const links = [
  { to: '/', label: 'Rezervasyonlar', end: true },
  { to: '/places', label: 'Yerler' },
  { to: '/chat', label: 'Sohbet' },
  { to: '/system', label: 'Sistem' },
];

export default function App() {
  return (
    <div className="shell">
      <nav className="spine" aria-label="Ana menü">
        <div className="brand">Çalışma Yeri<br />Rezervasyon</div>
        {links.map((l) => (
          <NavLink key={l.to} to={l.to} end={l.end} className={({ isActive }) => (isActive ? 'active' : '')}>
            {l.label}
          </NavLink>
        ))}
      </nav>
      <main>
        <Routes>
          <Route path="/" element={<Reservations />} />
          <Route path="/places" element={<Places />} />
          <Route path="/chat" element={<Chat />} />
          <Route path="/system" element={<System />} />
        </Routes>
      </main>
    </div>
  );
}
