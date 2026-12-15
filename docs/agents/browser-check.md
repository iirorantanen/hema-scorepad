# Checking the browser version

The sequence for checking in a browser what the browser version looks like and what it does. Commands run from the root of the checkout or worktree that holds the change.

## 1. Build and serve the site

```bash
./gradlew :browser:jsBrowserDistribution
python3 -m http.server 8081 --bind 127.0.0.1 --directory browser/build/dist/js/productionExecutable
```

The server keeps running. In the Claude desktop app the launch configuration `site` in `.claude/launch.json` is the same server, for the session's own folder: a change in a sibling worktree needs the server started with that worktree's directory.

Done when `curl -sI http://127.0.0.1:8081/` answers `200`.

In GitHub Actions no server can keep running, as the run starts nothing in the background. The browser answers the same address from the built files instead. Run this once with `mcp__playwright__browser_run_code_unsafe`, with the checkout's absolute path in `root`:

```js
async (page) => {
  const root = '/home/runner/work/hema-scorepad/hema-scorepad/browser/build/dist/js/productionExecutable';
  await page.context().unrouteAll({ behavior: 'ignoreErrors' });
  await page.context().route('http://127.0.0.1:8081/**', async route => {
    let p = new URL(route.request().url()).pathname;
    if (p === '/') p = '/index.html';
    try { await route.fulfill({ path: root + p }); } catch (e) { await route.fulfill({ status: 404, body: '' }); }
  });
  await page.goto('http://127.0.0.1:8081/');
}
```

- The code has no `require`: it reads a file only through `route.fulfill`.
- A route keeps the `root` it was added with, and `unrouteAll` drops it: run the whole snippet again to serve another directory.
- A script added with `addInitScript` stays as first added. Close the browser (`mcp__playwright__browser_close`) to load a changed one.

Done there when the page shows both scores at 0 and the bout timer.

For a picture of the site before the change, build `development` in a worktree under `build/`, which git ignores, and serve its directory, `build/before/browser/build/dist/js/productionExecutable`:

```bash
git worktree add --detach build/before origin/development
./gradlew -p build/before :browser:jsBrowserDistribution
```

`git worktree remove --force build/before` removes it once the pictures are taken.

## 2. Open it at the size of a phone

Open `http://127.0.0.1:8081/` in the browser tool the session has: the browser pane in the desktop app, the Playwright tools (`mcp__playwright__*`) in GitHub Actions. Set the viewport to 375 by 812.

Done when the page shows both scores at 0 and the bout timer.

A page with nothing stored has Simple mode on, which hides every setting but the bout length and the point cap. Switch it off first, with a click on `#simple-mode-switch` in the settings, to reach a setting it hides.

## 3. After every rebuild, drop the service worker

The built site registers a service worker that keeps every file, and a page keeps the files it loaded (`browser/src/jsMain/sw.js`). After a rebuild the browser therefore still shows the earlier stylesheet and script, also when a fetch asks to go past the HTTP cache. Run this in the page, which also reloads it:

```js
for (const r of await navigator.serviceWorker.getRegistrations()) await r.unregister();
for (const k of await caches.keys()) await caches.delete(k);
location.reload();
```

Done when a rule or text the rebuild added is found in the page: `getComputedStyle` for a style, the element's text for text.

## 4. Operate and read

- Click an element by its `id` from `browser/src/jsMain/resources/index.html`. A dialog is open when its `open` property is true.
- Read colours and sizes with `getComputedStyle`, not from the screenshot.
- Take a screenshot of each display the change alters and read it as an image.
- A page that must read with JavaScript switched off holds no `<script`: `grep -c '<script' <file>` on the built file prints 0.

Done when each thing the ticket says a referee sees has been read from the page and shown in a screenshot.

## What this check cannot show

It runs Chromium. Safari on an iPhone, the home-screen install and vibration are not covered. Safari's engine is covered by one test alone, the browser test of `./gradlew check` (`browser/src/jsTest`): in Playwright's WebKit on Linux it opens the site as built and finds Red's score at 1 after a tap on the Red half under Points only. The check with no network connection is in `README.md`, under Development.
