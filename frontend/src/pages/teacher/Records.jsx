import SessionsList from '../../components/SessionsList.jsx';

export default function Records() {
  return (
    <>
      <div className="page-head"><h1>My sessions</h1></div>
      <SessionsList base="/teacher" />
    </>
  );
}
