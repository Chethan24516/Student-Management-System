import { useEffect, useState } from 'react';
import api, { errText } from '../../api.js';
import { Note } from '../../components/ui.jsx';

const LOW = 75;

export default function Home() {
  const [p, setP] = useState(null);
  const [qr, setQr] = useState(null);
  const [sum, setSum] = useState(null);
  const [note, setNote] = useState(null);

  useEffect(() => {
    Promise.all([api.get('/student/profile'), api.get('/student/qr'), api.get('/student/attendance/summary')])
      .then(([a, b, c]) => { setP(a.data); setQr(b.data); setSum(c.data); })
      .catch((e) => setNote({ type: 'err', text: errText(e) }));
  }, []);

  return (
    <>
      <div className="page-head"><h1>My pass</h1></div>
      <Note note={note} />
      {p && qr && (
        <div className="split pass-layout">
          <section className="pass" aria-label="Your attendance pass">
            <div className="pass-top"><span>College SMS</span><span>Student pass</span></div>
            <img src={'data:image/png;base64,' + qr.imageBase64} alt="Your personal QR code" />
            <h2>{p.fullName}</h2>
            <p>{p.rollNumber}</p>
            <p>{p.department} / Year {p.year} / Section {p.section}</p>
            <a className="btn ghost light" download={`pass-${p.rollNumber}.png`} href={'data:image/png;base64,' + qr.imageBase64}>Download QR</a>
          </section>
          <section>
            <h2 className="tally"><span className={sum && sum.totalHeld && sum.percentage < LOW ? 'low' : ''}>{sum ? sum.percentage : 0}%</span> attendance</h2>
            <p className="meta">{sum ? `${sum.totalAttended} of ${sum.totalHeld} classes attended` : ''}</p>
            {sum && sum.totalHeld > 0 && sum.percentage < LOW && <p className="note err">Below {LOW}%. Attend your next classes to catch up.</p>}
            {sum && !sum.subjects.length && <p className="empty">No classes have been held for your section yet.</p>}
            <div className="subjects">
              {sum?.subjects.map((s) => (
                <div className="subject" key={s.subject}>
                  <div className="row between"><strong>{s.subject}</strong><span>{s.attended}/{s.held} - {s.percentage}%</span></div>
                  <div className="bar" role="img" aria-label={`${s.percentage} percent`}><i className={s.percentage < LOW ? 'low' : ''} style={{ width: s.percentage + '%' }} /></div>
                </div>
              ))}
            </div>
            <dl className="facts"><dt>Email</dt><dd>{p.email}</dd><dt>Phone</dt><dd>{p.phone || '-'}</dd></dl>
          </section>
        </div>
      )}
    </>
  );
}
