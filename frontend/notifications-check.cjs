// F15. Trình duyệt thật, hai phiên riêng và một quản trị viên trên cụm SQL tạm.
const assert = require('node:assert/strict');
const path = require('node:path');
const {randomUUID} = require('node:crypto');

module.exports = async (browser,origin,runtime)=>{
  assert.match(origin,/^http:\/\/127\.0\.0\.1:\d+$/);
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages=[],errors=[], id='inbox-'+randomUUID().slice(0,8);
  const shot=(page,name)=>page.screenshot({path:path.join(runtime,'f15-'+name+'.png')});
  async function tab() {
    const p=await browser.newPage({viewport:{width:1440,height:920},locale:'vi-VN',
      reducedMotion:'reduce',timezoneId:'Asia/Ho_Chi_Minh'});
    pages.push(p);
    p.on('pageerror',e=>errors.push(e.message));
    p.on('response',r=>{
      if(r.url().startsWith(origin+'/') && r.status()>=400) errors.push(r.status()+' '+new URL(r.url()).pathname);
    });
    p.setDefaultTimeout(10000);
    await p.route('**/*',r=>r.request().url().startsWith(origin+'/') ? r.continue() : r.abort());
    await p.goto(origin+'/');
    assert.ok(!await p.isVisible('#nt-bell'));
    return p;
  }
  async function post(route,data,token) {
    const res=await pages[0].request.post(origin+'/api/v1/'+route,{data,
      headers: token?{Authorization:'Bearer '+token}:{}});
    assert.ok(res.ok(),route+' '+res.status());
    return res.status()===204?null:res.json();
  }
  async function create(suffix) {
    const auth={email:id+suffix+'@example.test',password:'TrangThai123'};
    await post('auth/register',auth);
    return {...auth,token:(await post('auth/login',auth)).accessToken};
  }
  async function login(p,user) {
    if(!await p.isVisible('#login-email')) await p.click('#header-login-btn');
    await p.fill('#login-email',user.email);
    await p.fill('#login-password',user.password);
    await p.click('#form-login [type=submit]');
    await p.waitForSelector('#view-profile');
    await p.waitForSelector('#nt-bell');
    await p.waitForFunction(()=>document.getElementById('nt-connection').textContent.includes('trực tiếp'));
  }
  async function logout(p){
    await p.click('#header-profile-btn');
    await p.click('[data-click="handleLogout"]:visible');
    await p.waitForSelector('#login-email');
    assert.ok(!await p.isVisible('#nt-bell'));
    assert.equal(await p.locator('#nt-list > li').count(),0);
    assert.equal(await p.locator('#risk-list > li').count(),0);
  }
  async function count(p,n){
    await p.waitForFunction(n=>{
      const badge=document.querySelector('#nt-count');
      return badge.textContent===String(n) && badge.hidden===(n===0);
    },n);
  }
  try {
    const a=await tab(), b=await tab();
    const owner=await create(''),worker=await create('+worker');
    await login(a,owner); await login(b,worker);
    const title='Hướng dẫn Java <b>nhóm 1</b>';
    const job=await post('jobs',{title,description:'Ôn bài cuối kỳ',skillCode:'java',workMode:'ONLINE',requiredLevel:0,
        price:30,maxApplicants:3,deadline:new Date(Date.now()+86400000).toISOString()},owner.token);
    await a.click('#nt-bell');
    await a.getByText('Chưa có thông báo nào.',{exact:true}).waitFor();
    const app=await post('jobs/'+job.id+'/applications',{revision:0,message:'Tôi có thể hỗ trợ'},worker.token);
    await count(a,1);
    await a.locator('#nt-list').getByText('Có đơn ứng tuyển mới · '+title,{exact:true}).waitFor();
    assert.equal(await a.locator('#nt-list b').count(),0);
    await count(b,0);
    await post('negotiations/'+app.id+'/offers',{hours:2,price:35,startsAt:new Date(Date.now()+172800000).toISOString()},owner.token);
    await count(b,1);
    await b.click('#nt-bell');
    await b.locator('#nt-list li').filter({hasText:'đề xuất mới'}).waitFor();
    await b.locator('#nt-list').getByText('Đánh dấu đã đọc').click();
    await count(b,0);
    await b.click('#nt-unread');
    await b.getByText('Bạn đã đọc hết thông báo.',{exact:true}).waitFor();
    await b.click('#nt-close');
    await post('negotiations/'+app.id+'/messages',{text:'Tin nhắn riêng không đưa vào thông báo'},worker.token);
    await count(a,2);
    await a.locator('#nt-list .nt-new').nth(1).waitFor();
    assert.ok(!(await a.textContent('#nt-list')).includes('Tin nhắn riêng'));
    await a.locator('#toast-container>div').first().waitFor({state:'hidden'});
    await shot(a,'inbox');
    for(const width of [390,320]){
      await a.setViewportSize({width,height:680});
      assert.ok(await a.evaluate(()=>document.documentElement.scrollWidth<=innerWidth &&
        document.getElementById('nt-dialog').scrollWidth<=document.getElementById('nt-dialog').clientWidth));
      if(width===390) await shot(a,'mobile');
    }
    await a.click('#nt-mark');
    await count(a,0);
    await a.locator('#nt-list .nt-read').nth(1).waitFor();
    await a.locator('#nt-list').getByText('Mở Tin nhắn').first().click();
    await a.waitForSelector('#view-negotiation');
    await a.setViewportSize({width:1440,height:920});
    await logout(a);
    await login(a,{email:'admin1@example.test',password:'TrangThai123'});
    await a.click('#header-admin-btn');
    await a.click('#risk-open');
    const alert=a.locator('#risk-list>li').filter({hasText:owner.email});
    await alert.getByText('Chung hộp thư').waitFor();
    await a.locator('#toast-container>div').first().waitFor({state:'hidden'});
    await shot(a,'admin');
    await a.setViewportSize({width:320,height:740});
    assert.ok(await a.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
    await a.setViewportSize({width:1440,height:920});
    // Đã xem, rồi bỏ qua kèm lý do. Mỗi cảnh báo chuyển đúng mục.
    await alert.getByText('Đã xem').click();
    await alert.waitFor({state:'detached'});
    await a.click('#risk-seen');
    await alert.getByLabel('Lý do bỏ qua').fill('Hai tài khoản thử của cùng một bạn');
    await alert.getByText('Bỏ qua').click();
    await alert.waitFor({state:'detached'});
    await a.click('#risk-dismissed');
    await alert.getByText('Lý do: Hai tài khoản thử của cùng một bạn').waitFor();
    await logout(a);
    await login(a,worker);
    assert.ok(!await a.isVisible('#header-admin-btn'));
    assert.ok(!(await a.textContent('#risk-list')).includes(owner.email));
    await a.click('#nt-bell');
    await a.locator('#nt-list .nt-read').first().waitFor();
    assert.equal(await a.locator('#nt-list li').count(),1);
    assert.deepEqual(errors,[]);
    console.log('PASS F15 two live inboxes, unread/read-all, XSS, privacy, navigation, admin-only dashboard, 320/390/1440px');
  } catch(e) {
    console.error(errors);
    for(const [i,page] of pages.entries()) await shot(page,'error-'+i);
    throw e;
  } finally {
    await Promise.all(pages.map(p=>p.close()));
  }
};
