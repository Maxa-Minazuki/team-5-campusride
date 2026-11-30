// Initials avatar. The colour is derived from the name, so the same person always
// gets the same colour across the app.
const TONES = ['mint', 'amber', 'sky', 'rose', 'pine'];

function toneOf(name) {
  let hash = 0;
  for (const ch of name) hash = (hash * 31 + ch.codePointAt(0)) >>> 0;
  return TONES[hash % TONES.length];
}

export function initials(name) {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('');
}

export function Avatar({ name, size = 'md' }) {
  return (
    <span className={`avatar avatar--${size} avatar--${toneOf(name)}`} aria-hidden="true">
      {initials(name)}
    </span>
  );
}
