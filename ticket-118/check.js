// Checks measure.js's cases against the criteria of #118 and returns each failure.
async (page) => page.evaluate(() => {
  const all = JSON.parse(document.getElementById('o').textContent);
  const key = (c) => [c.ruleset, c.named, c.doubles, c.last, c.w, c.h].join('|');
  const before = Object.fromEntries(all.filter((c) => c.base === '8080').map((c) => [key(c), c]));
  const fails = [];
  const counts = { '8080': 0, '8081': 0 };
  for (const c of all) {
    const p = c.parts, id = `${c.base} ${key(c)}`;
    const bad = [];
    const full = (c.w === 375 && c.h === 812) || (c.w === 812 && c.h === 375);
    for (const f of ['red', 'blue']) {
      const name = p[f + 'Name'], digit = p[f + 'Digit'];
      // The digit's ink: line-height 1, so the box is the font size; allow 1px of rounding.
      if (name && name[1] + name[3] > digit[1] + 1) bad.push(`${f} name over digit ${name} / ${digit}`);
      if (p[f + 'Font'] < 23.9) bad.push(`${f} font ${p[f + 'Font']}`);
      for (const z of p[f + 'Zones']) {
        if (z[3] < 48 && !full) bad.push(`${f} zone ${z[3]}px`);
        if (z[4] <= 0 || z[4] > z[3] - 23) { if (!full) bad.push(`${f} zone digit ${z[4]} in ${z[3]}`); }
        if (z[1] + z[3] > p.timer[1] + 1) bad.push(`${f} zone over timer`);
      }
    }
    if (p.redFont !== p.blueFont || p.redDigit[1] !== p.blueDigit[1]) bad.push('scores not level');
    const ref = all.find((d) => d.base === c.base && key(d) === key({ ...c, w: c.w < c.h ? 375 : 812, h: c.w < c.h ? 812 : 375 }));
    if (p.timer[3] !== ref.parts.timer[3]) bad.push(`timer ${p.timer[3]} vs ${ref.parts.timer[3]}`);
    // The control bar wraps onto two rows at a narrow width, as on development.
    const dev = before[key(c)].parts.controls[3];
    if (p.controls[3] !== dev) bad.push(`controls ${p.controls[3]} vs ${dev} on development`);
    if (p.controls[1] + p.controls[3] > c.scrollHeight + 1) bad.push('controls past the page end');
    const scrolling = c.scrollHeight > c.clientHeight + 1;
    if (scrolling !== c.scrolls) bad.push(`scrolls class ${c.scrolls} at ${c.scrollHeight}/${c.clientHeight}`);
    if (c.touch !== (scrolling ? 'pan-y' : 'none')) bad.push(`touch-action ${c.touch}`);
    if (full) {
      if (scrolling) bad.push(`scrolls at 100%: ${c.scrollHeight}`);
      if (c.base === '8081' && JSON.stringify(p) !== JSON.stringify(before[key(c)].parts)) bad.push('differs from development');
    }
    if (bad.length) { counts[c.base]++; fails.push(`${id} [${c.scrollHeight}]: ${bad.join('; ')}`); }
  }
  return { cases: all.length, failingCases: counts, fails: fails.filter((f) => f.startsWith('8081')), developmentSample: fails.filter((f) => f.startsWith('8080')).slice(0, 8) };
})
