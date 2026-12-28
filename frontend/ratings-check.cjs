// F07 trên giao diện thật: hai bên của một hợp đồng vừa xong (tests/roles.sql) đánh giá nhau, quản trị viên ẩn một nhận xét.
const assert = require('node:assert/strict');
const path = require('node:path');

module.exports = async (browser, origin, runtime) => {
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages = [], failures = [];
  const shot = (p,name) => p.screenshot({path:path.join(runtime,'f07-'+name+'.png'),fullPage:true});
  async function login(email, link = '') { // link: mở từ liên kết hồ sơ thì đăng nhập xong thấy ngay hồ sơ đó
    const p = await browser.newPage({viewport:{width:1440,height:1000},locale:'vi-VN',reducedMotion:'reduce',timezoneId:'Asia/Ho_Chi_Minh'});
    pages.push(p);
    p.on('pageerror',error => failures.push(error.message));
    p.on('response',r => { if (r.status() >= 400 && r.url().startsWith(origin+'/')) failures.push(r.status()+' '+new URL(r.url()).pathname); });
    p.setDefaultTimeout(8000);
    await p.route('**/*',route => route.request().url().startsWith(origin+'/') ? route.continue() : route.abort());
    await p.goto(origin+'/'+link);
    await p.fill('#login-email',email);
    await p.fill('#login-password','TrangThai123');
    await p.click('#form-login [type=submit]');
    await p.waitForSelector('#view-profile',{state:'attached'});
    return p;
  }
  const press = (host,name) => host.getByRole('button',{name,exact:true}).first().click();
  const fits = async (host,name) => assert.ok(await host.evaluate(d => d.scrollWidth <= d.clientWidth+1),'F07 overflow '+name);
  async function phones(p, host, name) {
    for (const width of [320,390]) {
      await p.setViewportSize({width,height:844});
      await fits(host,name+' '+width);
    }
    await shot(p,name+'-mobile');
    await p.setViewportSize({width:1440,height:1000});
  }
  try {
    const boss = await login('f07-thue@example.test'), a = boss.locator('#profile-rating');
    const worker = await login('f07-lam@example.test'), b = worker.locator('#profile-rating');

    // Từ trang Kí quỹ bấm một nút là tới đúng biểu mẫu. Chọn sao bằng bàn phím được.
    await boss.click('[data-nav="wallet"]');
    await press(boss.locator('#escrow-list article').filter({hasText:'Lê Thu Hà'}),'Đánh giá đối tác');
    await a.locator('form textarea').waitFor();
    await a.getByRole('radio',{name:'4 ★ Tốt'}).focus();
    await boss.keyboard.press('ArrowUp');
    assert.ok(await a.getByRole('radio',{name:'5 ★ Rất hài lòng'}).isChecked());
    await a.getByRole('checkbox',{name:'Đúng giờ'}).check();
    await a.locator('textarea').fill('Code gọn, <img src=x onerror=alert(1)> trao đổi rõ.');
    await phones(boss,a,'form');
    await shot(boss,'form');
    await press(a,'Gửi đánh giá');
    await a.getByText('Đã gửi đánh giá cho Lê Thu Hà.').waitFor();
    await a.getByText('Đối tác chưa thấy.').waitFor();
    await a.getByText('Không có hợp đồng nào chờ bạn đánh giá.').waitFor();

    // Người làm biết là đã có đánh giá nhưng chưa thấy nội dung. Gửi xong thì cả hai cùng hiện.
    await worker.click('#header-profile-btn');
    await worker.click('#account-menu [data-arg=profile]');
    await worker.click('#rating-tab');
    await b.getByText('Đối tác đã đánh giá bạn.').waitFor();
    assert.equal(await b.getByText('Code gọn').count(),0);
    await b.getByText('Chưa có điểm uy tín.').waitFor();
    await press(b,'Đánh giá');
    await b.getByRole('radio',{name:'4 ★ Tốt'}).check();
    await b.locator('textarea').fill('Yêu cầu rõ ràng, trả lời nhanh.');
    await press(b,'Gửi đánh giá');
    await b.getByText('Khi là người làm: 5,0 ★ (1 người đánh giá)').waitFor();
    await b.getByText('Code gọn, <img src=x onerror=alert(1)> trao đổi rõ.').waitFor();
    assert.equal(await b.locator('img').count(),0);
    await phones(worker,b,'panel');
    await shot(worker,'panel');

    // Hồ sơ: ai cũng thấy điểm và nhận xét, không thấy tên người viết. Quản trị viên ẩn được chữ, số sao còn nguyên.
    const admin = await login('admin1@example.test','#member=aaaaaaaa-0000-4000-8000-000000000007'), c = admin.locator('#member-sheet');
    await c.getByText('Khi là người làm: 5,0 ★ (1 người đánh giá)').waitFor();
    assert.equal(await c.getByText('Trần Hải Đăng').count(),0);
    await phones(admin,c,'profile');
    await shot(admin,'profile');
    admin.once('dialog',d => d.accept());
    await press(c,'Ẩn nhận xét');
    await c.getByText('Nhận xét đã bị quản trị viên ẩn.').waitFor();
    await c.getByText('Khi là người làm: 5,0 ★ (1 người đánh giá)').waitFor();
    await press(c,'Hiện lại nhận xét');
    await c.getByText('Code gọn').waitFor();
    await admin.click('#member-close');
    assert.equal(await admin.locator('#member-rating').textContent(),'');

    // Đăng xuất thì không còn gì của tài khoản vừa rồi.
    await worker.click('#header-profile-btn');
    await worker.click('#account-menu [data-click=handleLogout]');
    assert.equal(await b.textContent(),'');
    assert.deepEqual(failures,[]);
    console.log('PASS F07: rate from escrow, blind until both, scores, profile, hide and show, reset, 320/390/1440px');
  } catch (err) {
    for (const [i,p] of pages.entries()) await shot(p,'error-'+i);
    console.error(failures);
    throw err;
  } finally { for (const p of pages) await p.close(); }
};
