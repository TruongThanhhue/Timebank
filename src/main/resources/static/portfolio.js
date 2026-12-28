'use strict';

// Ảnh đại diện, ảnh bìa, CV và công việc trong hồ sơ. Ảnh cần đăng nhập mới xem được nên phải tải qua api, không gắn thẳng đường dẫn vào <img>.
function createPortfolio(api, memberId) {
  const el = id => document.getElementById('pf-' + id);
  const modes = {ONLINE:'Trực tuyến', OFFLINE:'Trực tiếp'};
  const states = {OPEN:'Đang nhận đơn', FULL:'Đã đóng', FILLED:'Đã đóng', CLOSED:'Đã đóng', EXPIRED:'Hết hạn'};
  const sizes = {avatar:[256,256], cover:[1200,300]};
  const labels = {avatar:'ảnh đại diện', cover:'ảnh bìa', cv:'CV'};
  const day = new Intl.DateTimeFormat('vi-VN',{day:'2-digit',month:'2-digit',year:'numeric'});
  const LIMIT = 3 * 1024 * 1024; // giống PortfolioService
  const pictures = new Map(); // "mã thành viên/loại" -> địa chỉ ảnh, '' là chưa có, hoặc Promise đang tải
  let changes = {};           // tệp chọn trong hộp Chỉnh sửa, chỉ gửi đi khi bấm Lưu. null là gỡ
  const previews = {};
  let session = 0;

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

  // ---------- Ảnh ----------
  function picture(id, kind) {
    const key = id + '/' + kind;
    if (!pictures.has(key)) {
      const run = session;
      pictures.set(key,api('members/' + id + '/media/' + kind,'GET',null,true).then(file => {
        const url = file.size ? URL.createObjectURL(file) : ''; // 204: chưa có ảnh
        if (run === session) pictures.set(key,url); else URL.revokeObjectURL(url);
        return url;
      }).catch(() => { if (run === session) pictures.delete(key); return ''; })); // lỗi mạng thì lần sau tải lại
    }
    return pictures.get(key);
  }
  function forget(id, kind) {
    const url = pictures.get(id + '/' + kind);
    if (typeof url === 'string' && url) URL.revokeObjectURL(url);
    pictures.delete(id + '/' + kind);
  }
  function put(box, url) {
    box.querySelector('img')?.remove();
    if (!url) return;
    const img = node('img');
    img.alt = '';
    img.src = url;
    box.append(img);
  }
  const initials = name => {
    const parts = name.trim().split(/\s+/);
    return (Array.from(parts[0])[0] + (parts.length > 1 ? Array.from(parts.at(-1))[0] : '')).toUpperCase();
  };
  /** Hiện chữ cái đầu của tên trước, có ảnh thì phủ ảnh lên. */
  function draw(box, id, kind, name) {
    const key = box.dataset.picture = id + '/' + kind;
    if (name) box.textContent = initials(name);
    const url = picture(id,kind);
    if (typeof url === 'string') return put(box,url);
    if (!name) put(box,'');
    url.then(done => { if (box.dataset.picture === key) put(box,done); }); // ô đã đổi sang người khác thì bỏ
  }
  const avatar = (box, id, name) => draw(box,id,'avatar',name);
  const cover = (box, id) => draw(box,id,'cover');

  // ---------- Công việc đã làm, đã đăng ----------
  async function list(host, id, done, nothing, open) {
    const rows = node('div',null,'pf-rows'), note = node('p'), more = button('Xem thêm',next);
    let page = 0;
    more.hidden = true;
    host.append(rows,note,more);
    async function next() {
      more.disabled = true;
      note.textContent = 'Đang tải…';
      try {
        const found = await api('members/' + id + '/work?done=' + done + '&page=' + page);
        page++;
        for (const job of found.slice(0,20)) { // dòng thứ 21 chỉ để biết còn trang sau
          const row = node('div',null,'pf-row');
          row.append(button(job.title,() => open(job.id),'pf-title'),
            node('small',[job.skill,modes[job.workMode],Number(job.price).toLocaleString('vi-VN') + ' TimeCoin',
              (done ? 'xong ' : 'đăng ') + day.format(new Date(job.at)),done ? '' : states[job.state]].filter(Boolean).join(' · ')));
          rows.append(row);
        }
        more.hidden = found.length <= 20;
        more.textContent = 'Xem thêm';
        note.textContent = rows.childElementCount ? '' : nothing;
      } catch (error) {
        more.hidden = false;
        more.textContent = 'Thử lại';
        note.textContent = error instanceof TypeError ? 'Mất kết nối. Hãy thử lại.' : error.message;
      }
      more.disabled = false;
    }
    await next();
  }
  /** open(mã tin): mở chi tiết tin tuyển. */
  function work(host, id, open) {
    const did = node('section'), posted = node('section');
    did.append(node('h3','Công việc đã làm'));
    posted.append(node('h3','Công việc đã đăng tuyển'));
    host.replaceChildren(did,posted);
    return Promise.all([list(did,id,true,'Chưa hoàn thành công việc nào.',open),list(posted,id,false,'Chưa đăng tin tuyển nào.',open)]);
  }

  // ---------- Hộp Chỉnh sửa hồ sơ ----------
  const say = (text, bad = false) => { el('note').textContent = text; el('note').classList.toggle('pf-bad',bad); };
  /** Cắt giữa ảnh theo khung rồi thu nhỏ, nên ảnh chụp 10 MB cũng chỉ còn vài trăm KB khi gửi. */
  async function crop(file, [width, height]) {
    const image = await createImageBitmap(file).catch(() => { throw new Error('Không đọc được ảnh này. Hãy chọn ảnh PNG hoặc JPG khác.'); });
    const scale = Math.max(width / image.width,height / image.height), canvas = node('canvas');
    canvas.width = width;
    canvas.height = height;
    canvas.getContext('2d').drawImage(image,(width - image.width * scale) / 2,(height - image.height * scale) / 2,image.width * scale,image.height * scale);
    image.close();
    return new Promise(done => canvas.toBlob(done,'image/jpeg',.9));
  }
  /** local: ảnh vừa chọn, chưa gửi lên máy chủ. */
  function show(kind, url, local = false) {
    if (previews[kind]) URL.revokeObjectURL(previews[kind]);
    previews[kind] = local ? url : '';
    delete el(kind).dataset.picture;
    put(el(kind),url);
  }
  async function choose(kind, file) {
    const run = session;
    try {
      if (kind === 'cv') {
        if (file.type !== 'application/pdf' || !file.size || file.size > LIMIT) throw new Error('CV phải là tệp PDF, tối đa 3 MB.');
        changes.cv = file;
        el('cv').textContent = 'Sẽ gửi: ' + file.name;
      } else {
        const small = await crop(file,sizes[kind]);
        if (run !== session) return;
        changes[kind] = small;
        show(kind,URL.createObjectURL(small),true);
      }
      el(kind + '-remove').hidden = false;
      say('Bấm Lưu thay đổi để cập nhật ' + labels[kind] + '.');
    } catch (error) { say(error.message,true); }
  }
  function remove(kind) {
    changes[kind] = null;
    if (kind === 'cv') el('cv').textContent = 'Sẽ gỡ CV'; else show(kind,'');
    el(kind + '-remove').hidden = true;
    say('Bấm Lưu thay đổi để gỡ ' + labels[kind] + '.');
  }
  async function edit(name) {
    const run = session, id = memberId();
    changes = {};
    say('');
    for (const kind of ['avatar','cover']) {
      show(kind,'');
      draw(el(kind),id,kind,kind === 'avatar' ? name : '');
      Promise.resolve(picture(id,kind)).then(url => { if (!(kind in changes)) el(kind + '-remove').hidden = !url; });
    }
    el('cv').textContent = 'Đang kiểm tra…';
    el('cv-remove').hidden = true;
    try {
      const file = await api('members/' + id + '/media/cv','GET',null,true);
      if (run !== session || 'cv' in changes) return;
      el('cv').textContent = file.size ? 'Đã có CV, ' + Math.max(1,Math.round(file.size / 1024)) + ' KB' : 'Chưa có CV';
      el('cv-remove').hidden = !file.size;
    } catch (error) { if (run === session) el('cv').textContent = 'Chưa kiểm tra được CV hiện tại.'; }
  }
  /** Gửi từng tệp đã đổi. Tệp nào xong thì bỏ khỏi danh sách, nên lỗi giữa chừng bấm Lưu lại không gửi hai lần. */
  async function save() {
    for (const kind of Object.keys(changes)) {
      await api('profile/me/media/' + kind,changes[kind] ? 'PUT' : 'DELETE',changes[kind]);
      delete changes[kind];
      forget(memberId(),kind);
    }
  }
  function reset() {
    session++;
    for (const url of pictures.values()) if (typeof url === 'string' && url) URL.revokeObjectURL(url);
    pictures.clear();
    changes = {};
    for (const kind of ['avatar','cover']) { show(kind,''); el(kind).textContent = ''; }
    el('cv').textContent = '';
    say('');
  }
  for (const kind of ['avatar','cover','cv']) {
    el(kind + '-file').onchange = event => { const [file] = event.target.files; event.target.value = ''; if (file) choose(kind,file); };
    el(kind + '-remove').onclick = () => remove(kind);
  }
  return {avatar, cover, work, edit, save, reset};
}
