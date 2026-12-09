import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { pixelate } from './pixelate.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const textures = join(here, '..', '..', 'sighmonk-spells', 'src', 'main', 'resources',
  'assets', 'sighmonk_spells', 'textures');

// Spell icons are 32x32; mob-effect icons are 18x18.
const jobs = [
  { src: 'marksmans_focus.svg', out: 'gui/spell_icons/marksmans_focus.png', size: 32 },
  { src: 'steady_aim.svg', out: 'gui/spell_icons/steady_aim.png', size: 32 },
  { src: 'piercing_volley.svg', out: 'gui/spell_icons/piercing_volley.png', size: 32 },
  { src: 'marksmans_focus-effect.svg', out: 'mob_effect/marksmans_focus.png', size: 18 },
  { src: 'steady_aim-effect.svg', out: 'mob_effect/steady_aim.png', size: 18 },
  { src: 'piercing_volley-effect.svg', out: 'mob_effect/piercing_volley.png', size: 18 },
];

for (const job of jobs) {
  const svg = readFileSync(join(here, job.src), 'utf8');
  writeFileSync(join(textures, job.out), pixelate(svg, job.size));
  console.log(`${job.src} -> ${job.out} (${job.size}px)`);
}

