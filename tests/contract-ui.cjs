const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const crypto = require('node:crypto');

const escrowCode = fs.readFileSync(
  path.join(__dirname, '..', 'src', 'main', 'resources', 'static', 'escrow.js'),
  'utf8'
);
const navigationCode = fs.readFileSync(
  path.join(__dirname, '..', 'src', 'main', 'resources', 'static', 'navigation.js'),
  'utf8'
);

class FakeElement {
  constructor(tag) {
    this.tagName = tag.toUpperCase();
    this.children = [];
    this.attributes = {};
    this.className = '';
    this.id = '';
    this.type = '';
    this.value = '';
    this.files = [];
    this.hidden = false;
    this.focused = false;
    this._text = '';
    this.dataset = {};
    this._classes = new Set();
    this.classList = {
      add: c => this._classes.add(c),
      remove: c => this._classes.delete(c),
      contains: c => this._classes.has(c),
      toggle: (c, force) => {
        const on = typeof force === 'boolean' ? force : !this._classes.has(c);
        if (on) this._classes.add(c);
        else this._classes.delete(c);
      }
    };
  }
  get childNodes() { return this.children; }
  get textContent() {
    return this._text + this.children.map(c => c.textContent).join('');
  }
  set textContent(val) {
    this.children = [];
    this._text = val == null ? '' : String(val);
  }
  setAttribute(k, v) { this.attributes[k] = String(v); }
  getAttribute(k) { return this.attributes[k]; }
  removeAttribute(k) { delete this.attributes[k]; }
  append(...nodes) {
    for (const n of nodes) if (n != null) this.children.push(n);
  }
  replaceChildren(...nodes) {
    this.children = [];
    this._text = '';
    this.append(...nodes);
  }
  cloneNode() { const copy = new FakeElement(this.tagName); copy.id = this.id; return copy; }
  replaceWith() {}
  focus() { this.focused = true; }
  click() { if (typeof this.onclick === 'function') this.onclick(); }
  findAll(pred, out = []) {
    if (pred(this)) out.push(this);
    for (const c of this.children) if (c instanceof FakeElement) c.findAll(pred, out);
    return out;
  }
}

async function flush() {
  for (let i = 0; i < 8; i++) await new Promise(r => setImmediate(r));
}

// rows: danh sách máy chủ trả về, hoặc hàm dựng danh sách theo giờ máy chủ ở mỗi lần tải.
function mount(rows) {
  const list = () => typeof rows === 'function' ? rows() : rows;
  let clock = Date.now(), tick, loads = 0;
  class Clock extends Date { // đồng hồ của máy đang mở trang
    constructor(...args) { super(...(args.length ? args : [clock])); }
    static now() { return clock; }
  }
  const root = new FakeElement('div');
  root.id = 'escrow-list';
  const postCalls = [];
  const toasts = [];
  const document = {
    createElement: tag => new FakeElement(tag),
    createTextNode: txt => { const e = new FakeElement('#text'); e.textContent = txt; return e; },
    getElementById: id => root.findAll(el => el.id === id)[0] || null
  };
  const api = async (route, method = 'GET', data = null, binary = false, extra = {}) => {
    if (method !== 'GET') {
      postCalls.push({ route, method, data, extra });
      return null;
    }
    if (route === 'me/wallet') return { balance: 100, creditLimit: 0 };
    if (route.startsWith('escrows?state=SUBMITTED')) return list().filter(r => r.state === 'SUBMITTED');
    if (route.startsWith('escrows')) { loads++; return list(); }
    return [];
  };
  const loadPages = async (fn, p) => ({ rows: await fn(p), more: false });
  const sandbox = {
    document,
    loadPages,
    showToast: (msg, type) => toasts.push({ msg, type }),
    crypto,
    URL: { createObjectURL: () => 'blob:test', revokeObjectURL: () => {} },
    Intl, Date: Clock, JSON, Object, Array, Promise, Error, TypeError, String, setTimeout,
    setInterval: run => { tick = run; }
  };
  const createEscrowWorkspace = vm.runInNewContext(escrowCode + '\ncreateEscrowWorkspace;', sandbox);
  const ws = createEscrowWorkspace(api, async () => {});
  const wait = async ms => { clock += ms; tick(); await flush(); }; // để thời gian trôi, không dựng lại màn hình
  return { ws, root, document, postCalls, toasts, wait, loads: () => loads };
}

function mountNavigation(options = {}) {
  const calls = [];
  const elements = new Map();
  const getEl = id => {
    if (!elements.has(id)) {
      const el = new FakeElement('div');
      el.id = id;
      elements.set(id, el);
    }
    return elements.get(id);
  };
  for (const id of [
    'toast-container', 'mobile-menu', 'auth-screen', 'app-shell',
    'preview-note', 'ai-widget-wrapper', 'ai-chat-panel', 'account-menu', 'header-profile-btn', 'jb-top',
    'view-home', 'view-wallet', 'view-events', 'view-admin',
    'view-profile', 'view-jobs', 'view-negotiation', 'view-scheduling'
  ]) getEl(id);

  const mobileToggle = new FakeElement('button');
  const document = {
    createElement: tag => new FakeElement(tag),
    getElementById: id => elements.get(id) || null,
    querySelector: sel => sel.includes('toggleMobileMenu') ? mobileToggle : null,
    querySelectorAll: () => [],
    addEventListener: () => {}
  };
  const identity = {
    loggedIn: () => options.loggedIn !== false,
    loadHome: () => calls.push('loadHome'),
    isAdmin: () => Boolean(options.admin),
    openAuthScreen: () => calls.push('openAuthScreen'),
    denyAdmin: () => calls.push('denyAdmin'),
    loadAdmin: () => calls.push('loadAdmin'),
    loadEscrow: () => calls.push('loadEscrow'),
    reloadEscrow: () => calls.push('reloadEscrow'),
    loadWallet: () => { calls.push('loadWallet'); return Promise.resolve(); },
    loadJobs: () => calls.push('loadJobs'),
    loadNegotiation: () => calls.push('loadNegotiation'),
    loadScheduling: () => calls.push('loadScheduling'),
    start: () => calls.push('start'),
    guest: () => {},
    edit: () => {},
    logout: () => {},
    sendVerification: () => {},
    downloadStatement: () => {},
    closeAccount: () => {},
    login: () => {},
    register: () => {},
    requestReset: () => {},
    resetPassword: () => {},
    saveProfile: () => {},
    savePreferences: () => {},
    addSkill: () => {},
    switchAuthMode: () => {}
  };
  if (options.withF05) {
    identity.loadRewards = () => calls.push('loadRewards');
    identity.loadGiftAdmin = () => calls.push('loadGiftAdmin');
  }

  const noop = () => {};
  const sandbox = {
    document,
    window: { scrollTo: noop, lucide: { createIcons: noop } },
    identity,
    state: { currentView: 'home' },
    initialPreview: { currentView: 'home' },
    nearbyMap: null,
    nearbyMarkersLayer: null,
    nearbyCircle: null,
    structuredClone: v => JSON.parse(JSON.stringify(v)),
    openJobModal: noop,
    closeJobModal: noop,
    startNegotiationFromJob: noop,
    selectCategory: noop,
    focusJobOnMap: noop,
    resetNearbyFilters: noop,
    selectConversation: noop,
    sendNegotiationProposal: noop,
    switchWalletTab: tab => calls.push('uiSwitchWalletTab:' + tab),
    releaseEscrow: noop,
    openDisputeFromEscrow: noop,
    copyVoucherCode: noop,
    clockAll: noop,
    switchReviewTab: noop,
    toggleAiChat: noop,
    askAiQuick: noop,
    acceptProposal: noop,
    toggleRegisterEvent: noop,
    toggleSaveVoucher: noop,
    setRating: noop,
    toggleQuickTag: noop,
    renderHomeJobs: noop,
    renderChatList: noop,
    renderActiveChat: noop,
    renderEscrows: () => calls.push('renderEscrows'),
    renderTransactions: () => calls.push('renderTransactions'),
    renderVouchers: () => calls.push('renderVouchers'),
    renderEvents: () => calls.push('renderEvents'),
    renderSubmittedReviews: noop,
    renderDisputes: noop,
    renderCategoryPills: noop,
    updatePostPreview: noop,
    syncWalletDisplays: noop,
    renderAiMessages: noop,
    updateNearbyFilters: noop,
    initOrUpdateNearbyMap: noop,
    handlePostJobSubmit: noop,
    handleSendPeerMessage: noop,
    handleReviewSubmit: noop,
    handleReportSubmit: noop,
    handleAiSubmit: noop,
    Array, Object, String, Number, Promise, setTimeout
  };
  const exports = vm.runInNewContext(navigationCode + '\n({ navigate, clicks });', sandbox);
  calls.length = 0; // xóa log từ lúc khởi tạo
  return { ...exports, calls, getEl };
}

function item(overrides) {
  return Object.assign({
    submissionId: crypto.randomUUID(),
    contractId: crypto.randomUUID(),
    jobTitle: 'Ôn Java',
    partnerName: 'Đối tác',
    employer: true,
    amount: 30,
    state: 'SUBMITTED',
    penalty: 0,
    paidPenalty: 0,
    offline: false,
    autoReleaseAt: null,
    actions: ['RELEASE', 'FILE', 'DISPUTE'],
    terms: JSON.stringify({ 'Bắt đầu': '09:00 26/12/2026', 'Kết thúc': '11:00 26/12/2026' }),
    termsHash: 'abcdef1234567890',
    startsAt: '2026-12-26T02:00:00Z',
    endsAt: '2026-12-26T04:00:00Z',
    now: '2026-12-26T02:30:00Z'
  }, overrides);
}

test('F14 UI: ba danh sách chờ duyệt (toàn duyệt tay, toàn có hạn, hỗn hợp) hiện đúng số lượng và cảnh báo', async () => {
  // 1. Toàn hồ sơ duyệt thủ công
  const manualOnly = mount([
    item({ autoReleaseAt: null }),
    item({ autoReleaseAt: null })
  ]);
  manualOnly.ws.load();
  await flush();
  const manualText = manualOnly.root.textContent;
  assert.match(manualText, /Có 2 kết quả chờ bạn duyệt: 2 khoản chỉ giải ngân khi bạn duyệt\./);
  assert.doesNotMatch(manualText, /tự giải ngân sau 48 giờ/);
  assert.equal(manualOnly.root.findAll(el => el.tagName === 'ARTICLE').length, 2);

  // 2. Toàn hồ sơ có hạn tự giải ngân 48 giờ
  const timedOnly = mount([
    item({ autoReleaseAt: '2026-12-28T10:00:00Z' }),
    item({ autoReleaseAt: '2026-12-28T12:00:00Z' })
  ]);
  timedOnly.ws.load();
  await flush();
  const timedText = timedOnly.root.textContent;
  assert.match(timedText, /Có 2 kết quả chờ bạn duyệt: 2 khoản tự giải ngân sau 48 giờ nếu bạn không duyệt hoặc mở tranh chấp\./);
  assert.doesNotMatch(timedText, /chỉ giải ngân khi bạn duyệt/);

  // 3. Danh sách hỗn hợp (2 có hạn + 1 duyệt tay của người thuê; 1 bản ghi phía người làm không tính vào nhóm chờ duyệt)
  const mixed = mount([
    item({ autoReleaseAt: '2026-12-28T10:00:00Z' }),
    item({ autoReleaseAt: '2026-12-28T12:00:00Z' }),
    item({ autoReleaseAt: null }),
    item({ employer: false, autoReleaseAt: '2026-12-28T14:00:00Z', actions: [] })
  ]);
  mixed.ws.load();
  await flush();
  const mixedText = mixed.root.textContent;
  assert.match(
    mixedText,
    /Có 3 kết quả chờ bạn duyệt: 2 khoản tự giải ngân sau 48 giờ nếu bạn không duyệt hoặc mở tranh chấp, 1 khoản chỉ giải ngân khi bạn duyệt\./
  );
});

test('F14 UI: mở màn hình một lần, qua giờ hẹn rồi hết khung giờ thì nút tự đổi, nội dung đang nhập còn nguyên', async () => {
  const starts = Date.parse('2026-12-26T02:00:00Z'), ends = starts + 2 * 3600000, iso = ms => new Date(ms).toISOString();
  let server = starts - 60 * 86400000; // giờ máy chủ, khác hẳn đồng hồ của máy đang mở trang. Hẹn xa 60 ngày
  const other = item({ state: 'STARTED', employer: false, actions: ['SUBMIT', 'CANCEL', 'DISPUTE'] });
  const page = mount(() => [other, item({ state: 'HELD', employer: false, offline: true, startsAt: iso(starts), endsAt: iso(ends), now: iso(server),
    actions: server < starts ? ['REFUND'] : server < ends ? ['CHECK_IN', 'REFUND', 'DISPUTE'] : ['REFUND', 'DISPUTE'] })]);
  const pass = ms => { server += ms; return page.wait(ms); };
  const buttons = () => page.root.findAll(el => el.tagName === 'ARTICLE')[1].findAll(el => el.tagName === 'BUTTON').map(el => el.textContent);
  page.ws.load();
  await flush();
  page.root.findAll(el => el.tagName === 'BUTTON' && el.textContent === 'Mở tranh chấp')[0].click(); // mở biểu mẫu ở hợp đồng khác
  await flush();
  const input = page.root.findAll(el => el.tagName === 'INPUT')[0];
  input.value = 'Đang gõ dở lý do';
  page.document.activeElement = input;

  const opened = page.loads();
  await pass(60 * 86400000 - 1);
  assert.deepEqual(buttons(), ['Trả lại toàn bộ']);
  assert.match(page.root.textContent, /Bắt đầu được từ/);
  assert.equal(page.loads(), opened, 'chưa tới mốc thì không tải lại');

  await pass(1);
  assert.deepEqual(buttons(), ['Check-in', 'Trả lại toàn bộ', 'Mở tranh chấp']);
  assert.doesNotMatch(page.root.textContent, /Bắt đầu được từ/);
  assert.equal(page.root.findAll(el => el.tagName === 'INPUT')[0], input, 'vẫn là ô cũ nên chữ, tệp và con trỏ còn nguyên');
  assert.equal(input.focused, true);

  await pass(2 * 3600000);
  assert.deepEqual(buttons(), ['Trả lại toàn bộ', 'Mở tranh chấp']);
  await pass(86400000);
  assert.equal(page.loads(), opened + 2, 'mỗi mốc tải lại đúng một lần');
});

test('F14 UI: tới mốc mà mất mạng thì phút sau tự thử lại, đăng xuất thì thôi', async () => {
  let server = Date.parse('2026-12-26T02:00:00Z'), online = true;
  const page = mount(() => {
    if (!online) throw new TypeError('Failed to fetch');
    return [item({ state: 'HELD', actions: ['CANCEL'], startsAt: new Date(server + 1000).toISOString(), endsAt: null, now: new Date(server).toISOString() })];
  });
  page.ws.load();
  await flush();
  online = false;
  await page.wait(1000);
  assert.match(page.root.textContent, /Mất kết nối/);
  online = true;
  await page.wait(59999);
  assert.match(page.root.textContent, /Mất kết nối/);
  await page.wait(1);
  assert.doesNotMatch(page.root.textContent, /Mất kết nối/);
  page.ws.reset();
  const before = page.loads();
  await page.wait(86400000);
  assert.equal(page.loads(), before);
});

test('F14 UI (H10 & H12): chặn ký tự điều khiển, U+0085, U+FE0F, khoảng trắng Unicode và đếm đúng điểm mã', async () => {
  const contractId = crypto.randomUUID();
  const ctx = mount([
    item({ contractId, state: 'HELD', actions: ['DISPUTE'] })
  ]);
  ctx.ws.load();
  await flush();

  const openBtn = ctx.root.findAll(el => el.tagName === 'BUTTON' && el.textContent === 'Mở tranh chấp')[0];
  assert.ok(openBtn);
  openBtn.click();
  await flush();

  const input = ctx.root.findAll(el => el.tagName === 'INPUT')[0];
  const alert = ctx.root.findAll(el => el.getAttribute('role') === 'alert')[0];
  const confirmBtn = ctx.root.findAll(el => el.tagName === 'BUTTON' && el.textContent === 'Xác nhận')[0];
  assert.ok(input && alert && confirmBtn);

  for (const blank of [
    '',
    '\u00A0'.repeat(12),
    '\u202F'.repeat(12),
    '\u0085'.repeat(10),
    '\uFE0F'.repeat(10),
    '\u200B\u3164'.repeat(6),
    '😀'.repeat(5)
  ]) {
    input.value = blank;
    input.focused = false;
    confirmBtn.click();
    await flush();
    assert.equal(ctx.postCalls.length, 0, 'không được gửi API với lý do không đọc được');
    assert.equal(alert.hidden, false);
    assert.match(alert.textContent, /10 đến 1000/);
    assert.equal(input.focused, true);
  }

  for (const wrongLen of [
    ' \u00A0123456789\u202F ',          // 9 điểm mã
    'a' + '😀'.repeat(8),               // 9 điểm mã (17 đơn vị UTF-16)
    '😀'.repeat(500) + 'a'.repeat(501)  // 1001 điểm mã
  ]) {
    input.value = wrongLen;
    confirmBtn.click();
    await flush();
    assert.equal(ctx.postCalls.length, 0);
    assert.match(alert.textContent, /10 đến 1000/);
  }

  input.oninput();
  assert.equal(alert.hidden, true);

  input.value = '\u00A0\u0085Bài nộp thiếu phần kiểm thử\u202F\uFE0F';
  confirmBtn.click();
  await flush();
  assert.equal(ctx.postCalls.length, 1);
  assert.equal(ctx.postCalls[0].route, 'contracts/' + contractId + '/dispute');
  assert.equal(ctx.postCalls[0].data.reason, 'Bài nộp thiếu phần kiểm thử');
  assert.ok(ctx.postCalls[0].extra['Idempotency-Key']);
});

test('F14 UI: chặn tệp kết quả rỗng hoặc vượt quá 1 MB ngay trên giao diện', async () => {
  const ctx = mount([
    item({ state: 'STARTED', offline: false, actions: ['SUBMIT'] })
  ]);
  ctx.ws.load();
  await flush();

  ctx.root.findAll(el => el.tagName === 'BUTTON' && el.textContent === 'Nộp kết quả')[0].click();
  await flush();

  const input = ctx.root.findAll(el => el.tagName === 'INPUT')[0];
  const alert = ctx.root.findAll(el => el.getAttribute('role') === 'alert')[0];
  const confirmBtn = ctx.root.findAll(el => el.tagName === 'BUTTON' && el.textContent === 'Xác nhận')[0];

  input.files = [{ size: 0 }];
  confirmBtn.click();
  await flush();
  assert.equal(ctx.postCalls.length, 0);
  assert.equal(alert.hidden, false);

  input.files = [{ size: 1048577 }];
  confirmBtn.click();
  await flush();
  assert.equal(ctx.postCalls.length, 0);
  assert.match(alert.textContent, /1 MB/);
});

test('F14 UI (Lỗi A & Lỗi C): quản trị gọi đủ loadGiftAdmin khi có F05 và chuyển tab ví luôn đồng bộ số dư', () => {
  // 1. Có F05: mở Trang quản trị phải gọi cả loadAdmin và loadGiftAdmin; mở Ưu đãi gọi loadRewards
  const withF05 = mountNavigation({ loggedIn: true, admin: true, withF05: true });
  withF05.navigate('admin');
  assert.deepEqual(withF05.calls, ['loadAdmin', 'loadGiftAdmin']);

  withF05.calls.length = 0;
  withF05.navigate('events');
  assert.deepEqual(withF05.calls, ['loadRewards']);
  assert.equal(withF05.getEl('preview-note').hidden, true);

  // 2. Chỉ có F14 (chưa có F05): mở Trang quản trị chỉ gọi loadAdmin, không lỗi JS
  const onlyF14 = mountNavigation({ loggedIn: true, admin: true, withF05: false });
  onlyF14.navigate('admin');
  assert.deepEqual(onlyF14.calls, ['loadAdmin']);

  // 3. Chuyển tab trong Ký quỹ & Ví: quay lại tab hợp đồng phải gọi loadEscrow (tải cả ví lẫn hợp đồng)
  onlyF14.calls.length = 0;
  onlyF14.clicks.switchWalletTab('history');
  assert.deepEqual(onlyF14.calls, ['uiSwitchWalletTab:history', 'loadWallet']);

  onlyF14.calls.length = 0;
  onlyF14.clicks.switchWalletTab('escrow');
  assert.deepEqual(onlyF14.calls, ['uiSwitchWalletTab:escrow', 'loadEscrow']);
});
