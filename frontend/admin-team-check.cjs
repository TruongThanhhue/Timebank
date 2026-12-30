// Chạy riêng với node frontend/admin-team-check.cjs. Mọi yêu cầu HTTP đều được chặn và mô phỏng tại chỗ.
'use strict';
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const web=path.resolve(__dirname,'..');
const {chromium}=require('playwright-core');
const root=path.join(web,'src/main/resources/static');
const executablePath=[process.env.TB_CHROME,'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe','/usr/bin/chromium'].find(f=>f && fs.existsSync(f));
(async()=>{
 const browser=await chromium.launch({headless:true,executablePath,chromiumSandbox:true});
 try {
  const page=await browser.newPage({viewport:{width:1366,height:830},reducedMotion:'reduce'});
  const errors=[],api=[];
  page.setDefaultTimeout(11000);
  const self={memberId:'abc',email:'minhanh@example.test',displayName:'Minh Anh',online:true,emailVerified:true,createdAt:'2026-12-18T00:00:00Z'};
  let peer=null;
  let created=null,loggedAdmin=true,messages=[];
  page.on('pageerror',e=>errors.push(e.message));
  page.on('dialog',d=>d.accept());
  const org='http://127.0.0.1:9873';
  await page.route('**/*',r=>{
   const uri=new URL(r.request().url());
   if(uri.origin!==org)return r.abort();
   const url=uri.pathname;
   if(!url.startsWith('/api/')){
     const file=path.resolve(root,'.'+(url==='/'?'/index.html':url));
     if(!file.startsWith(path.resolve(root)+path.sep)||!fs.existsSync(file)) return r.abort();
     return r.fulfill({path:file});
   }
   let s=url.slice(7);api.push(s);
   if(s.includes('/media/'))return r.fulfill({status:204});
   let json=[];
   switch(s){
    case '/auth/login':json={accessToken:'mock',memberId:'abc'};break;
    case '/profile/me':json={memberId:'abc',role:loggedAdmin?'ADMIN':'USER',displayName:'Minh Anh',skills:[],accountStatus:'ACTIVE',preferredMode:'ONLINE'};break;
    case '/me/notifications/status':json={unread:0};break;
    case '/negotiations':json=[{id:'room',partnerId:'friend',jobTitle:'Thử tin nhắn',partnerName:'Bảo',letter:'Xin chào',open:true,canOffer:true,jobPrice:30,appliedAt:'2026-12-18T00:00:00Z'}];break;
    case '/negotiations/room/messages':
      json=[];break;
    case '/admin/accounts/admins':
      if (r.request().method()==='POST'){
        created=r.request().postDataJSON();peer={...created,memberId:'test2',bio:'',online:true,createdAt:self.createdAt};json={memberId:'test2'};
      }else json=peer?[self,peer]:[self];
      break;
    case '/admin/accounts/admins/test2':
      if(r.request().method()==='PUT') peer={...peer,...r.request().postDataJSON()};
      if(r.request().method()==='DELETE') peer=null;
      json=peer||{};break;
    case '/admin/accounts/admins/test2/messages':
      if(r.request().method()==='POST')messages.push({...r.request().postDataJSON(),id:messages.length+1,senderId:'abc',sentAt:'2026-12-18T00:00:00Z'});
      json=messages;break;
    case '/admin/accounts':json=(created?[created.email,'minhanh@example.test']:['minhanh@example.test']).map(email=>({email,accountStatus:'ACTIVE',online:true,role:'ADMIN',createdAt:'2026-12-18T00:00:00Z'}));break;
   }
   return r.fulfill({json});
  });
  try{
    await page.goto(org);
    await page.fill('#login-email','minhanh@example.test');
    await page.fill('#login-password','example');
    await page.click('#form-login button[type=submit]');
    await page.waitForSelector('#team-list article');
    assert.equal(await page.locator('#team-list .team-remove').count(),0);
    await page.click('#admin-nav [data-arg=chat]');
    await page.waitForSelector('#ng-rooms :text("Chưa có quản trị viên khác")');
    assert.equal(await page.isVisible('#ng-chat'),false);
    await page.click('#admin-nav [data-arg=team]');
    assert.equal(await page.isVisible('header [data-nav=home]'),false);
    assert.equal(await page.isVisible('#ai-widget-wrapper'),false);
    assert.equal(await page.isVisible('#admin-nav [data-arg=chat]'),true);
    await page.click('#add-admin');
    await page.fill('#admin-create [name=displayName]','Bảo An');
    await page.fill('#admin-create [name=email]','an@example.test');

    await page.click('#admin-create button[type=submit]');
    await page.waitForSelector('#team-list article:nth-child(2)');
    await page.click('#team-list article:last-child button:text("Xem chi tiết")');
    await page.waitForSelector('#admin-edit input[readonly]');
    await page.click('#admin-edit button:text("Đóng")');
    await page.click('#team-list article:last-child button:text("Chỉnh sửa")');
    await page.waitForSelector('#admin-edit input:not([readonly])');
    await page.fill('#admin-edit textarea','Duyệt chứng chỉ');
    await page.fill('#admin-edit input','Hà An');
    await page.click('#admin-edit [type=submit]');
    await page.waitForSelector('#team-list article :text("Hà An")');
    assert.equal(peer.bio,'Duyệt chứng chỉ');

    assert.deepEqual(created,{email:'an@example.test',displayName:'Bảo An'});
    for(const [route,target] of Object.entries({docs:'admin-doc-panel',risk:'risk-panel',gifts:'gift-admin',chat:'view-negotiation',REPORT:'view-disputes',DISPUTE:'view-disputes',accounts:'admin-accounts-panel'})){
      await page.click('#admin-nav [data-arg='+route+']');
      await page.waitForSelector('#'+target);
      if(route==='chat'){
         await page.waitForSelector('#ng-rooms button');
         assert.equal(await page.locator('#ng-rooms button').count(),1);
         await page.click('#ng-rooms button');
         await page.waitForSelector('#ng-chat textarea');
         assert.equal(await page.isVisible('#ng-offer'),false);
         await page.fill('#ng-chat textarea','Chào bạn');
         await page.click('#ng-chat button[type=submit]');
         await page.waitForSelector('#ng-messages :text("Chào bạn")');
         assert.equal(messages.length,1);
         messages.push({id:2,senderId:'test2',sentAt:'2026-12-18T00:00:01Z',text:'Đã nhận'});
         await page.waitForSelector('#ng-messages :text("Đã nhận")');
         assert.equal(await page.isVisible('#ng-offer'),false);
         assert(!api.some(s=>s.startsWith('/negotiations')));

      }
    }
    assert.equal(await page.isVisible('#add-admin'),false);
    await page.click('#admin-nav [data-arg=team]');
    for (const width of [320,390]) {
      await page.setViewportSize({width,height:830});
      assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1));
    }
    await page.waitForSelector('#team-list .team-remove');

    await page.click('#team-list .team-remove');
    await page.waitForSelector('#team-list .team-remove',{state:'detached'});
    assert.equal(peer,null);
    await page.click('#add-admin');

    assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1));
    await page.click('#admin-create [data-click=cancelCreateAdmin]');
    assert.equal(await page.isVisible('#admin-create'),false);
    assert.equal(api.includes('/me/wallet'),false);
    await page.setViewportSize({width:1366,height:830});
    await page.click('#header-profile-btn');
    await page.click('#account-menu [data-click=handleLogout]');
    loggedAdmin=false;
    await page.fill('#login-email','me@example.test');
    await page.fill('#login-password','example');
    await page.click('#form-login button[type=submit]');
    await page.waitForSelector('header [data-nav=home]');
    assert.equal(await page.isVisible('#admin-nav'),false);
    await page.click('header [data-nav=chat]');
    await page.click('#ng-rooms button');
    await page.waitForSelector('#ng-offer');
    assert.equal(await page.locator('#ng-messages').getByText('Đã nhận').count(),0);
    assert.deepEqual(errors,[]);
    console.log('PASS admin CRUD, no self-delete, empty peers, chat POST, switching to USER, mobile and desktop, requests mocked');
  }catch(err){
    console.log(errors,api.slice(-14),await page.locator('#auth-message').textContent());
    throw err;
  }
 }finally{await browser.close();}
})().catch(e=>{console.error(e.message);process.exitCode=1})