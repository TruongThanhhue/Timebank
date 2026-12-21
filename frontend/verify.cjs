// Run from tools/identity.ps1 -WithBrowser using a disposable database and a fresh browser profile.
const assert = require('node:assert/strict');
const {chromium} = require('playwright-core');
const fs = require('node:fs');
const path = require('node:path');
const origin = process.argv[2];
const runtime = path.resolve(__dirname, '../.runtime');
assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
const executablePath = [process.env.TB_CHROME,
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'].find(f => f && fs.existsSync(f));

async function test() {
  const browser = await chromium.launch({executablePath, headless:true, chromiumSandbox:true,
    args:['--disable-crash-reporter','--disk-cache-dir='+path.join(runtime,'browser-cache')]});
  try {
    const page = await browser.newPage({viewport:{width:1440,height:920}, reducedMotion:'reduce'});
    const errors = [];
    page.on('pageerror', e => errors.push(e.message));
    page.on('response',response => {
      if (response.status() >= 400 && response.url().startsWith(origin + '/')) {
        errors.push(response.status()+' '+new URL(response.url()).pathname);
      }
    });
    await page.route('**/*', route => route.request().url().startsWith(origin+'/') ?
        route.continue() : route.abort());
    const el = selector => page.locator(selector);
    const click = selector => el(selector).click();
    const screenshot = async name => {
      await page.evaluate(() => document.fonts.ready);
      await page.screenshot({path:path.join(runtime,'ui-'+name+'.png')});
    };
    page.setDefaultTimeout(8500);
    const email = 'team-ui@example.test';
    const password = 'TimeBank' + Date.now();
    await page.goto(origin+'/');
    await el('#view-home article').first().waitFor();
    await screenshot('home');
    await el('#home-search-input').fill('từ khóa thử trước đăng nhập');
    await click('#header-login-btn');
    await screenshot('login');
    await click('#auth-tab-register');
    await screenshot('register');
    await el('#reg-email').fill(email);
    await el('#reg-name').fill('Nguyễn Thanh An');
    await el('#reg-mode').selectOption('ONLINE');
    await el('#reg-pass').fill(password);
    await el('#reg-pass2').fill(password);
    await click('[data-code="java"]');
    await click('#form-register [type=submit]');
    await el('#view-profile').waitFor();
    assert.equal(await el('#prof-name').textContent(),'Nguyễn Thanh An');
    assert.equal(await el('#prof-mode').textContent(),'Trực tuyến');
    assert.equal(await el('#prof-count').textContent(),'1');
    assert.equal(await el('#prof-verified').textContent(),'0');
    await click('[data-click="openEditProfileModal"]');
    await el('#edit-prof-bio').fill('Hỗ trợ học Java <cơ bản> & thuật toán.');
    await el('#edit-mode').selectOption('OFFLINE');
    await click('#edit-form [type=submit]');
    await el('#edit-profile-modal').waitFor({state:'hidden'});
    await el('#preferred').selectOption('java');
    await el('#showEmployer').check();
    await click('#preferences-form button');
    await page.waitForFunction(() => !document.getElementById('save-skill').disabled);
    await el('#new-skill-input').selectOption('java');
    await el('#level').selectOption('4');
    await click('#save-skill');
    await el('#prof-skills-list').getByText(/4\/5/).waitFor();
    await el('#new-skill-input').selectOption('python');
    await click('#save-skill');
    await el('#prof-count').getByText('2').waitFor();
    await el('#toast-container>div').first().waitFor({state:'hidden'});
    await screenshot('profile');
    await page.setViewportSize({width:390,height:844});
    await screenshot('mobile-profile');
    await el('#prof-skills-list [aria-label*="Python"]').click();
    await el('#prof-count').getByText('1').waitFor();
    await click('[data-click="handleLogout"]');
    assert.equal(await el('#toast-container>div').count(),0);
    assert.equal(await el('#home-search-input').inputValue(),'');
    await el('#login-email').fill(email);
    await el('#login-password').fill(password);
    await click('#form-login [type=submit]');
    await el('#view-profile').waitFor();
    assert.equal(await el('#prof-mode').textContent(),'Trực tiếp');
    assert.match(await el('#prof-bio').textContent(),/<cơ bản>/);
    assert.equal(await el('#preferred').inputValue(),'java');
    assert.equal(await el('#showEmployer').isChecked(),true);
    assert.equal(await el('#prof-count').textContent(),'1');
    assert.match(await el('#prof-skills-list').textContent(),/4\/5/);
    await click('[data-click="toggleMobileMenu"]');
    await click('#mobile-auth-btn');
    await click('#auth-tab-forgot');
    await el('#fp-email').fill(email);
    await click('#fp-step-1 button');
    await el('#fp-step-2').waitFor();
    await click('#auth-tab-login');
    assert.equal(await el('#toast-container>div').count(),0);
    await screenshot('mobile-login');
    await click('[data-click="browseAsGuest"]');
    await click('[data-click="toggleMobileMenu"]');
    await click('#mobile-menu [data-arg="profile"]');
    await el('#form-login').waitFor();
    await click('[data-click="browseAsGuest"]');
    await screenshot('mobile-home');
    await page.setViewportSize({width:1440,height:920});
    for (const name of ['post','chat','wallet','events','review','nearby','home']) {
      await click('[data-nav="'+name+'"]');
      await el('#view-'+name).waitFor();
      if (name==='nearby') await el('#nearby-map.leaflet-container').waitFor();
      assert.ok(await el('#preview-note').isVisible());
    }
    // PR07: ADMIN (admin1@example.test do tests/roles.sql tạo) thấy và mở được trang quản trị; USER thì không.
    const adminUi = async visible => {
      assert.equal(await el('#header-admin-btn').isVisible(), visible);
      assert.equal(await el('#header-admin-badge').isVisible(), visible);
      assert.equal(await el('#prof-role').isVisible(), visible);
    };
    await click('#header-login-btn');
    await el('#login-email').fill('admin1@example.test');
    await el('#login-password').fill('TrangThai123');
    await click('#form-login [type=submit]');
    await el('#view-profile').waitFor();
    await adminUi(true);
    await click('#header-admin-btn');
    await el('#view-admin').waitFor();
    await el('#admin-accounts tr').first().waitFor();
    assert.equal(await el('#view-admin article').count(), 5);
    assert.equal(await el('#view-admin').getByText('Đang phát triển').count(), 4);
    await screenshot('admin');
    // Điện thoại nhỏ: nút mở menu phải nằm trong màn hình, nút quản trị ở thanh đầu trang được ẩn,
    // mục quản trị vẫn dùng được trong menu di động.
    for (const width of [320, 360, 375, 390]) {
      await page.setViewportSize({width, height:844});
      const toggle = await el('[data-click="toggleMobileMenu"]').boundingBox();
      assert.ok(toggle.x >= 0 && toggle.x + toggle.width <= width, `nút menu nằm ngoài màn hình ở ${width}px`);
      assert.equal(await el('#header-admin-btn').isVisible(), false);
      assert.equal(await el('#header-admin-badge').isVisible(), false);
      await click('[data-click="toggleMobileMenu"]');
      assert.ok(await el('#mobile-admin-btn').isVisible());
      if (width === 390) await screenshot('mobile-admin');
      await click('#mobile-admin-btn');
      await el('#view-admin').waitFor();
      assert.equal(await el('#view-profile').isVisible(), false);
      await page.evaluate(() => navigate('profile'));
      await el('#view-profile').waitFor();
      assert.equal(await el('#prof-role').isVisible(), true);
    }
    await click('[data-click="toggleMobileMenu"]');
    await click('#mobile-auth-btn');
    await el('#login-email').fill(email);
    await el('#login-password').fill(password);
    await click('#form-login [type=submit]');
    await el('#view-profile').waitFor();
    await adminUi(false);
    assert.equal(await el('#view-admin').isVisible(), false);
    await click('[data-click="toggleMobileMenu"]');
    assert.equal(await el('#mobile-admin-btn').isVisible(), false);
    await page.setViewportSize({width:1440,height:920});
    assert.deepEqual(errors,[]);
    console.log('PASS team UI desktop + mobile, real registration, login, profile, skills, preferences, guest, forgot, previews, admin and user menus');
  } finally {
    await browser.close();
  }
}
test().catch(e=>{console.error(e);process.exitCode=1});
