import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { errText } from '../api.js';
import { Note } from '../components/ui.jsx';

export default function Register() {
  const nav = useNavigate();
  const [f, setF] = useState({ fullName: '', email: '', password: '', rollNumber: '', department: '', year: '1', section: '', phone: '' });
  const [note, setNote] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setNote(null);
    try {
      await api.post('/auth/register', { ...f, year: Number(f.year) });
      nav('/student/verify', { state: { email: f.email, sent: true } });
    } catch (ex) { setNote({ type: 'err', text: errText(ex) }); }
    finally { setBusy(false); }
  };

  return (
    <div className="auth wide">
      <Link to="/login/student" className="back">Student login</Link>
      <h1>Student registration</h1>
      <p className="lead">We will email a 6-digit code to confirm your address.</p>
      <form onSubmit={submit} className="grid2">
        <div className="span2"><Note note={note} /></div>
        <label className="field"><span>Full name</span><input required value={f.fullName} onChange={set('fullName')} /></label>
        <label className="field"><span>Roll number</span><input required value={f.rollNumber} onChange={set('rollNumber')} /></label>
        <label className="field"><span>Email</span><input type="email" required value={f.email} onChange={set('email')} /></label>
        <label className="field"><span>Phone</span><input value={f.phone} onChange={set('phone')} /></label>
        <label className="field"><span>Department</span><input required placeholder="e.g. Computer Science" value={f.department} onChange={set('department')} /></label>
        <label className="field"><span>Year</span>
          <select value={f.year} onChange={set('year')}>{[1, 2, 3, 4].map((y) => <option key={y} value={y}>{y}</option>)}</select></label>
        <label className="field"><span>Section</span><input required maxLength={10} placeholder="e.g. A" value={f.section} onChange={set('section')} /></label>
        <label className="field"><span>Password</span><input type="password" required minLength={8} value={f.password} onChange={set('password')} /><small>At least 8 characters</small></label>
        <button className="btn primary span2" disabled={busy}>{busy ? 'Registering...' : 'Register and send code'}</button>
      </form>
    </div>
  );
}
