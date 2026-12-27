// Ba phiên trình duyệt độc lập, chỉ dùng cụm thử của tools/identity.ps1.
const assert=require('node:assert/strict');
const path=require('node:path');
const {randomUUID}=require('node:crypto');
module.exports=async (browser,origin,runtime,demo=false)=>{
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const errors=[], pages=[];
  const root=p=>p.locator('#view-disputes');
  const click=(host,name)=>host.getByRole('button',{name,exact:true}).click();
  const shot=(p,name)=>p.screenshot({path:path.join(runtime,'f08-'+name+'.png'),fullPage:true});
  async function session(name) {
    const p=await browser.newPage({viewport:{width:1440,height:960},locale:'vi-VN',
      timezoneId:'Asia/Ho_Chi_Minh',reducedMotion:'reduce'});
    pages.push(p);
    p.setDefaultTimeout(9000);
    p.on('pageerror',e=>errors.push(e.message));
    p.on('response',r=>{if (r.status()>=400 && r.url().startsWith(origin+'/')) errors.push(r.status()+' '+new URL(r.url()).pathname);});
    await p.route('**/*',r=>r.request().url().startsWith(origin+'/')?r.continue():r.abort());
    await p.goto(origin+'/');
    await p.click('#header-login-btn');
    if (name) {
      await p.click('#auth-tab-register');
      await p.fill('#reg-email','f08-'+randomUUID()+'@example.test');
      await p.fill('#reg-name',name);
      await p.fill('#reg-pass','TimeBank123!');
      await p.fill('#reg-pass2','TimeBank123!');
      await p.click('#form-register [type=submit]');
    } else {
      await p.fill('#login-email','admin1@example.test');
      await p.fill('#login-password','TrangThai123');
      await p.click('#form-login [type=submit]');
    }
    await p.waitForSelector('#view-profile');
    await p.locator('#toast-container>div').first().waitFor({state:'hidden'});
    return p;
  }
  const title=demo?'Hướng dẫn Java OOP trực tuyến':'F08 Java '+randomUUID().slice(0,8);
  if (!demo) {
    const owner=await session('Nguyễn Văn Bình');
    await owner.click('[data-nav="post"]');
    await owner.click('#jb-create');
    await owner.fill('#jb-post [name=title]',title);
    await owner.fill('#jb-post [name=description]','Hướng dẫn về Java và kế thừa.');
    await owner.selectOption('#jb-post [name=skillCode]','java');
    await owner.fill('#jb-post [name=price]','30');
    await owner.fill('#jb-post [name=maxApplicants]','2');
    await owner.click('#jb-save');
    await owner.locator('#jb-results').getByText(title,{exact:true}).first().waitFor();
  }
  const p=await session('Mai Quốc Anh'), u=root(p);
  await p.click('[data-nav="review"]');
  await click(u,'+ Gửi tố cáo');
  await u.locator('[aria-label="Chọn đối tượng"]').waitFor();
  await p.click('[data-nav="post"]');
  const card=p.locator('#jb-results article').filter({hasText:title}).first();
  const image=await card.screenshot();
  await click(card,'Tố cáo tin');
  await u.locator('[aria-label="Loại vi phạm"]').selectOption('MISREPRESENTATION');
  await u.locator('textarea').fill('Tin đăng ghi học trực tuyến nhưng người đăng lại yêu cầu đến trực tiếp.');
  await u.locator('input[type=file]').setInputFiles({name:'tin-viec.png',mimeType:'image/png',buffer:image});
  await shot(p,'01-gui');
  await click(u,'Gửi tố cáo');
  await u.getByText('Đã gửi tố cáo.').waitFor();
  await click(u,'Xem ảnh minh chứng');
  await u.locator('img').waitFor();
  const a=await session(), admin=root(a);
  await a.click('#header-admin-btn');
  await click(a,'Xem tố cáo');
  await click(admin.locator('article').filter({hasText:title}).first(),'Xem hồ sơ');
  await click(admin,'Tiếp nhận đơn');
  await click(admin,'Xem ảnh minh chứng');
  await admin.locator('img').waitFor();
  await admin.locator('textarea').fill('Bạn hãy cung cấp thời điểm nhận được yêu cầu đến trực tiếp.');
  await shot(a,'02-tiep-nhan');
  await click(admin,'Xác nhận xử lý');
  await admin.getByText('Đang chờ người gửi bổ sung thông tin.').waitFor();
  await click(u,'Tải lại');
  await u.locator('textarea').fill('Mình nhận được tin nhắn lúc 08 giờ sáng nay.');
  await p.setViewportSize({width:390,height:844});
  assert.ok(await p.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+1));
  await shot(p,'03-bo-sung');
  await click(u,'Gửi bổ sung');
  await u.getByText('Đang chờ quản trị viên xử lý.').waitFor();
  await click(admin,'Tải lại');
  await admin.locator('[aria-label="Hướng xử lý"]').selectOption('RESOLVE');
  await admin.locator('textarea').fill('Đã xác minh sai lệch về hình thức làm việc.');
  a.once('dialog',dialog=>dialog.accept());
  await click(admin,'Xác nhận xử lý');
  await admin.getByText('Hồ sơ đã kết thúc.').waitFor();
  await p.setViewportSize({width:1440,height:960});
  await click(u,'Tải lại');
  await u.getByText('Hồ sơ đã kết thúc.').waitFor();
  await shot(p,'04-ket-qua');
  assert.deepEqual(errors,[]);
  for (const page of pages) await page.close();
  console.log('PASS F08 report, image, admin, supplement and resolution, desktop + mobile');
};
