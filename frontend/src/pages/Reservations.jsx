import { useCallback, useEffect, useState } from 'react';
import { api, fmtDate, placeLabel, todayIso } from '../api.js';
import PlacePhoto from '../components/PlacePhoto.jsx';
import SourceStamp from '../components/SourceStamp.jsx';

const emptyForm = () => ({ studentId: '', placeId: '', date: todayIso(), duration: 2 });

export default function Reservations() {
  const [rows, setRows] = useState([]);
  const [meta, setMeta] = useState(null);
  const [students, setStudents] = useState([]);
  const [places, setPlaces] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [loading, setLoading] = useState(true);

  // Liste: JOIN'li sorgu (reservation + student + place). Cache'teyse Redis'ten, değilse PostgreSQL'den gelir.
  const load = useCallback(async () => {
    setLoading(true);
    try {
      const { data, meta } = await api.reservations();
      setRows(data);
      setMeta(meta);
      setError('');
    } catch (e) { setError(e.message); }
    finally { setLoading(false); }
  }, []);

  const loadLookups = useCallback(async () => {
    try {
      const [s, p] = await Promise.all([api.students(), api.places()]);
      setStudents(s.data);
      setPlaces(p.data);
    } catch (e) { setError(e.message); }
  }, []);

  useEffect(() => { load(); loadLookups(); }, [load, loadLookups]);

  // İşlemi çalıştırır, başarılıysa true döner (hata olursa mesaj gösterilir ve form korunur).
  async function act(fn, okMessage) {
    setError(''); setNotice('');
    try {
      await fn();
      setNotice(okMessage);
      await load();
      return true;
    } catch (e) { setError(e.message); return false; }
  }

  async function submit(e) {
    e.preventDefault();
    const ok = await act(() => api.createReservation({
      studentId: Number(form.studentId), placeId: Number(form.placeId),
      date: form.date, duration: Number(form.duration),
    }), 'Rezervasyon oluşturuldu. Liste önbellekten silindi, bu yüzden ilk yükleme PostgreSQL’den geldi.');
    if (ok) setForm(emptyForm());
  }

  const today = todayIso();
  const status = (r) => {
    if (!r.reserved) return <span className="tag tag-late">İptal edildi</span>;
    if (r.date < today) return <span className="tag tag-done">Tamamlandı</span>;
    return <span className="tag tag-active">Rezerve</span>;
  };

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Rezervasyonlar</h1>
          <p className="lede">Öğrenci, bölüm ve yer bilgisi tek sorguda birleştirilir (reservation ile student ve place tablolarının JOIN’i).</p>
        </div>
        <SourceStamp meta={meta} />
      </header>

      <form className="panel form-row" onSubmit={submit}>
        <label>Öğrenci
          <select required value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })}>
            <option value="">Öğrenci seçin</option>
            {students.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.department})</option>)}
          </select>
        </label>
        <label>Yer
          <select required value={form.placeId} onChange={(e) => setForm({ ...form, placeId: e.target.value })}>
            <option value="">Yer seçin</option>
            {places.map((p) => <option key={p.id} value={p.id}>{placeLabel(p)}</option>)}
          </select>
        </label>
        <label>Tarih
          <input type="date" required min={today} value={form.date}
                 onChange={(e) => setForm({ ...form, date: e.target.value })} />
        </label>
        <label>Süre (saat)
          <input type="number" min="1" max="8" required value={form.duration}
                 onChange={(e) => setForm({ ...form, duration: e.target.value })} />
        </label>
        <button className="btn primary" type="submit">Rezervasyon yap</button>
        <button className="btn" type="button" onClick={load}>Listeyi yenile</button>
      </form>

      {error && <p className="msg error" role="alert">{error}</p>}
      {notice && <p className="msg ok" role="status">{notice}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Fotoğraf</th><th>Yer</th><th>Öğrenci</th><th>Bölüm</th>
              <th>Tarih</th><th>Süre</th><th>Durum</th><th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.id}>
                <td><PlacePhoto placeId={r.placeId} label={r.building} size={72} /></td>
                <td>
                  <strong>{r.building}</strong><br />
                  <span className="muted">{r.floor}. kat, oda {r.room}, koltuk {r.seat}</span>
                </td>
                <td>{r.studentName}</td>
                <td>{r.department}</td>
                <td>{fmtDate(r.date)}</td>
                <td>{r.duration} saat</td>
                <td>{status(r)}</td>
                <td className="actions">
                  {r.reserved && (
                    <>
                      <button className="btn small" onClick={() => act(() => api.extendReservation(r.id), 'Süre 1 saat uzatıldı.')}>Uzat</button>
                      <button className="btn small" onClick={() => act(() => api.cancelReservation(r.id), 'Rezervasyon iptal edildi.')}>İptal et</button>
                    </>
                  )}
                  <button className="btn small danger"
                          onClick={() => window.confirm('Bu rezervasyon silinsin mi?') && act(() => api.deleteReservation(r.id), 'Rezervasyon silindi.')}>
                    Sil
                  </button>
                </td>
              </tr>
            ))}
            {!loading && rows.length === 0 && (
              <tr><td colSpan="8" className="empty">Henüz rezervasyon yok. Yukarıdan bir öğrenci ve yer seçip ilk rezervasyonu oluşturun.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </>
  );
}
