import { useCallback, useEffect, useState } from 'react';
import { api, photoUrl } from '../api.js';
import SourceStamp from '../components/SourceStamp.jsx';

const crud = [
  ['Okuma (GET)', 'Önce Redis, yoksa PostgreSQL', 'Okuma çok sık, JOIN’li sorgu pahalı. İlk okuma PostgreSQL’den gelip Redis’e yazılır, sonrakiler Redis’ten gelir.'],
  ['Ekleme (POST)', 'PostgreSQL’e yazılır, Redis güncellenir', 'Gerçek veri PostgreSQL’dedir. Yeni kayıt cache’e konur, eski liste yanlış olacağı için liste cache’i silinir.'],
  ['Güncelleme (iptal, uzatma, yer düzenleme)', 'PostgreSQL’e yazılır, Redis güncellenir', 'Tek kayıt yeniden cache’e yazılır. Eski liste silinir ve bir sonraki okumada yeniden üretilir. Yer değişirse rezervasyon listesi de silinir, çünkü yer bilgisi o listede görünür.'],
  ['Silme (DELETE)', 'PostgreSQL’den silinir, cache silinir', 'Silinen kayıt cache’te kalırsa kullanıcı olmayan veriyi görür. Süre (TTL) 10 dakikadır.'],
  ['Fotoğraf (yükleme / okuma)', 'HDFS', 'İkili dosya veritabanını şişirmesin diye HDFS’te durur. Yanıtta X-Served-From: HDFS başlığı görünür.'],
];

export default function System() {
  const [keys, setKeys] = useState([]);
  const [files, setFiles] = useState([]);
  const [test, setTest] = useState(null);
  const [proof, setProof] = useState({});
  const [errors, setErrors] = useState({});
  const [running, setRunning] = useState(false);

  // Redis ve HDFS bağımsız yüklenir: biri kapalıysa diğeri yine de görünür.
  const refresh = useCallback(async () => {
    const [k, f] = await Promise.allSettled([api.cacheKeys(), api.hdfsFiles()]);
    if (k.status === 'fulfilled') setKeys(k.value.data);
    if (f.status === 'fulfilled') setFiles(f.value.data);
    setErrors({
      redis: k.status === 'rejected' ? `Redis: ${k.reason.message}` : '',
      hdfs: f.status === 'rejected' ? `HDFS: ${f.reason.message}` : '',
    });
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  // Hız testi: cache'i boşalt, aynı listeyi iki kez iste. 1. istek PostgreSQL (MISS), 2. istek Redis (HIT) olmalı.
  async function speedTest() {
    setRunning(true);
    try {
      await api.clearCache();
      const first = await api.reservations();
      const second = await api.reservations();
      setTest({ first: first.meta, second: second.meta });
    } catch (e) { setErrors((x) => ({ ...x, redis: e.message })); }
    finally { setRunning(false); }
    await refresh();
  }

  async function clearCache() {
    try { await api.clearCache(); } catch (e) { setErrors((x) => ({ ...x, redis: e.message })); }
    await refresh();
  }

  // Dosyanın gerçekten HDFS'ten geldiğini yanıt başlığından doğrular.
  async function verify(f) {
    try {
      const res = await fetch(photoUrl(f.placeId, Date.now()), { cache: 'no-store' });
      setProof((p) => ({ ...p, [f.name]: res.headers.get('X-Served-From') || 'başlık yok' }));
    } catch (e) { setProof((p) => ({ ...p, [f.name]: e.message })); }
  }

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Sistem durumu</h1>
          <p className="lede">Redis önbelleği ve HDFS depolamasının çalıştığını burada kanıtlayabilirsiniz.</p>
        </div>
      </header>

      <section className="panel">
        <h2>Önbellek hız testi</h2>
        <p>Önbellek boşaltılır, rezervasyon listesi iki kez istenir. İlk istek PostgreSQL’den, ikincisi Redis’ten gelmelidir.</p>
        <button className="btn primary" onClick={speedTest} disabled={running}>
          {running ? 'Test çalışıyor…' : 'Testi çalıştır'}
        </button>
        {test && (
          <div className="stamps">
            <div><p className="muted">1. istek</p><SourceStamp meta={test.first} /></div>
            <div><p className="muted">2. istek</p><SourceStamp meta={test.second} /></div>
          </div>
        )}
      </section>

      <section className="panel">
        <div className="panel-head">
          <h2>Redis anahtarları ({keys.length})</h2>
          <div>
            <button className="btn small" onClick={refresh}>Yenile</button>
            <button className="btn small danger" onClick={clearCache}>Önbelleği boşalt</button>
          </div>
        </div>
        {errors.redis && <p className="msg error" role="alert">{errors.redis}</p>}
        <table>
          <thead><tr><th>Anahtar</th><th>Kalan süre (sn)</th></tr></thead>
          <tbody>
            {keys.map((k) => <tr key={k.key}><td><code>{k.key}</code></td><td>{k.ttlSeconds}</td></tr>)}
            {keys.length === 0 && <tr><td colSpan="2" className="empty">Önbellek boş. Rezervasyonlar sayfasını açtığınızda anahtarlar burada görünür.</td></tr>}
          </tbody>
        </table>
      </section>

      <section className="panel">
        <div className="panel-head">
          <h2>HDFS dosyaları ({files.length})</h2>
          <button className="btn small" onClick={refresh}>Yenile</button>
        </div>
        {errors.hdfs && <p className="msg error" role="alert">{errors.hdfs}</p>}
        <table>
          <thead><tr><th>Önizleme</th><th>HDFS yolu</th><th>Boyut</th><th>Kopya</th><th>Kanıt</th></tr></thead>
          <tbody>
            {files.map((f) => (
              <tr key={f.name}>
                <td>
                  {f.placeId != null &&
                    <img className="cover" style={{ width: 56, height: 42 }} src={photoUrl(f.placeId, f.modified)} alt="" />}
                </td>
                <td><code>{f.path}</code></td>
                <td>{(f.size / 1024).toFixed(1)} KB</td>
                <td>{f.replication}</td>
                <td>
                  {f.placeId != null && <button className="btn small" onClick={() => verify(f)}>HDFS’ten geldiğini doğrula</button>}
                  {proof[f.name] && <span className="tag tag-active">X-Served-From: {proof[f.name]}</span>}
                </td>
              </tr>
            ))}
            {files.length === 0 && <tr><td colSpan="5" className="empty">HDFS’te dosya yok. Yerler sayfasından fotoğraf yükleyin.</td></tr>}
          </tbody>
        </table>
      </section>

      <section className="panel">
        <h2>CRUD işlemleri veritabanında mı, Redis’te mi?</h2>
        <table>
          <thead><tr><th>İşlem</th><th>Nerede?</th><th>Neden?</th></tr></thead>
          <tbody>{crud.map((r) => <tr key={r[0]}><td>{r[0]}</td><td>{r[1]}</td><td>{r[2]}</td></tr>)}</tbody>
        </table>
      </section>
    </>
  );
}
