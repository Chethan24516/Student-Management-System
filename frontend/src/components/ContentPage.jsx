import { useEffect, useState } from 'react';
import api, { errText } from '../api.js';
import { useAuth } from '../auth.jsx';
import { Empty, FormModal, Note } from './ui.jsx';

/** Shared list + admin CRUD for events and announcements. */
export default function ContentPage({ title, noun, path, fields, render, toPayload }) {
  const { user } = useAuth();
  const admin = user.role === 'ADMIN';
  const [items, setItems] = useState(null);
  const [note, setNote] = useState(null);
  const [form, setForm] = useState(null); // { item? }

  const load = () => api.get(path).then((r) => setItems(r.data)).catch((e) => setNote({ type: 'err', text: errText(e) }));
  useEffect(() => { load(); }, [path]);

  const save = async (vals) => {
    try {
      const body = toPayload ? toPayload(vals) : vals;
      if (form.item) await api.put(`/admin${path}/${form.item.id}`, body); else await api.post(`/admin${path}`, body);
      setNote({ type: 'ok', text: `${noun} saved.` });
      load();
    } catch (e) { throw new Error(errText(e)); }
  };

  const del = async (item) => {
    if (!window.confirm(`Delete this ${noun.toLowerCase()}?`)) return;
    try { await api.delete(`/admin${path}/${item.id}`); setNote({ type: 'ok', text: `${noun} deleted.` }); load(); }
    catch (e) { setNote({ type: 'err', text: errText(e) }); }
  };

  return (
    <>
      <div className="page-head">
        <h1>{title}</h1>
        {admin && <button className="btn primary" onClick={() => setForm({})}>Add {noun.toLowerCase()}</button>}
      </div>
      <Note note={note} />
      {items && !items.length && <Empty>{admin ? `No ${title.toLowerCase()} yet. Add the first one.` : `No ${title.toLowerCase()} have been posted yet.`}</Empty>}
      <div className="feed">
        {(items || []).map((it) => (
          <article className="entry" key={it.id}>
            <div>{render(it)}</div>
            {admin && (
              <div className="row">
                <button className="btn ghost" onClick={() => setForm({ item: it })}>Edit</button>
                <button className="btn ghost danger" onClick={() => del(it)}>Delete</button>
              </div>
            )}
          </article>
        ))}
      </div>
      {form && (
        <FormModal title={`${form.item ? 'Edit' : 'Add'} ${noun.toLowerCase()}`} fields={fields} initial={form.item || {}}
          submitLabel={form.item ? 'Save changes' : `Add ${noun.toLowerCase()}`} onSubmit={save} onClose={() => setForm(null)} />
      )}
    </>
  );
}
