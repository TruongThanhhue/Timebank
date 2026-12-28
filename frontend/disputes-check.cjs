// Ba phiên trình duyệt độc lập, chỉ dùng cụm thử của tools/identity.ps1.
const assert=require('node:assert/strict');
const path=require('node:path');
const {randomUUID}=require('node:crypto');
const {poster}=require('./helper.cjs');
module.exports=async (browser,origin,runtime,demo=false)=>{
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const errors=[], pages=[];
  const root=p=>p.locator('#view-disputes');
  const click=(host,name)=>host.getByRole('button',{name,exact:true}).click();
  const shot=(p,name)=>p.screenshot({path:path.join(runtime,'f08-'+name+'.png'),fullPage:true});
  async function session(name,email='admin1@example.test') {
    const p=await browser.newPage({viewport:{width:1440,height:960},locale:'vi-VN',
      timezoneId:'Asia/Ho_Chi_Minh',reducedMotion:'reduce'});
    pages.push(p);
    p.setDefaultTimeout(9000);
    p.on('pageerror',e=>errors.push(e.message));
    p.on('response',r=>{if (r.status()>=400 && r.url().startsWith(origin+'/')) errors.push(r.status()+' '+new URL(r.url()).pathname);});
    await p.route('**/*',r=>r.request().url().startsWith(origin+'/')?r.continue():r.abort());
    await p.goto(origin+'/');
    if (name) {
      await p.click('#auth-tab-register');
      await p.fill('#reg-email','f08-'+randomUUID()+'@example.test');
      await p.fill('#reg-name',name);
      await p.fill('#reg-pass','TimeBank123!');
      await p.fill('#reg-pass2','TimeBank123!');
      await p.click('#form-register [type=submit]');
    } else {
      await p.fill('#login-email',email);
      await p.fill('#login-password','TrangThai123');
      await p.click('#form-login [type=submit]');
    }
    await p.waitForSelector('#view-profile');
    await p.locator('#toast-container>div').first().waitFor({state:'hidden'});
    return p;
  }
  /** Trang Tố cáo mở từ Hồ sơ. */
  async function report(p) {
    await p.click('#header-profile-btn');
    await p.click('#account-menu [data-arg=profile]');
    await p.locator('#view-profile').getByRole('button',{name:'Tố cáo',exact:true}).click();
  }
  // Tranh chấp ký quỹ của hai người trong tests/roles.sql: bên kia đọc được lý do, ADMIN đọc được chat và tệp kết quả.
  async function dispute() {
    const boss=await session(null,'f08-thue@example.test'), worker=await session(null,'f08-lam@example.test');
    await boss.click('[data-nav="wallet"]');
    const card=boss.locator('#escrow-list article').filter({hasText:'Vũ Thị Lan'});
    await click(card,'Mở tranh chấp');
    await card.locator('input').fill('Bài thiếu phần kết, <img src=x onerror=alert(1)> đã nhắc hai lần.');
    await click(card,'Xác nhận');
    await click(card,'Xem lý do tranh chấp');
    await click(root(boss),'Xem hồ sơ');
    const code=(await root(boss).getByText(/· #/).textContent()).slice(-9);

    const w=root(worker);
    await worker.click('[data-nav="wallet"]');
    await click(worker.locator('#escrow-list article').filter({hasText:'Đỗ Quang Minh'}),'Xem lý do tranh chấp');
    await w.getByText('Đối tác mở tranh chấp với bạn').waitFor();
    await click(w,'Xem hồ sơ');
    await w.getByText('Bài thiếu phần kết, <img src=x onerror=alert(1)> đã nhắc hai lần.').waitFor();
    assert.equal(await w.locator('form').count(),0); // chỉ được đọc
    await shot(worker,'05-ly-do');
    await click(w,'Mở Tin nhắn');
    await worker.locator('#ng-rooms button').filter({hasText:'Đỗ Quang Minh'}).click();
    await worker.locator('#ng-messages').getByText('Bài còn thiếu phần kết, tối nay tôi gửi thêm.').waitFor();
    await worker.fill('#ng-chat [name=text]','Phần kết tôi đã gửi trong tệp.');
    await worker.click('#ng-chat [type=submit]');
    await worker.locator('#ng-messages').getByText('Phần kết tôi đã gửi trong tệp.').waitFor();

    const s=await session(), judge=root(s);
    await s.click('#header-admin-btn');
    await click(s,'Xem tố cáo');
    await judge.locator('[aria-label="Loại hồ sơ"]').selectOption('DISPUTE');
    await click(judge.locator('article').filter({hasText:code}),'Xem hồ sơ');
    await s.route('**/evidence*',route=>route.abort());
    await click(judge,'Xem chat và tệp kết quả');
    await judge.getByText('Mất kết nối. Hãy kiểm tra mạng rồi bấm lại.').waitFor();
    await s.unroute('**/evidence*');
    await click(judge,'Xem chat và tệp kết quả');
    const proofs=judge.locator('.ds-proofs');
    await proofs.getByText('Việc: Việc của F08').waitFor();
    assert.deepEqual(await proofs.locator('.ds-event p').allTextContents(),
      ['Bài còn thiếu phần kết, tối nay tôi gửi thêm.','Phần kết tôi đã gửi trong tệp.']);
    assert.match(await proofs.locator('.ds-event small').last().textContent(),/Người làm · sau khi mở tranh chấp$/);
    assert.equal(await judge.locator('.ds-error:visible').count(),0); // tải được rồi thì hết báo lỗi
    const [file]=await Promise.all([s.waitForEvent('download'),click(proofs,'Tải tệp kết quả')]);
    assert.equal(require('node:fs').readFileSync(await file.path(),'utf8'),'xong');
    await shot(s,'06-bang-chung');
    await s.setViewportSize({width:390,height:844});
    assert.ok(await s.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+1));
    await shot(s,'07-bang-chung-mobile');
    await click(judge,'Tiếp nhận đơn');
    await judge.locator('[aria-label="Hướng xử lý"]').selectOption('RESOLVE');
    await judge.locator('input[type=number]').fill('40');
    await judge.locator('textarea').fill('Bài đủ nội dung nhưng nộp phần kết muộn.');
    s.once('dialog',dialog=>dialog.accept());
    await click(judge,'Xác nhận xử lý');
    await judge.getByText('Hồ sơ đã kết thúc.').waitFor();

    await report(worker);
    await click(w,'Xem hồ sơ');
    await w.getByText('Bài đủ nội dung nhưng nộp phần kết muộn.').waitFor();
    await w.getByText('Phần trả cho người làm · 40 TimeCoin').waitFor();
    assert.equal(await w.getByText('Quản trị 1').count(),0);
  }
  const title=demo?'Hướng dẫn Java OOP trực tuyến':'F08 Java '+randomUUID().slice(0,8);
  if (!demo) {
    const owner=await session(null,poster().email);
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
  await report(p);
  await click(u,'+ Gửi tố cáo');
  await u.locator('[aria-label="Chọn đối tượng"]').waitFor();
  await p.click('[data-nav="post"]');
  const card=p.locator('#jb-results article').filter({hasText:title}).first();
  const image=await card.screenshot();
  // Ảnh chụp dọc của điện thoại: điểm ảnh lưu nằm ngang, EXIF ghi "xoay 90 độ".
  const flat=await card.screenshot({type:'jpeg'}), turn='ffe1002245786966000049492a00080000000100120103000100000006000000'+'00000000';
  const photo=Buffer.concat([flat.subarray(0,2),Buffer.from(turn,'hex'),flat.subarray(2)]);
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
  // Giữ CLAIM đến khi người dùng bấm xem, rồi trả ảnh sau khi hồ sơ đã vẽ lại.
  // Kiểm soát thứ tự hai phản hồi thật, không phụ thuộc tốc độ máy chạy test.
  let releaseClaim, releaseImage, imageRequests=0;
  const claimGate=new Promise(resolve=>{releaseClaim=resolve;});
  const imageGate=new Promise(resolve=>{releaseImage=resolve;});
  const claimPath=origin+'/api/v1/admin/disputes/*/CLAIM';
  const imagePath=origin+'/api/v1/disputes/*/images/*';
  await a.route(claimPath,async route=>{ await claimGate; await route.continue(); });
  await a.route(imagePath,async route=>{
    imageRequests++;
    await imageGate;
    await route.continue();
  });
  try {
    await Promise.all([a.waitForRequest(claimPath),click(admin,'Tiếp nhận đơn')]);
    await Promise.all([a.waitForRequest(imagePath),click(admin,'Xem ảnh minh chứng')]);
    releaseClaim();
    await admin.locator('[aria-label="Hướng xử lý"]').waitFor();
    releaseImage();
    const evidence=admin.getByRole('img',{name:'Minh chứng đính kèm'});
    await evidence.waitFor();
    await evidence.evaluate(img=>img.decode());
    assert.equal(imageRequests,1);
  } finally {
    releaseClaim();
    releaseImage();
    await a.unroute(claimPath);
    await a.unroute(imagePath);
  }
  await admin.locator('textarea').fill('Bạn hãy cung cấp thời điểm nhận được yêu cầu đến trực tiếp.');
  await shot(a,'02-tiep-nhan');
  await click(admin,'Xác nhận xử lý');
  await admin.getByText('Đang chờ người gửi bổ sung thông tin.').waitFor();
  await click(u,'Tải lại');
  await u.locator('textarea').fill('Mình nhận được tin nhắn lúc 08 giờ sáng nay.');
  await u.locator('input[type=file]').setInputFiles({name:'dien-thoai.jpg',mimeType:'image/jpeg',buffer:photo});
  await p.setViewportSize({width:390,height:844});
  assert.ok(await p.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+1));
  await shot(p,'03-bo-sung');
  await click(u,'Gửi bổ sung');
  await u.getByText('Đang chờ quản trị viên xử lý.').waitFor();
  await u.getByRole('button',{name:'Xem ảnh minh chứng',exact:true}).last().click();
  assert.ok(await u.locator('img').evaluate(async img=>{ await img.decode(); return img.naturalHeight>img.naturalWidth; }));
  await click(admin,'Tải lại');
  await admin.locator('[aria-label="Hướng xử lý"]').waitFor();
  await admin.getByRole('button',{name:'Xem ảnh minh chứng',exact:true}).last().click();
  await admin.locator('img').evaluate(img=>img.decode());
  await admin.locator('[aria-label="Hướng xử lý"]').selectOption('RESOLVE');
  await admin.locator('textarea').fill('Đã xác minh sai lệch về hình thức làm việc.');
  a.once('dialog',dialog=>dialog.accept());
  await click(admin,'Xác nhận xử lý');
  await admin.getByText('Hồ sơ đã kết thúc.').waitFor();
  await p.setViewportSize({width:1440,height:960});
  await click(u,'Tải lại');
  await u.getByText('Hồ sơ đã kết thúc.').waitFor();
  await shot(p,'04-ket-qua');
  if (!demo) await dispute();
  assert.deepEqual(errors,[]);
  for (const page of pages) await page.close();
  console.log('PASS F08 report, image, admin, supplement and resolution, desktop + mobile');
};
