import { useEffect, useState } from 'react';
import api, { errText } from '../../api.js';
import { Note } from '../../components/ui.jsx';
import ProfilePhoto from '../../components/ProfilePhoto.jsx';

export default function Profile() {
  const [profile, setProfile] = useState(null);
  const [note, setNote] = useState(null);

  useEffect(() => {
    let active = true;
    api.get('/student/profile')
      .then(({ data }) => { if (active) setProfile(data); })
      .catch((e) => { if (active) setNote({ type: 'err', text: errText(e) }); });

    return () => { active = false; };
  }, []);

  return (
    <>
      <div className="page-head"><h1>My profile</h1></div>
      <Note note={note} />
      {profile && (
        <section className="profile-card" aria-label="Student profile">
          <ProfilePhoto endpoint="/student/profile/photo" fullName={profile.fullName} />
          <dl className="facts profile-facts">
            <dt>Full name</dt><dd>{profile.fullName}</dd>
            <dt>Email</dt><dd>{profile.email}</dd>
            <dt>Student ID</dt><dd>{profile.rollNumber}</dd>
            <dt>Department</dt><dd>{profile.department}</dd>
            <dt>Year</dt><dd>{profile.year}</dd>
            <dt>Section</dt><dd>{profile.section}</dd>
            <dt>Phone</dt><dd>{profile.phone || '-'}</dd>
          </dl>
        </section>
      )}
    </>
  );
}
