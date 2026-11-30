import { expect, test } from '@playwright/test';

// Scenarios use the demo data created on an empty database (password Campus2026).
const PASSWORD = 'Campus2026';

async function login(page, email) {
  await page.goto('/login');
  await page.getByLabel('Университет e-mail').fill(email);
  await page.getByLabel('Құпиясөз').fill(PASSWORD);
  await page.getByRole('button', { name: 'Кіру' }).click();
  await expect(page).toHaveURL(/\/trips$/);
}

test('passenger finds a trip on the map and requests a seat', async ({ page }) => {
  await login(page, 'madina@campus.edu.kz');

  await expect(page.getByText(/сапар табылды/)).toBeVisible();
  const ticket = page.locator('.ticket').filter({ hasText: 'Дана Ермекова' }).filter({ hasText: '17:00' });
  await ticket.click();

  await expect(page.getByRole('heading', { name: 'Орын брондау' })).toBeVisible();
  await page.getByRole('button', { name: 'Орын брондау' }).click();

  await expect(page.getByRole('heading', { name: 'Сіздің брондауыңыз' })).toBeVisible();
  await expect(page.locator('.badge--PENDING')).toHaveText('Күтуде');
  await expect(page.getByText('Сұрау жіберілді')).toBeVisible();
});

test('driver confirms a request and talks to the passenger in the trip chat', async ({ page }) => {
  await login(page, 'dana@campus.edu.kz');

  await page.getByRole('link', { name: 'Менің сапарларым' }).click();
  await page
    .locator('.ticket')
    .filter({ has: page.locator('.route__stop--from', { hasText: 'Аксай' }) })
    .click();

  const request = page.locator('.request').filter({ hasText: 'Арман Қасымов' });
  await request.getByRole('button', { name: 'Растау' }).click();
  await expect(request.locator('.badge--CONFIRMED')).toBeVisible();

  await expect(page.getByText('Арман Қасымов сапарға қосылды')).toBeVisible();
  await page.getByLabel('Хабарлама жазыңыз…').fill('Сәлем! 8:00-де күтемін');
  await page.getByRole('button', { name: 'Жіберу' }).click();
  await expect(page.locator('.chat__msg--mine').last()).toContainText('Сәлем! 8:00-де күтемін');
});
