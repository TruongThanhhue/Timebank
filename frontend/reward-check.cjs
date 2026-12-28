// F05 trên giao diện thật: quản trị viên thêm quà, thành viên đổi, quản trị viên trao hoặc hủy phiếu.
// f05@example.test đã kiếm 48 TimeCoin (tests/roles.sql). Database này còn quà của các bài thử Java, nên chỉ xét quà do bài này tạo.
const assert = require('node:assert/strict');
const path = require('node:path');
const {setTime} = require('./helper.cjs');
const {randomUUID} = require('node:crypto');

module.exports = async (browser, origin, runtime) => {
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages = [], failures = [], run = randomUUID().slice(0,4);
  const shot = (p,name) => p.screenshot({path:path.join(runtime,'f05-'+name+'.png'),fullPage:true});
  async function login(email) {
    const p = await browser.newPage({viewport:{width:1440,height:1024},locale:'vi-VN',reducedMotion:'reduce',timezoneId:'Asia/Ho_Chi_Minh'});
    pages.push(p);
    p.on('pageerror',error => failures.push(error.message));
    p.on('response',r => { if (r.status() >= 400 && r.url().startsWith(origin+'/')) failures.push(r.status()+' '+new URL(r.url()).pathname); });
    p.setDefaultTimeout(8000);
    await p.route('**/*',route => route.request().url().startsWith(origin+'/') ? route.continue() : route.abort());
    await p.goto(origin+'/');
    await p.fill('#login-email',email);
    await p.fill('#login-password','TrangThai123');
    await p.click('#form-login [type=submit]');
    await p.waitForSelector('#view-profile');
    return p;
  }
  // Hộp thoại confirm hoặc prompt kế tiếp: trả lời rồi bấm nút.
  const answer = (p, button, text) => { p.once('dialog',d => d.accept(text)); return button.click(); };
  const says = (p,id,text) => p.locator(id).filter({hasText:text}).waitFor();
  const card = (p,name) => p.locator('#gift-list > div').filter({hasText:name});
  const row = (p,list,name) => p.locator(list+' .doc-row').filter({hasText:name});
  const act = (r,name) => r.getByRole('button',{name,exact:true});
  try {
    const admin = await login('admin1@example.test'), me = await login('f05@example.test');
    const mug = 'Cốc TimeBank '+run+' <img src=x>', pen = 'Bút ký '+run;
    await admin.click('#header-admin-btn');
    async function add(name, cost, stock) {
      const f = field => admin.locator('#gift-form [name='+field+']');
      await f('name').fill(name);
      await f('cost').fill(String(cost));
      await f('stock').fill(String(stock));
      await f('description').fill('Nhận tại văn phòng đoàn khoa, tầng 2.');
      await setTime(f('expiresAt'),'2030-01-31T17:00');
      await admin.click('#gift-form [type=submit]');
      await row(admin,'#gift-admin-list',name).waitFor();
    }
    await add(mug,30,1);
    await add(pen,20,1);
    assert.equal(await admin.locator('#gift-form [name=perMember]').inputValue(),'1'); // biểu mẫu về mặc định
    assert.equal(await admin.locator('#gift-admin-list img').count(),0);

    // Thành viên thấy số TimeCoin kiếm được, đổi một món thì món kia thành quá giá.
    await me.click('[data-nav="events"]');
    await says(me,'#gift-coins','48 TimeCoin');
    assert.equal(await me.locator('#events-sample').isVisible(),false);
    assert.equal(await me.locator('#preview-note').isVisible(),false);
    await card(me,mug).waitFor();
    assert.equal(await card(me,mug).locator('img').count(),0);
    assert.match(await card(me,mug).innerText(),/Còn 1 phần[\s\S]*0\/1 lần[\s\S]*31\/1\/30/);
    await shot(me,'gifts');
    await answer(me,act(card(me,mug),'Đổi 30 TimeCoin'));
    await says(me,'#gift-status','Đã đổi');
    assert.equal(await me.locator('#gift-coins').textContent(),'18 TimeCoin');
    assert.equal(await card(me,mug).count(),0); // món cuối cùng đã hết
    assert.ok(await act(card(me,pen),'Giá 20, còn thiếu 2').isDisabled());
    const code = await row(me,'#gift-vouchers',mug).locator('code').textContent();
    assert.match(code,/^[0-9A-F]{5}-[0-9A-F]{5}$/);
    for (const width of [320,390]) {
      await me.setViewportSize({width,height:844});
      assert.ok(await me.evaluate(() => document.documentElement.scrollWidth <= innerWidth+1),'F05 overflow '+width);
      await admin.setViewportSize({width,height:844});
      assert.ok(await admin.locator('#view-admin').evaluate(d => d.scrollWidth <= d.clientWidth+1),'F05 admin overflow '+width);
    }
    await shot(me,'gifts-mobile');
    await admin.setViewportSize({width:1440,height:1024});
    await me.setViewportSize({width:1440,height:1024});

    // Hủy phiếu: thành viên nhận lại TimeCoin và thấy lý do, quà trở lại kho.
    await admin.fill('#gift-find [name=code]',code.toLowerCase());
    await admin.click('#gift-find [type=submit]');
    await admin.waitForFunction(() => document.querySelectorAll('#gift-admin-vouchers .doc-row').length === 1);
    assert.match(await row(admin,'#gift-admin-vouchers',mug).innerText(),/Phạm Gia Hân/);
    await shot(admin,'admin');
    await answer(admin,act(row(admin,'#gift-admin-vouchers',mug),'Hủy phiếu'),'Cốc bị vỡ khi vận chuyển');
    await says(admin,'#gift-admin-status','hoàn 30 TimeCoin');
    await me.click('[data-nav="wallet"]');
    await me.click('[data-nav="events"]');
    await says(me,'#gift-coins','48 TimeCoin');
    assert.match(await row(me,'#gift-vouchers',mug).innerText(),/Đã hủy[\s\S]*Cốc bị vỡ khi vận chuyển/);

    // Trao quà: phiếu hết nút bấm, thành viên thấy đã nhận.
    await answer(me,act(card(me,pen),'Đổi 20 TimeCoin'));
    await says(me,'#gift-status','Đã đổi');
    await admin.fill('#gift-find [name=code]','');
    await admin.click('#gift-find [type=submit]');
    await answer(admin,act(row(admin,'#gift-admin-vouchers',pen),'Đã trao quà'));
    await says(admin,'#gift-admin-status','trao quà cho Phạm Gia Hân');
    assert.equal(await row(admin,'#gift-admin-vouchers',pen).count(),0);
    await me.click('[data-nav="events"]');
    await row(me,'#gift-vouchers',pen).filter({hasText:'Đã nhận quà'}).waitFor();

    // Thêm hàng, ẩn quà.
    await answer(admin,act(row(admin,'#gift-admin-list',pen),'Thêm hàng'),'4');
    await row(admin,'#gift-admin-list',pen).filter({hasText:'còn 4'}).waitFor();
    await act(row(admin,'#gift-admin-list',mug),'Ẩn').click();
    await act(row(admin,'#gift-admin-list',mug),'Hiện lại').waitFor();
    await me.click('[data-nav="events"]');
    await act(card(me,pen),'Bạn đã đổi đủ số lần').waitFor();
    assert.equal(await card(me,mug).count(),0);

    // Đăng xuất thì khách xem lại bản mẫu, không còn quà và phiếu của tài khoản vừa rồi.
    await me.click('#header-profile-btn');
    await me.click('#account-menu [data-click=handleLogout]');
    await me.click('[data-click="browseAsGuest"]');
    await me.click('[data-nav="events"]');
    await me.waitForSelector('#vouchers-grid > div');
    assert.equal(await me.locator('#gift-panel').isVisible(),false);
    assert.equal(await me.locator('#gift-vouchers').textContent(),'');
    assert.deepEqual(failures,[]);
    console.log('PASS F05: add, redeem, code lookup, cancel with refund, hand over, restock, hide, reset, 320/390/1440px');
  } catch (err) {
    for (const [i,p] of pages.entries()) await shot(p,'error-'+i);
    console.error(failures);
    throw err;
  } finally { for (const p of pages) await p.close(); }
};
