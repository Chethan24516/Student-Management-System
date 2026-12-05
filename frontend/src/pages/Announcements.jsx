import ContentPage from '../components/ContentPage.jsx';
import { fmt } from '../api.js';

const fields = [
  { name: 'title', label: 'Title', required: true },
  { name: 'message', label: 'Message', type: 'textarea', required: true },
];

export default function Announcements() {
  return (
    <ContentPage title="Announcements" noun="Announcement" path="/announcements" fields={fields}
      render={(a) => (<><h3>{a.title}</h3><p className="meta">Posted {fmt(a.createdAt)}</p><p>{a.message}</p></>)} />
  );
}
