// The service worker of the browser version. It keeps every file of the site, so the scoreboard opens with no network connection.
// The build puts one line above this one (browser/build.gradle.kts): FILES, the files of the site, and VERSION, a hash of their contents.
//
// A change to any file gives another VERSION and so another sw.js. The browser fetches sw.js when the scoreboard is opened,
// and the page asks for it again each time it returns to the foreground (Release.kt). A changed one fills a cache of its own
// in the background and then waits. Swapping the files under an open page in the middle of a bout would break it, so it waits
// for a page to say its bout has not begun (GLOSSARY.md, Begun): only then does it take over, and that page reloads onto it.
// A page with a bout that has begun keeps the files it has loaded and reloads at its own next such moment. It fetches nothing
// more but the spectator window's page and style sheet, when that window opens or reloads: those come from the release that took over.
// clients.claim is left out: a page opened before the first service worker has nothing to switch from.

// Every project site of the owner shares the origin, and so its caches: the name carries a prefix of its own (ADR 0004).
const PREFIX = "hema-scorepad.";
const CACHE = PREFIX + VERSION;

self.addEventListener("install", (event) => {
  // "reload" goes past the browser's HTTP cache, which could put a file of the version before into the new cache.
  const files = FILES.map((file) => new Request(file, { cache: "reload" }));
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(files)));
});

self.addEventListener("message", (event) => {
  if (event.data === "take over") self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  // A page still open on an earlier release has loaded every file its scoreboard needs, so the caches of the earlier releases go.
  event.waitUntil(
    caches.keys().then((names) =>
      Promise.all(names.filter((name) => name.startsWith(PREFIX) && name !== CACHE).map((name) => caches.delete(name))),
    ),
  );
});

self.addEventListener("fetch", (event) => {
  // The cache of this version answers, whatever query string the address carries.
  // The network answers for anything else, and for every file once the browser has emptied the cache.
  event.respondWith(
    caches.match(event.request, { cacheName: CACHE, ignoreSearch: true }).then((cached) => cached || fetch(event.request)),
  );
});
