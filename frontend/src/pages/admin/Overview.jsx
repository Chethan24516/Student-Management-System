import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errText } from '../../api.js';
import { Note } from '../../components/ui.jsx';

export default function Overview() {
  const [d, setD] = useState(null);
  const [note, setNote] = useState(null);
  useEffect(() => {
    Promise.all([api.get('/admin/students'), api.get('/admin/teachers'), api.get('/admin/attendance/sessions'), api.get('/events'), api.get('/announcements')])
      .then(([s, t, a, e, n]) => setD({ students: s.data.length, teachers: t.data.length, sessions: a.data.length, open: a.data.filter((x) => x.status === 'ACTIVE').length, events: e.data.length, notices: n.data.length }))
      .catch((e) => setNote({ type: 'err', text: errText(e) }));
  }, []);
  const rows = d && [
    ['Students', d.students, '/admin/students', 'View, update or remove student records'],
    ['Teachers', d.teachers, '/admin/teachers', 'Add faculty accounts and manage them'],
    ['Attendance sessions', d.sessions, '/admin/attendance', d.open ? `${d.open} open right now` : 'None open right now'],
    ['Events', d.events, '/events', 'Plan and publish college events'],
    ['Announcements', d.notices, '/announcements', 'Post notices for everyone'],
  ];
  return (
    <>
      <div className="page-head"><h1>Overview</h1></div>
      <Note note={note} />
      {rows && <div className="table-wrap"><table className="ledger big"><tbody>
        {rows.map(([name, n, to, hint]) => (
          <tr key={name}><td className="num">{n}</td><td><Link to={to}><strong>{name}</strong></Link><div className="meta">{hint}</div></td></tr>))}
      </tbody></table></div>}
    </>
  );
}
