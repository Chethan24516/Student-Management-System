import { useState } from 'react';

export function Note({ note }) {
  if (!note) return null;
  return <div className={'note ' + note.type} role={note.type === 'err' ? 'alert' : 'status'}>{note.text}</div>;
}

export function Empty({ children }) {
  return <p className="empty">{children}</p>;
}

export function Modal({ title, onClose, children, wide }) {
  return (
    <div className="scrim" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={'modal' + (wide ? ' wide' : '')} role="dialog" aria-modal="true" aria-label={title}>
        <div className="modal-head">
          <h3>{title}</h3>
          <button className="btn ghost" onClick={onClose} aria-label="Close">Close</button>
        </div>
        {children}
      </div>
    </div>
  );
}

/** fields: [{ name, label, type: text|email|password|number|date|textarea|select, options, required, hint }] */
export function FormModal({ title, fields, initial = {}, submitLabel = 'Save changes', onSubmit, onClose }) {
  const [vals, setVals] = useState(() => Object.fromEntries(fields.map((f) => [f.name, initial[f.name] ?? ''])));
  const [err, setErr] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k, v) => setVals((s) => ({ ...s, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setErr(null);
    try { await onSubmit(vals); onClose(); }
    catch (ex) { setErr({ type: 'err', text: ex.message }); }
    finally { setBusy(false); }
  };

  return (
    <Modal title={title} onClose={onClose}>
      <form onSubmit={submit}>
        <Note note={err} />
        {fields.map((f) => (
          <label className="field" key={f.name}>
            <span>{f.label}</span>
            {f.type === 'textarea' ? (
              <textarea rows={4} required={f.required} value={vals[f.name]} onChange={(e) => set(f.name, e.target.value)} />
            ) : f.type === 'select' ? (
              <select required={f.required} value={vals[f.name]} onChange={(e) => set(f.name, e.target.value)}>
                <option value="">Select</option>
                {f.options.map((o) => <option key={o} value={o}>{o}</option>)}
              </select>
            ) : (
              <input type={f.type || 'text'} required={f.required} value={vals[f.name]} minLength={f.minLength}
                onChange={(e) => set(f.name, e.target.value)} />
            )}
            {f.hint && <small>{f.hint}</small>}
          </label>
        ))}
        <div className="row end">
          <button type="button" className="btn ghost" onClick={onClose}>Cancel</button>
          <button className="btn primary" disabled={busy}>{busy ? 'Saving...' : submitLabel}</button>
        </div>
      </form>
    </Modal>
  );
}
