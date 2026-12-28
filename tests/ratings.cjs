'use strict';
// F07: cách vẽ và gửi của ratings.js, không cần trình duyệt. Chạy: node --test tests/ratings.cjs
const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs'), vm = require('node:vm');
const source = fs.readFileSync('src/main/resources/static/ratings.js','utf8');

class Node {
  constructor(tag) { this.tag = tag; this.children = []; this.text = ''; this.parent = null; this.value = ''; }
  set textContent(text) { this.text = String(text); }
  get textContent() { return [this.text, ...this.children.map(c => c.textContent)].join(' ').trim(); }
  set innerHTML(html) { throw new Error('Không được dùng innerHTML: ' + html); }
  setAttribute(name, value) { this[name] = value; }
  append(...nodes) { for (const n of nodes) { n.parent = this; this.children.push(n); } }
  replaceChildren(...nodes) { this.children.forEach(c => c.parent = null); this.children = []; this.append(...nodes); }
  replaceWith(other) { const list = this.parent.children; other.parent = this.parent; list[list.indexOf(this)] = other; this.parent = null; }
  scrollIntoView() { this.scrolled = true; }
  get isConnected() { return this.tag === 'body' || !!this.parent?.isConnected; }
  all(tag) { return this.children.flatMap(c => [...(c.tag === tag ? [c] : []), ...c.all(tag)]); }
  button(text) { return this.all('button').find(b => b.text === text && !b.hidden); }
}
class FormData {
  constructor(form) { this.fields = [...form.all('input'), ...form.all('textarea')].filter(f => !f.type || f.checked); }
  getAll(name) { return this.fields.filter(f => f.name === name).map(f => String(f.value)); }
  get(name) { return this.getAll(name)[0] ?? null; }
}
const deal = {contractId:'c1', title:'Sửa API', partnerName:'Lê Thu Hà', role:'WORKER', due:'2027-01-10T07:00:00Z', answered:false};
const rating = {id:'r1', role:'WORKER', stars:4, tags:'Đúng giờ', comment:'Code gọn <img src=x>', hidden:false, createdAt:'2026-12-27T07:00:00Z',
  title:'Sửa API', partnerName:'Trần Hải Đăng', visible:true, due:deal.due, skill:'Java'};
const idle = () => new Promise(done => setTimeout(done,5));

// pages: câu trả lời theo đường dẫn, không có thì là danh sách rỗng. answer: máy chủ giả cho lệnh ghi.
function setup({pages = {}, answer = async () => null, admin = false, yes = true} = {}) {
  const sent = [], asked = [], body = new Node('body'), host = new Node('div');
  body.append(host);
  const api = async (path, method, data) => {
    if (method) { sent.push({path, method, data:JSON.parse(JSON.stringify(data))}); return answer(sent.length); }
    asked.push(path);
    const page = pages[path.replace(/\?page=0$/,'')];
    if (page instanceof Error) throw page;
    return page ?? [];
  };
  const ctx = {document:{createElement:tag => new Node(tag)}, FormData, Intl, TypeError, Date, Set, Promise, confirm:() => yes, api, isAdmin:() => admin};
  vm.runInNewContext(source + ';this.ratings = createRatings(api, () => "me", isAdmin);',ctx);
  return {ratings:ctx.ratings, host, sent, asked, pages, offline:() => new ctx.TypeError('Failed to fetch')};
}
const conflict = text => Object.assign(new Error(text),{status:409});
function fill(host, stars, comment, ...tags) {
  for (const input of host.all('input')) input.checked = input.type === 'radio' ? input.value === stars : tags.includes(input.value);
  host.all('textarea')[0].value = comment;
}
const submit = async host => { host.all('form')[0].onsubmit({preventDefault() {}}); await idle(); };

test('Danh sách điểm nổi bật ở trang và ở máy chủ giống nhau', () => {
  const tags = text => text.match(/TAGS =[^;]*;/)[0].match(/['"][^'"]+['"]/g).map(s => s.slice(1,-1));
  assert.deepEqual(tags(source),tags(fs.readFileSync('src/main/java/vn/edu/timebank/trust/domain/Rating.java','utf8')));
});

test('Gửi số sao dạng số, tải lại rồi báo đã gửi. Bấm liền hai lần chỉ gửi một lần', async () => {
  const {ratings, host, sent, pages} = setup({pages:{'me/ratings/waiting':[deal]}});
  await ratings.load(host,'c1'); // mở sẵn biểu mẫu của hợp đồng c1
  fill(host,4,'Làm việc đúng hẹn','Đúng giờ','Nhiệt tình');
  pages['me/ratings/waiting'] = [];
  const form = host.all('form')[0];
  form.onsubmit({preventDefault() {}});
  form.onsubmit({preventDefault() {}});
  await idle();
  assert.deepEqual(sent,[{path:'contracts/c1/rating', method:'POST', data:{stars:4, tags:['Đúng giờ','Nhiệt tình'], comment:'Làm việc đúng hẹn'}}]);
  assert.match(host.textContent,/Đã gửi đánh giá cho Lê Thu Hà\./);
  assert.match(host.textContent,/Không có hợp đồng nào chờ bạn đánh giá/);
});

test('Mất mạng thì giữ nguyên biểu mẫu để gửi lại. Đã gửi từ trước thì tải lại và nói rõ', async () => {
  const replies = [];
  const {ratings, host, sent, pages, offline} = setup({pages:{'me/ratings/waiting':[deal]}, answer:async () => { throw replies.shift(); }});
  replies.push(offline(),conflict('Bạn đã đánh giá hợp đồng này rồi.'));
  await ratings.load(host,'c1');
  fill(host,5,'Làm việc đúng hẹn');
  await submit(host);
  assert.match(host.all('form')[0].textContent,/Mất kết nối/);
  assert.equal(host.all('textarea')[0].value,'Làm việc đúng hẹn');
  pages['me/ratings/waiting'] = [];
  await submit(host);
  assert.equal(sent.length,2);
  assert.equal(host.all('form').length,0);
  assert.match(host.textContent,/Bạn đã đánh giá hợp đồng này rồi\./);
});

test('Đã sang trang khác hoặc đăng xuất thì câu trả lời tới muộn không vẽ và không gọi máy chủ nữa', async () => {
  let finish;
  const {ratings, host, asked} = setup({pages:{'me/ratings/waiting':[deal]}, answer:() => new Promise(done => finish = done)});
  await ratings.load(host,'c1');
  fill(host,5,'Làm việc đúng hẹn');
  await submit(host);
  host.replaceChildren();
  const calls = asked.length;
  finish(null);
  await idle();
  assert.equal(asked.length,calls);
  assert.equal(host.textContent,'');
});

test('Đánh giá còn ẩn thì nói rõ khi nào hiện, chữ có thẻ HTML chỉ là chữ, một phần lỗi không làm hỏng phần khác', async () => {
  const {ratings, host} = setup({pages:{'me/ratings/sent':[{...rating, visible:false}], 'me/ratings/received':[{...rating, hidden:true, comment:null, tags:''}],
    'members/me/reputation':[{role:'WORKER', ratings:3, stars:4.6666}], 'me/ratings/waiting':new Error('Hệ thống đang bận.')}});
  await ratings.load(host,'');
  assert.match(host.textContent,/Code gọn <img src=x>[\s\S]*Đối tác chưa thấy/);
  assert.match(host.textContent,/Nhận xét đã bị quản trị viên ẩn/);
  assert.match(host.textContent,/Khi là người làm: 4,7 ★ \(3 người đánh giá\)/);
  assert.match(host.textContent,/Hệ thống đang bận/);
  assert.equal(host.all('img').length,0);
  assert.equal(host.all('span').find(s => s.text === '★★★★☆')['aria-label'],'4 trên 5 sao, Tốt');
});

test('Xem thêm: lấy trang sau, bỏ dòng trùng do có đánh giá mới xen vào, lỗi thì bấm thử lại', async () => {
  const many = Array.from({length:22},(_,n) => ({...rating, id:'r' + n, comment:'Nhận xét số ' + n}));
  const {ratings, host, asked, pages} = setup({pages:{'members/x/ratings':many.slice(0,21), 'members/x/ratings?page=1':new Error('Hệ thống đang bận.')}});
  await ratings.profile(host,'x');
  assert.equal(host.all('small').length,20);
  host.button('Xem thêm').onclick();
  await idle();
  pages['members/x/ratings?page=1'] = many.slice(19);
  host.button('Thử lại').onclick();
  await idle();
  assert.deepEqual(asked.slice(-2),['members/x/ratings?page=1','members/x/ratings?page=1']);
  assert.equal(host.all('small').length,22);
  assert.equal(host.all('button').filter(b => !b.hidden).length,0);
});

test('Chỉ quản trị viên có nút ẩn, không có ở hồ sơ của chính mình. Bấm Hủy ở hộp thoại thì không gửi', async () => {
  const pages = {'members/x/ratings':[rating,{...rating, id:'r2', comment:null}], 'members/me/ratings':[rating]};
  const user = setup({pages});
  await user.ratings.profile(user.host,'x');
  assert.equal(user.host.button('Ẩn nhận xét'),undefined);

  const no = setup({pages, admin:true, yes:false});
  await no.ratings.profile(no.host,'x');
  no.host.button('Ẩn nhận xét').onclick();
  await idle();
  assert.equal(no.sent.length,0);
  await no.ratings.profile(no.host,'me');
  assert.equal(no.host.button('Ẩn nhận xét'),undefined);

  const admin = setup({pages, admin:true});
  await admin.ratings.profile(admin.host,'x');
  assert.equal(admin.host.all('button').filter(b => b.text === 'Ẩn nhận xét').length,1); // đánh giá không có chữ thì không có gì để ẩn
  admin.pages['members/x/ratings'] = [{...rating, comment:null, hidden:true}];
  admin.host.button('Ẩn nhận xét').onclick();
  await idle();
  assert.deepEqual(admin.sent,[{path:'admin/ratings/r1/hidden', method:'PUT', data:{hidden:true}}]);
  admin.host.button('Hiện lại nhận xét').onclick();
  await idle();
  assert.deepEqual(admin.sent[1].data,{hidden:false});
});

test('Danh sách chờ đánh giá lỗi thì trang Kí quỹ coi như không có', async () => {
  const broken = setup({pages:{'me/ratings/waiting':new Error('x')}});
  assert.equal((await broken.ratings.waiting()).length,0);
  const fine = setup({pages:{'me/ratings/waiting':[deal]}});
  assert.deepEqual([...await fine.ratings.waiting()],['c1']);
});
