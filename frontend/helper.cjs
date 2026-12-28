// Dùng chung cho các kịch bản trình duyệt trong thư mục này.
const assert = require('node:assert/strict');
const {randomUUID} = require('node:crypto');
let poster = 0;

/** Người thuê đã có 50 coin (tests/roles.sql), mỗi lần gọi trả một người khác. Người mới đăng ký có 0 coin nên không đăng tin được. */
exports.poster = () => ({email:'thue'+(++poster)+'@example.test',password:'TrangThai123'});

/** Chọn ngày, giờ, phút như người dùng. value là 2030-01-31T17:00, input là ô gốc đang bị clock.js ẩn. */
exports.setTime = async (input, value) => {
  const box = input.locator('xpath=preceding-sibling::span[1]'), [day,time] = value.split('T'), [hour,minute] = time.split(':');
  await box.locator('input').fill(day);
  await box.locator('select').nth(0).selectOption(hour);
  await box.locator('select').nth(1).selectOption(minute);
};

exports.logout = async page => {
  await page.click('#header-profile-btn');
  await page.click('#account-menu [data-click=handleLogout]');
};

/** Gọi API, đăng ký và mở trang cho nhiều người dùng. here là vị trí GPS giả. */
exports.kit = (browser, origin, pages, failures, here) => {
  const press = (host,name) => host.getByRole('button',{name,exact:true}).first().click();
  const says = (p,id,text) => p.locator(id).filter({hasText:text}).waitFor();
  async function call(route, body, user) {
    const r = await fetch(origin+'/api/v1/'+route,{method:'POST',body:body&&JSON.stringify(body),headers:{
      ...(body && {'Content-Type':'application/json'}),...(user && {Authorization:'Bearer '+user.jwt})}});
    assert.ok(r.ok,route+' '+r.status);
    return r.status === 204 ? null : r.json();
  }
  const signIn = async user => { const s = await call('auth/login',{email:user.email,password:user.password}); return {...user,jwt:s.accessToken,id:s.memberId}; };
  async function member(name) {
    const user = {email:name+'-'+randomUUID()+'@example.test',password:'TrangThai123'};
    await call('auth/register',user);
    return signIn(user);
  }
  /** Mở một trình duyệt riêng cho mỗi người. Trang nào lỗi hoặc nhận mã 4xx, 5xx thì ghi vào failures. */
  async function open(user, geolocation = here) {
    const p = await browser.newPage({viewport:{width:1440,height:1000},locale:'en-US',reducedMotion:'reduce',timezoneId:'Asia/Ho_Chi_Minh',
      geolocation:geolocation||undefined,permissions:geolocation?['geolocation']:[]});
    pages.push(p);
    p.on('pageerror',error => failures.push(error.message));
    p.on('response',r => { if (r.status() >= 400 && r.url().startsWith(origin+'/')) failures.push(r.status()+' '+new URL(r.url()).pathname); });
    p.setDefaultTimeout(8000);
    await p.route('**/*',route => route.request().url().startsWith(origin+'/') ? route.continue() : route.abort());
    await p.goto(origin+'/');
    assert.ok(await p.isVisible('#form-login'),'mở trang là vào thẳng đăng nhập');
    if (user) await enter(p,user);
    return p;
  }
  async function enter(p, user) {
    await p.fill('#login-email',user.email);
    await p.fill('#login-password',user.password);
    await p.click('#form-login [type=submit]');
    await p.waitForSelector('#view-profile');
  }
  async function phones(p, view) {
    for (const width of [320,390]) {
      await p.setViewportSize({width,height:844});
      assert.ok(await p.locator(view).evaluate(d => d.scrollWidth <= d.clientWidth+1 && document.documentElement.scrollWidth <= innerWidth),'Tràn '+view+' '+width);
    }
    await p.setViewportSize({width:1440,height:1000});
  }
  return {press,says,call,signIn,member,open,enter,phones};
};
