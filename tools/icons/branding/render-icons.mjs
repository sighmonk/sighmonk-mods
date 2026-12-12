import { copyFileSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { PNG } from 'pngjs';
import { pixelate } from '../pixelate.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const repo = join(here, '..', '..', '..');
const logoSources = join(here, '..', 'logos');
const brandRoot = join(repo, 'assets', 'branding');

export const MODS = [
  { slug: 'sighmonk-core', module: 'sighmonk-core', id: 'sighmonk_core' },
  { slug: 'sighmonk-summons', module: 'sighmonk-summons', id: 'sighmonk_summons' },
  { slug: 'sighmonk-spells-gear', module: 'sighmonk-spells-gear', id: 'sighmonk_spells_gear' },
  { slug: 'sighmonk-bosses', module: 'sighmonk-bosses', id: 'sighmonk_bosses' },
  { slug: 'sighmonk-tokens', module: 'sighmonk-tokens', id: 'sighmonk_tokens' },
  { slug: 'sighmonk-advancements', module: 'sighmonk-advancements', id: 'sighmonk_advancements' },
];

const SIZES = [16, 32, 64, 128, 400, 512];

function scale(input, from, to) {
  if (from === to) {
    return input;
  }
  const source = PNG.sync.read(input);
  const out = new PNG({ width: to, height: to, colorType: 6 });
  for (let y = 0; y < to; y++) {
    const sy = Math.min(from - 1, Math.floor((y * from) / to));
    for (let x = 0; x < to; x++) {
      const sx = Math.min(from - 1, Math.floor((x * from) / to));
      const src = (sy * from + sx) * 4;
      const dst = (y * to + x) * 4;
      out.data[dst] = source.data[src];
      out.data[dst + 1] = source.data[src + 1];
      out.data[dst + 2] = source.data[src + 2];
      out.data[dst + 3] = source.data[src + 3];
    }
  }
  return PNG.sync.write(out, { colorType: 6 });
}

for (const mod of MODS) {
  const svg = readFileSync(join(logoSources, `${mod.slug}.svg`), 'utf8');
  const folder = join(brandRoot, mod.slug);
  mkdirSync(folder, { recursive: true });

  const base = pixelate(svg, 32);
  for (const size of SIZES) {
    writeFileSync(join(folder, `icon-${size}.png`), scale(base, 32, size));
  }
  copyFileSync(join(logoSources, `${mod.slug}.svg`), join(folder, 'icon.svg'));

  const resources = join(repo, mod.module, 'src', 'main', 'resources');
  mkdirSync(resources, { recursive: true });
  copyFileSync(join(folder, 'icon-128.png'), join(resources, `${mod.id}_logo.png`));
  console.log(`${mod.slug}: 16/32/64/128/400/512 px + ${mod.id}_logo.png`);
}
