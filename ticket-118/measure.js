// Measures the scoreboard's parts in every case of #118, on development (8080) and on the change (8081).
async (page) => {
  const browser = page.context().browser();
  const sizes = [[375, 812], [812, 375], [250, 541], [541, 250], [214, 464], [464, 214], [188, 406], [406, 188]];
  const rulesets = ['Points only', 'Nordic 3–2'];
  const out = [];
  for (const base of ['http://127.0.0.1:8080/', 'http://127.0.0.1:8081/']) {
    const ctx = await browser.newContext({ serviceWorkers: 'block', hasTouch: true, viewport: { width: 800, height: 900 } });
    const p = await ctx.newPage();
    for (const ruleset of rulesets) for (const named of [true, false]) for (const doubles of [true, false]) for (const last of [false, true]) {
      await p.setViewportSize({ width: 800, height: 900 });
      await p.goto(base);
      await p.evaluate(() => localStorage.clear());
      await p.goto(base);
      await p.click('#settings');
      await p.getByRole('radio', { name: ruleset, exact: true }).check();
      const sw = p.locator('#doubles-switch');
      if ((await sw.isChecked()) !== doubles) await sw.click();
      if (named) { await p.fill('#red-name', 'Anna Virtanen'); await p.fill('#blue-name', 'Bertil Lund'); }
      await p.click('[aria-label="Close the settings"]');
      if (last) await p.evaluate(() => { document.getElementById('last-exchange').hidden = false; });
      for (const [w, h] of sizes) {
        if (last && !(w === 375 || w === 812)) continue;
        await p.setViewportSize({ width: w, height: h });
        await p.waitForTimeout(80);
        const m = await p.evaluate(() => {
          const r = (el) => { const b = el.getBoundingClientRect(); return [b.left, b.top + scrollY, b.width, b.height].map(Math.round); };
          const q = (s) => [...document.querySelectorAll(s)].filter((e) => e.offsetParent !== null || e.getClientRects().length);
          const parts = {};
          for (const f of ['red', 'blue']) {
            const score = document.querySelector(`#${f} .score`);
            const digit = score.firstElementChild, name = score.lastElementChild;
            parts[f + 'Score'] = r(score);
            parts[f + 'Digit'] = r(digit);
            parts[f + 'Font'] = parseFloat(getComputedStyle(digit).fontSize);
            if (!name.hidden) parts[f + 'Name'] = r(name);
            parts[f + 'Zones'] = q(`#${f}-zones button:not([hidden])`).map((z) => [...r(z), parseFloat(getComputedStyle(z).fontSize)]);
          }
          parts.timer = r(document.getElementById('bout-timer'));
          parts.controls = r(document.getElementById('controls'));
          parts.double = document.getElementById('double').hidden ? null : r(document.getElementById('double'));
          const de = document.documentElement;
          return { parts, scrollHeight: de.scrollHeight, clientHeight: de.clientHeight, touch: getComputedStyle(document.querySelector('main')).touchAction, scrolls: document.querySelector('main').classList.contains('scrolls') };
        });
        out.push({ base: base.slice(-5, -1), ruleset, named, doubles, last, w, h, ...m });
      }
    }
    await ctx.close();
  }
  await page.goto('data:text/html,<pre id=o></pre>');
  await page.evaluate((t) => { document.getElementById('o').textContent = t; }, JSON.stringify(out));
  return out.length;
}
