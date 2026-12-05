import { useCallback, useEffect, useState } from 'react';
import api, { errText, fmt } from '../../api.js';
import Scanner from '../../components/Scanner.jsx';
import { Empty, Note } from '../../components/ui.jsx';

export default function Take() {
  const [session, setSession] = useState(undefined); // undefined = loading, null = none
  const [cls, setCls] = useState({ department: '', year: '1', section: '', subject: '' });
  const [roster, setRoster] = useState(null);
  const [present, setPresent] = useState([]);
  const [note, setNote] = useState(null);
  const [lastScan, setLastScan] = useState(null);
  const set = (k) => (e) => setCls({ ...cls, [k]: e.target.value });

  useEffect(() => {
    api.get('/teacher/sessions/active').then((r) => setSession(r.data || null)).catch((e) => { setSession(null); setNote({ type: 'err', text: errText(e) }); });
  }, []);

  const loadRoster = async (c) => {
    const { data } = await api.get('/teacher/students', { params: { department: c.department, year: Number(c.year), section: c.section } });
    setRoster(data);
  };
  const loadPresent = useCallback(async (id) => {
    const { data } = await api.get(`/teacher/sessions/${id}/records`);
    setPresent(data.map((r) => r.studentId));
    setSession((s) => (s ? { ...s, presentCount: data.length } : s));
  }, []);

  useEffect(() => {
    if (!session) return;
    loadRoster({ department: session.department, year: session.year, section: session.section }).catch(() => {});
    loadPresent(session.id).catch(() => {});
  }, [session?.id]);

  const preview = async (e) => {
    e.preventDefault(); setNote(null);
    try { await loadRoster(cls); } catch (ex) { setNote({ type: 'err', text: errText(ex) }); }
  };

  const start = async () => {
    setNote(null);
    try {
      const { data } = await api.post('/teacher/sessions', { ...cls, year: Number(cls.year) });
      setPresent([]); setLastScan(null); setSession(data);
    } catch (ex) { setNote({ type: 'err', text: errText(ex) }); }
  };

  const onScan = async (token) => {
    try {
      const { data } = await api.post(`/teacher/sessions/${session.id}/scan`, { qrToken: token });
      setLastScan({ type: 'ok', text: `${data.studentName} (${data.rollNumber}) marked present.` });
      loadPresent(session.id);
    } catch (ex) { setLastScan({ type: 'err', text: errText(ex) }); }
  };

  const close = async () => {
    if (!window.confirm('Close this session? No more students can be marked.')) return;
    try {
      await api.post(`/teacher/sessions/${session.id}/close`);
      setNote({ type: 'ok', text: `Session closed. ${present.length} of ${roster?.length ?? 0} students were present.` });
      setSession(null); setRoster(null); setLastScan(null);
    } catch (ex) { setNote({ type: 'err', text: errText(ex) }); }
  };

  if (session === undefined) return <p className="empty">Loading...</p>;

  if (!session) {
    return (
      <>
        <div className="page-head"><h1>Take attendance</h1></div>
        <Note note={note} />
        <form className="grid4" onSubmit={preview}>
          <label className="field"><span>Department</span><input required value={cls.department} onChange={set('department')} placeholder="e.g. Computer Science" /></label>
          <label className="field"><span>Year</span><select value={cls.year} onChange={set('year')}>{[1, 2, 3, 4].map((y) => <option key={y}>{y}</option>)}</select></label>
          <label className="field"><span>Section</span><input required value={cls.section} onChange={set('section')} placeholder="e.g. A" /></label>
          <label className="field"><span>Subject</span><input required value={cls.subject} onChange={set('subject')} placeholder="e.g. Data Structures" /></label>
          <div className="row span-all"><button className="btn">Show students in this class</button></div>
        </form>
        {roster && (
          <section>
            <div className="page-head sub"><h2>{roster.length} student{roster.length === 1 ? '' : 's'} in this class</h2>
              <button className="btn primary" onClick={start} disabled={!cls.subject.trim()}>Start attendance session</button></div>
            {!roster.length ? <Empty>No registered students match this department, year and section. Check the spelling and try again.</Empty> : (
              <div className="table-wrap"><table className="ledger"><thead><tr><th>Roll no.</th><th>Name</th><th>Email</th></tr></thead>
                <tbody>{roster.map((s) => <tr key={s.id}><td>{s.rollNumber}</td><td>{s.fullName}</td><td>{s.email}</td></tr>)}</tbody></table></div>
            )}
          </section>
        )}
      </>
    );
  }

  return (
    <>
      <div className="page-head">
        <div><h1>{session.subject}</h1><p className="meta">{session.department} / Year {session.year} / Section {session.section} - started {fmt(session.startedAt)}</p></div>
        <button className="btn danger" onClick={close}>Close session</button>
      </div>
      <Note note={note} />
      <div className="split">
        <div>
          <Scanner onScan={onScan} />
          {lastScan && <p className={'note ' + lastScan.type} role="status">{lastScan.text}</p>}
        </div>
        <div>
          <h2 className="tally"><span>{present.length}</span> of {roster?.length ?? '-'} present</h2>
          {roster && (
            <div className="table-wrap tall"><table className="ledger"><thead><tr><th>Roll no.</th><th>Name</th><th>Status</th></tr></thead>
              <tbody>{roster.map((s) => {
                const p = present.includes(s.id);
                return <tr key={s.id} className={p ? 'is-present' : ''}><td>{s.rollNumber}</td><td>{s.fullName}</td><td>{p ? 'Present' : 'Not scanned'}</td></tr>;
              })}</tbody></table></div>
          )}
        </div>
      </div>
    </>
  );
}
