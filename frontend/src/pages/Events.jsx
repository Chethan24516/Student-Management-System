import ContentPage from '../components/ContentPage.jsx';
import { fmtDate } from '../api.js';

const fields = [
  { name: 'title', label: 'Title', required: true },
  { name: 'eventDate', label: 'Date', type: 'date', required: true },
  { name: 'venue', label: 'Venue' },
  { name: 'description', label: 'Description', type: 'textarea' },
];

export default function Events() {
  return (
    <ContentPage title="Events" noun="Event" path="/events" fields={fields}
      render={(e) => (<><h3>{e.title}</h3><p className="meta">{fmtDate(e.eventDate)}{e.venue ? ' at ' + e.venue : ''}</p>{e.description && <p>{e.description}</p>}</>)} />
  );
}
