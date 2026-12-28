// V49 trên giao diện thật: đăng nhập là trang đầu, số liệu thật, GPS, thương lượng từ trang chủ, giờ 24, cài đặt, xử phạt.
const assert = require('node:assert/strict');
const path = require('node:path');
const {randomUUID} = require('node:crypto');
const {poster,setTime,logout} = require('./helper.cjs');

module.exports = async (browser, origin, runtime) => {
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages = [], failures = [], run = randomUUID().slice(0,4), password = 'TrangThai123';
  const here = {latitude:21.0372,longitude:105.7825,accuracy:35};
  const shot = (p,name) => p.screenshot({path:path.join(runtime,'v49-'+name+'.png')});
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
    const user = {email:name+'-'+randomUUID()+'@example.test',password};
    await call('auth/register',user);
    return signIn(user);
  }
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
      assert.ok(await p.locator(view).evaluate(d => d.scrollWidth <= d.clientWidth+1 && document.documentElement.scrollWidth <= innerWidth),'V49 tràn '+view+' '+width);
    }
    await p.setViewportSize({width:1440,height:1000});
  }
  try {
    // Mục 12, 4, 13: người mới bắt đầu từ 0, chưa có coin thì bị cảnh báo khi đăng tin, đăng xuất nằm trong menu tên.
    const fresh = await member('moi'), a = await open(fresh);
    await a.click('[data-nav="home"]');
    await says(a,'#home-kpi-stars','Chưa có');
    assert.equal(await a.textContent('#home-kpi-hours'),'0');
    assert.ok(await a.isVisible('#home-gift'));
    await phones(a,'#view-home');
    await a.click('[data-nav="post"]');
    await a.click('#jb-create');
    await a.fill('#jb-post [name=price]','10');
    await says(a,'#jb-budget','0 TimeCoin');
    assert.ok(await a.isDisabled('#jb-save'));
    await a.click('#jb-dismiss');
    assert.equal(await a.locator('#view-profile [data-click=handleLogout]').count(),0);
    await a.click('#header-profile-btn');
    assert.deepEqual((await a.locator('#account-menu button').allInnerTexts()).map(t => t.trim()),['Xem hồ sơ','Đăng xuất']);
    await a.keyboard.press('Escape');
    assert.ok(await a.isHidden('#account-menu'));

    // Mục 1, 4: đăng việc trực tiếp ở vị trí thật, thù lao vượt số dư thì không đăng được.
    const boss = await signIn(poster()), b = await open(boss), title = 'Lắp kệ sách '+run+' <b>gấp</b>';
    await b.click('[data-nav="post"]');
    await b.click('#jb-create');
    await b.fill('#jb-post [name=title]',title);
    await b.fill('#jb-post [name=description]','Kệ gỗ năm tầng, có sẵn dụng cụ.');
    await b.selectOption('#jb-post [name=skillCode]','java');
    await b.selectOption('#jb-post [name=workMode]','OFFLINE');
    await b.click('#jb-here');
    await says(b,'#jb-place-text','sai số 35 m');
    await b.fill('#jb-post [name=price]','51');
    assert.ok(await b.isDisabled('#jb-save'));
    await shot(b,'dang-tin');
    await b.fill('#jb-post [name=price]','50');
    await b.click('#jb-save');
    await b.locator('#jb-results').getByText(title,{exact:true}).waitFor();

    // Mục 1, 2: người làm thấy khoảng cách từ chỗ mình, bấm Thương lượng ở trang chủ thì vào thẳng Tin nhắn.
    const worker = await member('lam'), w = await open(worker,{latitude:21.0472,longitude:105.7825,accuracy:20});
    await w.click('[data-nav="nearby"]');
    const near = w.locator('#nearby-jobs-list article').filter({hasText:title});
    await near.waitFor();
    assert.match(await near.innerText(),/1[,.]1 km/);
    await phones(w,'#view-nearby');
    await w.click('[data-nav="home"]');
    await w.fill('#home-search-input',title);
    await w.keyboard.press('Enter');
    await press(w.locator('#home-jobs-grid article').filter({hasText:title}),'Thương lượng');
    await w.waitForSelector('#view-negotiation');
    await w.fill('#ng-chat [name=text]','Mình lắp được chiều thứ Bảy.');
    await w.click('#ng-chat [type=submit]');
    await w.waitForSelector('#ng-offer');
    await w.locator('#ng-messages').getByText('Mình lắp được chiều thứ Bảy.').waitFor();
    const denied = await open(await member('chan'),null);
    await denied.click('[data-nav="nearby"]');
    await says(denied,'#nearby-place','chặn');
    await denied.locator('#nearby-map').click({position:{x:200,y:200}});
    await says(denied,'#nearby-place','bản đồ');

    // Mục 5: 11:44 tới 12:44 là 60 phút, chọn 00:44 thì báo ngay. Chốt đề xuất thì cả hai tự bận.
    const day = await b.evaluate(() => new Date(Date.now()+3*864e5).toLocaleDateString('sv'));
    await b.click('[data-nav="scheduling"]');
    await b.locator('#sc-days button').first().waitFor();
    await b.selectOption('#sc-free-busy','true');
    await setTime(b.locator('#sc-free-from'),day+'T11:44');
    await setTime(b.locator('#sc-free-to'),day+'T00:44');
    await says(b,'#sc-free-check','Giờ kết thúc phải sau giờ bắt đầu');
    assert.ok(await b.isDisabled('#sc-free-add'));
    await setTime(b.locator('#sc-free-to'),day+'T12:44');
    await says(b,'#sc-free-check','60 phút');
    await b.fill('#sc-free-minutes','90');
    assert.equal(await b.inputValue('#sc-free-to'),day+'T13:14');
    await b.fill('#sc-free-minutes','60');
    await b.click('#sc-free-add');
    await says(b,'#sc-availability-list','11:44 – 12:44');
    const room = (await (await fetch(origin+'/api/v1/negotiations',{headers:{Authorization:'Bearer '+worker.jwt}})).json())[0].id;
    await call('negotiations/'+room+'/offers',{hours:2,price:50,startsAt:day+'T07:00:00Z'},worker);
    await b.click('[data-nav="chat"]');
    await b.locator('#ng-rooms button').first().click();
    await press(b.locator('#ng-messages'),'Chấp nhận');
    await b.locator('#ng-messages').getByText('Hai bên đã chốt').first().waitFor();
    for (const p of [b,w]) {
      await p.click('[data-nav="scheduling"]');
      await p.locator('#sc-availability-list .sc-row').filter({hasText:'Bận (tự động)'}).getByText('14:00 – 16:00').waitFor();
    }
    await shot(w,'lich-tu-dong');

    // Mục 3: nút cài đặt có đổi email, đổi mật khẩu, giao diện. Đổi mật khẩu xong phải đăng nhập lại.
    await w.click('#header-settings-btn');
    await phones(w,'#view-settings');
    await w.fill('#email-form [name=email]','moi-'+run+'-'+worker.email);
    await w.fill('#email-form [name=password]',password);
    await w.click('#email-form button');
    await says(w,'#email-wait','moi-'+run);
    await w.selectOption('#display-form [name=theme]','dark');
    await shot(w,'cai-dat');
    await w.fill('#password-form [name=old]',password);
    await w.fill('#password-form [name=fresh]','MatKhauMoi1');
    await w.fill('#password-form [name=again]','MatKhauMoi1');
    await w.click('#password-form button');
    await w.waitForSelector('#form-login');
    await enter(w,{...worker,password:'MatKhauMoi1'});
    await w.click('#header-settings-btn');
    assert.equal(await w.inputValue('#display-form [name=theme]'),'dark');

    // Mục 8, 9, 10: phạt khi duyệt đơn tố cáo, xử lý cảnh báo gian lận, xem ai đang trực tuyến rồi mở khóa.
    const again = await signIn({...worker,password:'MatKhauMoi1'});
    await call('disputes',{targetId:boss.id,category:'HARASSMENT',reason:'Xúc phạm khi trao đổi '+run},again);
    const twin = {email:boss.email.replace('@','+hai'+run+'@'),password};
    await call('auth/register',twin);
    const s = await open({email:'admin1@example.test',password}), box = s.locator('#view-disputes');
    await s.click('#header-admin-btn');
    await press(s,'Xem tố cáo');
    await press(box.locator('article').first(),'Xem hồ sơ');
    await box.getByText('Xúc phạm khi trao đổi '+run).waitFor();
    await press(box,'Tiếp nhận đơn');
    await box.locator('[aria-label="Hướng xử lý"]').selectOption('RESOLVE');
    await box.locator('.ds-fine input[type=number]').fill('20');
    await box.locator('.ds-fine select').selectOption('1');
    await box.locator('textarea').fill('Tin nhắn có lời lẽ xúc phạm, đã đối chiếu.');
    await shot(s,'phat');
    s.once('dialog',d => { assert.match(d.message(),/20 TimeCoin/); d.accept(); });
    await press(box,'Xác nhận xử lý');
    await box.getByText('Hồ sơ đã kết thúc.').waitFor();
    await b.click('[data-nav="wallet"]');
    await says(b,'#wallet-balance-val','30');

    await s.click('#header-admin-btn');
    await s.click('#risk-open');
    const alert = s.locator('#risk-list > li').filter({hasText:boss.email});
    await alert.waitFor();
    await alert.getByRole('button',{name:'Xử lý Thành viên'}).click();
    await s.locator('.risk-punish [type=checkbox]').check();
    await s.locator('.risk-punish textarea').fill('Lập hai tài khoản chung một hộp thư '+run);
    s.once('dialog',d => d.accept());
    await s.click('.risk-punish [type=submit]');
    await s.click('#risk-handled');
    await s.locator('#risk-list > li').filter({hasText:run}).waitFor();
    await shot(s,'da-xu-ly');
    const refused = await fetch(origin+'/api/v1/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(twin)});
    assert.equal((await refused.json()).code,'ACCOUNT_LOCKED');
    await s.click('#header-admin-btn');
    const row = mail => s.locator('#admin-accounts tr').filter({hasText:mail});
    await row(worker.email).getByText('Trực tuyến',{exact:true}).waitFor();
    await press(row(twin.email),'Mở khóa');
    await row(twin.email).getByRole('button',{name:'Mở khóa'}).waitFor({state:'detached'});
    await logout(w);
    await s.waitForTimeout(400);
    await s.click('#header-admin-btn');
    await row(worker.email).getByText('Ngoại tuyến').waitFor();
    assert.deepEqual(failures,[]);
    console.log('PASS V49: login first, real numbers, budget, GPS, negotiate from home, 24h clock, busy both sides, settings, fine, risk, presence, 320/390/1440px');
  } catch (error) {
    for (const [i,p] of pages.entries()) await shot(p,'error-'+i);
    console.error(failures);
    throw error;
  } finally { for (const p of pages) await p.close(); }
};
