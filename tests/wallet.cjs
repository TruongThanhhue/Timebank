'use strict';
// V36-06: chọn ngày sai chỉ làm lỗi sao kê, số dư và tiền đang khóa vẫn hiện. Chạy: node --test tests/wallet.cjs
const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs'), vm = require('node:vm');

function setup(failStatement = false) {
  const nodes = {}, el = id => nodes[id] ??= {value:'', textContent:'', hidden:false, classList:{remove(){}, add(){}}};
  el('tx-filter').value = 'all';
  const state = {}, calls = [];
  const api = async path => {
    calls.push(path);
    if (path === 'me/wallet') return {balance:50, creditLimit:0};
    if (path === 'me/summary') return {held:20, earned:7};
    if (path.startsWith('me/statement')) {
      if (failStatement) throw new TypeError('offline');
      if (new URLSearchParams(path.split('?')[1]).has('from') && el('tx-from').value > el('tx-to').value)
        throw new Error('from phải trước to.');
      return {entries:[], snapshotId:3, nextBeforeId:null, openingBalance:0, closingBalance:50};
    }
    throw new Error(path);
  };
  const ctx = {api, el, state, URLSearchParams, TypeError, Date, showToast(){},
    syncWalletDisplays(){}, renderTransactions(){}};
  const src = fs.readFileSync('src/main/resources/static/identity.js','utf8');
  vm.runInNewContext(src.slice(src.indexOf('let walletRun'), src.indexOf('async function downloadStatement')), ctx);
  return {ctx, el, state, calls};
}

test('Ngày sai: không gọi sao kê, vẫn hiện số dư, báo lỗi ở ô chọn ngày', async () => {
  const {ctx, el, state, calls} = setup();
  el('tx-from').value = '2026-12-25'; el('tx-to').value = '2026-12-23';
  await ctx.loadWallet();
  assert.equal(state.walletCoin, 50);
  assert.equal(state.escrowCoin, 20);
  assert.match(el('tx-status').textContent, /Từ ngày/);
  assert(!calls.some(p => p.startsWith('me/statement')));
});

test('Sửa lại ngày thì sao kê chạy, hai ngày bằng nhau vẫn hợp lệ', async () => {
  const {ctx, el, state} = setup();
  el('tx-from').value = el('tx-to').value = '2026-12-25';
  await ctx.loadWallet();
  assert.equal(el('tx-status').textContent, '');
  assert.equal(state.walletCoin, 50);
  assert.match(el('tx-balance').textContent, /Cuối kỳ 50/);
});

test('Mất mạng ở sao kê thì số dư vẫn giữ, lý do hiện ra', async () => {
  const {ctx, el, state} = setup(true);
  await ctx.loadWallet().catch(() => {});
  assert.equal(state.walletCoin, 50);
  assert.equal(state.escrowCoin, 20);
  assert.match(el('tx-status').textContent, /Mất kết nối/);
});
