// Three hit values, real touches and the pictures of #118. Pictures go to build/ticket-118/ under the workspace root.
async (page) => {
  const browser = page.context().browser();
  const res = {};
  const dir = '/home/runner/work/hema-scorepad/hema-scorepad/build/ticket-118/';
  const setup = async (p, base, { ruleset, named = true, doubles = true, three = false }) => {
    await p.setViewportSize({ width: 800, height: 900 });
    await p.goto(base);
    await p.evaluate(() => localStorage.clear());
    await p.goto(base);
    await p.click('#settings');
    if (three) {
      await p.click('#new-ruleset');
      await p.fill('#ruleset-name', 'Three');
      await p.check('#enter-hits');
      while (await p.locator('#hit-2').isHidden()) await p.click('#add-hit');
      await p.click('#save-ruleset');
      await p.getByRole('radio', { name: 'Three', exact: true }).check();
    } else {
      await p.getByRole('radio', { name: ruleset, exact: true }).check();
    }
    const sw = p.locator('#doubles-switch');
    if ((await sw.isChecked()) !== doubles) await sw.click();
    if (named) { await p.fill('#red-name', 'Anna Virtanen'); await p.fill('#blue-name', 'Bertil Lund'); }
    await p.click('[aria-label="Close the settings"]');
  };
  const shot = async (p, w, h, file, opts = {}) => {
    await p.setViewportSize({ width: w, height: h });
    await p.waitForTimeout(150);
    await p.screenshot({ path: dir + file, ...opts });
  };
  for (const [base, tag] of [['http://127.0.0.1:8080/', 'before'], ['http://127.0.0.1:8081/', 'after']]) {
    const ctx = await browser.newContext({ serviceWorkers: 'block', hasTouch: true, isMobile: true, viewport: { width: 800, height: 900 } });
    const p = await ctx.newPage();
    // Three hit values.
    await setup(p, base, { three: true });
    await shot(p, 406, 188, `${tag}-three-hits-406x188.png`, { fullPage: true });
    res[tag + 'Three'] = await p.evaluate(() => [...document.querySelectorAll('#red-zones button:not([hidden])')].map((z) => [Math.round(z.getBoundingClientRect().height), parseFloat(getComputedStyle(z).fontSize)]));
    // Nordic 3–2 with names and doubles: the pictures.
    await setup(p, base, { ruleset: 'Nordic 3–2' });
    await shot(p, 406, 188, `${tag}-nordic-406x188.png`);
    await shot(p, 188, 406, `${tag}-nordic-188x406.png`);
    await shot(p, 375, 812, `${tag}-nordic-375x812.png`);
    await shot(p, 812, 375, `${tag}-nordic-812x375.png`);
    await setup(p, base, { ruleset: 'Points only' });
    await shot(p, 406, 188, `${tag}-points-406x188.png`);
    await shot(p, 188, 406, `${tag}-points-188x406.png`);
    if (tag === 'after') {
      await setup(p, base, { ruleset: 'Nordic 3–2' });
      await p.setViewportSize({ width: 406, height: 188 });
      await p.waitForTimeout(150);
      await p.evaluate(() => scrollTo(0, document.documentElement.scrollHeight));
      await shot(p, 406, 188, 'after-nordic-406x188-scrolled.png');
      await p.evaluate(() => scrollTo(0, 0));
      await p.setViewportSize({ width: 188, height: 406 });
      await p.waitForTimeout(150);
      await p.tap('#red-zones button:nth-child(8)'); // the 2 zone: zones are 9..1
      await shot(p, 188, 406, 'after-nordic-188x406-confirm.png', { fullPage: true });
      await p.evaluate(() => scrollTo(0, 0));
      // Touches through the DevTools protocol, at 406 × 188.
      const cdp = await ctx.newCDPSession(p);
      await p.setViewportSize({ width: 406, height: 188 });
      await p.reload();
      await p.waitForTimeout(300);
      const state = () => p.evaluate(() => ({ red: document.querySelector('#red .score span').textContent, lit: [...document.querySelectorAll('[aria-pressed="true"]')].map((z) => z.textContent), scrollY: Math.round(scrollY), scale: visualViewport.scale, touch: getComputedStyle(document.querySelector('main')).touchAction }));
      const centre = async (sel) => { const b = await p.locator(sel).boundingBox(); return [b.x + b.width / 2, b.y + b.height / 2]; };
      const touch = async (type, x, y) => cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y }] });
      res.start = await state();
      // A vertical drag from the 3 zone.
      let [x, y] = await centre('#red-zones button:nth-child(7)');
      await touch('touchStart', x, y);
      for (let i = 1; i <= 8; i++) { await touch('touchMove', x, y - i * 10); await p.waitForTimeout(16); }
      await touch('touchEnd');
      await p.waitForTimeout(500);
      res.afterDrag = await state();
      await p.evaluate(() => scrollTo(0, 0));
      // A tap on the 2 zone, then Confirm.
      await p.tap('#red-zones button:nth-child(8)');
      res.afterTapZone = await state();
      await p.tap('#confirm-exchange');
      res.afterConfirm = await state();
      // A hold on the score, then on a zone: each deducts a point.
      [x, y] = await centre('#red .score');
      await touch('touchStart', x, y); await p.waitForTimeout(600); await touch('touchEnd');
      res.afterHoldScore = await state();
      await p.tap('#red-zones button:nth-child(8)'); await p.tap('#confirm-exchange'); await p.tap('#red-zones button:nth-child(8)'); await p.tap('#confirm-exchange');
      [x, y] = await centre('#red-zones button:nth-child(8)');
      await touch('touchStart', x, y); await p.waitForTimeout(600); await touch('touchEnd');
      res.afterThreeAndHoldZone = await state();
      // A pinch.
      await cdp.send('Input.synthesizePinchGesture', { x: 200, y: 90, scaleFactor: 2, gestureSourceType: 'touch' });
      await p.waitForTimeout(300);
      res.afterPinch = await state();
      // 812 × 375, Nordic 3–2, names, doubles, "Last exchange": no scroll, and a drag on a zone scrolls nothing.
      await p.setViewportSize({ width: 812, height: 375 });
      await p.evaluate(() => { document.getElementById('last-exchange').hidden = false; });
      await p.waitForTimeout(200);
      res.lastExchange = await p.evaluate(() => ({ scrollHeight: document.documentElement.scrollHeight, innerHeight }));
      [x, y] = await centre('#red-zones button:nth-child(8)');
      const redBefore = (await state()).red;
      await touch('touchStart', x, y);
      for (let i = 1; i <= 8; i++) { await touch('touchMove', x, y - i * 10); await p.waitForTimeout(16); }
      await touch('touchEnd');
      await p.waitForTimeout(500);
      res.lastExchangeDrag = { redBefore, ...(await state()) };
      await shot(p, 812, 375, 'after-nordic-812x375-last-exchange.png');
    }
    await ctx.close();
  }
  return JSON.stringify(res);
}
