import SessionsList from '../../components/SessionsList.jsx';

export default function Attendance() {
  return (
    <>
      <div className="page-head"><h1>Classroom attendance</h1></div>
      <SessionsList base="/admin/attendance" showTeacher />
    </>
  );
}
