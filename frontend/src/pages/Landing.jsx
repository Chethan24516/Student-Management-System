import { Link, Navigate } from 'react-router-dom';
import { HOME, useAuth } from '../auth.jsx';

const DOORS = [
  ['student', 'Student', 'Show your pass at the classroom door and check your attendance.'],
  ['teacher', 'Teacher', 'Open a class, scan passes and close the register.'],
  ['admin', 'Admin', 'Manage students, teachers, events and announcements.'],
];

export default function Landing() {
  const { user } = useAuth();
  if (user) return <Navigate to={HOME[user.role]} replace />;
  return (
    <div className="landing">
      <section className="hero">
        <h1>College Student Management System</h1>
        <p>One register for the whole college. Students carry a QR pass, teachers scan it in class, and attendance is saved the moment it is scanned.</p>
      </section>
      <section className="doors" aria-label="Choose how to sign in">
        {DOORS.map(([role, name, text]) => (
          <Link className="door" to={`/login/${role}`} key={role}>
            <strong>{name} login</strong>
            <span>{text}</span>
          </Link>
        ))}
        <p className="reg">New student? <Link to="/student/register">Create your account</Link></p>
      </section>
    </div>
  );
}
