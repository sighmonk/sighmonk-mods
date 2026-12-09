import { Resvg } from '@resvg/resvg-js';
import { PNG } from 'pngjs';

const SUPERSAMPLE = 8;
const MAX_COLORS = 16;
const ALPHA_THRESHOLD = 0.5;

/**
 * Renders an SVG and reduces it to a clean pixel-art PNG.
 *
 * The SVG is rasterised at 8x the target size, then every target pixel is the
 * area average of its 8x8 block (weighted by alpha). Colours are snapped to a
 * 16-colour median-cut palette and alpha becomes fully hard, which keeps the
 * result readable at Minecraft's GUI scale instead of a blurry downscale.
 */
export function pixelate(svg, size) {
  const renderSize = size * SUPERSAMPLE;
  const resvg = new Resvg(svg, {
    fitTo: { mode: 'width', value: renderSize },
    background: 'rgba(0, 0, 0, 0)',
  });
  const source = PNG.sync.read(resvg.render().asPng());
  const pixels = downsample(source, size);
  quantize(pixels, size, MAX_COLORS);
  return encode(pixels, size);
}

function downsample(source, size) {
  const out = Buffer.alloc(size * size * 4);
  const block = SUPERSAMPLE * SUPERSAMPLE;

  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      let sumA = 0;
      let sumR = 0;
      let sumG = 0;
      let sumB = 0;
      for (let sy = 0; sy < SUPERSAMPLE; sy++) {
        for (let sx = 0; sx < SUPERSAMPLE; sx++) {
          const i = ((y * SUPERSAMPLE + sy) * source.width
            + (x * SUPERSAMPLE + sx)) * 4;
          const a = source.data[i + 3];
          sumA += a;
          sumR += source.data[i] * a;
          sumG += source.data[i + 1] * a;
          sumB += source.data[i + 2] * a;
        }
      }

      const target = (y * size + x) * 4;
      const alpha = sumA / (block * 255);
      if (alpha < ALPHA_THRESHOLD || sumA === 0) {
        out[target + 3] = 0;
        continue;
      }
      out[target] = Math.round(sumR / sumA);
      out[target + 1] = Math.round(sumG / sumA);
      out[target + 2] = Math.round(sumB / sumA);
      out[target + 3] = 255;
    }
  }
  return out;
}

function quantize(pixels, size, maxColors) {
  const colors = [];
  for (let i = 0; i < size * size; i++) {
    if (pixels[i * 4 + 3] === 0) {
      continue;
    }
    colors.push([pixels[i * 4], pixels[i * 4 + 1], pixels[i * 4 + 2]]);
  }
  if (colors.length === 0) {
    return;
  }

  const palette = medianCut(colors, maxColors);
  for (let i = 0; i < size * size; i++) {
    if (pixels[i * 4 + 3] === 0) {
      continue;
    }
    const nearest = palette.reduce((best, color) => {
      const distance = distanceSq(pixels, i, color);
      return distance < best.distance ? { color, distance } : best;
    }, { color: palette[0], distance: Infinity }).color;
    pixels[i * 4] = nearest[0];
    pixels[i * 4 + 1] = nearest[1];
    pixels[i * 4 + 2] = nearest[2];
  }
}

function medianCut(colors, maxColors) {
  let boxes = [colors];
  while (boxes.length < maxColors) {
    let splitIndex = -1;
    let split = null;
    boxes.forEach((box, index) => {
      const candidate = widestChannel(box);
      if (candidate && (!split || candidate.range > split.range)) {
        split = candidate;
        splitIndex = index;
      }
    });
    if (splitIndex === -1) {
      break;
    }
    const box = boxes[splitIndex].slice().sort((a, b) => a[split.channel] - b[split.channel]);
    const middle = box.length >> 1;
    boxes = [
      ...boxes.slice(0, splitIndex),
      box.slice(0, middle),
      box.slice(middle),
      ...boxes.slice(splitIndex + 1),
    ].filter(part => part.length > 0);
  }
  return boxes.map(average);
}

function widestChannel(box) {
  if (box.length < 2) {
    return null;
  }
  let best = null;
  for (let channel = 0; channel < 3; channel++) {
    let min = 255;
    let max = 0;
    for (const color of box) {
      min = Math.min(min, color[channel]);
      max = Math.max(max, color[channel]);
    }
    const range = max - min;
    if (range > 0 && (!best || range > best.range)) {
      best = { channel, range };
    }
  }
  return best;
}

function average(box) {
  const sum = box.reduce((total, color) => {
    total[0] += color[0];
    total[1] += color[1];
    total[2] += color[2];
    return total;
  }, [0, 0, 0]);
  return sum.map(value => Math.round(value / box.length));
}

function distanceSq(pixels, index, color) {
  const dr = pixels[index * 4] - color[0];
  const dg = pixels[index * 4 + 1] - color[1];
  const db = pixels[index * 4 + 2] - color[2];
  return dr * dr + dg * dg + db * db;
}

function encode(pixels, size) {
  const png = new PNG({ width: size, height: size, colorType: 6 });
  pixels.copy(png.data);
  return PNG.sync.write(png, { colorType: 6 });
}
