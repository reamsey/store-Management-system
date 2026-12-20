/**
 * Pure TypeScript ISO/IEC 15417 Code 128B SVG barcode generator.
 * Produces crisp vector bars suitable for thermal sticker printers and A4 label sheets.
 */

// Module width patterns (bar, space, bar, space, bar, space) for symbols 0..106.
const CODE128_PATTERNS: readonly string[] = [
  '212222', '222122', '222221', '121223', '121322', '131222', '122213', '122312', '132212', '221213',
  '221312', '231212', '112232', '122132', '122231', '113222', '123122', '123221', '223211', '221132',
  '221231', '213212', '223112', '312131', '311222', '321122', '321221', '312212', '322112', '322211',
  '212123', '212321', '232121', '111323', '131123', '131321', '112313', '132113', '132311', '211313',
  '231113', '231311', '112133', '112331', '132131', '113123', '113321', '133121', '313121', '211331',
  '231131', '213113', '213311', '213131', '311123', '311321', '331121', '312113', '312311', '332111',
  '314111', '221411', '431111', '111224', '111422', '121124', '121421', '141122', '141221', '112214',
  '112412', '122114', '122411', '142112', '142211', '241211', '221114', '413111', '241112', '134111',
  '111242', '121142', '121241', '114212', '124112', '124211', '411212', '421112', '421211', '212141',
  '214121', '412121', '111143', '111341', '131141', '114113', '114311', '411113', '411311', '113141',
  '114131', '311141', '411131', '211412', '211214', '211232', '2331112',
];

const START_CODE_B = 104;
const STOP_CODE = 106;

export function encodeCode128B(raw: string): number[] {
  const text = raw.trim() || 'ITEM';
  const codes: number[] = [START_CODE_B];
  let checksum = START_CODE_B;

  for (let i = 0; i < text.length; i++) {
    const ascii = text.charCodeAt(i);
    // Code 128B encodes printable ASCII 32..126; substitute '-' for unsupported chars.
    const val = ascii >= 32 && ascii <= 126 ? ascii - 32 : 13;
    codes.push(val);
    checksum += val * (i + 1);
  }

  codes.push(checksum % 103);
  codes.push(STOP_CODE);
  return codes;
}

export function generateBarcodeSvgMarkup(value: string, barHeight = 42, moduleWidth = 1.6): string {
  const codes = encodeCode128B(value);
  const quietZone = 8 * moduleWidth;
  let x = quietZone;
  const rects: string[] = [];

  for (const code of codes) {
    const pattern = CODE128_PATTERNS[code];
    for (let i = 0; i < pattern.length; i++) {
      const width = Number(pattern[i]) * moduleWidth;
      if (i % 2 === 0) {
        rects.push(`<rect x="${x.toFixed(2)}" y="0" width="${width.toFixed(2)}" height="${barHeight}" fill="#000" />`);
      }
      x += width;
    }
  }

  const totalWidth = (x + quietZone).toFixed(2);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${totalWidth} ${barHeight}" style="width:100%;height:${barHeight}px;display:block;shape-rendering:crispEdges">${rects.join('')}</svg>`;
}

export function escapeHtml(value: string): string {
  return value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}
