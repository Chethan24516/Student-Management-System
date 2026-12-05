import { useEffect, useState } from 'react';
import api, { errText } from '../../api.js';
import { Empty, FormModal, Note } from '../../components/ui.jsx';

export default function Teachers() {
  const [rows, setRows] = useState(null);
  const [form, setForm] = useState(null); // {} = add, { t } = edit
  const [note, setNote] = useState(null);

  const load = () => api.get('/admin/teachers').then((r) => setRows(r.data)).catch((e) => setNote({ type: 'err', text: errText(e) }));
  useEffect(() => { load(); }, []);

  const adding = form && !form.t;
  const fields = [
    { name: 'fullName', label: 'Full name', required: true },
    { name: 'email', label: 'Email', type: 'email', required: true },
    { name: 'employeeId', label: 'Employee ID', required: true },
    { name: 'department', label: 'Department', required: true },
    { name: 'phone', label: 'Phone' },
    { name: 'password', label: adding ? 'Password' : 'New password', type: 'password', required: adding, minLength: adding ? 8 : undefined, hint: adding ? 'At least 8 characters' : 'Leave blank to keep the current password' },
  ];

  const save = async (v) => {
    try {
      if (form.t) await api.put(`/admin/teachers/${form.t.id}`, v); else await api.post('/admin/teachers', v);
      setNote({ type: 'ok', text: form.t ? 'Teacher updated.' : 'Teacher added.' }); load();
    } catch (e) { throw new Error(errText(e)); }
  };
  const del = async (t) => {
    if (!window.confirm(`Delete ${t.fullName}?`)) return;
    try { await api.delete(`/admin/teachers/${t.id}`); setNote({ type: 'ok', text: 'Teacher deleted.' }); load(); }
    catch (e) { setNote({ type: 'err', text: errText(e) }); }
  };

  return (
    <>
      <div className="page-head"><h1>Teachers</h1><button className="btn primary" onClick={() => setForm({})}>Add teacher</button></div>
      <Note note={note} />
      {rows && !rows.length && <Empty>No teachers yet. Add the first teacher so they can start taking attendance.</Empty>}
      {rows?.length > 0 && <div className="table-wrap"><table className="ledger">
        <thead><tr><th>Employee ID</th><th>Name</th><th>Email</th><th>Department</th><th>Phone</th><th /></tr></thead>
        <tbody>{rows.map((t) => (
          <tr key={t.id}><td>{t.employeeId}</td><td>{t.fullName}</td><td>{t.email}</td><td>{t.department}</td><td>{t.phone || '-'}</td>
            <td className="actions"><button className="btn ghost" onClick={() => setForm({ t })}>Edit</button><button className="btn ghost danger" onClick={() => del(t)}>Delete</button></td></tr>))}
        </tbody></table></div>}
      {form && <FormModal title={form.t ? 'Edit teacher' : 'Add teacher'} fields={fields} initial={form.t ? { ...form.t, password: '' } : {}}
        submitLabel={form.t ? 'Save changes' : 'Add teacher'} onSubmit={save} onClose={() => setForm(null)} />}
    </>
  );
}
