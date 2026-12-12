import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { pathToFileURL, fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';
import { MODS } from './mods.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const repo = join(here, '..', '..', '..');
const template = readFileSync(join(here, 'banner.template.html'), 'utf8');

function findBrowser() {
  const candidates = [
    process.env.CHROME_PATH,
    'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
    'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    '/usr/bin/google-chrome',
    '/usr/bin/chromium',
    '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
  ].filter(Boolean);
  return candidates.find(path => existsSync(path)) ?? null;
}

function render(browser, html, png, width, height) {
  const result = spawnSync(browser, [
    '--headless=new',
    '--disable-gpu',
    '--hide-scrollbars',
    '--force-device-scale-factor=1',
    '--virtual-time-budget=5000',
    `--window-size=${width},${height}`,
    `--screenshot=${png}`,
    pathToFileURL(html).href,
  ], { stdio: 'pipe' });

  if (result.status !== 0) {
    throw new Error(`browser exited ${result.status}: ${result.stderr?.toString() ?? ''}`);
  }
}

const browser = findBrowser();
if (!browser) {
  console.warn('No Chrome or Edge found (set CHROME_PATH); banners were not rendered.');
  process.exit(0);
}

for (const mod of MODS) {
  const folder = join(repo, 'assets', 'branding', mod.slug);
  mkdirSync(folder, { recursive: true });

  const html = template
    .replaceAll('{{SLUG}}', mod.slug)
    .replaceAll('{{NAME}}', mod.name)
    .replaceAll('{{LEAD}}', mod.lead ?? '')
    .replaceAll('{{VOICE}}', mod.voice)
    .replaceAll('{{TAGLINE}}', mod.tagline)
    .replaceAll('{{VERSION}}', mod.version)
    .replaceAll('{{SIZE_CLASS}}', '');

  const gallery = join(folder, 'banner-1920x1080.html');
  writeFileSync(gallery, html);

  const header = join(folder, 'banner-1400x400.html');
  writeFileSync(header, html.replace('class="banner"', 'class="banner cf"'));

  render(browser, gallery, join(folder, 'banner-1920x1080.png'), 1920, 1080);
  render(browser, header, join(folder, 'banner-1400x400.png'), 1400, 400);
  console.log(`${mod.slug}: banner-1920x1080.png + banner-1400x400.png`);
}
