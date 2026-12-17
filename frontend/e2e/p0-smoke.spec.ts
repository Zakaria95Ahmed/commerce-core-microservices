import { expect, test } from '@playwright/test';

const STOREFRONT = process.env['STOREFRONT_URL'] || 'http://localhost:4200';
const ADMIN = process.env['ADMIN_URL'] || 'http://localhost:4300';

test.describe('P0 Storefront & Admin Live Smoke (RTL/LTR, SEO, Responsive, Auth)', () => {
  test('Storefront loads in Arabic RTL by default without horizontal overflow', async ({ page }) => {
    await page.goto(`${STOREFRONT}/ar`);
    await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
    await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth > document.documentElement.clientWidth + 2
    );
    expect(overflow).toBeFalsy();
  });

  test('Storefront English route switches to LTR and renders canonical/hreflang SEO tags', async ({ page }) => {
    await page.goto(`${STOREFRONT}/en/shop`);
    await expect(page.locator('html')).toHaveAttribute('lang', 'en');
    await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');

    const canonical = await page.locator('link[rel="canonical"]').getAttribute('href');
    const altAr = await page.locator('link[rel="alternate"][hreflang="ar"]').getAttribute('href');
    expect(canonical).toContain('/en/shop');
    expect(altAr).toContain('/ar/shop');
  });

  test('Admin portal declares strict noindex meta tag and renders login cleanly', async ({ page }) => {
    await page.goto(`${ADMIN}/login`);
    const robots = await page.locator('meta[name="robots"]').getAttribute('content');
    expect(robots).toContain('noindex');
    await expect(page.locator('form')).toBeVisible();
  });
});