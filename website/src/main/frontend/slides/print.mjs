// Prints the slide deck to a pdf, one page per slide: node slides/print.mjs <site dir> <out.pdf>
// The site is the output of the root build-slides task (docs/site); run by ./gradlew :website:slidesPdf.
import { mkdir } from 'node:fs/promises';
import { dirname, join, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { chromium } from '@playwright/test';

const TIMEOUT_MS = 60_000;

const [site, out] = process.argv.slice(2);
if (!site || !out) {
    console.error('usage: node slides/print.mjs <site dir> <out.pdf>');
    process.exit(2);
}

// Playwright's own chromium when it is installed (npm run test:e2e:install), else the Chrome or Edge of this machine
async function launch() {
    const errors = [];
    for (const channel of [undefined, 'chrome', 'msedge']) {
        try {
            return await chromium.launch({ channel });
        } catch (e) {
            errors.push(`${channel ?? 'chromium'}: ${e.message.split('\n')[0]}`);
        }
    }
    throw new Error(`no browser to print with\n${errors.join('\n')}`);
}

const browser = await launch();
try {
    const page = await browser.newPage();
    await page.addInitScript(() => document.addEventListener('pdf-ready', () => (window.__pdfReady = true)));
    const url = pathToFileURL(join(resolve(site), 'index.html'));
    url.search = '?view=print';
    await page.goto(url.href, { waitUntil: 'load', timeout: TIMEOUT_MS });
    await page.waitForFunction(() => window.__pdfReady, null, { timeout: TIMEOUT_MS });
    await page.evaluate(() => document.fonts.ready);

    const pages = await page.locator('.pdf-page').count();
    await mkdir(dirname(resolve(out)), { recursive: true });
    await page.pdf({ path: out, printBackground: true, preferCSSPageSize: true });
    console.log(`${pages} slides -> ${resolve(out)}`);
} finally {
    await browser.close();
}
