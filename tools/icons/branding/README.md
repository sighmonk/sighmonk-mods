# Mod branding

Renders the logo and banner set for every Sighmonk mod.

```powershell
cd tools/icons
npm run branding
```

- Logo sources live in `tools/icons/logos/<slug>.svg` on a 32×32 grid.
- `render-icons.mjs` pixelates each SVG with `tools/icons/pixelate.mjs` (8×
  supersample, area average, 16-colour median cut, hard alpha), then scales the
  32×32 result with nearest-neighbour to 16/32/64/128/400/512 px.
- The 128 px icon is also copied to `<module>/src/main/resources/<mod_id>_logo.png`
  so `logoFile` can find it in the jar root.
- `render-banners.mjs` fills `banner.template.html` with `mods.mjs`, writes the
  preview HTML and screenshots it with headless Chrome or Edge at 1920×1080 and
  1400×400. Set `CHROME_PATH` when the browser is not in a standard location.

Outputs land in `assets/branding/<slug>/`.

Style: Aqua Moss (`#1B2A1E` field, `#E8F8F0` ink, `#AABAB1` metadata,
`#B3D93B` voice, `#8E4BE0` structure). One accent per icon, no gradients or
shadows, Bricolage Grotesque 800/400, Fraunces italic for one word, JetBrains
Mono for metadata.
