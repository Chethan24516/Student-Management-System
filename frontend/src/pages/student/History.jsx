import { useEffect, useState } from 'react';
import api, { errText, fmt } from '../../api.js';
import { Empty, Note } from '../../components/ui.jsx';

export default function History() {
  const [rows, setRows] = useState(null);
  const [note, setNote] = useState(null);
  useEffect(() => { api.get('/student/attendance').then((r) => setRows(r.data)).catch((e) => setNote({ type: 'err', text: errText(e) })); }, []);
  return (
    <>
      <div className="page-head"><h1>Attendance history</h1></div>
      <Note note={note} />
      {rows && !rows.length && <Empty>No attendance marked yet. When a teacher scans your pass, the class appears here.</Empty>}
      {rows?.length > 0 && <div className="table-wrap"><table className="ledger">
        <thead><tr><th>Date and time</th><th>Subject</th><th>Teacher</th></tr></thead>
        <tbody>{rows.map((r) => <tr key={r.sessionId}><td>{fmt(r.markedAt)}</td><td>{r.subject}</td><td>{r.teacherName}</td></tr>)}</tbody></table></div>}
    </>
  );
}
