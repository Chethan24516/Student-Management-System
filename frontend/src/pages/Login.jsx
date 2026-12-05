import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate, useParams } from 'react-router-dom';
import api, { errText } from '../api.js';
import { HOME, useAuth } from '../auth.jsx';
import { Note } from '../components/ui.jsx';

export default function Login() {
  const { role } = useParams();
  const want = (role || '').toUpperCase();
  const { user, login } = useAuth();
  const nav = useNavigate();
  const { state } = useLocation();
  const [email, setEmail] = useState(state?.email || '');
  const [password, setPassword] = useState('');
  const [note, setNote] = useState(state?.verified ? { type: 'ok', text: 'Email verified. Log in to continue.' } : null);
  const [needsOtp, setNeedsOtp] = useState(false);
  const [busy, setBusy] = useState(false);

  if (!HOME[want]) return <Navigate to="/" replace />;
  if (user) return <Navigate to={HOME[user.role]} replace />;

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setNote(null); setNeedsOtp(false);
    try {
      const { data } = await api.post('/auth/login', { email, password });
      if (data.role !== want) {
        setNote({ type: 'err', text: `This account is a ${data.role.toLowerCase()} account. Use the ${data.role.toLowerCase()} login.` });
        return;
      }
      login(data);
      nav(HOME[data.role], { replace: true });
    } catch (ex) {
      setNote({ type: 'err', text: errText(ex) });
      if (ex.response?.status === 403) setNeedsOtp(true);
    } finally { setBusy(false); }
  };

  return (
    <div className="auth">
      <Link to="/" className="back">All logins</Link>
      <h1>{want[0] + want.slice(1).toLowerCase()} login</h1>
      <form onSubmit={submit}>
        <Note note={note} />
        <label className="field"><span>Email</span><input type="email" required autoFocus value={email} onChange={(e) => setEmail(e.target.value)} /></label>
        <label className="field"><span>Password</span><input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} /></label>
        <button className="btn primary block" disabled={busy}>{busy ? 'Logging in...' : 'Log in'}</button>
      </form>
      {needsOtp && <p className="alt"><Link to="/student/verify" state={{ email }}>Enter your verification code</Link></p>}
      {want === 'STUDENT' && <p className="alt">No account yet? <Link to="/student/register">Register as a student</Link></p>}
    </div>
  );
}
