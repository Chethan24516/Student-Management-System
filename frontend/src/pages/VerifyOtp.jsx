import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import api, { errText } from '../api.js';
import { Note } from '../components/ui.jsx';

export default function VerifyOtp() {
  const { state } = useLocation();
  const nav = useNavigate();
  const [email, setEmail] = useState(state?.email || '');
  const [otp, setOtp] = useState('');
  const [note, setNote] = useState(state?.sent ? { type: 'ok', text: 'Code sent. It expires in 5 minutes.' } : null);
  const [wait, setWait] = useState(state?.sent ? 30 : 0);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (wait <= 0) return;
    const t = setTimeout(() => setWait(wait - 1), 1000);
    return () => clearTimeout(t);
  }, [wait]);

  const verify = async (e) => {
    e.preventDefault();
    setBusy(true); setNote(null);
    try {
      await api.post('/auth/verify-otp', { email, otp });
      nav('/login/student', { state: { email, verified: true } });
    } catch (ex) { setNote({ type: 'err', text: errText(ex) }); }
    finally { setBusy(false); }
  };

  const resend = async () => {
    setNote(null);
    try {
      const { data } = await api.post('/auth/resend-otp', { email });
      setNote({ type: 'ok', text: data.message }); setWait(30); setOtp('');
    } catch (ex) { setNote({ type: 'err', text: errText(ex) }); }
  };

  return (
    <div className="auth">
      <Link to="/login/student" className="back">Student login</Link>
      <h1>Verify your email</h1>
      <p className="lead">Enter the 6-digit code we sent. You have 5 attempts per code.</p>
      <form onSubmit={verify}>
        <Note note={note} />
        <label className="field"><span>Email</span><input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} /></label>
        <label className="field"><span>Verification code</span>
          <input className="otp" inputMode="numeric" pattern="\d{6}" maxLength={6} required autoFocus value={otp}
            onChange={(e) => setOtp(e.target.value.replace(/\D/g, ''))} /></label>
        <button className="btn primary block" disabled={busy || otp.length !== 6}>{busy ? 'Verifying...' : 'Verify'}</button>
      </form>
      <p className="alt"><button className="link" onClick={resend} disabled={wait > 0 || !email}>{wait > 0 ? `Send a new code in ${wait}s` : 'Send a new code'}</button></p>
    </div>
  );
}
