import { useEffect, useState } from 'react';
import api, { errText } from '../../api.js';
import { Empty, FormModal, Note } from '../../components/ui.jsx';

const fields = [
  { name: 'fullName', label: 'Full name', required: true },
  { name: 'rollNumber', label: 'Roll number', required: true },
  { name: 'department', label: 'Department', required: true },
  { name: 'year', label: 'Year', type: 'select', options: ['1', '2', '3', '4'], required: true },
  { name: 'section', label: 'Section', required: true },
  { name: 'phone', label: 'Phone' },
];

export default function Students() {
  const [rows, setRows] = useState(null);
  const [q, setQ] = useState('');
  const [edit, setEdit] = useState(null);
  const [note, setNote] = useState(null);

  const load = () => api.get('/admin/students').then((r) => setRows(r.data)).catch((e) => setNote({ type: 'err', text: errText(e) }));
  useEffect(() => { load(); }, []);

  const save = async (v) => {
    try { await api.put(`/admin/students/${edit.id}`, { ...v, year: Number(v.year) }); setNote({ type: 'ok', text: 'Student updated.' }); load(); }
    catch (e) { throw new Error(errText(e)); }
  };
  const del = async (s) => {
    if (!window.confirm(`Delete ${s.fullName}? Their attendance records are deleted too.`)) return;
    try { await api.delete(`/admin/students/${s.id}`); setNote({ type: 'ok', text: 'Student deleted.' }); load(); }
    catch (e) { setNote({ type: 'err', text: errText(e) }); }
  };

  const shown = (rows || []).filter((s) => [s.fullName, s.rollNumber, s.email, s.department].join(' ').toLowerCase().includes(q.toLowerCase()));
  return (
    <>
      <div className="page-head"><h1>Students</h1></div>
      <Note note={note} />
      <div className="row"><input className="search" placeholder="Search name, roll number, email, department" value={q} onChange={(e) => setQ(e.target.value)} /></div>
      {rows && !shown.length && <Empty>{rows.length ? 'No students match your search.' : 'No students yet. Students appear here after they register and verify.'}</Empty>}
      {shown.length > 0 && <div className="table-wrap"><table className="ledger">
        <thead><tr><th>Roll no.</th><th>Name</th><th>Email</th><th>Class</th><th>Phone</th><th /></tr></thead>
        <tbody>{shown.map((s) => (
          <tr key={s.id}><td>{s.rollNumber}</td><td>{s.fullName}</td><td>{s.email}</td><td>{s.department} / Y{s.year} / {s.section}</td><td>{s.phone || '-'}</td>
            <td className="actions"><button className="btn ghost" onClick={() => setEdit(s)}>Edit</button><button className="btn ghost danger" onClick={() => del(s)}>Delete</button></td></tr>))}
        </tbody></table></div>}
      {edit && <FormModal title="Edit student" fields={fields} initial={{ ...edit, year: String(edit.year) }} onSubmit={save} onClose={() => setEdit(null)} />}
    </>
  );
}
