'use strict';

// F05. Trang Ưu đãi của thành viên và mục Quà tặng của quản trị viên. Luật do máy chủ kiểm tra, ở đây chỉ vẽ và gửi.
// Mọi chữ đều đi qua textContent, nên tên quà có thẻ HTML cũng chỉ hiện ra như chữ.
function createRewards(api, reloadWallet) {
  const el = id => document.getElementById(id); // luôn tìm lại, vì đăng xuất thì cả trang được dựng mới
  const time = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  const when = value => time.format(new Date(value));
  const reason = e => e instanceof TypeError ? 'Mất kết nối. Hãy thử lại.' : e.message;
  const states = {ISSUED:'Chờ nhận quà', USED:'Đã nhận quà', CANCELLED:'Đã hủy, đã hoàn TimeCoin'};
  // keys: khóa của những lần gửi chưa biết kết quả. runs: chỉ lần tải mới nhất được vẽ. session: đổi khi đăng xuất.
  let keys = {}, busy = false, runs = 0, session = 0;

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text;
    if (name) element.className = name;
    return element;
  }
  function button(label, action, name = 'doc-button secondary') {
    const b = node('button',label,name);
    b.type = 'button';
    b.onclick = action;
    return b;
  }
  function fill(id, rows, nothing) {
    el(id).replaceChildren(...(rows.length ? rows : [node('p',nothing,'doc-empty')]));
  }

  // Mỗi lúc một thao tác. Xong hay lỗi đều tải lại, nên số trên màn hình luôn là số của máy chủ.
  async function act(status, work, reload) {
    if (busy) return;
    busy = true;
    const mine = session;
    let text, bad = false;
    try { text = await work(); }
    catch (e) { text = reason(e); bad = true; }
    if (mine === session) await reload();
    if (mine !== session) return; // đã đăng xuất trong lúc chờ, không để lại chữ cho người đăng nhập sau
    busy = false;
    el(status).textContent = text;
    el(status).classList.toggle('doc-error',bad);
  }
  // Lệnh có tiền gửi kèm khóa. Chưa chắc máy chủ đã làm hay chưa thì giữ khóa, bấm lại sẽ không bị tính hai lần.
  async function pay(id, path, data) {
    keys[id] ??= crypto.randomUUID();
    try {
      const result = await api(path,'POST',data,false,{'Idempotency-Key':keys[id]});
      delete keys[id];
      return result;
    } catch (e) {
      if (e instanceof TypeError || e.status >= 500) throw new Error('Mất kết nối. Hãy bấm lại, bạn không bị trừ hai lần.');
      delete keys[id];
      throw e;
    }
  }

  // ---------- Thành viên ----------
  function redeem(g) {
    if (!confirm('Dùng ' + g.cost + ' TimeCoin để đổi "' + g.name + '"?')) return;
    act('gift-status',async () => {
      const v = await pay(g.id,'rewards/' + g.id + '/redeem');
      reloadWallet().catch(() => {});
      return 'Đã đổi "' + v.name + '". Mã phiếu nằm ở mục Phiếu quà của tôi.';
    },load);
  }
  function giftCard(g, coins) {
    const card = node('div',null,'bg-white p-5 rounded-2xl border border-slate-200/80 shadow-sm flex flex-col justify-between gap-4');
    const text = node('div'), full = g.mine >= g.perMember;
    text.append(node('h3',g.name,'text-base font-bold text-slate-900 leading-snug'),node('p',g.description,'doc-note'),
      node('p','Còn ' + g.stock + ' phần. Bạn đã đổi ' + g.mine + '/' + g.perMember + ' lần.'
        + (g.expiresAt ? ' Đổi trước ' + when(g.expiresAt) + '.' : ''),'doc-note'));
    const b = button(full ? 'Bạn đã đổi đủ số lần' : coins < g.cost ? 'Giá ' + g.cost + ', còn thiếu ' + (g.cost - coins)
      : 'Đổi ' + g.cost + ' TimeCoin',() => redeem(g),'doc-button');
    b.disabled = full || coins < g.cost;
    card.append(text,b);
    return card;
  }
  function voucherRow(v, ...buttons) {
    const row = node('div',null,'doc-row'), text = node('div',null,'doc-summary');
    text.append(node('strong',v.name),node('p',[states[v.status],v.cost + ' TimeCoin',when(v.createdAt)].join(' · '),'doc-note'));
    if (v.reason) text.append(node('p','Lý do hủy: ' + v.reason,'doc-note'));
    row.append(node('span',v.cost,'doc-type'),text,...buttons);
    return row;
  }
  const code = v => node('code',v.code.slice(0,5) + '-' + v.code.slice(5),'px-2.5 py-0.5 rounded-lg bg-brand-50 text-brand-700 font-mono text-xs font-extrabold');

  async function load() {
    const run = ++runs;
    el('events-sample').hidden = true;
    el('gift-panel').hidden = false;
    try {
      const [shop, vouchers] = await Promise.all([api('rewards'),api('rewards/mine')]);
      if (run !== runs) return;
      // Mã phiếu chính là khóa đã gửi: phiếu hiện ra rồi thì lần đổi đó đã xong.
      for (const id in keys) if (vouchers.some(v => v.id === keys[id])) delete keys[id];
      el('gift-coins').textContent = shop.coins + ' TimeCoin';
      fill('gift-list',shop.items.map(g => giftCard(g,shop.coins)),'Hiện chưa có quà nào. Bạn quay lại sau nhé.');
      fill('gift-vouchers',vouchers.map(v => voucherRow(v,code(v))),'Bạn chưa có phiếu quà nào.');
    } catch (e) { if (run === runs) fill('gift-list',[],'Chưa tải được danh sách quà. ' + reason(e)); }
  }

  // ---------- Quản trị viên ----------
  const admin = work => act('gift-admin-status',work,loadAdmin);
  function addGift() {
    const f = el('gift-form').elements;
    admin(async () => {
      await api('admin/rewards','POST',{name:f.name.value, description:f.description.value, cost:Number(f.cost.value),
        stock:Number(f.stock.value), perMember:Number(f.perMember.value),
        expiresAt:f.expiresAt.value ? new Date(f.expiresAt.value).toISOString() : null});
      el('gift-form').reset();
      return 'Đã thêm quà.';
    });
  }
  function addStock(g) {
    const more = prompt('Thêm bao nhiêu phần cho "' + g.name + '"?','1');
    if (more) admin(async () => {
      await api('admin/rewards/' + g.id + '/stock','POST',{add:Number(more)});
      return 'Đã thêm ' + more + ' phần cho "' + g.name + '".';
    });
  }
  const show = g => admin(async () => {
    await api('admin/rewards/' + g.id + '/active','PUT',{active:!g.active});
    return g.active ? 'Đã ẩn "' + g.name + '". Phiếu đã đổi vẫn dùng được.' : 'Đã hiện lại "' + g.name + '".';
  });
  function use(v) {
    if (confirm('Đã đưa "' + v.name + '" cho ' + v.memberName + '? Sau bước này không hủy phiếu được nữa.')) admin(async () => {
      await api('admin/redemptions/' + v.id + '/use','POST');
      return 'Đã ghi nhận trao quà cho ' + v.memberName + '.';
    });
  }
  function cancel(v) {
    const why = prompt('Hủy phiếu và hoàn ' + v.cost + ' TimeCoin cho ' + v.memberName + '. Lý do (thành viên sẽ thấy, ít nhất 10 ký tự):');
    if (why) admin(async () => {
      await pay(v.id,'admin/redemptions/' + v.id + '/cancel',{reason:why});
      return 'Đã hủy phiếu và hoàn ' + v.cost + ' TimeCoin cho ' + v.memberName + '.';
    });
  }
  function giftRow(g) {
    const row = node('div',null,'doc-row'), text = node('div',null,'doc-summary');
    text.append(node('strong',g.name),node('p',['Giá ' + g.cost,'còn ' + g.stock,'đã đổi ' + g.redeemed,'mỗi người ' + g.perMember + ' lần',
      g.expiresAt ? 'hạn ' + when(g.expiresAt) : 'không hết hạn',g.active ? 'đang hiện' : 'đang ẩn'].join(' · '),'doc-note'));
    row.append(node('span',g.stock,'doc-type'),text,button('Thêm hàng',() => addStock(g)),button(g.active ? 'Ẩn' : 'Hiện lại',() => show(g)));
    return row;
  }
  const waiting = v => {
    const row = v.status === 'ISSUED' ? voucherRow(v,button('Đã trao quà',() => use(v)),button('Hủy phiếu',() => cancel(v))) : voucherRow(v);
    row.children[1].append(node('p','Người đổi: ' + v.memberName,'doc-note'));
    return row;
  };
  async function loadAdmin() {
    const run = ++runs, typed = el('gift-find').elements.code.value.trim();
    el('gift-form').onsubmit = addGift;
    el('gift-find').onsubmit = loadAdmin;
    try {
      const [gifts, vouchers] = await Promise.all([api('admin/rewards'),api('admin/redemptions?code=' + encodeURIComponent(typed))]);
      if (run !== runs) return;
      fill('gift-admin-list',gifts.map(giftRow),'Chưa có quà nào.');
      fill('gift-admin-vouchers',vouchers.map(waiting),typed ? 'Không có phiếu nào mang mã này.' : 'Không có phiếu nào đang chờ trao quà.');
    } catch (e) { if (run === runs) fill('gift-admin-list',[],'Chưa tải được danh sách quà. ' + reason(e)); }
  }

  function reset() { session++; runs++; keys = {}; busy = false; }
  return {load, loadAdmin, reset};
}
