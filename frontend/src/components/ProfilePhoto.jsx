import { useEffect, useRef, useState } from 'react';
import api, { errText } from '../api.js';
import { Note } from './ui.jsx';

const MAX_PHOTO_BYTES = 5 * 1024 * 1024;
const PHOTO_TYPES = ['image/jpeg', 'image/png'];

export default function ProfilePhoto({ endpoint, fullName }) {
  const [photoUrl, setPhotoUrl] = useState('');
  const [note, setNote] = useState(null);
  const [busy, setBusy] = useState(false);
  const fileInput = useRef(null);

  useEffect(() => {
    let active = true;
    api.get(endpoint, { responseType: 'blob' })
      .then(({ data }) => {
        const url = URL.createObjectURL(data);
        if (active) setPhotoUrl(url);
        else URL.revokeObjectURL(url);
      })
      .catch((e) => {
        if (active && e.response?.status !== 404) setNote({ type: 'err', text: errText(e) });
      });

    return () => { active = false; };
  }, [endpoint]);

  useEffect(() => () => {
    if (photoUrl) URL.revokeObjectURL(photoUrl);
  }, [photoUrl]);

  const uploadPhoto = async (selected) => {
    setBusy(true);
    setNote(null);
    try {
      const body = new FormData();
      body.append('file', selected);
      await api.put(endpoint, body);
      setPhotoUrl(URL.createObjectURL(selected));
      window.dispatchEvent(new Event('profile-photo-updated'));
      setNote({ type: 'ok', text: 'Profile photo updated.' });
    } catch (e) {
      setNote({ type: 'err', text: errText(e) });
    } finally {
      setBusy(false);
    }
  };

  const choosePhoto = async (event) => {
    const selected = event.target.files?.[0] || null;
    event.target.value = '';
    if (!selected) return;

    setNote(null);
    if (selected.type && !PHOTO_TYPES.includes(selected.type)) {
      setNote({ type: 'err', text: 'Choose a PNG or JPEG image.' });
      return;
    }
    if (selected.size > MAX_PHOTO_BYTES) {
      setNote({ type: 'err', text: 'The image must be 5 MB or smaller.' });
      return;
    }
    await uploadPhoto(selected);
  };

  return (
    <>
      <Note note={note} />
      {photoUrl
        ? <img className="profile-photo" src={photoUrl} alt={`${fullName}'s profile`} />
        : <div className="profile-photo profile-placeholder" aria-label="No profile photo">
          {fullName.trim().charAt(0).toUpperCase()}
        </div>}
      <div className="profile-photo-form">
        <input
          ref={fileInput}
          type="file"
          accept="image/png,image/jpeg"
          aria-label="Choose profile photo"
          hidden
          onChange={choosePhoto}
        />
        {!photoUrl && <small className="profile-photo-hint">PNG or JPEG, up to 5 MB.</small>}
        <button
          className="btn primary"
          type="button"
          disabled={busy}
          onClick={() => fileInput.current?.click()}
        >
          {busy ? 'Uploading...' : photoUrl ? 'Edit photo' : 'Upload photo'}
        </button>
      </div>
    </>
  );
}
