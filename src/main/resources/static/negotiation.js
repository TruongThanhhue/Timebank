'use strict';

// F03. Phòng chat thật của hai bên một đơn ứng tuyển. Tự tải lại mỗi 3 giây khi đang mở.
function createNegotiationWorkspace(api, memberId, avatar, showMember, isAdmin) {
  const el = id => document.getElementById('ng-' + id);
  const labels = {PENDING:'Đang chờ trả lời', COUNTERED:'Đã có đề xuất mới', ACCEPTED:'✓ Hai bên đã chốt', EXPIRED:'Đã hết hạn 24 giờ', PAST:'Đã qua giờ bắt đầu', NO_START:'Chưa có giờ bắt đầu, hãy gửi đề xuất mới'};
  const time = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  let rooms = [], roomId = null, shown = '', timer = null, pages = 1;
  // roomId: phòng đang hiện. target: phòng muốn mở, chỉ thành roomId khi đã tải xong. runs: chỉ lần tải mới nhất được vẽ.
  let target = null, runs = 0, sending = false, autoFailed = false;
  let begin = null; // tin muốn thương lượng nhưng chưa có đơn: tin nhắn đầu tiên sẽ là lời ứng tuyển
  const drafts = new Map(); // mã phòng -> nội dung đang soạn
  let tipsFor = null;       // tin hoặc phòng mà hàng gợi ý đang vẽ cho
  let share = false;        // gửi kèm CV và kỹ năng trong lần bấm Gửi tới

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

  // ---------- Gợi ý tin nhắn: bấm để điền sẵn vào ô soạn, người dùng sửa rồi mới gửi ----------
  function drawTips() {
    if (isAdmin()) return el('tips').replaceChildren();
    const room = rooms.find(r => r.id === roomId), price = begin ? begin.terms.price : room?.jobPrice;
    const employer = !begin && room?.employer;
    const tips = employer ? [
      ['Hỏi kinh nghiệm','Bạn đã từng làm việc tương tự chưa? Cho mình xem CV hoặc kết quả bạn đã làm nhé.'],
      ['Hỏi thời gian','Bạn bắt đầu được khi nào và dự tính làm trong mấy giờ?'],
      ['Thương lượng giá','Mình trả ' + price + ' TimeCoin cho việc này, bạn thấy mức này có hợp lý không?']
    ] : [
      ['Hỏi chi tiết công việc','Bạn cho mình hỏi công việc cụ thể gồm những gì, cần xong khi nào và kết quả mong muốn ra sao?'],
      ['Thương lượng giá','Mức ' + price + ' TimeCoin có thương lượng được không? Bạn dự tính việc này mất khoảng mấy giờ?']
    ];
    const chips = tips.map(([label, text]) => chip(label,() => add(text)));
    if (!employer) {
      const b = chip('Gửi CV và kỹ năng',() => {
        share = !share;
        if (share) add('Mình gửi bạn CV và kỹ năng của mình để tham khảo.');
        drawTips();
      });
      b.setAttribute('aria-pressed',String(share));
      chips.push(b);
      if (share) chips.push(node('small','CV và kỹ năng trong hồ sơ sẽ gửi kèm khi bấm Gửi.'));
    }
    el('tips').replaceChildren(...chips);
  }
  function chip(label, action) {
    const b = node('button',label);
    b.type = 'button';
    b.onclick = action;
    return b;
  }
  function add(text) { // nối vào chữ đang soạn, bấm hai lần không lặp câu
    const input = fields().text, now = input.value.trim();
    if (!now.includes(text) && now.length + text.length < 1000) input.value = (now + ' ' + text).trim();
    input.focus();
  }
  /** Gửi kèm hồ sơ ngay sau tin nhắn. Hồ sơ trống thì tin nhắn vẫn đã gửi, chỉ báo cần bổ sung gì. */
  async function attach(room) {
    if (!share) return;
    share = false;
    drawTips();
    try { await api('negotiations/' + room + '/profile','POST'); }
    catch (error) { throw new Error('Đã gửi tin nhắn, chưa gửi được CV và kỹ năng. ' + (error instanceof TypeError ? 'Mất kết nối.' : error.message)); }
  }
  async function download(room, sender) {
    const link = document.createElement('a');
    link.href = URL.createObjectURL(await api('negotiations/' + room + '/cv/' + sender,'GET',null,true));
    link.download = 'cv.pdf';
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href),1000);
  }

  function drawRooms() {
    el('rooms').replaceChildren(...rooms.map(room => {
      const b = node('button',null,'ng-room w-full text-left p-3.5 transition ' + (room.id === roomId ? 'bg-brand-50/80' : 'hover:bg-slate-50'));
      const face = node('span',null,'pf-avatar'), text = node('div');
      b.type = 'button';
      avatar(face,room.partnerId,room.partnerName);
      text.append(node('div',room.partnerName,'text-sm font-bold text-slate-900 truncate'),
        node('div',isAdmin() ? room.jobTitle : (room.employer ? 'Bạn thuê' : 'Bạn nhận việc') + ' • ' + room.jobTitle,'text-xs text-slate-500 truncate'));
      b.append(face,text);
      b.onclick = () => run(() => open(room.id));
      return b;
    }));
    if (!rooms.length) el('rooms').append(node('p',isAdmin() ? 'Chưa có quản trị viên khác để nhắn tin.' : 'Chưa có cuộc trao đổi. Bấm Thương lượng ở một việc làm để bắt đầu.','p-4'));
    if (begin) {
      el('head').textContent = begin.ownerName + ' • ' + begin.terms.title + ' • Giá đăng ' + begin.terms.price + ' TimeCoin';
      el('chat').hidden = false;
      el('offer').hidden = true;
      return;
    }
    const room = rooms.find(r => r.id === roomId);
    el('chat').hidden = !room?.open;
    if (isAdmin()) {
      el('head').textContent = room ? room.partnerName + ' • ' + room.email : 'Chọn một quản trị viên để nhắn tin';
      el('offer').hidden = true;
      return;
    }
    el('head').textContent = room ? room.partnerName + ' • ' + room.jobTitle + ' • Giá đăng ' + room.jobPrice + ' TimeCoin' +
      (room.agreedPrice ? ' • ✓ Đã chốt ' + room.agreedHours + ' giờ, ' + room.agreedPrice + ' TimeCoin' + (room.agreedStartsAt ? ', bắt đầu ' + time.format(new Date(room.agreedStartsAt)) : room.canOffer ? '. Hãy chốt lại kèm giờ bắt đầu' : '') : room.open && !room.canOffer ? ' • Giá đã khóa' : '') : 'Chọn một cuộc trao đổi';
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
    if (m.profile) {
      box.classList.add('ng-profile');
      const actions = node('div',null,'ng-actions');
      actions.append(chip('Xem hồ sơ',() => showMember(m.senderId)));
      if (m.cv) actions.append(chip('Tải CV',() => run(() => download(room,m.senderId))));
      box.append(node('strong','CV và kỹ năng'),node('div',m.text),actions,node('div',time.format(new Date(m.sentAt)),'text-[10px] mt-1'));
      row.append(box);
      return row;
    }
    box.append(node('div',m.text,m.status ? 'font-bold' : 'whitespace-pre-line'),node('div',time.format(new Date(m.sentAt)),'text-[10px] mt-1'));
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
  function hint(text) {
    return node('p',text,'text-center text-sm text-slate-500 py-6 px-4');
  }
  const fields = () => ({text:el('chat').elements.text, hours:el('offer').elements.hours,
    price:el('offer').elements.price, start:el('offer').elements.start});
  function keep() {
    if (roomId) drafts.set(roomId,Object.fromEntries(Object.entries(fields()).map(([k,input]) => [k,input.value])));
  }
  function show(id) { // cất nháp của phòng cũ, lấy nháp của phòng mới
    const form = fields();
    keep();
    roomId = id;
    shown = '';
    share = false;
    const draft = drafts.get(id) || {text:'', hours:1, price:rooms.find(r => r.id === id).jobPrice, start:''};
    for (const k in form) form[k].value = draft[k];
  }

  const teamPath = 'admin/accounts/admins';
  const history = new Map();
  let hasOlder = false;

  function renderTeamMessages(page,older) {
    if (!history.size || older) hasOlder = page.length === 100;
    for (const m of page) history.set(m.id,m);
    const rows = [...history.values()].sort((a,b) => a.id - b.id);
    const key = [roomId,rows.length,rows.at(-1)?.id,hasOlder].join('/');
    if (shown === key) return;
    shown = key;
    const box = el('messages'), height = box.scrollHeight;
    box.replaceChildren(...rows.map(drawMessage));
    if (roomId && !rows.length) box.append(hint('Hãy gửi tin nhắn đầu tiên.'));
    if (hasOlder) {
      const peer = roomId, before = rows[0].id;
      box.prepend(chip('Tin cũ hơn',() => run(async () => {
        const previous = await api(teamPath + '/' + peer + '/messages?before=' + before);
        if (peer === roomId && isAdmin()) renderTeamMessages(previous,true);
      })));
    }
    box.scrollTop = older ? Math.max(0,box.scrollHeight - height) : box.scrollHeight;
  }

  async function refreshTeam() {
    const turn = ++runs, peer = target;
    try {
      const admins = await api(teamPath);
      if (turn !== runs || !isAdmin()) return;
      const peers = admins.filter(a => a.memberId !== memberId()).map(a => ({
        id:a.memberId,partnerId:a.memberId,partnerName:a.displayName,email:a.email,open:true,
        jobTitle:a.online ? 'Trực tuyến' : 'Ngoại tuyến'
      }));
      const selected = peers.some(a => a.id === peer) ? peer : null;
      const messages = selected ? await api(teamPath + '/' + selected + '/messages') : [];
      if (turn !== runs || !isAdmin()) return;
      rooms = peers;
      target = selected;
      if (roomId !== selected) {
        history.clear();
        if (selected) show(selected);
        else { drafts.delete(roomId); roomId = null; fields().text.value = ''; }
      }
      el('more').hidden = true;
      drawRooms();
      drawTips();
      renderTeamMessages(messages,false);
    } catch (error) {
      if (turn !== runs) return;
      target = roomId;
      throw error;
    } finally { lock(); }
  }

  async function refresh() {
    if (isAdmin()) return refreshTeam();
    const run = ++runs, id = target;
    try {
      const [list, messages] = await Promise.all([loadPages(api,'negotiations',pages,'id',id),
        id ? api('negotiations/' + id + '/messages') : []]);
      if (run !== runs || !memberId()) return;
      rooms = list.rows;
      el('more').hidden = !list.more;
      if (id !== roomId) show(id);
      drawRooms();
      if (tipsFor !== (begin?.id || roomId)) { tipsFor = begin?.id || roomId; drawTips(); }
      // Vẽ lại cả khi tin nhắn không đổi nhưng nút Chấp nhận phải ẩn: giá vừa khóa hoặc đề xuất vừa hết hạn, quá giờ hẹn.
      const next = JSON.stringify([roomId,begin?.id,el('offer').hidden,messages,messages.map(offerState)]);
      if (next === shown) return; // không có gì mới thì giữ nguyên vị trí cuộn
      shown = next;
      const room = rooms.find(r => r.id === roomId);
      const letter = room && {senderId:room.employer ? null : memberId(), text:room.letter, sentAt:room.appliedAt}; // lời ứng tuyển mở đầu cuộc trao đổi
      el('messages').replaceChildren(...(letter ? [letter,...messages] : messages).map(drawMessage));
      if (begin) el('messages').append(hint('Chọn câu gợi ý bên dưới hoặc tự viết, rồi gửi tin nhắn đầu tiên để bắt đầu thương lượng. Tin nhắn này cũng là đơn ứng tuyển, tính 1 trong 5 lượt mỗi ngày. Gửi xong bạn đề xuất được giờ làm và giá.'));
      el('messages').scrollTop = el('messages').scrollHeight;
    } catch (error) {
      if (run !== runs) return;
      target = roomId; // tải lỗi thì ở lại phòng cũ, cả tiêu đề lẫn nơi gửi
      throw error;
    } finally { lock(); }
  }
  function open(id) {
    begin = null;
    target = id;
    lock();
    return refresh();
  }
  /** room là phòng lúc bấm gửi. sent chạy ngay khi máy chủ nhận, trước khi tải lại, để tải lỗi không khiến gửi hai lần. */
  async function post(room, suffix, body, sent = () => {}, then = () => {}) {
    if (sending) return;
    sending = true;
    lock();
    try {
      if (isAdmin()) {
        if (!room || suffix !== '/messages' || room !== target) throw new Error('Chọn một quản trị viên để gửi tin.');
        await api(teamPath + '/' + room + suffix,'POST',body);
      } else await api('negotiations/' + room + suffix,'POST',body);
      sent();
    } catch (error) {
      throw error instanceof TypeError ? new Error('Mất kết nối, chưa rõ đã gửi được chưa. Hãy xem lịch sử trước khi gửi lại.') : error;
    } finally { sending = false; lock(); }
    try { await then(); } finally { await refresh(); }
  }

  /** Tin nhắn đầu tiên cho một tin chưa có phòng: nộp đơn, máy chủ trả về mã phòng vừa mở. */
  async function first(input) {
    if (sending) return;
    const job = begin;
    let made;
    sending = true;
    lock();
    try {
      made = await api('jobs/' + job.id + '/applications','POST',{revision:job.revision, message:input.value});
      input.value = '';
      if (begin === job) { begin = null; target = made.id; }
    } catch (error) {
      throw error instanceof TypeError ? new Error('Mất kết nối, chưa rõ đã gửi được chưa. Hãy tải lại trang trước khi gửi lại.') : error;
    } finally { sending = false; lock(); }
    try { await attach(made.id); } finally { await refresh(); }
  }
  el('chat').onsubmit = () => run(() => {
    if (begin) return first(fields().text);
    const room = roomId, input = fields().text, text = input.value;
    return post(room,'/messages',{text},() => { // chỉ xóa đúng bản nháp vừa gửi
      if (roomId === room && input.value === text) input.value = '';
      else if (roomId !== room && drafts.get(room)?.text === text) drafts.get(room).text = '';
    },() => attach(room));
  });
  fields().text.onkeydown = event => { // đang gõ dấu tiếng Việt thì Enter chỉ chốt chữ, không gửi
    if (event.key !== 'Enter' || event.shiftKey || event.isComposing) return;
    event.preventDefault();
    if (!sending && target === roomId) el('chat').requestSubmit();
  };
  el('offer').onsubmit = () => run(() => {
    const {hours, price, start} = fields();
    return post(roomId,'/offers',{hours:Number(hours.value),price:Number(price.value),startsAt:new Date(start.value).toISOString()});
  });
  el('more').onclick = () => { pages++; return run(refresh); };

  /** room: phòng cần mở ngay, khi đi tới từ thông báo. job: tin muốn thương lượng mà chưa nộp đơn. */
  function load(room, job) {
    clearInterval(timer);
    begin = null;
    document.querySelector('#view-negotiation h2').textContent = isAdmin() ? 'Tin nhắn' : 'Trao đổi & Thương lượng';
    fields().text.maxLength = isAdmin() ? 2000 : 1000;
    el('chat').querySelector('p').textContent = isAdmin()
      ? 'Cuộc trò chuyện riêng giữa hai quản trị viên.'
      : 'Khi có tranh chấp, quản trị viên đọc được đoạn chat này để phân xử.';
    if (job && !isAdmin()) {
      keep();
      begin = job;
      roomId = target = null;
      shown = '';
      share = false;
      fields().text.value = 'Chào ' + job.ownerName + ', mình quan tâm tới việc “' + job.terms.title.slice(0,120) + '”.';
      lock();
    } else if (room && !isAdmin()) { target = room; lock(); }
    timer = setInterval(() => visible() ? run(refresh,true) : clearInterval(timer),3000);
    return run(refresh);
  }
  function reset() {
    clearInterval(timer);
    rooms = [];
    roomId = target = begin = tipsFor = null;
    share = false;
    runs++;
    pages = 1;
    drafts.clear();
    history.clear();
    hasOlder = false;
    el('more').hidden = true;
    shown = '';
    for (const id of ['rooms','head','messages','status','tips']) el(id).replaceChildren();
    for (const id of ['chat','offer']) { el(id).reset(); el(id).hidden = true; }
  }
  return {load, reset};
}
