'use strict';

// F13 & F14. Tab "Hợp đồng Kí quỹ" với dữ liệu thật. Nút bấm lấy từ actions do máy chủ trả về.
function createEscrowWorkspace(api, reloadWallet, ratings) {
  const MAX_EVIDENCE_BYTES = 1048576;
  const cleanReason = text => String(text ?? '')
    .replace(/[\p{Z}\u0009-\u000D\u0085]/gu, ' ')
    .replace(/[\p{Cc}\p{Cf}\uFE00-\uFE0F\u180B-\u180D\u3164\u115F\u1160\uFFA0\u2800\u{E0100}-\u{E01EF}]+/gu, '')
    .trim();
  const reasonLength = text => Array.from(text).length;
  const hasReadableReason = text => /[\p{L}\p{N}]/u.test(text);
  const states = {READY:'Đã chọn người, chờ ký quỹ', CLOSED:'Tin đã đóng trước khi ký quỹ. Hãy đăng tin mới nếu vẫn cần.', HELD:'Đã khóa TimeCoin', STARTED:'Đang làm', SUBMITTED:'Đã nộp, chờ duyệt',
    FROZEN:'Đóng băng do tranh chấp', RELEASED:'Đã giải ngân', REFUNDED:'Đã hoàn tiền', CANCELLED:'Đã hủy', RESOLVED:'Đã phân xử'};
  const labels = {HOLD:'Ký quỹ', START:'Bắt đầu làm', SUBMIT:'Nộp kết quả', FILE:'Xem kết quả', DISPUTE:'Mở tranh chấp', RELEASE:'Duyệt & giải ngân', REFUND:'Trả lại toàn bộ', CANCEL:'Hủy kèo'};
  const visits = typeof createVisitDialog === 'function' ? createVisitDialog(api, () => load().catch(() => {})) : null;
  const visitLabels = {CHECK_IN_CODE:'Tạo mã Check-in', CHECK_IN:'Check-in', OTP:'Tạo mã Check-out', SUBMIT:'Check-out'};
  const time = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  // pending: thao tác đang chờ bấm xác nhận. runs: chỉ lần tải mới nhất được vẽ.
  let pending = null, busy = false, runs = 0, pages = 1;
  // Tới giờ hẹn và hết khung giờ thì nút bấm đổi, nên phải tải lại. Mỗi giây so giờ một lần: tab ẩn hay máy vừa ngủ dậy vẫn kịp.
  let nextChange = Infinity;
  const left = (e, at) => at ? new Date(at) - new Date(e.now) : 0; // số ms còn lại theo giờ máy chủ
  setInterval(() => {
    if (Date.now() < nextChange) return;
    nextChange = Date.now() + 60000; // tải lỗi thì phút sau thử lại
    load().catch(() => {});
  },1000);

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text;
    if (name) element.className = name;
    return element;
  }
  function status(text, bad) {
    const box = document.getElementById('escrow-status');
    if (!box) return showToast(text, bad ? 'error' : 'success');
    box.textContent = text;
    box.className = 'text-sm font-semibold ' + (bad ? 'text-rose-700' : 'text-emerald-700');
  }
  const slot = e => { // khung giờ nằm trong điều khoản đã chốt
    const terms = JSON.parse(e.terms);
    return terms['Bắt đầu'] ? terms['Bắt đầu'] + ' – ' + terms['Kết thúc'] : '';
  };
  const question = {
    HOLD: e => 'Khóa ' + e.amount + ' TimeCoin từ ví của bạn và giữ lịch hai bên ' + slot(e) + '?',
    START: () => 'Bắt đầu làm? Từ lúc này hủy kèo sẽ bị phạt.',
    SUBMIT: () => 'Chọn tệp kết quả (tối đa 1 MB):',
    DISPUTE: () => 'Tiền sẽ đóng băng chờ quản trị xử lý. Bên kia đọc được lý do này. Lý do (ít nhất 10 ký tự):',
    RELEASE: e => 'Trả ' + e.amount + ' TimeCoin cho ' + e.partnerName + ' (đã gồm phí nền tảng)?',
    REFUND: e => 'Trả lại ' + e.amount + ' TimeCoin cho ' + e.partnerName + '?',
    CANCEL: e => e.penalty ? 'Hủy kèo? Bạn chịu phạt ' + e.penalty + ' TimeCoin' + (e.employer ? '.' : ', ví có thể bị âm.') : 'Hủy kèo? Hiện chưa bị phạt.'
  };

  async function send(action, e, input) { // input: tệp hoặc lý do
    const key = {'Idempotency-Key': pending.key}; // bấm lại cùng một xác nhận vẫn dùng khóa cũ
    const own = 'escrows/' + e.contractId, contract = 'contracts/' + e.contractId; // contracts/ là API của F14
    switch (action) {
      case 'HOLD': return api('escrows','POST',{submissionId:e.submissionId,termsHash:e.termsHash},false,key);
      case 'START': return api(contract + '/start','POST',null,false,key);
      case 'DISPUTE': return api(contract + '/dispute','POST',{reason:input},false,key);
      case 'SUBMIT': return api(contract + '/file','POST',input,false,key);
      case 'CANCEL': return api(own + '/cancel','POST',{penalty:e.penalty},false,key);
      default: return api(own + '/' + action.toLowerCase(),'POST',null,false,key);
    }
  }
  async function confirm(action, e, input, field, fieldError) {
    if (busy) return;
    const failInput = text => {
      if (fieldError) { fieldError.textContent = text; fieldError.hidden = false; }
      field?.focus?.();
      return status(text,true);
    };
    if (action === 'DISPUTE') {
      const normalized = cleanReason(input);
      if (!normalized || !hasReadableReason(normalized)) {
        return failInput('Lý do không được để trống và cần có nội dung đọc được (10 đến 1000 ký tự).');
      }
      const len = reasonLength(normalized);
      if (len < 10 || len > 1000) return failInput('Lý do cần từ 10 đến 1000 ký tự.');
      input = normalized;
    } else if (action === 'SUBMIT' && !e.offline) {
      if (!input) return failInput('Hãy chọn tệp kết quả (tối đa 1 MB).');
      if (input.size < 1 || input.size > MAX_EVIDENCE_BYTES) {
        return failInput('Tệp kết quả cần có dung lượng từ 1 byte đến tối đa 1 MB.');
      }
    } else if (input !== undefined && !input) {
      return failInput('Hãy điền đủ thông tin.');
    }
    busy = true;
    try {
      let done;
      try {
        done = await send(action,e,input);
      } catch (error) {
        // Chưa biết máy chủ đã xử lý chưa: giữ nguyên khóa để bấm lại không bị làm hai lần.
        const unsure = error instanceof TypeError || error.status >= 500;
        if (!unsure) { pending = null; await load().catch(() => {}); }
        return status(unsure ? 'Mất kết nối. Bấm Xác nhận để gửi lại, không bị tính hai lần.' : error.message,true);
      }
      pending = null;
      done = typeof done === 'string' ? done : labels[action] + ': thành công.';
      await load().then(() => status(done),() => showToast(done + ' Chưa tải lại được trang, hãy bấm Thử lại.'));
      await reloadWallet().catch(() => {});
    } finally { busy = false; }
  }

  async function download(e) {
    try {
      const link = node('a');
      link.href = URL.createObjectURL(await api('contracts/' + e.contractId + '/file','GET',null,true));
      link.download = 'ket-qua';
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href),1000);
    } catch (error) { status(error.message,true); }
  }

  function button(text, action, strong) {
    const b = node('button',text,'px-3.5 py-1.5 rounded-xl text-xs font-semibold transition ' +
      (strong ? 'bg-brand-500 hover:bg-brand-600 text-white' : 'border border-slate-200 bg-white hover:bg-slate-50 text-slate-700'));
    b.type = 'button';
    b.onclick = action;
    return b;
  }
  function card(e, toRate) {
    const box = node('article',null,'bg-white p-5 rounded-2xl border border-slate-200/80 shadow-sm space-y-3');
    box.id = 'escrow-' + e.submissionId;
    const head = node('div',null,'flex flex-wrap items-start justify-between gap-3'), info = node('div');
    info.append(node('div',(e.employer ? 'Bạn thuê • ' : 'Bạn nhận việc • ') + e.partnerName,'text-xs text-slate-500'),
      node('h4',e.jobTitle,'text-base font-bold text-slate-900 mt-1'));
    head.append(info,node('div',e.amount + ' TimeCoin','text-lg font-extrabold text-amber-700'));
    box.append(head,node('div',states[e.state],'text-xs font-semibold text-brand-700'));
    if (slot(e)) box.append(node('div','Lịch làm: ' + slot(e),'text-xs text-slate-600'));
    if (e.state === 'SUBMITTED') box.append(node('div',e.autoReleaseAt ? 'Tự giải ngân lúc ' + time.format(new Date(e.autoReleaseAt))
      : 'Không tự giải ngân, chỉ trả khi người thuê duyệt.','text-xs text-slate-500'));
    if (e.state === 'CANCELLED') box.append(node('div','Mức phạt ' + e.penalty + ' • Đã thu ' + e.paidPenalty +
      ' • Phần không thu ' + (e.penalty - e.paidPenalty) + ' TimeCoin','text-xs text-slate-500'));
    if (e.termsHash) {
      const terms = node('details',null,'text-xs text-slate-600');
      terms.append(node('summary','Điều khoản • phiên bản ' + e.termsHash.slice(0,8),'cursor-pointer font-semibold'),
        ...Object.entries(JSON.parse(e.terms)).map(([k,v]) => node('div',k + ': ' + v)));
      box.append(terms);
    }
    const row = node('div',null,'flex flex-wrap items-center gap-2');
    if (['FROZEN','RESOLVED'].includes(e.state)) row.append(button('Xem lý do tranh chấp',() => navigate('disputes'))); // F08
    if (pending && pending.id === e.submissionId) {
      const action = pending.action, isFile = action === 'SUBMIT' && !e.offline;
      const field = action === 'SUBMIT' || action === 'DISPUTE' // giữ nguyên ô cũ để tải lại danh sách không mất nội dung đang nhập
        ? pending.field ??= node('input',null,'text-xs border border-slate-200 rounded-lg px-2 py-1') : null;
      const fieldError = field ? node('span',null,'w-full text-xs font-semibold text-rose-700') : null;
      if (fieldError) { fieldError.setAttribute('role','alert'); fieldError.hidden = true; }
      row.append(node('span',question[action](e),'text-xs font-semibold text-slate-700'));
      if (field) {
        field.type = isFile ? 'file' : 'text';
        field.setAttribute('aria-label',question[action](e));
        field.oninput = () => { fieldError.textContent = ''; fieldError.hidden = true; };
        row.append(field);
      }
      row.append(button('Xác nhận',() => confirm(action,e,field ? (isFile ? field.files[0] : field.value) : undefined,field,fieldError),true),
        button('Thôi',() => { pending = null; load(); }));
      if (fieldError) row.append(fieldError);
    } else {
      const noSlot = e.actions.includes('HOLD') && !slot(e);
      const tooEarly = e.state === 'HELD' && left(e,e.startsAt) > 0;
      if (tooEarly && (e.offline || !e.employer)) row.append(node('span','Bắt đầu được từ ' + time.format(new Date(e.startsAt)),'text-xs text-slate-600'));
      if (noSlot) row.append(node('span','Hãy chốt giờ bắt đầu trong Tin nhắn trước khi ký quỹ.','text-xs text-slate-600'));
      else e.actions.forEach((action,i) => row.append(button((e.offline && visitLabels[action]) || labels[action],() => {
        if (e.offline && visitLabels[action]) {
          if (!visits) return status('Hãy tải lại trang để xác nhận QR hoặc OTP.',true);
          return visits.open(e, action.startsWith('CHECK_IN'), action === 'CHECK_IN_CODE' || action === 'OTP');
        }
        if (action === 'FILE') return download(e);
        pending = {id:e.submissionId, action, key:crypto.randomUUID(), state:e.state, termsHash:e.termsHash};
        load();
      },i === 0 && action !== 'CANCEL' && !tooEarly)));
    }
    if (toRate.includes(e.contractId)) row.append(button('Đánh giá đối tác',() => navigate('disputes',{rate:e.contractId}))); // F07
    if (row.childNodes.length) box.append(row);
    return box;
  }

  // Trạng thái hoặc điều khoản đã khác lúc bấm thì câu hỏi xác nhận cũ không còn đúng.
  function dropStale(rows) {
    const e = pending && rows.find(r => r.submissionId === pending.id);
    if (!pending || e && e.state === pending.state && e.termsHash === pending.termsHash && e.actions.includes(pending.action)) return false;
    pending = null;
    return true;
  }
  // Người thuê cần biết để không bị tự giải ngân. Khoản không có autoReleaseAt (mất lịch, dữ liệu cũ) thì phải duyệt tay.
  function waitingNote(rows) {
    const waiting = rows.filter(e => e.employer && e.state === 'SUBMITTED'), timed = waiting.filter(e => e.autoReleaseAt).length;
    if (!waiting.length) return [];
    const parts = [];
    if (timed) parts.push(timed + ' khoản tự giải ngân sau 48 giờ nếu bạn không duyệt hoặc mở tranh chấp');
    if (waiting.length > timed) parts.push(waiting.length - timed + ' khoản chỉ giải ngân khi bạn duyệt');
    return [node('p','Có ' + waiting.length + ' kết quả chờ bạn duyệt: ' + parts.join(', ') + '.','text-sm font-semibold text-amber-700')];
  }
  /** room: khoản cần cuộn tới, khi đi tới từ thông báo. */
  async function load(room) {
    const run = ++runs;
    const list = document.getElementById('escrow-list');
    try {
      // Khoản chờ duyệt luôn nằm đầu, dù đơn đã cũ, vì sau 48 giờ sẽ tự giải ngân.
      const [due,all,wallet,toRate] = await Promise.all([loadPages(api,'escrows?state=SUBMITTED',Infinity,'submissionId'),
        loadPages(api,'escrows',pages,'submissionId',room || pending?.id),api('me/wallet'),ratings ? ratings.waiting() : []]);
      if (run !== runs) return;
      const rows = due.rows.concat(all.rows.filter(e => !due.rows.some(d => d.submissionId === e.submissionId)));
      const stale = dropStale(rows), typing = pending?.field && pending.field === document.activeElement;
      nextChange = Date.now() + Math.min(...rows.filter(e => e.state === 'HELD')
        .flatMap(e => [left(e,e.startsAt),left(e,e.endsAt)]).filter(ms => ms > 0)); // không còn mốc nào thì là Infinity
      const line = node('p',null,'text-sm font-semibold text-emerald-700');
      line.id = 'escrow-status';
      line.setAttribute('role','status');
      list.replaceChildren(line,node('p','Có thể ký quỹ tối đa ' + (wallet.balance < 0 ? 0 : wallet.balance + wallet.creditLimit) +
        ' TimeCoin (số dư ' + wallet.balance + ', được nợ ' + wallet.creditLimit + ').' +
        (wallet.creditLimit ? '' : ' Xong 3 việc cho 3 người thuê khác nhau để được nợ khi thuê.'),'text-xs text-slate-500'),
        ...waitingNote(rows),
        ...rows.map(e => card(e,toRate)));
      if (all.more) list.append(button('Tải thêm khoản ký quỹ',() => { pages++; load().catch(() => {}); }));
      if (room) document.getElementById('escrow-' + room)?.scrollIntoView({block:'center'});
      if (typing) pending.field.focus({preventScroll:true});
      if (stale) status('Hợp đồng vừa thay đổi. Hãy xem lại trước khi thao tác.',true);
      if (!rows.length) list.append(node('p','Chưa có khoản ký quỹ. Khoản mới xuất hiện sau khi người thuê chọn ứng viên.','text-sm text-slate-500'));
    } catch (error) {
      if (run !== runs) return;
      list.replaceChildren(node('p','Không tải được khoản ký quỹ. ' + (error instanceof TypeError ? 'Mất kết nối.' : error.message),'text-sm text-rose-700'),
        button('Thử lại',() => load().catch(() => {}),true));
      throw error;
    }
  }
  return {load: room => load(room).catch(() => {}), reset: () => { visits?.close(); pending = null; runs++; pages = 1; nextChange = Infinity; }};
}
