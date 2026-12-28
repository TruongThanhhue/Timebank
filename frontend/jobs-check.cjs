// Real F12 UI, separate signed-in browser contexts, and the disposable DB from tools/identity.ps1.
const assert = require('node:assert/strict');
const path = require('node:path');
const {randomUUID} = require('node:crypto');
const {poster,logout} = require('./helper.cjs');

module.exports = async (browser, origin, runtime) => {
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages = [], failures = [];
  const shot = (page,name) => page.screenshot({path:path.join(runtime,'f12-'+name+'.png')});
  const click = (p,text) => p.getByRole('button',{name:text,exact:true}).click();
  async function account(name,user) {
    const p=await browser.newPage({viewport:{width:1440,height:1024},locale:'vi-VN',reducedMotion:'reduce',timezoneId:'Asia/Ho_Chi_Minh'});
    pages.push(p);
    p.on('pageerror',error=>failures.push(error.message));
    p.on('response',r=>{ if(r.status()>=400 && r.url().startsWith(origin+'/')) failures.push(r.status()+' '+new URL(r.url()).pathname); });
    p.setDefaultTimeout(8000);
    await p.route('**/*',route=>route.request().url().startsWith(origin+'/')?route.continue():route.abort());
    await p.goto(origin+'/');
    if (user) {
      await p.fill('#login-email',user.email);
      await p.fill('#login-password',user.password);
      await p.click('#form-login [type=submit]');
    } else {
      const password='TimeBank'+Date.now();
      await p.click('#auth-tab-register');
      await p.fill('#reg-email','jobs-'+randomUUID()+'@example.test');
      await p.fill('#reg-name',name);
      await p.fill('#reg-pass',password);
      await p.fill('#reg-pass2',password);
      await p.click('#form-register [type=submit]');
    }
    await p.waitForSelector('#view-profile');
    await p.click('[data-nav="post"]');
    await p.waitForSelector('#jb-quota strong');
    await p.locator('#toast-container>div').first().waitFor({state:'hidden'});
    return p;
  }
  async function publish(p,title,skill,desc,price,capacity) {
    await p.click('#jb-create');
    await p.fill('#jb-post [name=title]',title);
    await p.fill('#jb-post [name=description]',desc);
    await p.selectOption('#jb-post [name=skillCode]',skill);
    await p.fill('#jb-post [name=price]',String(price));
    await p.fill('#jb-post [name=maxApplicants]',String(capacity));
    if (skill==='java') await shot(p,'post');
    await p.click('#jb-save');
    await p.locator('#jb-results').getByText(title,{exact:true}).first().waitFor();
  }
  const title = 'Ôn lập trình Java OOP';
  const card = p=>p.locator('#jb-results article').filter({hasText:title}).first();
  async function send(p) {
    await click(card(p),'Ứng tuyển');
    await p.fill('#jb-apply textarea',pages.length===2
      ? 'Mình rảnh vào tối thứ Sáu và có thể cùng bạn ôn lại lý thuyết Java.'
      : 'Mình có thể hướng dẫn kế thừa, đa hình và cùng bạn làm ví dụ trên NetBeans.');
    await click(p,'Gửi đơn');
    await p.locator('#jb-results').getByText('Chờ xét',{exact:true}).waitFor();
    assert.match(await p.textContent('#jb-quota'),/4\/5/);
  }
  try {
    const a=await account(null,poster());
    await publish(a,'Góp ý CV thực tập','cv','Mình muốn rà lại phần dự án và cách mô tả kinh nghiệm trước khi ứng tuyển.',20,3);
    await publish(a,'Luyện nói tiếng Anh theo cặp','english','Cùng luyện phỏng vấn trong 45 phút và góp ý cách phát âm.',45,2);
    await publish(a,'Hướng dẫn làm báo cáo Excel','excel','Cần hỗ trợ tổng hợp số liệu bằng PivotTable và biểu đồ cho bài tập nhóm.',40,4);
    await publish(a,title,'java','Mình cần ôn lại kế thừa và đa hình, cùng thực hành một bài quản lý sinh viên trên NetBeans.',30,1);
    const b=await account('Nguyễn Thảo My');
    await card(b).waitFor();
    await b.evaluate(()=>document.fonts.ready);
    await shot(b,'board');
    for (const width of [390,320]) {
      await b.setViewportSize({width,height:844});
      assert.ok(await b.locator('#view-jobs').evaluate(d=>d.scrollWidth<=d.clientWidth+1),'F12 overflow '+width);
      await b.click('#jb-create');
      assert.ok(await b.locator('#jb-dialog').evaluate(d=>d.scrollWidth<=d.clientWidth+1),'F12 dialog overflow '+width);
      await b.click('#jb-dismiss');
      if (width===390) await shot(b,'mobile');
    }
    await b.setViewportSize({width:1440,height:1024});
    await send(b);
    await shot(b,'sent');
    await a.click('#jb-refresh');
    await card(a).getByText('Hết suất',{exact:true}).waitFor();
    await click(b,'Rút đơn');
    await b.click('#jb-proceed');
    await b.locator('#jb-results').getByText('Đã rút',{exact:true}).waitFor();
    assert.match(await b.textContent('#jb-quota'),/4\/5/);
    await b.click('[data-tab="board"]');
    await card(b).getByText('Đã rút',{exact:true}).waitFor();
    assert.equal(await card(b).getByRole('button',{name:'Ứng tuyển',exact:true}).count(),0);
    const c=await account('Trần Minh Khoa');
    await card(c).waitFor();
    await send(c);
    await a.click('#jb-refresh');
    await click(card(a),'Ứng viên (2)');
    await a.locator('#jb-results').getByText('Chờ xét',{exact:true}).waitFor();
    await shot(a,'review');
    await click(a,'Chấp nhận');
    await a.click('#jb-proceed');
    await a.locator('#jb-results').getByText('Được chọn',{exact:true}).waitFor();
    await c.click('#jb-refresh');
    await c.locator('#jb-results').getByText('Được chọn',{exact:true}).waitFor();
    await a.click('[data-tab="posts"]');
    await card(a).getByText('Đã chọn người',{exact:true}).waitFor();

    // Chưa ký quỹ thì cả hai bên còn đổi ý được, tin nhận đơn trở lại.
    await click(card(a),'Ứng viên (2)');
    await click(a,'Bỏ chọn');
    await a.click('#jb-proceed');
    await a.locator('#jb-results').getByText('Đã từ chối',{exact:true}).waitFor();
    await c.click('#jb-refresh');
    await c.locator('#jb-results').getByText('Đã từ chối',{exact:true}).waitFor();
    assert.equal(await c.getByRole('button',{name:'Rút đơn',exact:true}).count(),0);
    const d=await account('Lê Quang Huy');
    await card(d).waitFor();
    await send(d);
    await a.click('#jb-refresh');
    await click(a,'Chấp nhận');
    await a.click('#jb-proceed');
    await a.locator('#jb-results').getByText('Được chọn',{exact:true}).waitFor();
    await d.click('#jb-refresh');
    await d.locator('#jb-results').getByText('Được chọn',{exact:true}).waitFor();
    await click(d,'Rút đơn');
    await d.click('#jb-proceed');
    await d.locator('#jb-results').getByText('Đã rút',{exact:true}).waitFor();
    await a.click('[data-tab="posts"]');
    await card(a).getByText('Đang nhận đơn',{exact:true}).waitFor();
    await logout(a);
    assert.equal(await a.locator('#jb-results').textContent(),'');
    assert.deepEqual(failures,[]);
    console.log('PASS F12: 4 accounts, full, withdrawal, no repeat, acceptance, undo by both sides, reset, 320/390/1440px');
  } catch (err) {
    for (const [i,p] of pages.entries()) {
      console.error('page',i, (await p.locator('body').innerText()).slice(0,550));
      await shot(p,'error-'+i);
    }
    console.error(failures);
    throw err;
  } finally { for (const p of pages) await p.close(); }
};
