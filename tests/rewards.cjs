'use strict';
// F05: cách vẽ và gửi của rewards.js, không cần trình duyệt. Chạy: node --test tests/rewards.cjs
const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs'), vm = require('node:vm'), crypto = require('node:crypto');
const source = fs.readFileSync('src/main/resources/static/rewards.js','utf8');

class Node {
  constructor(type) { this.type = type; this.children = []; this.text = ''; this.classList = {toggle() {}}; }
  set textContent(text) { this.text = String(text); }
  get textContent() { return [this.text, ...this.children.map(c => c.textContent)].join(' ').trim(); }
  set innerHTML(html) { throw new Error('Không được dùng innerHTML: ' + html); }
  append(...nodes) { this.children.push(...nodes); }
  replaceChildren(...nodes) { this.children = nodes; this.text = ''; }
  buttons() { return this.type === 'button' ? [this] : this.children.flatMap(c => c.buttons()); }
}
const gift = {id:'g1', name:'Cốc <img src=x>', description:'', cost:30, stock:2, perMember:1, mine:0, expiresAt:null, active:true, redeemed:0};
const voucher = {id:'v1', name:'Cốc', code:'E4CD8ABDCB', status:'ISSUED', cost:30, createdAt:'2026-12-27T05:00:00Z', memberName:'Hân', reason:null};

// answer: máy chủ giả cho lệnh ghi. said: câu trả lời hộp thoại, null là bấm Hủy.
function setup({answer = async () => voucher, said = 'Cốc bị vỡ khi vận chuyển', coins = 48, items = [gift]} = {}) {
  const nodes = {}, el = id => nodes[id] ??= Object.assign(new Node('div'),{elements:{code:{value:''}}, reset() {}});
  const sent = [], server = {coins, items, vouchers:[]};
  const api = async (path, method, data, binary, headers) => {
    if (method) { sent.push({path, method, data, key:headers?.['Idempotency-Key']}); return answer(server,sent.at(-1)); }
    return path === 'rewards' ? {coins:server.coins, items:server.items} : path === 'admin/rewards' ? server.items : server.vouchers;
  };
  const ctx = {document:{getElementById:el, createElement:type => new Node(type)}, crypto:{randomUUID:() => crypto.randomUUID()},
    confirm:() => said !== null, prompt:() => said, Intl, TypeError, Date};
  vm.runInNewContext(source + ';this.rewards = createRewards(api, async () => {});',Object.assign(ctx,{api}));
  const press = async (id, index = 0) => { el(id).buttons()[index].onclick(); await idle(); };
  return {rewards:ctx.rewards, el, sent, server, press};
}
const idle = () => new Promise(done => setTimeout(done,5));
const offline = async () => { throw new TypeError('Failed to fetch'); };

test('Nút đổi quà theo số TimeCoin và số lần đã đổi, tên có thẻ HTML chỉ là chữ', async () => {
  const {rewards, el} = setup({coins:30, items:[gift, {...gift, cost:31}, {...gift, mine:1}]});
  await rewards.load();
  const [ok, poor, full] = el('gift-list').buttons();
  assert.deepEqual([ok.disabled, poor.disabled, full.disabled],[false,true,true]);
  assert.deepEqual([ok, poor, full].map(b => b.textContent),['Đổi 30 TimeCoin','Giá 31, còn thiếu 1','Bạn đã đổi đủ số lần']);
  assert.match(el('gift-list').textContent,/Cốc <img src=x>/);
  assert.equal(el('gift-coins').textContent,'30 TimeCoin');
});

test('Mất mạng thì bấm lại gửi đúng khóa cũ, máy chủ trả lời rồi thì dùng khóa mới', async () => {
  const replies = [offline, offline, async () => { throw Object.assign(new Error('Quà đã hết.'),{status:409}); }, async () => voucher];
  const {rewards, el, sent, press} = setup({answer:() => replies.shift()()});
  await rewards.load();
  for (let i = 0; i < 4; i++) {
    await press('gift-list');
    if (i === 0) assert.match(el('gift-status').textContent,/bấm lại, bạn không bị trừ hai lần/);
    if (i === 2) assert.equal(el('gift-status').textContent,'Quà đã hết.');
  }
  assert.equal(sent[0].path,'rewards/g1/redeem');
  assert.equal(sent[1].key,sent[0].key);
  assert.equal(sent[2].key,sent[0].key);
  assert.notEqual(sent[3].key,sent[0].key);
});

test('Mất mạng sau khi máy chủ đã đổi: phiếu hiện ra thì lần bấm sau là lần đổi mới', async () => {
  const {rewards, sent, press} = setup({items:[{...gift, perMember:2}], answer:(server, {key}) => {
    server.vouchers.push({...voucher, id:key});
    return offline();
  }});
  await rewards.load();
  await press('gift-list');
  await press('gift-list');
  assert.notEqual(sent[1].key,sent[0].key);
});

test('Bấm liền hai lần chỉ gửi một lệnh, bấm Hủy ở hộp thoại thì không gửi', async () => {
  const twice = setup();
  await twice.rewards.load();
  const [b] = twice.el('gift-list').buttons();
  b.onclick(); b.onclick();
  await idle();
  assert.equal(twice.sent.length,1);

  const no = setup({said:null});
  no.server.vouchers = [voucher];
  await no.rewards.loadAdmin();
  await no.press('gift-admin-list',0);
  await no.press('gift-admin-vouchers',0);
  await no.press('gift-admin-vouchers',1);
  await no.rewards.load();
  await no.press('gift-list');
  assert.equal(no.sent.length,0);
});

test('Đăng xuất trong lúc chờ: không vẽ gì của tài khoản cũ, tài khoản sau bấm được ngay', async () => {
  let finish;
  const {rewards, el, sent, press} = setup({answer:() => new Promise(done => finish = () => done(voucher))});
  await rewards.load();
  await press('gift-list');
  const loading = rewards.load();
  rewards.reset();
  el('gift-list').replaceChildren();
  finish();
  await loading;
  await idle();
  assert.equal(el('gift-list').textContent,'');
  assert.equal(el('gift-status').textContent,'');
  await rewards.load();
  await press('gift-list');
  assert.equal(sent.length,2);
  assert.notEqual(sent[1].key,sent[0].key);
});

test('Quản trị: số gửi dạng số, giờ gửi dạng UTC, hủy phiếu kèm lý do và khóa', async () => {
  const {rewards, el, sent, server, press} = setup();
  server.vouchers = [voucher, {...voucher, id:'v2', status:'USED'}];
  const field = value => ({value});
  el('gift-form').elements = {name:field('Bút'), description:field(''), cost:field('5'), stock:field('10'),
    perMember:field('1'), expiresAt:field('2030-01-31T17:00')};
  await rewards.loadAdmin();
  assert.equal(el('gift-admin-vouchers').buttons().length,2); // phiếu đã trao không còn nút
  el('gift-form').onsubmit();
  await idle();
  await press('gift-admin-vouchers',1);
  assert.deepEqual(JSON.parse(JSON.stringify(sent[0].data)),{name:'Bút', description:'', cost:5, stock:10, perMember:1,
    expiresAt:new Date('2030-01-31T17:00').toISOString()});
  assert.equal(sent[1].path,'admin/redemptions/v1/cancel');
  assert.equal(sent[1].data.reason,'Cốc bị vỡ khi vận chuyển');
  assert.ok(sent[1].key);
});
