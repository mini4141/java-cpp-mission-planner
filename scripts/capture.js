// REQ-005: drive the map page headless, assert it shows track, targets and plan, and save screenshots.
//   node capture.js app <base-url> <out-dir> <name-infix> <junit-dir>   (names: 01-<infix>map.png, 02-<infix>plan.png)
//   node capture.js page <url> <out-file>                                (any public page, e.g. the CI run list)
const { chromium } = require('playwright');
const fs = require('fs');

async function app(base, out, infix, junit) {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  const settle = async () => { await page.waitForSelector('body[data-ready=true]'); await page.waitForLoadState('networkidle').catch(() => {}); await page.waitForTimeout(1500); };
  await page.goto(base);
  await settle();
  fs.mkdirSync(out, { recursive: true });
  await page.screenshot({ path: `${out}/01-${infix}map.png` });

  await page.click('#plan-btn');
  await page.waitForFunction(() => /observations planned/.test(document.getElementById('status').textContent));
  await settle();
  const counts = {
    tracks: await page.locator('.track-line').count(),
    targets: await page.locator('.target-marker').count(),
    planLines: await page.locator('.plan-line').count(),
    items: await page.locator('.tl-item').count(),
  };
  console.log('map check', JSON.stringify(counts));
  await page.screenshot({ path: `${out}/02-${infix}plan.png`, fullPage: true });
  await browser.close();

  const ok = counts.tracks >= 1 && counts.targets === 3 && counts.planLines >= 1 && counts.items >= 1;
  fs.mkdirSync(junit, { recursive: true });
  fs.writeFileSync(`${junit}/playwright.xml`,
    '<testsuite name="playwright"><testcase classname="map" name="req005_map_shows_track_targets_and_plan">' +
    (ok ? '' : `<failure message="${JSON.stringify(counts).replace(/"/g, '&quot;')}"/>`) + '</testcase></testsuite>\n');
  process.exit(ok ? 0 : 1);
}

async function pageShot(url, file) {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  await page.goto(url);
  await page.waitForLoadState('networkidle').catch(() => {});
  await page.screenshot({ path: file });
  await browser.close();
}

const [mode, ...args] = process.argv.slice(2);
(mode === 'app' ? app(...args) : pageShot(...args)).catch(e => { console.error(e); process.exit(1); });
