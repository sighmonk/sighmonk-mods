import { Resvg } from '@resvg/resvg-js';
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const textures = join(here, '..', '..', 'sighmonk-spells', 'src', 'main', 'resources',
  'assets', 'sighmonk_spells', 'textures');

// Source icons are 32 units wide (18 for the effect icons); resvg renders them at the
// exact texture size so the shapes stay crisp at Minecraft's GUI scale.
const jobs = [
  { src: 'castle.svg', out: 'gui/spell_icons/castle.png', size: 32 },
  { src: 'all_for_one.svg', out: 'gui/spell_icons/all_for_one.png', size: 32 },
  { src: 'taunt.svg', out: 'gui/spell_icons/taunt.png', size: 32 },
  { src: 'all_for_one-effect.svg', out: 'mob_effect/all_for_one.png', size: 18 },
  { src: 'taunt-effect.svg', out: 'mob_effect/taunt.png', size: 18 },
];

for (const job of jobs) {
  const svg = readFileSync(join(here, job.src), 'utf8');
  const resvg = new Resvg(svg, {
    fitTo: { mode: 'width', value: job.size },
    background: 'rgba(0, 0, 0, 0)',
  });
  writeFileSync(join(textures, job.out), resvg.render().asPng());
  console.log(`${job.src} -> ${job.out} (${job.size}px)`);
}
