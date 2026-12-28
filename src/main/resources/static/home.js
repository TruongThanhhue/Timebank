'use strict';

// Trang chủ của thành viên: số liệu và tin thật. Khách vẫn xem bản mẫu trong preview.js.
function createHome(api, memberId, skills) {
  const el = id => document.getElementById(id); // tìm lại mỗi lần, vì màn hình được dựng lại khi đổi tài khoản
  const modes = {ONLINE:'Trực tuyến', OFFLINE:'Trực tiếp'};
  const day = new Intl.DateTimeFormat('vi-VN',{day:'2-digit',month:'2-digit',year:'numeric'});
  const number = value => Number(value).toLocaleString('vi-VN',{maximumFractionDigits:1});
  let runs = 0, moneyRuns = 0, skill = '', timer = null;

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text; // textContent chặn chèn HTML từ nội dung tin
    if (name) element.className = name;
    return element;
  }
  function button(text, action, name) {
    const b = node('button',text,name);
    b.type = 'button';
    b.onclick = event => { event.stopPropagation(); action(); };
    return b;
  }
  function row(name, ...items) {
    const box = node('div',null,name);
    box.append(...items);
    return box;
  }

  /** Thương lượng luôn đi tới Tin nhắn: đã có phòng thì mở phòng đó, chưa có thì mở khung soạn lời nhắn đầu tiên. */
  async function negotiate(id) {
    try {
      const job = await api('jobs/' + id);
      navigate('negotiation',job.myRoom ? {room:job.myRoom} : {job});
    } catch (error) { showToast(error instanceof TypeError ? 'Không thể kết nối tới máy chủ.' : error.message,'error'); }
  }
  /** km và detail (mở chi tiết tại chỗ) chỉ có ở tab Việc ở gần. */
  function card(job, km, detail = id => navigate('jobs',{jobId:id})) {
    const t = job.terms, box = node('article',null,'home-card');
    box.append(row('home-line',node('span',job.skillName + ' • ' + modes[t.workMode],'home-tag'),
        km == null ? node('span',job.score == null ? '' : 'Hợp ' + job.score + '/100','home-score') : node('strong',number(km) + ' km','home-score')),
      node('h3',t.title));
    if (t.description) box.append(node('p',t.description,'home-text'));
    box.append(row('home-line',node('strong',number(t.price) + ' TimeCoin','home-price'),
        node('span',(job.ownerName ? job.ownerName + ' · ' : '') + 'hạn ' + day.format(new Date(t.deadline)),'home-dim')),
      row('home-actions',button('Chi tiết',() => detail(job.id)),
        button(job.myStatus ? 'Mở tin nhắn' : 'Thương lượng',() => negotiate(job.id),'home-main')));
    return box;
  }
  // F02 trả về ít trường hơn F12 nên đổi về cùng một dạng để dùng chung thẻ.
  const suggestion = m => ({id:m.id, skillName:m.skill, ownerName:m.employerName, score:m.score,
    terms:{title:m.title, price:m.price, workMode:m.workMode, deadline:m.deadline}});

  async function money() {
    const run = ++moneyRuns;
    for (const id of ['coin','escrow','hours','stars']) el('home-kpi-' + id).textContent = '—';
    el('home-kpi-count').textContent = '';
    const [wallet, summary, roles, account] = await Promise.all([api('me/wallet'),api('me/summary'),
      api('members/' + memberId() + '/reputation'),api('account')]);
    if (run !== moneyRuns) return;
    el('home-kpi-coin').textContent = number(wallet.balance);
    el('home-kpi-escrow').textContent = number(summary.held);
    el('home-kpi-hours').textContent = number(summary.hours);
    // Điểm khi làm và khi thuê tính riêng, như trang hồ sơ.
    el('home-kpi-stars').textContent = roles.map(r => r.stars.toFixed(1).replace('.',',') + ' ★').join(' / ') || 'Chưa có';
    el('home-kpi-count').textContent = roles.map(r => (r.role === 'WORKER' ? 'khi làm (' : 'khi thuê (') + r.ratings + ' đánh giá)').join(' / ') || 'đánh giá';
    el('home-gift').hidden = account.emailVerified;
  }
  async function list(run) {
    const keyword = el('home-search-input').value.trim(), mode = el('home-type-filter').value, sort = el('home-sort').value;
    const status = el('home-job-count'), grid = el('home-jobs-grid');
    status.textContent = 'Đang tải…';
    let rows = [], note = '';
    if (sort === 'match' && !keyword && !mode && !skill) { // chưa lọc gì thì gợi ý theo kỹ năng, có lọc thì tìm trong mọi tin
      rows = (await api('matching/jobs')).map(suggestion);
      note = rows.length ? 'Gợi ý theo kỹ năng của bạn' : 'Chưa có việc đúng kỹ năng, đây là việc mới nhất';
    }
    if (!rows.length) rows = (await api('jobs?' + new URLSearchParams({keyword, mode, skillCode:skill, state:'OPEN',
      sort:sort === 'deadline' ? sort : 'recent', size:24}))).items.filter(job => job.ownerId !== memberId());
    if (run !== runs) return;
    rows = rows.slice(0,9);
    status.textContent = note || 'Hiển thị ' + rows.length + ' công việc';
    grid.replaceChildren(...rows.map(job => card(job)));
    if (!rows.length) grid.append(node('div','Chưa có tin nào đang nhận đơn khớp bộ lọc.','gps-empty'));
  }
  function pills() {
    el('home-category-pills').replaceChildren(...[{code:'',name:'Tất cả'},...skills()].map(s => {
      const b = button(s.name,() => { skill = s.code; pills(); search(); },'home-pill');
      b.setAttribute('aria-pressed',String(s.code === skill));
      return b;
    }));
  }
  function frame() { // đổi nhãn và bộ lọc của bản mẫu sang loại lọc có thật trên máy chủ
    if (el('view-home').dataset.real) return;
    el('view-home').dataset.real = 'yes';
    skill = '';
    el('home-place').textContent = 'Việc làm đang nhận đơn trên TimeBank';
    el('home-list-title').textContent = 'Gợi ý việc làm';
    el('home-type-filter').replaceChildren(new Option('Mọi hình thức',''),new Option('Trực tuyến','ONLINE'),new Option('Trực tiếp','OFFLINE'));
    el('home-sort').replaceChildren(new Option('Hợp với bạn','match'),new Option('Mới nhất','recent'),new Option('Sắp hết hạn','deadline'));
    el('home-search-input').placeholder = 'Tìm theo tiêu đề, mô tả hoặc kỹ năng';
    pills();
  }
  async function load(withMoney = true) {
    const run = ++runs;
    frame();
    if (withMoney) money().catch(() => {}); // lỗi thì các ô số giữ dấu '—'
    try { await list(run); }
    catch (error) {
      if (run === runs) el('home-job-count').textContent = error instanceof TypeError ? 'Không thể kết nối tới máy chủ.' : error.message;
    }
  }
  function search() { // gõ liên tục thì chỉ hỏi máy chủ sau khi dừng tay
    clearTimeout(timer);
    timer = setTimeout(() => load(false),250);
  }
  return {load, search, card, negotiate, reset() { runs++; moneyRuns++; clearTimeout(timer); }};
}
