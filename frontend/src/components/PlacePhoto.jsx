import { useEffect, useState } from 'react';
import { photoUrl } from '../api.js';

// Yer fotoğrafı HDFS'ten /api/places/{id}/photo ucu üzerinden gelir. Fotoğraf yoksa yer tutucu gösterilir.
export default function PlacePhoto({ placeId, label, size = 56, version = 0 }) {
  const [failed, setFailed] = useState(false);
  useEffect(() => { setFailed(false); }, [placeId, version]);
  const style = { width: size, height: Math.round(size * 0.75) };
  if (failed) {
    return <div className="cover cover-empty" style={style} aria-hidden="true">{(label || '?')[0]}</div>;
  }
  return <img className="cover" style={style} src={photoUrl(placeId, version)} alt={`${label} fotoğrafı`}
              loading="lazy" onError={() => setFailed(true)} />;
}
