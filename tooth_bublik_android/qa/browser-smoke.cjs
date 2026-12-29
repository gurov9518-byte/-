const { chromium } = require('playwright');
const path = require('path');

(async () => {
  const errors = [];
  const browser = await chromium.launch({
    headless: true,
    args: ['--no-sandbox', '--use-gl=angle', '--use-angle=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist']
  });
  try {
    const page = await browser.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 1 });
    page.on('pageerror', error => errors.push(error.message));
    page.on('console', message => { if (message.type() === 'error') errors.push(message.text()); });
    const file = path.resolve(__dirname, '../app/src/main/assets/index.html');
    await page.goto('file://' + file, { waitUntil: 'load' });
    await page.waitForSelector('#startBtn', { state: 'visible' });
    if (await page.locator('#voiceBtn').count()) throw new Error('Voice button is still present');
    await page.evaluate(() => localStorage.setItem('bublikCoins', '100'));
    await page.locator('#startBtn').click();
    await page.waitForSelector('#story', { state: 'visible' });
    await page.locator('#skipStoryBtn').click();
    await page.waitForSelector('#rpgControls:not(.hidden)', { timeout: 10000 });
    await page.waitForFunction(() => document.querySelector('#game canvas')?.width > 0);
    for (const id of ['stick', 'attackBtn', 'talkBtn', 'shopBtn', 'questText', 'xpHud', 'coinHud']) {
      if (!(await page.locator('#' + id).count())) throw new Error('Missing RPG UI element: #' + id);
    }
    await page.locator('#talkBtn').click();
    await page.waitForSelector('#dialogPanel:not(.hidden)');
    await page.locator('#dialogOk').click();
    await page.locator('#shopBtn').click();
    await page.waitForSelector('#shopPanel:not(.hidden)');
    await page.locator('#buyBrush').click();
    await page.locator('#closeShop').click();
    await page.waitForSelector('#shopPanel.hidden');
    const canvas = await page.locator('#game canvas').boundingBox();
    if (!canvas || canvas.width < 300 || canvas.height < 300) throw new Error('3D canvas has invalid dimensions');
    await page.screenshot({ path: '/tmp/bublik-rpg-smoke.png' });
    if (errors.length) throw new Error('Browser console errors: ' + errors.join(' | '));
    console.log('PASS: start screen, story skip, 3D canvas, text-only mode, RPG controls, NPC dialogue, shop purchase, shop close; no browser errors.');
  } finally {
    await browser.close();
  }
})().catch(error => { console.error(error); process.exit(1); });
