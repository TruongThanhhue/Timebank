// F10 trên trình duyệt thật, không có khóa AI: khách xem bản mẫu, thành viên hỏi trợ lý thật.
const assert = require('node:assert/strict');
const path = require('node:path');
const {poster,setTime,logout} = require('./helper.cjs');

module.exports = async (browser, origin, runtime) => {
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  const page = await browser.newPage({viewport:{width:1440,height:920},locale:'vi-VN',reducedMotion:'reduce',timezoneId:'Asia/Ho_Chi_Minh'});
  const failures = [], sent = [];
  page.on('pageerror',error => failures.push(error.message));
  page.on('request',r => { if (r.url().endsWith('/api/v1/assistant')) sent.push(r.postDataJSON()); });
  page.on('response',r => { if (r.status() >= 400 && r.url().startsWith(origin+'/')) failures.push(r.status()+' '+new URL(r.url()).pathname); });
  page.setDefaultTimeout(8000);
  await page.route('**/*',route => route.request().url().startsWith(origin+'/') ? route.continue() : route.abort());
  const shot = name => page.screenshot({path:path.join(runtime,'f10-'+name+'.png')});
  const box = page.locator('#ai-messages'), last = box.locator(':scope > div').last();
  const toggle = () => page.click('#ai-widget-wrapper>button');
  const password = 'TimeBank'+Date.now(), stamp = Date.now();
  const api = (route, data, jwt) => page.evaluate(async ([route,data,jwt]) => {
    const r = await fetch('/api/v1/'+route,{method:'POST',body:JSON.stringify(data),
      headers:{'Content-Type':'application/json',...(jwt && {Authorization:'Bearer '+jwt})}});
    return r.json();
  },[route,data,jwt]);
  const signIn = async user => ({...user,jwt:(await api('auth/login',user)).accessToken});
  async function member(name) {
    const user = {email:'f10-ui-'+name+stamp+'@example.test',password};
    await api('auth/register',user);
    return signIn(user);
  }
  async function login(user) {
    if (!await page.isVisible('#login-email')) await page.click('#header-login-btn'); // đang xem với tư cách khách
    await page.fill('#login-email',user.email);
    await page.fill('#login-password',user.password);
    await page.click('#form-login [type=submit]');
    await page.waitForSelector('#view-profile');
  }
  async function ask(text) {
    await page.fill('#ai-chat-input',text);
    await page.keyboard.press('Enter');
    await last.getByText('Đang tra dữ liệu…').waitFor({state:'detached'});
  }
  try {
    // 1. Khách: bản mẫu, không gọi API.
    await page.goto(origin+'/');
    await page.click('[data-click=browseAsGuest]');
    assert.match(await page.textContent('#ai-widget-wrapper>button'),/Trợ lý mẫu/);
    await toggle();
    await page.click('#ai-quick button >> nth=0');
    await last.getByText('Cơ chế Kí quỹ').waitFor();
    assert.equal(sent.length,0);

    // 2. Thành viên hỏi luật bằng chữ dính liền.
    const owner = await signIn(poster()), user = await member('hoi');
    const title = 'Phiên dịch tiếng Thụy Điển <b>'+stamp+'</b>';
    await api('jobs',{title,description:'Dịch thư mời',skillCode:'english',workMode:'ONLINE',requiredLevel:0,price:37,maxApplicants:5,
      deadline:new Date(Date.now()+86400000).toISOString()},owner.jwt);
    await api('profile/me/skills',{skillCode:'java',level:1},user.jwt);
    await login(user);
    await toggle();
    assert.doesNotMatch(await box.textContent(),/Cơ chế Kí quỹ/); // không còn tin nhắn của bản mẫu
    await ask('kyquylagi');
    assert.match(await last.textContent(),/khóa TimeCoin của người thuê.*Ví ký quỹ là gì\?.*Nguồn: TimeBank/);
    await last.locator('summary').first().click();
    assert.ok(await last.locator('details p').first().isVisible());

    // 3. Tìm việc theo mô tả, hỏi nối tiếp, bấm vào thì mở đúng tin.
    await ask('timvieclm phien dich thuy dien onl');
    assert.ok((await last.textContent()).includes(title));                    // thẻ HTML trong tiêu đề chỉ hiện thành chữ
    await ask('dưới 1 coin thì sao');
    assert.match(await last.textContent(),/Chưa có việc đang mở nào khớp trực tuyến, tối đa 0 coin/);
    assert.deepEqual(sent.map(s=>s.revision),[0,1,2]);
    assert.equal(sent[0].threadId,null);
    assert.ok(sent[1].threadId && sent[1].threadId===sent[2].threadId);
    assert.ok(sent.every(s=>!('previous' in s)));
    assert.equal(await last.locator('b').count(),0);
    await shot('jobs');
    for (const width of [390,320]) {
      await page.setViewportSize({width,height:700});
      const send = await page.locator('#ai-chat-panel [type=submit]').boundingBox();
      assert.ok(send.x >= 0 && send.x+send.width <= width,'F10 nút gửi bị che '+width);
      assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),'F10 tràn ngang '+width);
      if (width === 390) await shot('mobile');
    }
    await page.setViewportSize({width:1440,height:920});
    await box.getByRole('button',{name:title}).click();
    await page.locator('#jb-dialog[open]').getByText('37 TimeCoin').waitFor();
    await page.click('#jb-dismiss');

    // 4. Mất mạng thì báo, hỏi lại được. Mở lại và xóa hội thoại.
    await toggle();
    await page.route('**/api/v1/assistant',route => route.abort(),{times:1});
    await ask('phí bao nhiêu');
    assert.match(await last.textContent(),/Mất kết nối/);
    await ask('phí bao nhiêu');
    assert.match(await last.textContent(),/không mất phí/);
    // Máy chủ đã trả lời nhưng câu trả lời bị rớt: đọc lại từ máy chủ, câu sau không bị báo lệch phiên bản.
    await page.route('**/api/v1/assistant',async route => { await route.fetch(); await route.abort(); },{times:1});
    await ask('phạt hủy kèo bao nhiêu');
    assert.match(await last.textContent(),/10%/);
    await ask('ví của tôi');
    assert.match(await last.textContent(),/Ví của bạn có 0 coin/);
    assert.equal(await last.locator('.as-chip').count(),0);                   // hỏi ví thì không hiện thẻ lọc của lần tìm việc
    const tools=page.locator('#ai-tools'), modal=page.locator('dialog.as-dialog');
    await tools.getByText('+ Mới').click();
    await tools.getByText('Lịch sử').click();
    await modal.getByText('kyquylagi').click();
    await box.getByRole('button',{name:title}).waitFor();
    await tools.getByText('Lịch sử').click();
    page.once('dialog',d=>d.accept());
    await modal.getByText('Xóa').click();
    await modal.waitFor({state:'detached'});
    assert.equal(await box.locator(':scope > div').count(),1);
    await tools.getByText('Dịch vụ của tôi').click();
    await modal.getByLabel('Tên dịch vụ').fill('Học lập trình Java');
    await modal.getByLabel('TimeCoin mỗi 60 phút').fill('32');
    await modal.getByText('Công bố dịch vụ',{exact:true}).click();
    await modal.getByText('Ngừng công bố').waitFor();
    assert.match(await modal.textContent(),/Học lập trình Java · 32 coin/);
    await modal.getByText('Đóng').click();

    // 5. Đăng xuất lúc đang chờ: câu trả lời về muộn không hiện cho người đăng nhập sau.
    let release;
    await page.route('**/api/v1/assistant',async route => { await new Promise(done => release = done); await route.continue().catch(() => {}); },{times:1});
    await page.fill('#ai-chat-input','ví của tôi');
    await page.keyboard.press('Enter');
    await last.getByText('Đang tra dữ liệu…').waitFor();
    await logout(page);
    release();
    await login(owner);
    await toggle();
    await page.waitForTimeout(300);
    assert.equal(await box.locator(':scope > div').count(),1);                // chỉ có lời chào
    await ask('hợp đồng của tôi');
    assert.match(await last.textContent(),/Bạn chưa có hợp đồng nào đang mở/);
    await ask('Tìm người dạy Java');
    assert.ok((await last.textContent()).includes('Học lập trình Java'));

    // 6. Ca dự kiến: mở lại thì thấy giờ đã đặt.
    await toggle();
    await page.evaluate(()=>navigate('jobs'));
    await page.locator('#jb-tabs [data-tab=posts]').click();
    const day=new Date(Date.now()+3*86400000).toISOString().slice(0,10);
    const shift=page.getByRole('button',{name:'Ca dự kiến'}).first();
    await shift.click();
    await setTime(modal.locator('input[type=datetime-local]').nth(0),day+'T19:00');
    await setTime(modal.locator('input[type=datetime-local]').nth(1),day+'T21:00');
    await modal.getByText('Lưu ca dự kiến').click();
    await modal.waitFor({state:'detached'});
    await shift.click();
    await page.waitForFunction(time=>document.querySelector('dialog.as-dialog input[type=datetime-local]')?.value===time,day+'T19:00');
    assert.equal(await modal.locator('input[type=datetime-local]').nth(1).inputValue(),day+'T21:00');
    await modal.getByText('Đóng').click();
    assert.deepEqual(failures,[]);
    console.log('PASS F10: guest preview, glued words, job suggestion, follow-up, open job, lost network, lost reply, planned shift, logout, 320/390/1440px');
  } catch (error) {
    await shot('error');
    console.error(failures);
    throw error;
  } finally {
    await page.close();
  }
};
