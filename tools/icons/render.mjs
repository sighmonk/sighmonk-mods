import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { pixelate } from './pixelate.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const spellTextures = join(here, '..', '..', 'sighmonk-spells', 'src', 'main', 'resources',
  'assets', 'sighmonk_spells', 'textures');
const tokenTextures = join(here, '..', '..', 'sighmonk-tokens', 'src', 'main', 'resources',
  'assets', 'sighmonk_tokens', 'textures');

// Spell icons are 32x32; mob-effect icons are 18x18.
const spellJobs = [
  { src: 'marksmans_focus.svg', out: 'gui/spell_icons/marksmans_focus.png', size: 32 },
  { src: 'steady_aim.svg', out: 'gui/spell_icons/steady_aim.png', size: 32 },
  { src: 'piercing_volley.svg', out: 'gui/spell_icons/piercing_volley.png', size: 32 },
  { src: 'quick_hands.svg', out: 'gui/spell_icons/quick_hands.png', size: 32 },
  { src: 'unending_powder.svg', out: 'gui/spell_icons/unending_powder.png', size: 32 },
  { src: 'true_shot.svg', out: 'gui/spell_icons/true_shot.png', size: 32 },
  { src: 'marksmans_focus-effect.svg', out: 'mob_effect/marksmans_focus.png', size: 18 },
  { src: 'steady_aim-effect.svg', out: 'mob_effect/steady_aim.png', size: 18 },
  { src: 'piercing_volley-effect.svg', out: 'mob_effect/piercing_volley.png', size: 18 },
  { src: 'quick_hands-effect.svg', out: 'mob_effect/quick_hands.png', size: 18 },
  { src: 'unending_powder-effect.svg', out: 'mob_effect/unending_powder.png', size: 18 },
  { src: 'true_shot-effect.svg', out: 'mob_effect/true_shot.png', size: 18 },
];

// Item textures are the vanilla 16x16.
const tokenJobs = [
  { src: 'dragon_token.svg', out: 'item/dragon_token.png', size: 16 },
];

for (const [textures, jobs] of [[spellTextures, spellJobs], [tokenTextures, tokenJobs]]) {
  for (const job of jobs) {
    const svg = readFileSync(join(here, job.src), 'utf8');
    writeFileSync(join(textures, job.out), pixelate(svg, job.size));
    console.log(`${job.src} -> ${job.out} (${job.size}px)`);
  }
}

