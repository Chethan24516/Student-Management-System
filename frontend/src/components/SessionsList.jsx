import { useEffect, useState } from 'react';
import api, { errText, fmt } from '../api.js';
import { Empty, Modal, Note } from './ui.jsx';

/** base = '/admin/attendance' or '/teacher' (sessions list lives at `${base}/sessions`). */
export default function SessionsList({ base, showTeacher }) {
  const [rows, setRows] = useState(null);
  const [note, setNote] = useState(null);
  const [open, setOpen] = useState(null);
  const [recs, setRecs] = useState([]);
  const [q, setQ] = useState('');

  useEffect(() => {
    api.get(`${base}/sessions`).then((r) => setRows(r.data)).catch((e) => setNote({ type: 'err', text: errText(e) }));
  }, [base]);

  const view = async (s) => {
    setOpen(s); setRecs([]);
    try { setRecs((await api.get(`${base}/sessions/${s.id}/records`)).data); }
    catch (e) { setNote({ type: 'err', text: errText(e) }); }
  };

  const shown = (rows || []).filter((s) => (s.subject + s.department + s.teacherName + s.section).toLowerCase().includes(q.toLowerCase()));

  return (
    <>
      <Note note={note} />
      <div className="row"><input className="search" placeholder="Filter by subject, department, section" value={q} onChange={(e) => setQ(e.target.value)} /></div>
      {rows && !shown.length && <Empty>No attendance sessions yet.</Empty>}
      {shown.length > 0 && (
        <div className="table-wrap"><table className="ledger">
          <thead><tr><th>Started</th><th>Class</th><th>Subject</th>{showTeacher && <th>Teacher</th>}<th>Present</th><th>Status</th><th /></tr></thead>
          <tbody>{shown.map((s) => (
            <tr key={s.id}>
              <td>{fmt(s.startedAt)}</td>
              <td>{s.department} / Y{s.year} / {s.section}</td>
              <td>{s.subject}</td>
              {showTeacher && <td>{s.teacherName}</td>}
              <td>{s.presentCount} of {s.totalStudents}</td>
              <td><span className={'badge ' + (s.status === 'ACTIVE' ? 'live' : '')}>{s.status === 'ACTIVE' ? 'Open' : 'Closed'}</span></td>
              <td><button className="btn ghost" onClick={() => view(s)}>View records</button></td>
            </tr>))}
          </tbody>
        </table></div>
      )}
      {open && (
        <Modal title={`${open.subject} - ${open.department} Y${open.year} ${open.section}`} onClose={() => setOpen(null)} wide>
          {!recs.length ? <Empty>No students marked present.</Empty> : (
            <table className="ledger"><thead><tr><th>Roll no.</th><th>Name</th><th>Marked at</th></tr></thead>
              <tbody>{recs.map((r) => <tr key={r.id}><td>{r.rollNumber}</td><td>{r.studentName}</td><td>{fmt(r.markedAt)}</td></tr>)}</tbody></table>
          )}
        </Modal>
      )}
    </>
  );
}
