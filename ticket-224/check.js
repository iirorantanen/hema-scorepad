async (page) => {
  const base = '/home/runner/work/hema-scorepad/';
  const sites = {
    before: [base + 'hema-dev/browser/build/dist/js/productionExecutable', 'http://127.0.0.1:8082'],
    after: [base + 'hema-scorepad/browser/build/dist/js/productionExecutable', 'http://127.0.0.1:8081'],
  };
  const shots = base + 'hema-scorepad/build/ticket-224/';
  await page.setViewportSize({ width: 375, height: 812 });
  const out = {};
  for (const [name, [root, origin]] of Object.entries(sites)) {
    await page.route(origin + '/**', (route) => {
      let p = new URL(route.request().url()).pathname;
      if (p === '/') p = '/index.html';
      return route.fulfill({ path: root + p });
    });
    await page.goto(origin + '/');
    await page.evaluate(() => localStorage.clear());
    await page.reload();
    await page.waitForSelector('#settings');
    const log = [];
    const shot = (s) => page.screenshot({ path: shots + 'browser-' + name + '-' + s + '.png' });
    const q = async (label, s) => {
      await page.waitForFunction(() => document.getElementById('pool-question').open, null, { timeout: 3000 });
      log.push([label, await page.evaluate(() => {
        const g = (id) => document.getElementById(id);
        return {
          title: g('pool-question-title').textContent,
          text: g('pool-question-text').hidden ? null : g('pool-question-text').textContent,
          cancel: g('pool-question-cancel').getAttribute('aria-label'),
          confirm: g('pool-question-confirm').textContent,
          confirmName: g('pool-question-confirm').getAttribute('aria-label'),
        };
      })]);
      if (s) await shot(s);
    };
    const cancel = () => page.click('#pool-question-cancel');
    const confirm = () => page.click('#pool-question-confirm');
    const nextLabel = async (label) => log.push([label, await page.evaluate(() => {
      const n = document.getElementById('next-bout');
      return n.hidden ? 'hidden' : n.getAttribute('aria-label');
    })]);
    const list = async (label, s) => {
      await page.click('#withdraw-fencer');
      log.push([label, await page.evaluate(() => [...document.querySelectorAll('#withdraw-list button')].map((b) => b.textContent + ' | ' + b.getAttribute('aria-label')))]);
      if (s) await shot(s);
    };
    const closeAll = () => page.evaluate(() => document.querySelectorAll('dialog[open]').forEach((d) => d.close()));
    const openPool = async () => {
      await closeAll();
      await page.click('#settings');
      await page.click('#pool');
    };

    // A ruleset with the double limit of 3, doubles on, simple mode off.
    await page.click('#settings');
    if (await page.isChecked('#simple-mode-switch')) await page.click('#simple-mode-switch');
    await page.click('#new-ruleset');
    await page.fill('#ruleset-name', 'Three doubles');
    await page.click('#ruleset-double-limit-switch');
    await page.click('#save-ruleset');
    if (!(await page.isChecked('#doubles-switch'))) await page.click('#doubles-switch');
    await page.click('#pool');
    for (const [i, n] of ['Anna', 'Bertil', 'Cecilia', 'David'].entries()) {
      if (i >= 3) await page.click('#add-fencer');
      await page.locator('#pool-names input').nth(i).fill(n);
    }
    await page.click('#start-pool');
    await page.click('#end-pool');
    await q('end pool', 'end-pool');
    await cancel();
    // The first bout, scored 2–1.
    await page.locator('#pool-bouts button.pool-bout').first().click();
    await closeAll();
    await page.click('#red button');
    await page.click('#red button');
    await page.click('#blue button');
    await nextLabel('next bout control');
    await page.click('#next-bout');
    await q('next bout', 'next-bout');
    await cancel();
    await openPool();
    await page.locator('#pool-bouts button:not(.pool-bout)').first().click();
    await q('record', 'record');
    await cancel();
    // Ended at the double limit.
    await closeAll();
    for (let i = 0; i < 3; i++) await page.click('#double');
    await nextLabel('next bout control at the double limit');
    await page.click('#next-bout');
    await q('next bout at the double limit', 'next-bout-double-limit');
    await cancel();
    await openPool();
    await page.locator('#pool-bouts button:not(.pool-bout)').first().click();
    await q('record at the double limit', 'record-double-limit');
    await confirm();
    // Withdraw: Anna has a recorded bout and others not; then every bout of hers recorded is not reached, so also ask for a fencer with none.
    await list('withdraw list, none withdrawn', 'withdraw-list');
    await page.locator('#withdraw-list button').nth(0).click();
    await q('withdraw Anna');
    await cancel();
    await list('withdraw list again');
    await page.locator('#withdraw-list button').nth(2).click();
    await q('withdraw Cecilia', 'withdraw');
    await confirm();
    await list('withdraw list, Cecilia withdrawn', 'withdraw-list-withdrawn');
    await page.locator('#withdraw-list button').nth(2).click();
    await q('return Cecilia', 'return');
    await cancel();
    await list('withdraw list, still Cecilia withdrawn');
    await page.locator('#withdraw-list button').nth(3).click();
    await q('withdraw David');
    await confirm();
    await list('withdraw list, two left in', 'withdraw-list-two-left');
    await closeAll();
    await openPool();
    await page.click('#end-pool');
    await confirm();
    // A tournament of two pools.
    for (const [i, n] of ['Anna', 'Bertil', 'Cecilia', 'David', 'Eva', 'Filip'].entries()) {
      while ((await page.locator('#pool-names input').count()) <= i) await page.click('#add-fencer');
      await page.locator('#pool-names input').nth(i).fill(n);
    }
    await page.locator('#pool-count input').nth(1).check();
    await page.click('#start-pool');
    await page.click('#end-pool');
    await q('end tournament', 'end-tournament');
    await cancel();
    // A fencer every bout of whose is recorded: Pool A's first fencer after recording their bouts.
    out[name] = log;
  }
  const same = JSON.stringify(out.before) === JSON.stringify(out.after);
  return JSON.stringify({ same, after: out.after, diff: same ? null : out.before.map((b, i) => [b, out.after[i]]).filter(([b, a]) => JSON.stringify(b) !== JSON.stringify(a)) }, null, 1);
}
