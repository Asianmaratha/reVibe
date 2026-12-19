import {
  Armchair, BookOpen, Cpu, Dumbbell, Gamepad2, Laptop, Microwave, Shirt, Smartphone, Tag, Watch,
} from 'lucide-react';

const ICONS = { Cpu, Smartphone, Laptop, Shirt, Armchair, BookOpen, Dumbbell, Microwave, Gamepad2, Watch };

/** Every category gets its own colour pair, so the grid looks lively but still consistent. */
const THEMES = {
  electronics: { bg: '#E8F1FF', fg: '#2563EB' },
  mobiles: { bg: '#F1EFFE', fg: '#5B4BEA' },
  laptops: { bg: '#E6FBF4', fg: '#0E9F77' },
  fashion: { bg: '#FFE9F1', fg: '#DB2777' },
  furniture: { bg: '#FFF3E0', fg: '#D97706' },
  books: { bg: '#FFF0EC', fg: '#F0532F' },
  sports: { bg: '#E4F8E9', fg: '#16A34A' },
  'home-appliances': { bg: '#E7F7FB', fg: '#0891B2' },
  gaming: { bg: '#EFE8FF', fg: '#7C3AED' },
  accessories: { bg: '#FFF8DB', fg: '#CA8A04' },
};

export function categoryIcon(name) {
  return ICONS[name] || Tag;
}

export function categoryTheme(slug) {
  return THEMES[slug] || { bg: '#F1EFFE', fg: '#5B4BEA' };
}
