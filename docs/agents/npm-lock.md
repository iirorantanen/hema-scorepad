# Pinning an npm package in the Kotlin lock

The sequence for a Dependabot alert on an npm package. The packages are the Kotlin plugin's test tools (mocha, webpack, Playwright and what they pull in); no `package.json` is checked in, so Dependabot reports the alert and cannot open a pull request. The fix is an override plus a lock entry set by hand. Commands run from the repo root.

`kotlin-js-store/package-lock.json` is the stored lock. Gradle writes the npm workspace to `build/js` (`package.json` with the overrides, `packages/`) and `check` fails when npm's lock there differs from the stored one. npm ignores an override while a lock exists, so `kotlinUpgradePackageLock` keeps the old version: the new entry is resolved without a lock in a scratch copy and moved over.

## 1. Override

Add `the<NpmExtension>().override("<package>", "^<fixed version>")` to the `NodeJsRootPlugin` block in `build.gradle.kts`, with a comment that names the alert, who asks for the package, and when to remove the override (see the comments already there). Then write the workspace:

```bash
./gradlew kotlinNpmInstall
```

Done when `build/js/package.json` lists the override under `overrides`.

## 2. Resolve without the lock

npm is the one Gradle downloaded, so its version matches the build's. `$S` is a directory in the scratchpad.

```bash
rm -rf $S && mkdir -p $S && cp -r build/js/package.json build/js/packages $S/
PATH=$(ls -d ~/.gradle/nodejs/*/bin | tail -1):$PATH
(cd $S && npm install --package-lock-only --ignore-scripts --no-audit --no-fund)
```

## 3. Move the entries

Into `kotlin-js-store/package-lock.json`, from `$S/package-lock.json`:

- replace the `node_modules/<package>` entry, and the entries of any of its dependencies whose version changed;
- add an entry the new version needs that the stored lock lacks, after the key that precedes it in `$S/package-lock.json`, so the key order stays npm's;
- remove an entry nothing else depends on any more (`randombytes` went with serialize-javascript 6).

Edit the JSON with Python (`json.load`, then `json.dumps(lock, indent=2) + "\n"`); the parsed dict keeps the key order. Done when the diff of the stored lock touches only those entries.

## 4. Check

```bash
rm -rf $S/ci && mkdir $S/ci && cp -r build/js/package.json build/js/packages $S/ci/ && cp kotlin-js-store/package-lock.json $S/ci/
(cd $S/ci && npm ci --ignore-scripts --no-audit --no-fund) && cmp $S/ci/package-lock.json kotlin-js-store/package-lock.json
rm -rf build/js && ./gradlew check && git status --short kotlin-js-store
```

Done when `npm ci` leaves the lock byte for byte, `check` passes from the clean `build/js`, and `git status` shows the stored lock unchanged by the build. `npm ls <package>` reports the overridden version as `invalid` against mocha's range; that is the override working.

The commit body says the entry was set by hand and lists each lock entry that changed. After the push, the open-alert query in `docs/agents/issue-tracker.md` no longer lists the alert.
