import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import PlacePhoto from '../components/PlacePhoto.jsx';
import SourceStamp from '../components/SourceStamp.jsx';

const empty = { id: null, building: '', floor: 1, room: '', seat: 1 };

export default function Places() {
  const [places, setPlaces] = useState([]);
  const [meta, setMeta] = useState(null);
  const [form, setForm] = useState(empty);
  const [photo, setPhoto] = useState(null);
  const [photoVersion, setPhotoVersion] = useState(0);   // yüklemeden sonra fotoğrafları yeniden getirtir
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const load = useCallback(async () => {
    try {
      const { data, meta } = await api.places();
      setPlaces(data); setMeta(meta); setError('');
    } catch (e) { setError(e.message); }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function submit(e) {
    e.preventDefault();
    const formEl = e.currentTarget;
    setError(''); setNotice('');
    const fd = new FormData();
    fd.append('building', form.building);
    fd.append('floor', form.floor);
    fd.append('room', form.room);
    fd.append('seat', form.seat);
    if (photo) fd.append('photo', photo);          // dosya sunucuya, oradan HDFS'e gider
    try {
      await api.savePlace(form.id, fd);
      setNotice(photo ? 'Yer kaydedildi, fotoğraf HDFS’e yazıldı.' : 'Yer kaydedildi.');
      if (photo) setPhotoVersion(Date.now());
      setForm(empty); setPhoto(null);
      formEl.reset();
      await load();
    } catch (err) { setError(err.message); }
  }

  async function remove(p) {
    if (!window.confirm(`"${p.building}, oda ${p.room}, koltuk ${p.seat}" silinsin mi? Fotoğrafı HDFS’ten de silinir.`)) return;
    setError(''); setNotice('');
    try { await api.deletePlace(p.id); setNotice('Yer silindi.'); await load(); }
    catch (err) { setError(err.message); }
  }

  function edit(p) {
    setForm({ id: p.id, building: p.building, floor: p.floor, room: p.room, seat: p.seat });
    setPhoto(null);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Yerler</h1>
          <p className="lede">Rezerve edilebilen çalışma yerleri. Fotoğraflar HDFS’te saklanır, veritabanında yalnızca bina, kat, oda ve koltuk bilgisi bulunur.</p>
        </div>
        <SourceStamp meta={meta} />
      </header>

      <form className="panel form-grid" onSubmit={submit}>
        <h2>{form.id ? 'Yeri düzenle' : 'Yeni yer ekle'}</h2>
        <label>Bina
          <input required value={form.building} onChange={(e) => setForm({ ...form, building: e.target.value })} />
        </label>
        <label>Kat
          <input type="number" step="1" required value={form.floor}
                 onChange={(e) => setForm({ ...form, floor: e.target.value })} />
        </label>
        <label>Oda
          <input required value={form.room} onChange={(e) => setForm({ ...form, room: e.target.value })} />
        </label>
        <label>Koltuk no
          <input type="number" min="1" step="1" required value={form.seat}
                 onChange={(e) => setForm({ ...form, seat: e.target.value })} />
        </label>
        <label>Fotoğraf (HDFS’e yüklenir)
          <input type="file" accept="image/jpeg,image/png,image/gif,image/webp"
                 onChange={(e) => setPhoto(e.target.files[0] || null)} />
        </label>
        <div className="form-actions">
          <button className="btn primary" type="submit">{form.id ? 'Değişiklikleri kaydet' : 'Yeri ekle'}</button>
          {form.id && <button className="btn" type="button" onClick={() => { setForm(empty); setPhoto(null); }}>Vazgeç</button>}
        </div>
      </form>

      {error && <p className="msg error" role="alert">{error}</p>}
      {notice && <p className="msg ok" role="status">{notice}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>Fotoğraf</th><th>Bina</th><th>Kat</th><th>Oda</th><th>Koltuk</th><th>İşlem</th></tr>
          </thead>
          <tbody>
            {places.map((p) => (
              <tr key={p.id}>
                <td><PlacePhoto placeId={p.id} label={p.building} size={80} version={photoVersion} /></td>
                <td><strong>{p.building}</strong></td>
                <td>{p.floor}</td>
                <td>{p.room}</td>
                <td>{p.seat}</td>
                <td className="actions">
                  <button className="btn small" onClick={() => edit(p)}>Düzenle</button>
                  <button className="btn small danger" onClick={() => remove(p)}>Sil</button>
                </td>
              </tr>
            ))}
            {places.length === 0 && <tr><td colSpan="6" className="empty">Yer yok. Yukarıdaki formdan ilk yeri ekleyin.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}
