import { useState } from 'react';
import SafeImage from '../common/SafeImage';

export default function ImageGallery({ images, title }) {
  const [active, setActive] = useState(0);
  const list = images?.length ? images : [null];
  return (
    <div className="gallery">
      <div className="gallery-main">
        <SafeImage src={list[active]} alt={title} loading="eager" />
      </div>
      {list.length > 1 && (
        <div className="gallery-thumbs">
          {list.map((src, i) => (
            <button key={`${src}-${i}`} className={`thumb ${i === active ? 'active' : ''}`} onClick={() => setActive(i)}
              aria-label={`Show image ${i + 1}`}>
              <SafeImage src={src} alt={`${title} ${i + 1}`} />
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
