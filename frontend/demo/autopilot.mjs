// Live demo: real browser windows walk through every role while Kazakh captions explain each step.
// Run from the repository root with demo-autopilot.bat (it resets the demo data first).
import { chromium } from '@playwright/test';

const BASE = process.env.DEMO_URL ?? 'http://localhost:3000';
const PASSWORD = 'Campus2026';
const pause = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

const CAPTION_CSS = `
#demo-caption { position: fixed; left: 50%; bottom: 28px; transform: translateX(-50%); z-index: 2147483647;
  display: flex; align-items: center; gap: 16px; max-width: 92vw; padding: 14px 26px 14px 14px; border-radius: 20px;
  background: rgba(4, 40, 31, .94); color: #f0fdf7; font: 600 20px/1.3 system-ui, sans-serif;
  box-shadow: 0 18px 50px rgba(0,0,0,.35); border: 1px solid rgba(110,231,183,.45); pointer-events: none; }
#demo-caption b { display: grid; place-items: center; min-width: 46px; height: 46px; border-radius: 14px; background: #10b981; font-size: 22px; }
#demo-caption small { display: block; font-weight: 400; font-size: 16px; color: #a7d8c4; margin-top: 3px; }`;

async function caption(page, num, title, sub) {
  if (process.env.HEADLESS === '1') console.log('step', num, title);
  await page.evaluate(([css, n, t, s]) => {
    if (!document.getElementById('demo-caption-style')) {
      const style = document.createElement('style');
      style.id = 'demo-caption-style';
      style.textContent = css;
      document.head.append(style);
    }
    document.getElementById('demo-caption')?.remove();
    const box = document.createElement('div');
    box.id = 'demo-caption';
    box.innerHTML = `<b>${n}</b><div>${t}<small>${s}</small></div>`;
    document.body.append(box);
  }, [CAPTION_CSS, num, title, sub]);
}

async function window_(browser, x, width) {
  const context = await browser.newContext({ viewport: null, locale: 'kk-KZ' });
  const page = await context.newPage();
  const cdp = await context.newCDPSession(page);
  const { windowId } = await cdp.send('Browser.getWindowForTarget');
  await cdp.send('Browser.setWindowBounds', { windowId, bounds: { left: x, top: 0, width, height: 1000, windowState: 'normal' } });
  page.on('dialog', (d) => d.accept());
  return page;
}

async function login(page, who) {
  await page.goto(`${BASE}/login`);
  await page.fill('#email', `${who}@campus.edu.kz`);
  await pause(400);
  await page.fill('#password', PASSWORD);
  await page.getByRole('button', { name: 'Кіру' }).click();
  await page.waitForURL('**/trips');
}

async function logout(page) {
  await page.getByRole('button', { name: 'Шығу' }).click();
  await pause(800);
}

async function run() {
  // HEADLESS=1 runs the same scenario without windows (used to check the script).
  const browser = await chromium.launch({ headless: process.env.HEADLESS === '1', slowMo: 120 });
  const main = await window_(browser, 0, 1440);

  // 1. Landing
  await main.goto(BASE);
  await caption(main, 1, 'Басты бет', 'Идея: бір бағытқа баратын студенттер жол ақысын бөліседі');
  await pause(3500);
  for (const y of [800, 1500, 2300, 0]) {
    await main.evaluate((top) => scrollTo({ top, behavior: 'smooth' }), y);
    await pause(2200);
  }

  // 2. Passenger searches
  await login(main, 'madina');
  await caption(main, 2, 'Мадина — жолаушы', 'Мекенжай жазады, радиус таңдайды, «маған жақын» бойынша реттейді');
  await main.locator('.address input').first().pressSequentially('Орбита-1', { delay: 90 });
  await main.locator('.address__list button').first().click({ timeout: 15000 });
  await main.locator('#radius').selectOption('10');
  await main.getByRole('button', { name: 'Іздеу' }).click();
  await pause(4000);

  // 3. Booking
  await main.locator('.ticket').filter({ hasText: 'Дана Ермекова' }).filter({ hasText: '17:00' }).click();
  await caption(main, 3, 'Орын брондау', 'Орын бірден ұсталады — басқа ешкім ала алмайды');
  await pause(2500);
  await main.locator('.panel button.btn--primary', { hasText: 'Орын брондау' }).click();
  await pause(3500);

  // 4. Driver confirms + live chat in two windows
  const driver = await window_(browser, 960, 960);
  const cdp = await main.context().newCDPSession(main);
  const { windowId } = await cdp.send('Browser.getWindowForTarget');
  await cdp.send('Browser.setWindowBounds', { windowId, bounds: { left: 0, top: 0, width: 960, height: 1000 } });
  await login(driver, 'dana');
  await caption(driver, 4, 'Дана — жүргізуші', 'Хабарлама келді: сұрауды растайды');
  await caption(main, 4, 'Мадина күтуде', 'Жүргізуші растаса, бет өзі жаңарады');
  await pause(2000);
  await driver.getByRole('link', { name: 'Менің сапарларым' }).click();
  await driver.locator('.ticket').filter({ hasText: '17:00' }).click();
  await pause(2000);
  await driver.locator('.request').filter({ hasText: 'Мадина' }).getByRole('button', { name: 'Растау' }).click();
  await caption(main, 5, 'Чат ашылды', 'WebSocket: хабарламалар бір секундта жетеді (Mediator)');
  await main.locator('#chat-input').waitFor({ timeout: 15000 });
  await main.locator('#chat-input').pressSequentially('Сәлем! Қай жерде кездесеміз?', { delay: 60 });
  await main.getByRole('button', { name: 'Жіберу' }).click();
  await pause(1800);
  await driver.locator('#chat-input').pressSequentially('Бас корпустың алдында, сұр Tucson 🙂', { delay: 60 });
  await driver.getByRole('button', { name: 'Жіберу' }).click();
  await pause(4000);
  await driver.context().close();
  await cdp.send('Browser.setWindowBounds', { windowId, bounds: { left: 0, top: 0, width: 1440, height: 1000 } });

  // 5. Driver lifecycle
  await logout(main);
  await login(main, 'aidar');
  await main.goto(`${BASE}/my`);
  await main.locator('.ticket').filter({ has: main.locator('.route__stop--from', { hasText: 'Орбита' }) }).click();
  await caption(main, 6, 'Айдар — жүргізуші', 'Сапарды бастайды және аяқтайды (State паттерні)');
  await pause(2500);
  await main.getByRole('button', { name: 'Сапарды бастау' }).click();
  await pause(2500);
  await main.getByRole('button', { name: 'Сапарды аяқтау' }).click();
  await pause(3000);

  // 6. Rating + share
  await logout(main);
  await login(main, 'aigerim');
  await main.goto(`${BASE}/trips/1`);
  await caption(main, 7, 'Айгерім — бағалау және бөлісу', 'Жүргізушіге 5 жұлдыз, досына сапар сілтемесі');
  await pause(2000);
  const row = main.locator('.rate-row').first();
  await row.locator('input.input').pressSequentially('Өте ұқыпты жүргізеді, рахмет!', { delay: 50 });
  await row.getByRole('button', { name: 'Бағалау' }).click();
  await pause(2000);
  await main.getByRole('button', { name: 'Сапармен бөлісу' }).click();
  await pause(1500);
  const link = await main.locator('.share__link').inputValue();
  await logout(main);
  await main.goto(link);
  await caption(main, 8, 'Досы сілтемені ашты', 'Тіркелусіз көреді: маршрут, жүргізуші, көлік нөмірі');
  await pause(4500);

  // 7. Complaint
  await login(main, 'arman');
  await main.goto(`${BASE}/trips/3`);
  await caption(main, 9, 'Арман — шағым', 'Сапар қатысушысына шағым береді, оны әкімші көреді');
  await pause(2000);
  await main.locator('.person').filter({ hasText: 'Айдар' }).getByRole('button', { name: 'Шағым беру' }).click();
  await main.locator('.reason', { hasText: 'Дөрекі мінез' }).click();
  await main.locator('#complaint-comment').pressSequentially('Чатта дөрекі жазды', { delay: 50 });
  await main.getByRole('button', { name: 'Шағымды жіберу' }).click();
  await pause(3000);

  // 8. Admin
  await logout(main);
  await login(main, 'admin');
  await main.goto(`${BASE}/admin`);
  await caption(main, 10, 'Ерлан — әкімші', 'Статистика, шағымдар кезегі, бұғаттау');
  await pause(3500);
  await main.locator('.complaint').first().getByRole('button', { name: 'Қаралды' }).click();
  await pause(2500);
  await main.evaluate(() => scrollTo({ top: 1200, behavior: 'smooth' }));
  await caption(main, '✓', 'Демо аяқталды', 'Рахмет! Сұрақтарға дайынбыз');
  await pause(6000);
  await browser.close();
}

run().catch((error) => {
  console.error('Демо тоқтады:', error.message);
  process.exit(1);
});
