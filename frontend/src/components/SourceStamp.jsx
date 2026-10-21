// "Veri nereden geldi?" damgası: Redis'ten (HIT) mi, PostgreSQL'den (MISS) mi geldiğini ve süreyi gösterir.
export default function SourceStamp({ meta }) {
  if (!meta || !meta.source) return null;
  const hit = meta.source.startsWith('REDIS');
  return (
    <div className={`stamp ${hit ? 'stamp-hit' : 'stamp-miss'}`} role="status"
         title="Bu verinin hangi kaynaktan geldiğini gösterir">
      <strong>{hit ? 'Redis önbelleği' : 'PostgreSQL veritabanı'}</strong>
      <span>{hit ? 'cache HIT' : 'cache MISS'}</span>
      <span>sunucu {meta.serverMs} ms, toplam {meta.totalMs} ms</span>
    </div>
  );
}
