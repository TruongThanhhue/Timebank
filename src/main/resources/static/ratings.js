'use strict';

// F07. Đánh giá đối tác và điểm uy tín. Luật do máy chủ kiểm tra, ở đây chỉ vẽ và gửi. Mọi chữ đều đi qua textContent.
// Mỗi lần mở đều vẽ vào một khung mới (fresh), nên câu trả lời tới muộn rơi vào khung đã bỏ, không lẫn sang người khác.
function createRatings(api, member, isAdmin) {
  const LEVELS = ['Rất tệ','Chưa đạt yêu cầu','Bình thường','Tốt','Rất hài lòng'];
  const TAGS = ['Đúng giờ','Chất lượng tốt','Nhiệt tình','Giao tiếp rõ ràng','Đáng tin cậy']; // giống Rating.java
  const ROLES = {WORKER:'người làm', EMPLOYER:'người thuê'}; // vai của người ĐƯỢC đánh giá
  const time = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  const when = value => time.format(new Date(value));
  const reason = e => e instanceof TypeError ? 'Mất kết nối. Hãy thử lại.' : e.message;

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text;
    if (name) element.className = name;
    return element;
  }
  function button(text, action, name) {
    const b = node('button',text,name);
    b.type = 'button';
    b.onclick = action;
    return b;
  }
  function fresh(host, name) {
    const box = node('div',null,name);
    host.replaceChildren(box);
    return box;
  }
  function section(host, title) {
    const box = node('article');
    box.append(node('h2',title));
    host.append(box);
    return box;
  }

  // ---------- Vẽ một đánh giá, một danh sách, điểm uy tín ----------
  function review(r, about) {
    const box = node('div',null,'rt-item'), stars = node('span','★'.repeat(r.stars) + '☆'.repeat(5 - r.stars),'rt-stars');
    stars.setAttribute('role','img');
    stars.setAttribute('aria-label',r.stars + ' trên 5 sao, ' + LEVELS[r.stars - 1]);
    box.append(stars,node('small',about + ' · ' + when(r.createdAt)));
    if (r.tags) box.append(node('p',r.tags,'rt-tags'));
    box.append(node('p',r.hidden ? 'Nhận xét đã bị quản trị viên ẩn.' : r.comment || 'Không có nhận xét.'));
    return box;
  }
  // Máy chủ trả 21 dòng, dòng thứ 21 chỉ để biết còn trang sau. seen: có đánh giá mới xen vào thì trang sau không lặp lại dòng cũ.
  async function list(host, path, draw, nothing) {
    const rows = node('div'), note = node('p'), more = button('Xem thêm',next), seen = new Set();
    let page = 0;
    more.hidden = true;
    host.append(rows,note,more);
    async function next() {
      more.disabled = true;
      note.textContent = 'Đang tải…';
      try {
        const found = await api(path + '?page=' + page);
        page++;
        for (const r of found.slice(0,20)) if (!seen.has(r.id)) { seen.add(r.id); rows.append(draw(r)); }
        more.hidden = found.length <= 20;
        more.textContent = 'Xem thêm';
        note.textContent = seen.size ? '' : nothing;
      } catch (e) {
        more.hidden = false;
        more.textContent = 'Thử lại';
        note.textContent = reason(e);
      }
      more.disabled = false;
    }
    await next();
  }
  async function scores(host, id) {
    try {
      const rows = await api('members/' + id + '/reputation');
      host.append(...rows.map(r => node('p','Khi là ' + ROLES[r.role] + ': ' + r.stars.toFixed(1).replace('.',',')
        + ' ★ (' + r.ratings + ' người đánh giá)','rt-score')));
      if (!rows.length) host.append(node('p','Chưa có điểm uy tín.'));
    } catch (e) { host.append(node('p',reason(e))); }
  }

  // ---------- Tab Đánh giá trong hồ sơ của tôi ----------
  function picks(title, type, name, options) {
    const set = node('fieldset',null,'rt-picks');
    set.append(node('legend',title),...options.map(([value,text]) => {
      const label = node('label',null,'rt-pick'), input = node('input');
      input.type = type;
      input.name = name;
      input.value = value;
      input.required = type === 'radio';
      label.append(input,node('span',text));
      return label;
    }));
    return set;
  }
  function form(w, send) {
    const box = node('form'), label = node('label','Nhận xét'), text = node('textarea');
    const note = node('p',null,'ds-error'), submit = node('button','Gửi đánh giá','ds-primary');
    text.name = 'comment';
    text.required = true;
    text.minLength = 10;
    text.maxLength = 500;
    text.rows = 4;
    text.placeholder = 'Viết từ 10 đến 500 ký tự về chất lượng, thời gian và cách làm việc.';
    label.append(text);
    note.setAttribute('role','alert');
    submit.type = 'submit';
    box.append(picks('Mức độ hài lòng','radio','stars',[5,4,3,2,1].map(n => [n,n + ' ★ ' + LEVELS[n - 1]])),
      picks('Điểm nổi bật (không bắt buộc)','checkbox','tags',TAGS.map(t => [t,t])),label,
      node('small','Gửi rồi thì không sửa hay xóa được. Đánh giá hiện ra khi cả hai đã gửi, hoặc từ ' + when(w.due) + '.'),note,submit);
    box.onsubmit = async e => {
      e.preventDefault();
      if (submit.disabled) return;
      submit.disabled = true;
      note.textContent = '';
      const data = new FormData(box);
      try { await send({stars:Number(data.get('stars')), tags:data.getAll('tags'), comment:data.get('comment')}); }
      catch (error) { // giữ nguyên những gì đã nhập để gửi lại
        note.textContent = reason(error);
        submit.disabled = false;
      }
    };
    return box;
  }
  /** contractId: hợp đồng cần mở sẵn biểu mẫu. text: câu báo của lần gửi vừa rồi. */
  async function load(host, contractId, text = '') {
    const box = fresh(host,'ds-layout'), main = node('div',null,'rt-main'), side = node('aside'), done = node('p',text,'ds-success');
    done.setAttribute('role','status');
    main.append(done);
    box.append(main,side);
    const waiting = section(main,'Chờ bạn đánh giá'), received = section(main,'Đánh giá về bạn'), sent = section(main,'Đánh giá bạn đã gửi');
    side.append(node('h2','Điểm uy tín của bạn'));
    const mine = node('div');
    side.append(mine,node('h3','Cách tính'),
      node('p','Mỗi bên đánh giá một lần, trong 14 ngày sau khi hợp đồng giải ngân hoặc phân xử.'),
      node('p','Không ai xem trước được đánh giá của bên kia: hai đánh giá hiện ra cùng lúc, hoặc khi hết hạn.'),
      node('p','Điểm khi thuê và khi làm tính riêng. Mỗi người chỉ có một phiếu cho mỗi vai, là lần đánh giá mới nhất.'),
      node('p','Quản trị viên xác nhận bạn vi phạm thì có thể trừ thêm sao uy tín.'));

    function contract(w) {
      const item = node('div',null,'rt-item');
      item.append(node('strong',w.title),node('small','Đánh giá ' + ROLES[w.role] + ' ' + w.partnerName + ' · hạn ' + when(w.due)));
      if (w.answered) item.append(node('p','Đối tác đã đánh giá bạn. Gửi đánh giá của bạn để cả hai cùng xem.'));
      const open = button('Đánh giá',() => open.replaceWith(form(w,async rating => {
        let message = 'Đã gửi đánh giá cho ' + w.partnerName + '.';
        try { await api('contracts/' + w.contractId + '/rating','POST',rating); }
        catch (e) {
          if (e.status !== 409) throw e;
          message = e.message; // đã gửi từ trước, hoặc vừa hết hạn: tải lại là thấy
        }
        if (box.isConnected) await load(host,null,message);
      })),'ds-primary');
      item.append(open);
      waiting.append(item);
      if (w.contractId === contractId) {
        open.onclick();
        item.scrollIntoView({block:'center'});
      }
    }
    async function todo() {
      try {
        const rows = await api('me/ratings/waiting');
        rows.forEach(contract);
        if (!rows.length) waiting.append(node('p','Không có hợp đồng nào chờ bạn đánh giá.'));
      } catch (e) { waiting.append(node('p',reason(e))); }
    }
    await Promise.all([todo(),scores(mine,member()),
      list(received,'me/ratings/received',r => review(r,r.partnerName + ' · ' + r.title + ' · bạn là ' + ROLES[r.role]),
        'Chưa có đánh giá nào. Đánh giá chỉ hiện khi cả hai đã gửi, hoặc khi hết 14 ngày.'),
      list(sent,'me/ratings/sent',r => {
        const item = review(r,'Bạn đánh giá ' + ROLES[r.role] + ' ' + r.partnerName + ' · ' + r.title);
        if (!r.visible) item.append(node('p','Đối tác chưa thấy. Hiện ra khi họ đánh giá bạn, hoặc từ ' + when(r.due) + '.'));
        return item;
      },'Bạn chưa gửi đánh giá nào.')]);
  }

  // ---------- Hồ sơ thành viên ----------
  /** Ai đăng nhập cũng xem được, không có tên người viết và tên việc. Quản trị viên có thêm nút ẩn lời nhận xét. */
  async function profile(host, id) {
    const box = fresh(host), score = node('div'), note = node('p',null,'rt-error');
    note.setAttribute('role','alert');
    box.append(node('h3','Đánh giá và uy tín'),score,note);
    const draw = r => {
      const item = review(r,'Khi là ' + ROLES[r.role] + ' · ' + r.skill);
      if (isAdmin() && id !== member() && (r.hidden || r.comment)) {
        const change = button(r.hidden ? 'Hiện lại nhận xét' : 'Ẩn nhận xét',async () => {
          if (!r.hidden && !confirm('Ẩn nhận xét này với mọi người? Số sao vẫn được tính.')) return;
          change.disabled = true;
          try {
            await api('admin/ratings/' + r.id + '/hidden','PUT',{hidden:!r.hidden});
            if (box.isConnected) await profile(host,id);
          } catch (e) {
            note.textContent = reason(e);
            change.disabled = false;
          }
        });
        item.append(change);
      }
      return item;
    };
    const given = node('div');
    await Promise.all([scores(score,id),list(box,'members/' + id + '/ratings',draw,'')
      .then(() => { box.append(node('h3','Đã đánh giá người khác'),given); })
      .then(() => list(given,'members/' + id + '/ratings/given',r => review(r,'Đánh giá ' + ROLES[r.role] + ' · ' + r.skill),'Chưa đánh giá ai.'))]);
  }

  /** Mã các hợp đồng chờ tôi đánh giá, cho nút ở trang Kí quỹ. Lỗi thì coi như không có, để trang đó vẫn chạy. */
  const waiting = () => api('me/ratings/waiting').then(rows => rows.map(w => w.contractId)).catch(() => []);
  return {load, profile, waiting};
}
