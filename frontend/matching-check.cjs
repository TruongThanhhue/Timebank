// F02 trên giao diện thật: hai tài khoản ở hai phiên riêng, database tạm của tools/identity.ps1.
// Database này còn tin và người của các bài thử Java, nên chỉ xét tin và người do bài này tạo.
const assert = require('node:assert/strict');
const path = require('node:path');
const {randomUUID} = require('node:crypto');
const {poster,logout} = require('./helper.cjs');

module.exports = async (browser, origin, runtime) => {
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages = [], failures = [];
  const shot = (page,name) => page.screenshot({path:path.join(runtime,'f02-'+name+'.png')});
  const click = (p,text) => p.getByRole('button',{name:text,exact:true}).click();
  async function account(name, skill, level, user) {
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
      await p.fill('#reg-email','match-'+randomUUID()+'@example.test');
      await p.fill('#reg-name',name);
      await p.fill('#reg-pass',password);
      await p.fill('#reg-pass2',password);
      await p.click('#form-register [type=submit]');
    }
    await p.waitForSelector('#view-profile');
    if (skill) {
      await p.selectOption('#new-skill-input',skill);
      await p.selectOption('#level',String(level));
      await p.click('#save-skill');
      await p.locator('#prof-skills-list').getByText(level+'/5').first().waitFor();
    }
    await p.click('[data-nav="post"]');
    await p.waitForSelector('#jb-quota strong');
    await p.locator('#toast-container>div').first().waitFor({state:'hidden'});
    return p;
  }
  // Tên và tiêu đề khác nhau mỗi lần chạy. Tiêu đề chứa thẻ HTML để chắc rằng nó chỉ hiện ra như chữ.
  const run = randomUUID().slice(0,4), worker = 'Đỗ Khánh Linh '+run, title = 'Dạy guitar đệm hát '+run+' <img src=x>';
  const panel = p => p.locator('#mt-panel'), card = p => panel(p).locator('.jb-card').filter({hasText:title});
  const person = p => panel(p).locator('.jb-card').filter({hasText:worker});
  const loaded = p => p.waitForFunction(() => {
    const status=document.querySelector('#mt-panel .mt-status');
    return status && status.textContent!=='Đang tải…';
  });
  const search = async (p,text) => { await p.fill('#mt-panel [name=keyword]',text); await click(p,'Tìm'); await loaded(p); };
  try {
    const a=await account(null,null,0,poster()), b=await account(worker,'guitar',4);
    await a.click('#jb-create');
    await a.fill('#jb-post [name=title]',title);
    await a.fill('#jb-post [name=description]','Mình muốn học bốn hợp âm cơ bản để đệm hát ở buổi liên hoan lớp.');
    await a.selectOption('#jb-post [name=skillCode]','guitar');
    await a.fill('#jb-post [name=price]','35');
    await a.click('#jb-save');
    await a.locator('#jb-results').getByText(title,{exact:true}).waitFor();

    // Chủ tin chưa thấy ai, vì người làm chưa bật gợi ý.
    await click(a,'Gợi ý người');
    await loaded(a);
    assert.equal(await person(a).count(),0);

    // Người làm: thấy việc, lý do và điểm, tìm được cả khi gõ sai.
    await b.click('[data-tab="match"]');
    await card(b).waitFor();
    assert.match(await card(b).innerText(),/Hợp \d+\/100[\s\S]*Tự khai 4\/5[\s\S]*Chưa thấy giờ rảnh chung/);
    assert.equal(await card(b).locator('img').count(),0);
    await search(b,'nấu ăn');
    await panel(b).getByText('Không có tin nào khớp').waitFor();
    await search(b,'dem hat gutar');
    await card(b).waitFor();
    const consent=b.locator('.mt-open input');
    assert.equal(await consent.isChecked(),false);
    const saved=b.waitForResponse(r=>r.url().endsWith('/matching/open-to-work') && r.request().method()==='PUT');
    await consent.check();
    assert.equal((await saved).status(),204);
    await b.evaluate(()=>document.fonts.ready);
    await shot(b,'jobs');

    // Chủ tin thấy và mời.
    await a.click('#jb-refresh');
    await person(a).waitFor();
    assert.doesNotMatch(await panel(a).innerText(),/@/);
    await click(person(a),'Mời');
    await panel(a).getByText('Đã mời '+worker).waitFor();
    assert.equal(await person(a).getByRole('button',{name:'Đã mời'}).isDisabled(),true);
    await shot(a,'workers');

    // Người làm thấy lời mời ở đầu danh sách, nộp đơn ngay từ đó.
    await b.click('#jb-refresh');
    await card(b).getByText('Được mời',{exact:true}).waitFor();
    assert.match(await panel(b).locator('.jb-card').first().innerText(),/Được mời/);
    for (const width of [390,320]) {
      await b.setViewportSize({width,height:844});
      assert.ok(await b.locator('#view-jobs').evaluate(d=>d.scrollWidth<=d.clientWidth+1),'F02 overflow '+width);
      if (width===390) await shot(b,'mobile');
    }
    await b.setViewportSize({width:1440,height:1024});
    await click(card(b),'Xem và ứng tuyển');
    await b.fill('#jb-apply textarea','Mình chơi guitar bốn năm, có thể dạy vào cuối tuần.');
    await click(b,'Gửi đơn');
    await b.locator('#jb-results').getByText('Chờ xét',{exact:true}).waitFor();
    assert.equal(await panel(b).isHidden(),true);
    await b.click('[data-tab="match"]');
    await loaded(b);
    assert.equal(await card(b).count(),0); // đã nộp thì không gợi ý nữa
    await a.click('#jb-refresh');
    await person(a).waitFor({state:'detached'});
    await loaded(a);
    assert.equal(await person(a).count(),0);
    await click(a,'Về tin của tôi');
    await a.getByRole('button',{name:'Ứng viên (1)'}).waitFor();

    await logout(b);
    assert.equal(await panel(b).textContent(),'');
    assert.deepEqual(failures,[]);
    console.log('PASS F02: match reasons, typo search, opt-in, invitation pinned, apply, reset, 320/390/1440px');
  } catch (err) {
    for (const [i,p] of pages.entries()) {
      console.error('page',i,(await p.locator('body').innerText()).slice(0,900));
      await shot(p,'error-'+i);
    }
    console.error(failures);
    throw err;
  } finally { for (const p of pages) await p.close(); }
};
