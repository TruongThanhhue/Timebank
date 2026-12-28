// V50 trên giao diện thật: gợi ý lúc đăng ký, ảnh hồ sơ và CV, việc làm gộp việc ở gần, câu gợi ý trong chat, chứng chỉ công khai.
const assert = require('node:assert/strict');
const path = require('node:path');
const {randomUUID} = require('node:crypto');
const {kit,poster,logout} = require('./helper.cjs');

module.exports = async (browser, origin, runtime) => {
  assert.equal(process.env.BUSINESS_DB_USER,'tb_app_test');
  const pages = [], failures = [], run = randomUUID().slice(0,4), title = 'Nấu tiệc '+run;
  const shot = (p,name) => p.screenshot({path:path.join(runtime,'v50-'+name+'.png')});
  const {press,says,call,signIn,member,open,phones} = kit(browser,origin,pages,failures,{latitude:21.0372,longitude:105.7825,accuracy:35});
  const profile = async (p,tab) => {
    await p.click('#header-profile-btn');
    await p.click('#account-menu [data-arg=profile]');
    if (tab) await p.click('#'+tab+'-tab');
  };
  try {
    // Đăng ký: chọn kỹ năng theo nhóm và tùy chọn gợi ý. Muốn đổi thì vào Cài đặt, mục Mở rộng.
    const a = await open(), email = 'ho-so-'+randomUUID()+'@example.test';
    await a.click('#auth-tab-register');
    await a.locator('#reg-skill-chips strong').getByText('Đời sống').waitFor();
    assert.ok(await a.locator('.reg-skill-btn').count() >= 68);
    await a.fill('#reg-name','Lê Hồ Sơ');
    await a.fill('#reg-email',email);
    await a.fill('#reg-pass','TrangThai123');
    await a.fill('#reg-pass2','TrangThai123');
    await press(a.locator('#reg-skill-chips'),'Nấu ăn');
    await a.selectOption('#reg-preferred','cooking');
    await a.check('#reg-showEmployer');
    await a.locator('#reg-tips').scrollIntoViewIfNeeded();
    await shot(a,'dang-ky');
    await a.click('#form-register [type=submit]');
    await says(a,'#prof-preferred','Nấu ăn');
    await says(a,'#prof-skills-list','Nấu ăn · 1/5');
    await press(a.locator('#view-profile'),'Đổi');
    assert.ok(await a.isVisible('#preferred') && await a.isChecked('#showEmployer'));
    assert.equal(await a.inputValue('#preferred'),'cooking');
    await a.click('#header-settings-btn');

    // Ảnh đại diện, ảnh bìa và CV: xem trước, bấm Lưu mới gửi, đăng xuất rồi vào lại vẫn còn.
    const picture = {name:'anh.png',mimeType:'image/png',buffer:await a.screenshot()};
    const cv = {name:'cv.pdf',mimeType:'application/pdf',buffer:await a.pdf()};
    await profile(a);
    assert.equal(await a.textContent('#prof-avatar'),'LS');
    await press(a,'Chỉnh sửa hồ sơ');
    await a.setInputFiles('#pf-avatar-file',{name:'x.png',mimeType:'image/png',buffer:Buffer.from('không phải ảnh')});
    await says(a,'#pf-note','Không đọc được ảnh này');
    await a.setInputFiles('#pf-cv-file',picture);
    await says(a,'#pf-note','CV phải là tệp PDF');
    await a.setInputFiles('#pf-avatar-file',picture);
    await a.locator('#pf-avatar img').waitFor();
    await a.setInputFiles('#pf-cover-file',picture);
    await a.locator('#pf-cover img').waitFor();
    await a.setInputFiles('#pf-cv-file',cv);
    await says(a,'#pf-cv','cv.pdf');
    assert.equal(await a.locator('#prof-avatar img').count(),0,'chưa bấm Lưu thì chưa đổi');
    await phones(a,'#edit-profile-modal');
    await shot(a,'chinh-sua');
    await press(a,'Lưu thay đổi');
    for (const id of ['#prof-avatar img','#header-avatar-initials img','#prof-cover img']) await a.locator(id).waitFor();
    await shot(a,'ho-so');
    await phones(a,'#view-profile');
    await logout(a);
    assert.equal(await a.locator('#prof-avatar img').count(),0);
    await a.fill('#login-email',email);
    await a.fill('#login-password','TrangThai123');
    await a.click('#form-login [type=submit]');
    await a.locator('#prof-cover img').waitFor();
    await press(a,'Chỉnh sửa hồ sơ');
    await says(a,'#pf-cv','Đã có CV');
    await press(a.locator('#edit-form'),'Gỡ ảnh bìa');
    await press(a,'Lưu thay đổi');
    await a.locator('#prof-cover img').waitFor({state:'detached'});
    const me = await signIn({email,password:'TrangThai123'});

    // Một mục Việc làm duy nhất, trong đó có Việc ở gần. Đăng tin được ngay từ bản đồ.
    const boss = await signIn(poster()), b = await open(boss);
    assert.equal(await b.locator('nav [data-nav=nearby],nav [data-nav=review]').count(),0);
    await b.click('[data-nav="post"]');
    await b.click('#jb-tabs [data-tab=nearby]');
    await b.locator('#nearby-map.leaflet-container').waitFor();
    await b.click('#jb-create');
    await b.fill('#jb-post [name=title]',title);
    await b.fill('#jb-post [name=description]','Nấu sáu món cho 20 khách, bắt đầu từ 8 giờ sáng.');
    await b.selectOption('#jb-post [name=skillCode]','cooking');
    await b.selectOption('#jb-post [name=workMode]','OFFLINE');
    await b.click('#jb-here');
    await says(b,'#jb-place-text','sai số 35 m');
    await b.fill('#jb-post [name=price]','40');
    await b.fill('#jb-post [name=maxApplicants]','1');
    await b.click('#jb-save');
    await b.locator('#jb-results').getByText(title,{exact:true}).waitFor();
    assert.equal(await b.getAttribute('#jb-tabs [data-tab=posts]','aria-pressed'),'true');
    assert.deepEqual(await b.locator('#jb-filter [name=state] option').allTextContents(),['Mọi trạng thái','Đang nhận đơn','Đã đóng','Hết hạn']);

    await a.click('[data-nav="post"]');
    const card = a.locator('#jb-results article').filter({hasText:title});
    await card.getByRole('button',{name:'Ứng tuyển'}).waitFor();
    await a.click('#jb-tabs [data-tab=nearby]');
    const near = a.locator('#nearby-jobs-list article').filter({hasText:title});
    await press(near,'Chi tiết');
    await a.locator('#jb-dialog').getByText('Nấu sáu món').waitFor();
    assert.ok(await a.isVisible('#view-nearby'),'xem chi tiết mà không rời bản đồ');
    await shot(a,'viec-o-gan');
    await a.click('#jb-dismiss');
    await phones(a,'#view-nearby');
    await a.click('#jb-tabs [data-tab=board]');

    // Thương lượng từ Việc làm: có câu gợi ý, gửi kèm CV và kỹ năng trong tin nhắn đầu tiên.
    await press(card,'Thương lượng');
    const text = a.locator('#ng-chat [name=text]');
    await press(a.locator('#ng-tips'),'Hỏi chi tiết công việc');
    await press(a.locator('#ng-tips'),'Hỏi chi tiết công việc');
    await press(a.locator('#ng-tips'),'Thương lượng giá');
    assert.equal((await text.inputValue()).match(/công việc cụ thể/g).length,1);
    assert.match(await text.inputValue(),/^Chào .*Mức 40 TimeCoin/);
    await press(a.locator('#ng-tips'),'Gửi CV và kỹ năng');
    await shot(a,'chat-goi-y');
    await phones(a,'#view-negotiation');
    await a.click('#ng-chat [type=submit]');
    await a.locator('#ng-messages .ng-profile').getByText('Kỹ năng: Nấu ăn 1/5').waitFor();
    assert.equal(await a.getAttribute('#ng-tips [aria-pressed]','aria-pressed'),'false','chỉ gửi kèm một lần');

    await b.click('[data-nav="chat"]');
    await press(b.locator('#ng-rooms'),'Lê Hồ Sơ Bạn thuê • '+title).catch(() => b.locator('#ng-rooms button').first().click());
    const sent = b.locator('#ng-messages .ng-profile');
    const [file] = await Promise.all([b.waitForEvent('download'),press(sent,'Tải CV')]);
    assert.equal(file.suggestedFilename(),'cv.pdf');
    await b.locator('#ng-rooms .pf-avatar img').first().waitFor();
    assert.deepEqual(await b.locator('#ng-tips button').allTextContents(),['Hỏi kinh nghiệm','Hỏi thời gian','Thương lượng giá']);
    await shot(b,'chat-ho-so');
    await press(sent,'Xem hồ sơ');
    await b.locator('#member-initial img').waitFor();
    await says(b,'#member-work','Chưa hoàn thành công việc nào.');
    await b.click('#member-close');

    // Đủ suất thì tin hiện "Đã đóng" kèm lý do, nằm trong bộ lọc Đã đóng.
    const c = await open(await member('khac'));
    await c.click('[data-nav="post"]');
    await c.selectOption('#jb-filter [name=state]','CLOSED');
    const full = c.locator('#jb-results article').filter({hasText:title});
    await full.getByText('Đã đủ đơn chờ xét').waitFor();
    assert.ok(await full.getByText('Đã đóng',{exact:true}).isVisible());
    assert.equal(await full.getByRole('button',{name:'Thương lượng'}).count(),0);

    // Hồ sơ của người khác: việc đã đăng, đánh giá nhận được và đã viết.
    await press(full,await full.locator('.jb-line .jb-link').textContent());
    await c.locator('#member-work').getByText(title).waitFor();
    await says(c,'#member-rating','Đã đánh giá người khác');
    await phones(c,'#member-sheet');
    await shot(c,'thanh-vien');
    await c.click('#member-close');

    // Chứng chỉ: lưu công khai, chuyển qua lại ngay trên từng dòng.
    await profile(a,'credentials');
    assert.equal(await a.locator('#doc-level').count(),0);
    await a.setInputFiles('#doc-file',picture);
    await a.fill('#doc-title','Bằng nấu ăn '+run);
    await a.selectOption('#doc-skill','cooking');
    await a.locator('.doc-who').getByText('Công khai').click();
    await a.locator('#doc-save:enabled').click();
    const row = a.locator('#doc-list .doc-row').filter({hasText:'Bằng nấu ăn '+run}), flip = row.getByRole('switch');
    await says(a,'#doc-message','Đã lưu và công khai');
    assert.equal(await flip.getAttribute('aria-checked'),'true');
    await shot(a,'chung-chi');
    await phones(a,'#view-profile');
    const cards = async () => {
      const r = await fetch(origin+'/api/v1/profiles/'+me.id+'/credentials',{headers:{Authorization:'Bearer '+boss.jwt}});
      return (await r.json()).items;
    };
    assert.deepEqual((await cards()).map(i => [i.title,i.level,i.pages]),[['Bằng nấu ăn '+run,null,0]]);
    await flip.click();
    await row.getByText('Riêng tư').waitFor();
    assert.equal((await cards()).length,0);
    await flip.click();
    await row.getByText('Công khai').waitFor();
    await sent.waitFor();
    await press(sent,'Xem hồ sơ');
    await b.locator('.member-cert').getByText('Nấu ăn · Chưa xác minh').waitFor();
    await b.click('#member-close');

    // Hồ sơ của mình: công việc, đánh giá và đơn tố cáo đều mở từ đây.
    await profile(b,'work');
    await b.locator('#profile-work').getByText(title).click();
    await b.locator('#jb-dialog').getByText('Nấu sáu món').waitFor();
    await b.click('#jb-dismiss');
    await profile(b,'rating');
    await b.locator('#profile-rating').getByText('Điểm uy tín của bạn').waitFor();
    await phones(b,'#view-profile');
    await shot(b,'danh-gia');
    await press(b.locator('#view-profile'),'Tố cáo');
    await b.locator('#view-disputes h1').getByText('Tố cáo',{exact:true}).waitFor();
    assert.equal(await b.locator('#view-disputes').getByText('Đánh giá đối tác').count(),0);

    assert.deepEqual(failures,[]);
    console.log('PASS V50: gợi ý lúc đăng ký, ảnh hồ sơ, CV, việc ở gần trong Việc làm, câu gợi ý trong chat, chứng chỉ công khai, 320/390/1440px');
  } finally { await Promise.all(pages.map(p => p.close())); }
};
