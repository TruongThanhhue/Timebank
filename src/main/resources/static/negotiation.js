'use strict';

// F03. Phòng chat thật của hai bên một đơn ứng tuyển. Tự tải lại mỗi 3 giây khi đang mở.
function createNegotiationWorkspace(api, memberId) {
  const el = id => document.getElementById('ng-' + id);
  const labels = {PENDING:'Đang chờ trả lời', COUNTERED:'Đã có đề xuất mới', ACCEPTED:'✓ Hai bên đã chốt', EXPIRED:'Đã hết hạn 24 giờ', PAST:'Đã qua giờ bắt đầu', NO_START:'Chưa có giờ bắt đầu, hãy gửi đề xuất mới'};
  const time = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  let rooms = [], roomId = null, shown = '', timer = null, pages = 1;
  // roomId: phòng đang hiện. target: phòng muốn mở, chỉ thành roomId khi đã tải xong. runs: chỉ lần tải mới nhất được vẽ.
  let target = null, runs = 0, sending = false, autoFailed = false;
  const drafts = new Map(); // mã phòng -> nội dung đang soạn

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text; // textContent chặn chèn HTML từ tin nhắn
    if (name) element.className = name;
    return element;
  }
  const visible = () => memberId() && !document.getElementById('view-negotiation').classList.contains('hidden');

  // auto: lần tự tải lại mỗi 3 giây. Tải được thì chỉ xóa lời báo do chính nó gây ra, giữ lời báo của thao tác vừa bấm.
  async function run(task, auto = false) {
    try {
      await task();
      if (!auto || autoFailed) el('status').textContent = '';
      autoFailed = false;
    } catch (error) {
      autoFailed = auto;
      el('status').textContent = error instanceof TypeError ? 'Không thể kết nối tới máy chủ.' : error.message;
    }
  }

  function drawRooms() {
    el('rooms').replaceChildren(...rooms.map(room => {
      const b = node('button',null,'w-full text-left p-3.5 transition ' + (room.id === roomId ? 'bg-brand-50/80' : 'hover:bg-slate-50'));
      b.type = 'button';
      b.append(node('div',room.partnerName,'text-sm font-bold text-slate-900 truncate'),
        node('div',(room.employer ? 'Bạn thuê' : 'Bạn nhận việc') + ' • ' + room.jobTitle,'text-xs text-slate-500 truncate'));
      b.onclick = () => run(() => open(room.id));
      return b;
    }));
    if (!rooms.length) el('rooms').textContent = 'Chưa có cuộc trao đổi. Phòng chat xuất hiện sau khi có đơn ứng tuyển.';
    const room = rooms.find(r => r.id === roomId);
    el('head').textContent = room ? room.partnerName + ' • ' + room.jobTitle + ' • Giá đăng ' + room.jobPrice + ' TimeCoin' +
      (room.agreedPrice ? ' • ✓ Đã chốt ' + room.agreedHours + ' giờ, ' + room.agreedPrice + ' TimeCoin' + (room.agreedStartsAt ? ', bắt đầu ' + time.format(new Date(room.agreedStartsAt)) : room.canOffer ? '. Hãy chốt lại kèm giờ bắt đầu' : '') : room.open && !room.canOffer ? ' • Giá đã khóa' : '') : 'Chọn một cuộc trao đổi';
    el('chat').hidden = !room?.open;
    el('offer').hidden = !room?.canOffer;
  }

  function offerState(m) { // cùng thứ tự với Offer.requireAcceptable
    if (m.status !== 'PENDING') return m.status;
    if (Date.now() - new Date(m.sentAt) >= 86400000) return 'EXPIRED';
    if (!m.startsAt) return 'NO_START';
    return new Date(m.startsAt) <= Date.now() ? 'PAST' : 'PENDING';
  }
  function drawMessage(m) {
    const mine = m.senderId === memberId(), room = roomId;
    const row = node('div',null,'flex ' + (mine ? 'justify-end' : 'justify-start'));
    const box = node('div',null,'max-w-[80%] rounded-2xl px-4 py-2.5 text-sm leading-relaxed ' +
      (m.status ? 'bg-white border-2 border-brand-300' : mine ? 'bg-brand-500 text-white' : 'bg-white border border-slate-200 text-slate-800'));
    box.append(node('div',m.text,m.status ? 'font-bold' : ''),node('div',time.format(new Date(m.sentAt)),'text-[10px] mt-1'));
    if (m.status) {
      const status = offerState(m);
      box.append(node('div',labels[status],'text-xs font-semibold text-brand-700'));
      if (status === 'PENDING' && !mine && !el('offer').hidden) {
        const accept = node('button','Chấp nhận','w-full py-2 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-xs font-bold transition');
        accept.type = 'button';
        accept.onclick = () => run(() => post(room,'/offers/' + m.id + '/accept'));
        box.append(accept);
      }
    }
    row.append(box);
    return row;
  }

  /** Khóa nút gửi khi đang gửi hoặc đang đổi phòng. Ô nhập vẫn gõ được. */
  function lock() {
    for (const id of ['chat','offer']) el(id).querySelector('[type=submit]').disabled = sending || target !== roomId;
  }
  const fields = () => ({text:el('chat').elements.text, hours:el('offer').elements.hours,
    price:el('offer').elements.price, start:el('offer').elements.start});
  function show(id) { // cất nháp của phòng cũ, lấy nháp của phòng mới
    const form = fields();
    if (roomId) drafts.set(roomId,Object.fromEntries(Object.entries(form).map(([k,input]) => [k,input.value])));
    roomId = id;
    shown = '';
    const draft = drafts.get(id) || {text:'', hours:1, price:rooms.find(r => r.id === id).jobPrice, start:''};
    for (const k in form) form[k].value = draft[k];
  }

  async function refresh() {
    const run = ++runs, id = target;
    try {
      const [list, messages] = await Promise.all([loadPages(api,'negotiations',pages,'id',id),
        id ? api('negotiations/' + id + '/messages') : []]);
      if (run !== runs || !memberId()) return;
      rooms = list.rows;
      el('more').hidden = !list.more;
      if (id !== roomId) show(id);
      drawRooms();
      // Vẽ lại cả khi tin nhắn không đổi nhưng nút Chấp nhận phải ẩn: giá vừa khóa hoặc đề xuất vừa hết hạn, quá giờ hẹn.
      const next = JSON.stringify([roomId,el('offer').hidden,messages,messages.map(offerState)]);
      if (next === shown) return; // không có gì mới thì giữ nguyên vị trí cuộn
      shown = next;
      el('messages').replaceChildren(...messages.map(drawMessage));
      el('messages').scrollTop = el('messages').scrollHeight;
    } catch (error) {
      if (run !== runs) return;
      target = roomId; // tải lỗi thì ở lại phòng cũ, cả tiêu đề lẫn nơi gửi
      throw error;
    } finally { lock(); }
  }
  function open(id) {
    target = id;
    lock();
    return refresh();
  }
  /** room là phòng lúc bấm gửi. sent chạy ngay khi máy chủ nhận, trước khi tải lại, để tải lỗi không khiến gửi hai lần. */
  async function post(room, suffix, body, sent = () => {}) {
    if (sending) return;
    sending = true;
    lock();
    try {
      await api('negotiations/' + room + suffix,'POST',body);
      sent();
    } catch (error) {
      throw error instanceof TypeError ? new Error('Mất kết nối, chưa rõ đã gửi được chưa. Hãy xem lịch sử trước khi gửi lại.') : error;
    } finally { sending = false; lock(); }
    await refresh();
  }

  el('chat').onsubmit = () => run(() => {
    const room = roomId, input = fields().text, text = input.value;
    return post(room,'/messages',{text},() => { // chỉ xóa đúng bản nháp vừa gửi
      if (roomId === room && input.value === text) input.value = '';
      else if (roomId !== room && drafts.get(room)?.text === text) drafts.get(room).text = '';
    });
  });
  el('offer').onsubmit = () => run(() => {
    const {hours, price, start} = fields();
    return post(roomId,'/offers',{hours:Number(hours.value),price:Number(price.value),startsAt:new Date(start.value).toISOString()});
  });
  el('more').onclick = () => { pages++; return run(refresh); };

  /** room: phòng cần mở ngay, khi đi tới từ thông báo. */
  function load(room) {
    clearInterval(timer);
    if (room) { target = room; lock(); }
    timer = setInterval(() => visible() ? run(refresh,true) : clearInterval(timer),3000);
    return run(refresh);
  }
  function reset() {
    clearInterval(timer);
    rooms = [];
    roomId = target = null;
    runs++;
    pages = 1;
    drafts.clear();
    el('more').hidden = true;
    shown = '';
    for (const id of ['rooms','head','messages','status']) el(id).replaceChildren();
    for (const id of ['chat','offer']) { el(id).reset(); el(id).hidden = true; }
  }
  return {load, reset};
}
