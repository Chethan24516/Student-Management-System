import { useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import api from '../api.js';

const NAV = {
  ADMIN: [['/admin', 'Overview', true], ['/admin/students', 'Students'], ['/admin/teachers', 'Teachers'], ['/admin/attendance', 'Attendance'], ['/events', 'Events'], ['/announcements', 'Announcements']],
  TEACHER: [['/teacher', 'Take attendance', true], ['/teacher/records', 'My sessions'], ['/teacher/profile', 'My profile'], ['/events', 'Events'], ['/announcements', 'Announcements']],
  STUDENT: [['/student', 'My pass', true], ['/student/profile', 'My profile'], ['/student/history', 'Attendance history'], ['/events', 'Events'], ['/announcements', 'Announcements']],
};
const LABEL = { ADMIN: 'Administration', TEACHER: 'Faculty', STUDENT: 'Student' };
const PHOTO_ENDPOINT = { STUDENT: '/student/profile/photo', TEACHER: '/teacher/profile/photo' };
const PROFILE_PATH = { STUDENT: '/student/profile', TEACHER: '/teacher/profile' };

export default function Shell({ children }) {
  const { user, logout } = useAuth();
  const nav = useNavigate();
  const [photoUrl, setPhotoUrl] = useState('');
  const photoEndpoint = PHOTO_ENDPOINT[user.role];
  const profilePath = PROFILE_PATH[user.role];

  useEffect(() => {
    if (!photoEndpoint) return undefined;

    let active = true;
    let objectUrl;
    let requestId = 0;
    const loadPhoto = async () => {
      const currentRequest = ++requestId;
      try {
        const { data } = await api.get(photoEndpoint, { responseType: 'blob' });
        const nextUrl = URL.createObjectURL(data);
        if (!active || currentRequest !== requestId) {
          URL.revokeObjectURL(nextUrl);
          return;
        }
        if (objectUrl) URL.revokeObjectURL(objectUrl);
        objectUrl = nextUrl;
        setPhotoUrl(nextUrl);
      } catch (e) {
        if (!active || currentRequest !== requestId) return;
        if (e.response?.status === 404) {
          if (objectUrl) URL.revokeObjectURL(objectUrl);
          objectUrl = undefined;
          setPhotoUrl('');
        } else {
          console.error(`Unable to load ${user.role.toLowerCase()} profile photo (${e.response?.status || 'network error'}).`);
        }
      }
    };

    loadPhoto();
    window.addEventListener('profile-photo-updated', loadPhoto);

    return () => {
      active = false;
      window.removeEventListener('profile-photo-updated', loadPhoto);
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [photoEndpoint, user.role]);

  return (
    <div className="shell">
      <aside className="side">
        <div className="brand">College SMS</div>
        <div className={`who${profilePath ? ' who-with-avatar' : ''}`}>
          {profilePath && (
            <NavLink className="who-avatar-link" to={profilePath} aria-label="Open my profile">
              {photoUrl
                ? <img className="who-avatar" src={photoUrl} alt="" />
                : <span className="who-avatar who-avatar-placeholder">
                  {user.name.trim().charAt(0).toUpperCase()}
                </span>}
            </NavLink>
          )}
          <div className="who-details">
            <strong>{user.name}</strong>
            <span>{LABEL[user.role]}</span>
          </div>
        </div>
        <nav>
          {NAV[user.role].map(([to, text, end]) => (
            <NavLink key={to} to={to} end={end} className={({ isActive }) => (isActive ? 'on' : '')}>{text}</NavLink>
          ))}
        </nav>
        <button className="btn ghost light" onClick={() => { logout(); nav('/'); }}>Log out</button>
      </aside>
      <main className="main">{children}</main>
    </div>
  );
}
