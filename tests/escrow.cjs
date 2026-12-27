'use strict';
// V37-06: chỉ báo hạn 48 giờ cho khoản thật sự có hạn, khoản duyệt tay phải nói rõ. Chạy: node --test tests/escrow.cjs
const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs'), vm = require('node:vm');

const fake = () => ({textContent:'', children:[], append(...c){ this.children.push(...c); }, replaceChildren(...c){ this.children = c; },
  setAttribute(){}, get childNodes(){ return this.children; }});
const text = n => typeof n === 'string' ? n : [n.textContent, ...n.children.map(text)].join(' ');

async function screen(...rows) {
  const list = fake();
  const ctx = {Intl, Date, JSON, Object, Infinity, crypto, showToast(){}, setInterval(){},
    document:{createElement:fake, getElementById:id => id === 'escrow-list' ? list : null},
    loadPages: async (api, path) => ({rows:rows.filter(r => !path.includes('SUBMITTED') || r.state === 'SUBMITTED'), more:false})};
  vm.runInNewContext(fs.readFileSync('src/main/resources/static/escrow.js','utf8'), ctx);
  await ctx.createEscrowWorkspace(async () => ({balance:50, creditLimit:0}), async () => {}).load();
  return text(list);
}
let next = 0;
const item = (autoReleaseAt, more = {}) => ({submissionId:'s' + ++next, contractId:'c', jobTitle:'Việc', partnerName:'B', employer:true, amount:20,
  state:'SUBMITTED', penalty:0, paidPenalty:0, offline:false, autoReleaseAt, actions:[], terms:'{}', termsHash:null, startsAt:null, ...more});
const timed = () => item('2026-12-27T03:00:00Z'), manual = () => item(null);

test('Chỉ có khoản duyệt tay: không được nói sẽ tự giải ngân sau 48 giờ', async () => {
  const s = await screen(manual());
  assert.match(s, /Có 1 kết quả chờ bạn duyệt/);
  assert.match(s, /1 khoản chỉ giải ngân khi bạn duyệt/);
  assert.doesNotMatch(s, /48 giờ/);
});

test('Chỉ có khoản có hạn: báo hạn 48 giờ', async () => {
  const s = await screen(timed(), timed());
  assert.match(s, /Có 2 kết quả chờ bạn duyệt/);
  assert.match(s, /2 khoản tự giải ngân sau 48 giờ/);
  assert.doesNotMatch(s, /chỉ giải ngân khi bạn duyệt/);
});

test('Danh sách hỗn hợp: đếm riêng từng loại', async () => {
  const s = await screen(timed(), manual(), timed());
  assert.match(s, /Có 3 kết quả chờ bạn duyệt/);
  assert.match(s, /2 khoản tự giải ngân sau 48 giờ/);
  assert.match(s, /1 khoản chỉ giải ngân khi bạn duyệt/);
});

test('Người làm và khoản đã xong thì không hiện lời nhắc duyệt', async () => {
  assert.doesNotMatch(await screen(item(null,{employer:false}), item(null,{state:'RELEASED'})), /chờ bạn duyệt/);
});
