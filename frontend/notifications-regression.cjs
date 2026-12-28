// F15. Các lỗi giao diện tìm thấy khi kiểm thử ngày 28/12: đánh dấu nhầm tin, treo khi mở nhiều tab, mất chữ khi hết phiên.
const {randomUUID} = require('node:crypto');
const assert = require('node:assert/strict');
const {poster} = require('./helper.cjs');
const password = 'TrangThai123';

module.exports = async (browser,origin)=>{
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  async function call(method,route,user,body) {
    const r = await fetch(origin+'/api/v1/'+route,{method,body:body&&JSON.stringify(body),headers:{
      ...(body&&{'Content-Type':'application/json'}),...(user&&{Authorization:'Bearer '+user.token})}});
    assert.ok(r.ok,method+' '+route+' '+r.status);
    const text = await r.text();
    return text ? JSON.parse(text) : null;
  }
  const signIn = async user => ({...user,token:(await call('POST','auth/login',null,user)).accessToken});
  async function member() {
    const user = {email:'fix-'+randomUUID()+'@example.test',password};
    await call('POST','auth/register',null,user);
    return signIn(user);
  }
  async function room(boss,worker,title) {
    const job = await call('POST','jobs',boss,{title,description:'Hướng dẫn',skillCode:'java',workMode:'ONLINE',
      requiredLevel:0,price:30,maxApplicants:5,deadline:new Date(Date.now()+864e5).toISOString()});
    return (await call('POST','jobs/'+job.id+'/applications',worker,{revision:0,message:'ok'})).id;
  }
  const chat = (worker,id,text)=>call('POST','negotiations/'+id+'/messages',worker,{text});
  async function login(ctx,user) {
    const p = await ctx.newPage();
    p.setDefaultTimeout(10000);
    await p.goto(origin+'/',{timeout:12000});
    await p.fill('#login-email',user.email);
    await p.fill('#login-password',password);
    await p.click('#form-login [type=submit]');
    await p.waitForSelector('#nt-bell');
    await p.waitForFunction(()=>document.getElementById('nt-connection').textContent.includes('trực tiếp'));
    return p;
  }
  const rows = (p,n)=>p.waitForFunction(n=>document.querySelectorAll('#nt-list>li').length===n,n);
  // Playwright coi mọi tab đều đang hiện, nên phải tự đổi trạng thái ẩn hoặc hiện như Chrome thật.
  const setHidden = (p,hidden)=>p.evaluate(value=>{
    Object.defineProperty(document,'hidden',{value,configurable:true});
    document.dispatchEvent(new Event('visibilitychange'));
  },hidden);

  /** Người thuê có 30 thông báo: 5 việc, mỗi việc có 1 đơn, 4 đề xuất và 1 tin nhắn. */
  async function busyInbox(ctx) {
    const boss = await signIn(poster()), workers = [], rooms = [];
    for(let i=0;i<5;i++) {
      workers.push(await member());
      rooms.push(await room(boss,workers[i],'Việc số '+(i+1)));
      for(let k=0;k<4;k++) {
        await call('POST','negotiations/'+rooms[i]+'/offers',workers[i],
          {hours:k+1,price:20+k,startsAt:new Date(Date.now()+864e5).toISOString()});
      }
      await chat(workers[i],rooms[i],'câu hỏi số '+(i+1));
    }
    const p = await login(ctx,boss);
    await p.waitForTimeout(600); // chờ xong lượt đồng bộ lúc vừa kết nối
    await p.click('#nt-bell');
    await rows(p,12);
    return {boss,workers,rooms,p};
  }
  async function inContext(task) {
    const ctx = await browser.newContext({viewport:{width:1280,height:900},locale:'vi-VN',timezoneId:'Asia/Ho_Chi_Minh'});
    try { await task(ctx); } finally { await ctx.close(); }
  }

  await inContext(async ctx=>{
    const {boss,workers,rooms,p} = await busyInbox(ctx);
    await p.click('#nt-more');
    await rows(p,24);
    // F15-10: đánh dấu tin thứ 21 thì danh sách và các dòng khác giữ nguyên.
    await p.locator('#nt-list>li').nth(20).getByText('Đánh dấu đã đọc').click();
    await p.waitForFunction(()=>document.querySelectorAll('#nt-list>li')[20].className==='nt-read');
    await p.waitForTimeout(500);
    assert.equal(await p.locator('#nt-list>li').count(),24);
    assert.equal(await p.locator('#nt-list .nt-read').count(),1);
    assert.equal(await p.textContent('#nt-status'),'','tự đánh dấu thì không báo hộp thư thay đổi');
    // F15-15: nhắn thêm 3 lần thì vẫn một dòng cho mỗi phòng, dòng đó lên đầu.
    for(let i=0;i<3;i++) await chat(workers[1],rooms[1],'nhắn liên tục '+i);
    const inbox = await call('GET','me/notifications',boss);
    assert.match(inbox[0].body,/^Bạn có tin nhắn mới · Việc số 2/);
    assert.equal(inbox.filter(i=>i.body==='Bạn có tin nhắn mới · Việc số 2').length,1);
    // Dòng cũ đang hiện vừa được gộp vào tin mới: đánh dấu không báo lỗi, tin mới vẫn chưa đọc.
    const old = p.locator('#nt-list>li').filter({hasText:'Bạn có tin nhắn mới · Việc số 2'});
    await old.getByText('Đánh dấu đã đọc').click();
    await old.and(p.locator('.nt-read')).waitFor();
    assert.ok(!(await call('GET','me/notifications',boss))[0].readAt);
    // F15-05: tin tới khi đang đọc tin cũ, chưa hiện ra thì "Đọc tất cả" không được đánh dấu.
    await room(boss,await member(),'TIN MỚI CHƯA HIỆN');
    await p.waitForFunction(()=>document.getElementById('nt-status').textContent.includes('đã thay đổi'));
    await p.waitForFunction(()=>document.getElementById('nt-unread').textContent==='Chưa đọc (30)');
    assert.ok(!(await p.textContent('#nt-list')).includes('TIN MỚI CHƯA HIỆN'));
    await p.click('#nt-mark');
    await p.waitForFunction(()=>document.getElementById('nt-unread').textContent==='Chưa đọc (2)');
    const left = await call('GET','me/notifications?unread=true',boss);
    assert.deepEqual(left.map(i=>i.category),['JOBS','CHAT']);
    // F15-11: mở đúng phòng vừa nhắn.
    await p.locator('#nt-list').getByText('Mở Tin nhắn').first().click();
    await p.locator('#view-negotiation').getByText('nhắn liên tục 2',{exact:true}).waitFor();
  });

  // F15-06: bảy tab cùng tài khoản. Chỉ tab đang hiện giữ kết nối, tab quay lại thì tự nối và cập nhật.
  await inContext(async ctx=>{
    const user = await signIn(poster()), tabs = [];
    for(let i=0;i<7;i++) {
      if(i) await setHidden(tabs[i-1],true);
      tabs.push(await login(ctx,user));
    }
    await setHidden(tabs[6],true);
    await room(user,await member(),'Việc đăng khi tab đang ẩn');
    await setHidden(tabs[0],false);
    await tabs[0].waitForFunction(()=>document.getElementById('nt-count').textContent==='1');
    await tabs[0].waitForFunction(()=>document.getElementById('nt-connection').textContent.includes('trực tiếp'));
  });

  // F15-09: hết phiên thì chỉ báo, không đẩy ra màn đăng nhập, không xóa chữ đang gõ.
  await inContext(async ctx=>{
    const user = await signIn(poster()), p = await login(ctx,user);
    await p.click('[data-click="openEditProfileModal"]:visible');
    await p.locator('#edit-profile-modal textarea').first().fill('Đoạn giới thiệu đang viết dở');
    await p.route('**/api/v1/**',r=>r.fulfill({status:401,contentType:'application/json',body:'{}'}));
    await room(user,await member(),'Việc tới lúc hết phiên');
    await p.locator('#toast-container').getByText('Phiên đã hết hạn').waitFor();
    assert.equal(await p.locator('#edit-profile-modal textarea').first().inputValue(),'Đoạn giới thiệu đang viết dở');
    assert.ok(!await p.isVisible('#login-email'));
    assert.equal(await p.locator('#toast-container').getByText('Phiên đã hết hạn').count(),1);
  });
  console.log('PASS F15 regression: seen marker, long list, one chat row, right room, seven tabs, expired session');
};
