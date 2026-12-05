import { useEffect, useRef, useState } from 'react';
import { Html5Qrcode } from 'html5-qrcode';

/**
 * Camera QR scanner (phone camera or laptop webcam).
 * onScan(text) is called once per code; the same code is ignored for 3 seconds so one scan is not sent twice.
 */
export default function Scanner({ onScan }) {
  const elId = 'qr-reader';
  const scanner = useRef(null);
  const last = useRef({ text: '', at: 0 });
  const cb = useRef(onScan);
  cb.current = onScan;
  const [cams, setCams] = useState([]);
  const [camId, setCamId] = useState('');
  const [running, setRunning] = useState(false);
  const [error, setError] = useState('');
  const [manual, setManual] = useState('');

  useEffect(() => {
    Html5Qrcode.getCameras().then((c) => { setCams(c); if (c.length) setCamId(c[c.length - 1].id); })
      .catch(() => setError('Camera not available. Allow camera access, and use https or localhost.'));
    return () => { stop(); };
    // eslint-disable-next-line
  }, []);

  const start = async () => {
    setError('');
    try {
      scanner.current = new Html5Qrcode(elId);
      await scanner.current.start(
        camId || { facingMode: 'environment' },
        { fps: 10, qrbox: { width: 240, height: 240 } },
        (text) => {
          const now = Date.now();
          if (text === last.current.text && now - last.current.at < 3000) return;
          last.current = { text, at: now };
          cb.current(text);
        },
        () => {}
      );
      setRunning(true);
    } catch (e) { setError('Could not start the camera: ' + (e?.message || e)); }
  };

  const stop = async () => {
    try {
      if (scanner.current?.isScanning) await scanner.current.stop();
      scanner.current?.clear();
    } catch { /* already stopped */ }
    setRunning(false);
  };

  return (
    <div className="scanner">
      <div id={elId} className="viewport" />
      {error && <p className="note err">{error}</p>}
      <div className="row">
        {cams.length > 1 && (
          <select value={camId} onChange={(e) => setCamId(e.target.value)} disabled={running} aria-label="Camera">
            {cams.map((c) => <option key={c.id} value={c.id}>{c.label || c.id}</option>)}
          </select>
        )}
        {running
          ? <button className="btn" onClick={stop}>Stop camera</button>
          : <button className="btn primary" onClick={start}>Start camera</button>}
      </div>
      <form className="row manual" onSubmit={(e) => { e.preventDefault(); if (manual.trim()) { cb.current(manual.trim()); setManual(''); } }}>
        <input placeholder="Or paste a QR code value" value={manual} onChange={(e) => setManual(e.target.value)} />
        <button className="btn">Mark</button>
      </form>
    </div>
  );
}
