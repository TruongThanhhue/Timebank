// Run from tools/identity.ps1 -WithBrowser using a disposable database and a fresh browser profile.
const assert = require('node:assert/strict');
const {chromium} = require('playwright-core');
const fs = require('node:fs');
const path = require('node:path');
const {setTime,logout} = require('./helper.cjs');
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
    await el('#form-login').waitFor(); // mở trang là vào thẳng đăng nhập
    await screenshot('login');
    await click('[data-click="browseAsGuest"]');
    await el('#view-home article').first().waitFor();
    await screenshot('home');
    await el('#home-search-input').fill('từ khóa thử trước đăng nhập');
    await click('#header-login-btn');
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
    await click('#header-settings-btn');
    await click('#set-menu [data-arg=more]');
    await el('#preferred').selectOption('java');
    await el('#showEmployer').check();
    await click('#preferences-form button');
    await page.waitForFunction(() => !document.getElementById('save-skill').disabled);
    await click('#header-profile-btn');
    await click('#account-menu [data-arg="profile"]');
    await el('#new-skill-input').selectOption('java');
    await el('#level').selectOption('4');
    await click('#save-skill');
    await el('#prof-skills-list').getByText(/4\/5/).waitFor();
    await el('#new-skill-input').selectOption('python');
    await click('#save-skill');
    await el('#prof-count').getByText('2').waitFor();
    await el('#toast-container>div').first().waitFor({state:'hidden'});
    await screenshot('profile');

    // F11: tạo chứng chỉ giả trong bộ nhớ, không đọc tài liệu cá nhân từ đĩa.
    const sample = await page.evaluate(() => {
      const canvas = document.createElement('canvas');
      canvas.width = 800;
      canvas.height = 520;
      const ctx = canvas.getContext('2d');
      ctx.fillStyle = 'white';
      ctx.fillRect(0,0,800,520);
      ctx.strokeStyle = '#139091';
      ctx.lineWidth = 6;
      ctx.strokeRect(20,20,760,480);
      ctx.textAlign = 'center';
      ctx.fillStyle = '#147376';
      ctx.font = 'bold 26px sans-serif';
      ctx.fillText('TIMEBANK   /   DỮ LIỆU THỬ',400,126);
      ctx.fillStyle = '#0f172a';
      ctx.font = 'bold 45px serif';
      ctx.fillText('Lập trình Java',400,223);
      ctx.font = '30px sans-serif';
        ctx.fillText('Nguyễn Thanh An',400,305);
        ctx.fillText('ID 12345678',400,350);
      ctx.font = '22px sans-serif';
      ctx.fillText('Mẫu minh họa · Không có giá trị chứng nhận',400,400);
      return canvas.toDataURL().split(',')[1];
    });
    await click('#credentials-tab');
    await el('#doc-list .doc-empty').waitFor();
    const sampleFile = {name:'mau-java.png',mimeType:'image/png',buffer:Buffer.from(sample,'base64')};
    fs.writeFileSync(path.join(runtime,'PR08-chung-chi-mau.png'),sampleFile.buffer);
    await el('#doc-file').setInputFiles(sampleFile);
    await el('#doc-thumb').waitFor();
    await click('#doc-remove');
    assert.ok(await el('#doc-save').isDisabled());
    await page.evaluate(data => {
      const file = new File([Uint8Array.from(atob(data),ch => ch.charCodeAt(0))], 'mau-java.png',{type:'image/png'});
      const transfer = new DataTransfer();
      transfer.items.add(file);
      document.getElementById('doc-drop').dispatchEvent(new DragEvent('drop',{dataTransfer:transfer,bubbles:true}));
    },sample);
    await el('#doc-thumb').waitFor();
    await el('#doc-title').fill('Chứng chỉ lập trình Java');
    await el('#doc-skill').selectOption('java');
    await page.evaluate(() => window.scrollTo(0,0));
    await screenshot('credential-upload');
    await click('#doc-save');
    await el('#doc-list .doc-row').waitFor();
    assert.equal(await el('#prof-verified').textContent(),'0');
    await click('#doc-list .doc-button');
    await el('#doc-page').waitFor();
    await page.waitForFunction(() => document.getElementById('doc-page').naturalWidth === 800);
    await screenshot('credential-preview');
    const [download] = await Promise.all([page.waitForEvent('download'), click('#doc-download')]);
    assert.equal(download.suggestedFilename(),'chung-chi.png');
    assert.deepEqual(fs.readFileSync(await download.path()),sampleFile.buffer);
    await download.delete();
    await click('#doc-close');
    await click('#doc-list .review-open');
    await el('#rv-canvas.edit').waitFor();
    await click('#rv-hints');
    await page.waitForFunction(() => !document.querySelector('#rv-hints').disabled, null, {timeout:18000});
    console.log('F11 hints:',await el('#rv-msg').textContent(),await el('#rv-total').textContent());
    const box = await el('#rv-canvas').boundingBox();
    await page.mouse.move(box.x+box.width*.28,box.y+box.height*.52);
    await page.mouse.down();
    await page.mouse.move(box.x+box.width*.72,box.y+box.height*.70);
    await page.mouse.up();
    assert.ok(parseInt(await el('#rv-total').textContent())>=1);
    await screenshot('review-owner');
    await click('#rv-save');
    await el('#rv-confirm').waitFor();
    await el('#rv-canvas').waitFor();
    assert.deepEqual(await el('#rv-canvas').evaluate(c => Array.from(c.getContext('2d').getImageData(400,300,1,1).data)), [0,0,0,255]);
    assert.ok(await el('#rv-submit').isDisabled());
    for (const width of [320,390]) {
      await page.setViewportSize({width,height:844});
      assert.ok(await el('#rv').evaluate(e => e.scrollWidth <= e.clientWidth+1),'F11 review overflow '+width);
    }
    await screenshot('review-mobile');
    await el('#rv-checked').check();
    await click('#rv-submit');
    await el('#rv-state').filter({hasText:'Chờ duyệt'}).waitFor();
    await click('#rv-close');
    for (const width of [320,360,375,390]) {
      await page.setViewportSize({width,height:844});
      assert.ok(await el('#profile-credentials').evaluate(e => e.scrollWidth <= e.clientWidth+1), 'F11 overflow '+width);
    }
    await el('#profile-credentials').evaluate(e=>window.scrollTo(0,e.offsetTop-130));
    await screenshot('credential-mobile');
    await click('#overview-tab');
    await page.setViewportSize({width:390,height:844});
    await screenshot('mobile-profile');
    await el('#prof-skills-list [aria-label*="Python"]').click();
    await el('#prof-count').getByText('1').waitFor();
    await logout(page);
    assert.equal(await el('#toast-container>div').count(),0);
    assert.equal(await el('#home-search-input').inputValue(),'');
    assert.equal(await el('#doc-list .doc-row').count(),0);
    assert.equal(await el('#doc-page').getAttribute('src'),null);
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
    for (const name of ['post','nearby','chat','wallet','events','home']) {
      await click(name==='nearby' ? '#view-post [data-arg="nearby"]' : '[data-nav="'+name+'"]'); // Việc ở gần nằm trong Việc làm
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
    assert.equal(await el('#view-admin article').count(), 6);
    assert.equal(await el('#view-admin').getByText('Đang phát triển').count(), 0);
    assert.ok(await el('#risk-open').isVisible());
    await screenshot('admin');
    await click('#admin-doc-open');
    const doc = el('#admin-doc-list .doc-row').filter({hasText:'Chứng chỉ lập trình Java'});
    await doc.waitFor();
    await el('#toast-container>div').first().waitFor({state:'hidden'});
    await screenshot('credential-admin');
    await doc.locator('.doc-button').click();
    await el('#doc-page').waitFor();
    assert.match(await el('#doc-view-summary').textContent(),/Nguyễn Thanh An/);
    await click('#doc-close');
    await doc.locator('.review-open').click();
    await el('#rv-decision').waitFor();
    await el('#rv-canvas').waitFor();
    assert.ok(await el('#rv-decide').isDisabled());
    await click('#rv-toggle');
    await el('#rv-canvas').waitFor();
    await click('#rv-toggle');
    await el('#rv-issuer').fill('Trung tâm đào tạo mẫu');
    await el('#rv-expiry').fill('2099-12-31');
    await el('#rv-level').selectOption('2'); // cấp do quản trị viên chọn khi duyệt
    await el('#rv-evidence').check();
    await el('#rv-image').check();
    await screenshot('review-admin');
    await click('#rv-decide');
    await el('#rv-state').filter({hasText:'Đã duyệt'}).waitFor();
    await click('#rv-issue');
    await el('#rv-valid').filter({hasText:'Đang có hiệu lực'}).waitFor();
    await screenshot('proof-admin');
    await el('#rv-proof-reason').fill('Cần đối chiếu lại');
    await click('#rv-suspend');
    await el('#rv-valid').filter({hasText:'Đang đình chỉ'}).waitFor();
    await el('#rv-proof-reason').fill('Đã xác nhận với đơn vị cấp');
    await click('#rv-resume');
    await el('#rv-valid').filter({hasText:'Đang có hiệu lực'}).waitFor();
    await click('#rv-close');
    const pdfRow = el('#admin-doc-list .doc-row').filter({hasText:'PDF'}).filter({hasText:'Chứng chỉ thử'});
    // Extra F11 fixtures can move the original two-page PDF past the first page.
    const nextPage = el('#admin-doc-list .doc-pager').getByRole('button',{name:'Sau',exact:true});
    await el('#admin-doc-list .doc-row').first().waitFor();
    while (await pdfRow.count() === 0 && await nextPage.isVisible() && await nextPage.isEnabled()) {
      await nextPage.click();
      await el('#admin-doc-list .doc-row').first().waitFor();
    }
    await pdfRow.locator('.doc-button').click();
    await el('#doc-page').waitFor();
    assert.equal(await el('#doc-position').textContent(),'1 / 2');
    await click('#doc-next');
    await el('#doc-page').waitFor();
    assert.equal(await el('#doc-position').textContent(),'2 / 2');
    assert.ok(await el('#doc-next').isDisabled());
    await click('#doc-prev');
    await el('#doc-page').waitFor();
    await click('#doc-close');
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
    assert.equal(await el('#admin-doc-list .doc-row').count(),0);
    await click('#credentials-tab');
    await el('#doc-list .doc-row').waitFor();
    assert.equal(await el('#doc-list .doc-row').count(),1);
    assert.match(await el('#doc-list').textContent(),/Đã duyệt/);
    assert.equal(await el('#prof-verified').textContent(),'1');
    await click('#doc-list .review-open');
    await el('#rv-valid').filter({hasText:'Đang có hiệu lực'}).waitFor();
    assert.equal(await el('#rv-revoke').isVisible(),false);
    await click('#rv-recheck');
    await click('#rv-proof-details summary');
    await el('#rv-proof-ref').filter({hasText:'demo-v1'}).waitFor();
    assert.equal(await el('#rv-msg').textContent(),'');
    await el('#rv-proof-ref').scrollIntoViewIfNeeded();
    await screenshot('proof-mobile');
    for (const width of [320,390,1440]) {
      await page.setViewportSize({width,height:900});
      assert.ok(await el('#rv').evaluate(d => d.scrollWidth <= d.clientWidth + 1));
    }
    await screenshot('proof-owner');
    await click('#rv-proof-details summary');
    await click('#rv-close');
    const share = el('#doc-list .doc-switch'); // chuyển Riêng tư và Công khai ngay trên dòng chứng chỉ
    assert.equal(await share.getAttribute('aria-checked'),'false');
    await share.click();
    await share.filter({hasText:'Công khai'}).waitFor();
    await screenshot('sharing-switch');
    await click('#overview-tab');
    await click('#member-preview');
    await el('#member-cards button').waitFor();
    const link = await el('#member-link').inputValue();
    assert.ok(link.startsWith(origin+'/#member='));
    await screenshot('sharing-owner');
    await click('#member-close');

    // A second logged-in member follows the profile link. No original document URL is needed.
    const visitor = await browser.newPage({viewport:{width:1440,height:900},reducedMotion:'reduce'});
    visitor.setDefaultTimeout(15000);
    visitor.on('pageerror',e => errors.push(e.message));
    visitor.on('response',r => {
      if (r.status()>=400 || r.url().includes('/api/v1/credentials/')) errors.push(new URL(r.url()).pathname);
    });
    await visitor.route('**/*',route => route.request().url().startsWith(origin+'/') ?
        route.continue() : route.abort());
    const guest = selector => visitor.locator(selector);
    await visitor.goto(link);
    await guest('#form-login').waitFor();
    assert.equal(await guest('#member-sheet').isVisible(),false);
    await guest('#login-email').fill('files-b@example.test');
    await guest('#login-password').fill('TrangThai123');
    await guest('#form-login [type=submit]').click();
    await guest('#member-cards button').waitFor();
    assert.equal(await guest('#member-copy-box').isVisible(),false);
    assert.match(await guest('#member-title').textContent(),/Nguyễn Thanh An/);
    assert.match(await guest('#member-cards').textContent(),/Đã xác minh cấp 2\/3/);
    assert.match(await guest('#member-skills').textContent(),/4\/5/);
    await guest('#toast-container>div').first().waitFor({state:'hidden'});
    const capture = name => visitor.screenshot({path:path.join(runtime,'ui-sharing-'+name+'.png')});
    await capture('visitor');
    for (const width of [320,390]) {
      await visitor.setViewportSize({width,height:844});
      assert.ok(await guest('#member-sheet').evaluate(d => d.scrollWidth<=d.clientWidth+1));
      if (width===390) await capture('mobile');
      await guest('#member-cards button').click();
      await guest('#member-image').waitFor();
      assert.ok(await guest('#member-viewer').evaluate(d => d.scrollWidth<=d.clientWidth+1));
      assert.equal(await guest('#member-position').textContent(),'1 / 1');
      if (width===390) await capture('redacted');
      await guest('#member-exit').click();
      assert.equal(await guest('#member-image').getAttribute('src'),null);
    }

    await click('#credentials-tab');
    await share.click();
    await share.filter({hasText:'Riêng tư'}).waitFor();
    await guest('#member-reload').click();
    await guest('#member-status').filter({hasText:'chưa có chứng chỉ'}).waitFor();
    assert.equal(await guest('#member-cards button').count(),0);
    // F04: cùng hai tài khoản thử. Kiểm tra cả sự kiện sau resetPreview khi đăng nhập.
    await page.setViewportSize({width:1440,height:920});
    await click('[data-nav="scheduling"]');
    await guest('#member-schedule').click();
    await guest('#sc-skill option[value="java"]').waitFor({state:'attached'});
    const tomorrow = await page.evaluate(() => {
      const d = new Date();
      d.setDate(d.getDate()+1);
      d.setHours(12,0,0,0);
      return new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,10);
    });
    for (const screen of [page, visitor]) {
      await screen.locator('#sc-days button').first().waitFor();
      await setTime(screen.locator('#sc-free-from'),tomorrow+'T09:00');
      await setTime(screen.locator('#sc-free-to'),tomorrow+'T11:00');
      assert.equal(await screen.locator('#sc-free-minutes').inputValue(),'120');
      await screen.locator('#sc-availability [type=submit]').click();
      await screen.locator('#sc-availability-list .sc-row').first().waitFor();
    }
    await guest('#sc-skill').selectOption('java');
    await guest('#sc-title').fill('Ôn tập Java OOP');
    await setTime(guest('#sc-preferred'),tomorrow+'T10:00');
    await guest('#sc-suggest [type=submit]').click();
    await guest('#sc-suggestions button').first().click();
    await guest('#sc-bookings').getByText('Chờ xác nhận').waitFor();
    await click('#sc-refresh');
    await el('#sc-bookings').getByRole('button',{name:'Xác nhận',exact:true}).click();
    await el('#sc-bookings').getByText('Đã xác nhận').waitFor();
    await guest('#sc-refresh').click();
    await guest('#sc-bookings').getByText('Đã xác nhận').waitFor();
    for (const width of [320,390]) {
      await visitor.setViewportSize({width,height:844});
      assert.ok(await guest('#view-scheduling').evaluate(d=>d.scrollWidth<=d.clientWidth+1),'F04 overflow '+width);
    }
    await screenshot('scheduling');
    await click('#header-profile-btn');
    await click('#account-menu [data-arg="profile"]');
    await visitor.close();
    console.log('PASS F04 profile, availability, invitation, acceptance and mobile');
    console.log('PASS PR11 opt-in, two member sessions, masked image, 320/390px and withdrawal');
    await page.setViewportSize({width:390,height:844});
    console.log('PASS signed proof, suspend, resume, owner verification and mobile');
    console.log('PASS private redaction, pixel check, mobile, submit, admin comparison and approval');
    await click('#overview-tab');
    console.log('PASS F11 upload preview, drag/drop, private list, download, admin, logout and mobile');
    assert.equal(await el('#view-admin').isVisible(), false);
    await click('[data-click="toggleMobileMenu"]');
    assert.equal(await el('#mobile-admin-btn').isVisible(), false);
    await page.setViewportSize({width:1440,height:920});
    assert.deepEqual(errors,[]);
    await require("./jobs-check.cjs")(browser,origin,runtime);
    await require("./contract-check.cjs")(browser,origin);
    await require("./matching-check.cjs")(browser,origin,runtime);
    await require("./disputes-check.cjs")(browser,origin,runtime);
    await require("./reward-check.cjs")(browser,origin,runtime);
    await require("./ratings-check.cjs")(browser,origin,runtime);
    await require("./assistant-check.cjs")(browser,origin,runtime);
    await require("./notifications-check.cjs")(browser,origin,runtime);
    await require("./notifications-regression.cjs")(browser,origin);
    await require("./member-check.cjs")(browser,origin,runtime);
    await require("./profile-check.cjs")(browser,origin,runtime);
    console.log('PASS team UI desktop + mobile, real registration, login, profile, skills, preferences, guest, forgot, previews, admin and user menus');
  } finally {
    await browser.close();
  }
}
test().catch(e=>{console.error(e);process.exitCode=1});
