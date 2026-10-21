// Tüm backend çağrıları buradan geçer. Her yanıtla birlikte cache kanıtı (meta) da döner:
//   meta.source   -> "REDIS (HIT)" | "POSTGRESQL (MISS)"   (X-Data-Source başlığı)
//   meta.serverMs -> sunucuda geçen süre                   (X-Response-Time-Ms)
//   meta.totalMs  -> tarayıcıdan ölçülen toplam süre
async function request(url, options = {}) {
  const t0 = performance.now();
  const res = await fetch(url, options);
  if (!res.ok) {
    let message = `Sunucu hatası (${res.status})`;
    try {
      const body = await res.json();
      if (body.message) message = body.message;
    } catch { /* gövde JSON değil */ }
    throw new Error(message);
  }
  const meta = {
    source: res.headers.get('X-Data-Source'),
    serverMs: res.headers.get('X-Response-Time-Ms'),
    totalMs: Math.round(performance.now() - t0),
  };
  const data = res.status === 204 ? null : await res.json();
  return { data, meta };
}

const json = (method, body) => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: body ? JSON.stringify(body) : undefined,
});

export const api = {
  reservations: () => request('/api/reservations'),
  createReservation: (form) => request('/api/reservations', json('POST', form)),
  cancelReservation: (id) => request(`/api/reservations/${id}/cancel`, json('POST')),
  extendReservation: (id) => request(`/api/reservations/${id}/extend`, json('POST')),
  deleteReservation: (id) => request(`/api/reservations/${id}`, { method: 'DELETE' }),

  places: () => request('/api/places'),
  savePlace: (id, formData) =>
    request(id ? `/api/places/${id}` : '/api/places', { method: id ? 'PUT' : 'POST', body: formData }),
  deletePlace: (id) => request(`/api/places/${id}`, { method: 'DELETE' }),

  students: () => request('/api/students'),

  chat: (messages) => request('/api/chat', json('POST', { messages })),

  cacheKeys: () => request('/api/cache/keys'),
  clearCache: () => request('/api/cache', { method: 'DELETE' }),
  hdfsFiles: () => request('/api/hdfs/files'),
};

// Yer fotoğrafı HDFS'ten bu uç üzerinden gelir. "v" parametresi yüklemeden sonra tarayıcıyı yeniden getirmeye zorlar.
export const photoUrl = (placeId, v = 0) => `/api/places/${placeId}/photo?v=${v}`;

// "2026-10-21" -> yerel tarih (saat dilimi kayması olmadan)
const parseDate = (iso) => new Date(`${iso}T00:00:00`);
export const fmtDate = (iso) => (iso ? parseDate(iso).toLocaleDateString('tr-TR') : '-');
export const todayIso = () => {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};
export const placeLabel = (p) => `${p.building}, ${p.floor}. kat, oda ${p.room}, koltuk ${p.seat}`;
