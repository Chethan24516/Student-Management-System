import { Navigate, Outlet, Route, Routes } from 'react-router-dom';
import { HOME, useAuth } from './auth.jsx';
import Shell from './components/Shell.jsx';
import Landing from './pages/Landing.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import VerifyOtp from './pages/VerifyOtp.jsx';
import Overview from './pages/admin/Overview.jsx';
import AdminStudents from './pages/admin/Students.jsx';
import AdminTeachers from './pages/admin/Teachers.jsx';
import AdminAttendance from './pages/admin/Attendance.jsx';
import TakeAttendance from './pages/teacher/Take.jsx';
import TeacherRecords from './pages/teacher/Records.jsx';
import TeacherProfile from './pages/teacher/Profile.jsx';
import StudentHome from './pages/student/Home.jsx';
import StudentHistory from './pages/student/History.jsx';
import StudentProfile from './pages/student/Profile.jsx';
import Events from './pages/Events.jsx';
import Announcements from './pages/Announcements.jsx';

function Protected() {
  const { user } = useAuth();
  return user ? <Shell><Outlet /></Shell> : <Navigate to="/" replace />;
}

function Gate({ role }) {
  const { user } = useAuth();
  return user.role === role ? <Outlet /> : <Navigate to={HOME[user.role]} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login/:role" element={<Login />} />
      <Route path="/student/register" element={<Register />} />
      <Route path="/student/verify" element={<VerifyOtp />} />

      <Route element={<Protected />}>
        <Route element={<Gate role="ADMIN" />}>
          <Route path="/admin" element={<Overview />} />
          <Route path="/admin/students" element={<AdminStudents />} />
          <Route path="/admin/teachers" element={<AdminTeachers />} />
          <Route path="/admin/attendance" element={<AdminAttendance />} />
        </Route>
        <Route element={<Gate role="TEACHER" />}>
          <Route path="/teacher" element={<TakeAttendance />} />
          <Route path="/teacher/records" element={<TeacherRecords />} />
          <Route path="/teacher/profile" element={<TeacherProfile />} />
        </Route>
        <Route element={<Gate role="STUDENT" />}>
          <Route path="/student" element={<StudentHome />} />
          <Route path="/student/profile" element={<StudentProfile />} />
          <Route path="/student/history" element={<StudentHistory />} />
        </Route>
        <Route path="/events" element={<Events />} />
        <Route path="/announcements" element={<Announcements />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
