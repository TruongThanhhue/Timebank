'use strict';

// F02. Tab "Hợp với tôi" và danh sách "Gợi ý người" của một tin. Điểm do máy chủ chấm, ở đây chỉ vẽ.
// Mọi chữ đều đi qua textContent, nên tiêu đề có thẻ HTML cũng chỉ hiện ra như chữ.
function createMatching(api, openJob, showMember, back, negotiate) {
  const panel = document.getElementById('mt-panel');
  const modes = {ONLINE:'Trực tuyến', OFFLINE:'Trực tiếp'};
  const time = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  let runs = 0; // chỉ lần tải mới nhất được vẽ

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text;
    if (name) element.className = name;
    return element;
  }
  function button(label, action, name) {
    const b = node('button',label,name);
    b.type = 'button';
    b.onclick = action;
    return b;
  }
  function row(name, ...children) {
    const element = node('div',null,name);
    element.append(...children);
    return element;
  }
  const grid = node('div',null,'mt-grid'), status = node('p',null,'mt-status');
  status.setAttribute('role','status');

  // Nói rõ vì sao được gợi ý, để người dùng tự kiểm tra điểm.
  function reasons(m) {
    const list = node('ul',null,'mt-why');
    for (const [text,good] of [
      [m.verifiedLevel ? 'Đã chứng thực cấp '+m.verifiedLevel : m.selfLevel ? 'Tự khai '+m.selfLevel+'/5' : 'Chưa khai kỹ năng này',m.verifiedLevel>0],
      [m.bothFree ? 'Hai bên có giờ rảnh chung trong 14 ngày tới' : 'Chưa thấy giờ rảnh chung',m.bothFree],
      [m.ratings ? m.stars.toFixed(1).replace('.',',')+' sao, '+m.ratings+' người đánh giá' : 'Chưa có đánh giá',m.ratings>0 && m.stars>=4],
      [m.modeOk ? '' : 'Khác hình thức làm việc ưu tiên',false],
      [m.preferred ? 'Đúng kỹ năng ưu tiên' : '',true]
    ]) if (text) list.append(node('li',text,good ? 'mt-good' : ''));
    return list;
  }
  const score = m => node('span','Hợp '+m.score+'/100','jb-tag'+(m.score>=50 ? ' jb-OPEN' : ''));

  function jobCard(m) {
    const view = () => openJob(m.id), head = row('jb-line',score(m),node('span',m.price.toLocaleString('vi-VN')+' TimeCoin','jb-price'));
    if (m.invited) head.prepend(node('span','Được mời','jb-tag jb-FILLED'));
    const title = node('h2');
    title.append(button(m.title,view,'jb-title'));
    return row('jb-card',head,title,row('jb-meta',node('span',m.skill),node('span',modes[m.workMode])),reasons(m),
      node('p',(m.employerName ? m.employerName+' · ' : '')+'Hạn ứng tuyển '+time.format(new Date(m.deadline)),'jb-dim'),
      row('jb-actions',button('Thương lượng',() => negotiate(m.id)),button('Xem và ứng tuyển',view,'jb-primary')));
  }
  function workerCard(job, m) {
    const title = node('h2');
    title.append(button(m.name,() => showMember(m.id),'jb-title'));
    const invite = button(m.invited ? 'Đã mời' : 'Mời',async () => {
      invite.disabled = true;
      try {
        await api('matching/jobs/'+job.id+'/workers/'+m.id+'/invite','POST');
        invite.textContent = 'Đã mời';
        status.textContent = 'Đã mời '+m.name+'. Người này sẽ nhận thông báo.';
      } catch (e) { invite.disabled = false; status.textContent = e.message; }
    },'jb-primary');
    invite.disabled = m.invited;
    return row('jb-card',row('jb-line',title,score(m)),reasons(m),row('jb-actions',invite));
  }

  async function load(path, card, nothing) {
    const run = ++runs;
    status.textContent = 'Đang tải…';
    grid.replaceChildren();
    try {
      const list = await api(path);
      if (run !== runs) return;
      status.textContent = '';
      grid.replaceChildren(...list.map(card));
      if (!list.length) grid.append(row('jb-empty',node('h2',nothing[0]),node('p',nothing[1])));
    } catch (e) { if (run === runs) status.textContent = e.message; }
  }
  function search() {
    const form = node('form',null,'mt-search'), input = node('input');
    form.setAttribute('role','search');
    Object.assign(input,{type:'search',name:'keyword',maxLength:100,placeholder:'Ví dụ: gia su java'});
    input.setAttribute('aria-label','Tìm việc theo từ khóa');
    const go = node('button','Tìm','jb-dark');
    form.append(input,go);
    form.onsubmit = event => {
      event.preventDefault();
      const q = input.value.trim();
      load('matching/jobs?keyword='+encodeURIComponent(q),jobCard,q
        ? ['Không có tin nào khớp','Thử ít từ hơn, hoặc xóa ô tìm kiếm để xem việc đúng kỹ năng của bạn.']
        : ['Chưa có việc hợp với bạn','Thêm kỹ năng vào hồ sơ, khai giờ rảnh ở Đặt lịch hoặc tìm theo từ khóa.']);
    };
    return form;
  }
  function consent() { // tự chọn mới được gợi ý cho chủ tin
    const label = node('label',null,'mt-open'), box = node('input'), text = node('span');
    text.append(node('strong','Cho chủ tin thấy tôi trong gợi ý người làm'),
      node('span','Họ thấy tên, mức kỹ năng, đánh giá và việc hai bên có giờ rảnh chung hay không. Email không hiện.','jb-dim'));
    Object.assign(box,{type:'checkbox',disabled:true});
    label.append(box,text);
    api('matching/open-to-work').then(r => { box.checked = r.open; box.disabled = false; },e => { status.textContent = e.message; });
    box.onchange = async () => {
      box.disabled = true;
      try { await api('matching/open-to-work','PUT',{open:box.checked}); }
      catch (e) { box.checked = !box.checked; status.textContent = e.message; }
      box.disabled = false;
    };
    return label;
  }

  function show(job) { // có job: tìm người cho tin đó. Không có: tìm việc cho tôi
    panel.hidden = false;
    if (job) {
      panel.replaceChildren(row('jb-line',node('h2','Người hợp với “'+job.terms.title+'”'),button('Về tin của tôi',back,'jb-link')),status,grid);
      load('matching/jobs/'+job.id+'/workers',m => workerCard(job,m),['Chưa có ai phù hợp',
        'Danh sách chỉ gồm người có kỹ năng này và tự bật gợi ý. Bạn vẫn nhận đơn ứng tuyển như bình thường.']);
    } else {
      const form = search();
      panel.replaceChildren(form,consent(),status,grid);
      form.requestSubmit();
    }
  }
  function hide() {
    runs++;
    panel.hidden = true;
    panel.replaceChildren();
    grid.replaceChildren();
  }
  return {show,hide};
}
