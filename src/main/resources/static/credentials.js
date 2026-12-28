'use strict';

// API lấy JWT từ phiên identity hiện tại. URL tạm bị thu hồi khi đóng, đổi trang hoặc đăng xuất.
function createCredentialWorkspace(api) {
  const el = id => document.getElementById(id);
  const dialog = el('doc-viewer');
  const form = el('doc-form');
  const review = createReviewWorkspace(api);
  const states = {NEW:'Chưa gửi', DRAFT:'Bản nháp', PENDING:'Chờ duyệt',
    RETURNED:'Cần chỉnh sửa', APPROVED:'Đã duyệt'};
  const typeLabel = {'image/jpeg':'JPG','image/png':'PNG','application/pdf':'PDF'};
  const sizeLabel = bytes => bytes < 1048576 ? Math.max(1,Math.round(bytes/1024)) + ' KB'
    : (bytes/1048576).toLocaleString('vi-VN',{maximumFractionDigits:1}) + ' MB';
  let file = null, current = null, position = 0;
  let selection = 0, session = 0, view = 0;
  let saving = false;

  function notify(text = '', error = false) {
    el('doc-message').textContent = text;
    el('doc-message').classList.toggle('doc-error',error);
  }

  function setImage(id, blob) {
    const img = el(id);
    if (img.src) URL.revokeObjectURL(img.src);
    img.removeAttribute('src');
    img.hidden = !blob;
    if (blob) img.src = URL.createObjectURL(blob);
  }

  function clearFile() {
    selection++;
    file = null;
    el('doc-file').value = '';
    el('doc-save').disabled = true;
    el('doc-selection').hidden = true;
    el('doc-placeholder').hidden = false;
    el('doc-filename').textContent = '';
    setImage('doc-thumb');
    notify();
  }

  async function choose(files) {
    if (saving || !files.length) return;
    const selected = files[0];
    const count = files.length;
    clearFile();
    if (count !== 1 || !Object.hasOwn(typeLabel, selected.type) || !/\.(pdf|png|jpe?g)$/i.test(selected.name)
        || selected.size < 1 || selected.size > 5242880) {
      notify('Chọn một tệp PDF, PNG hoặc JPG có dung lượng tối đa 5 MB.', true);
      return;
    }
    const attempt = selection;
    const body = new FormData();
    body.append('file', selected);
    el('doc-selection').hidden = false;
    el('doc-filename').textContent = selected.name + ' · ' + sizeLabel(selected.size);
    notify('Đang kiểm tra tệp và tạo bản xem trước…');
    try {
      const blob = await api('credentials/preview','POST',body,true);
      if (attempt !== selection) return;
      setImage('doc-thumb',blob);
      el('doc-placeholder').hidden = true;
      file = selected;
      el('doc-save').disabled = false;
      notify(selected.type === 'application/pdf' ? 'Đang hiển thị trang đầu. Bạn có thể xem từng trang sau khi lưu.' : '');
    } catch (error) {
      if (attempt !== selection) return;
      clearFile();
      notify(error.message,true);
    }
  }

  function lockForm(lock) {
    saving = lock;
    for (const input of form.elements) input.disabled = lock;
    el('doc-save').disabled = lock || !file;
  }

  async function save(event) {
    event.preventDefault();
    if (!file || saving) return;
    const attempt = session;
    const body = new FormData(form);
    body.append('file',file);
    lockForm(true);
    notify('Đang lưu bản gốc…');
    try {
      await api('credentials','POST',body);
      if (attempt !== session) return;
      const shown = body.get('visible') === 'true';
      form.reset();
      clearFile();
      notify(shown ? 'Đã lưu và công khai trong hồ sơ. Chứng chỉ chưa được xác minh.' : 'Đã lưu riêng tư. Chứng chỉ chưa được xác minh.');
      await load(false);
    } catch (error) {
      if (attempt === session) notify(error.message,true);
    } finally {
      if (attempt === session) lockForm(false);
    }
  }

  function node(tag, name, text) {
    const element = document.createElement(tag);
    element.className = name;
    element.textContent = text;
    return element;
  }

  function button(label, action, disabled = false) {
    const b = node('button','doc-button secondary',label);
    b.type = 'button';
    b.disabled = disabled;
    b.addEventListener('click', action);
    return b;
  }

  function description(item, admin) {
    const parts = [item.skillName, sizeLabel(item.byteCount), new Date(item.createdAt).toLocaleDateString('vi-VN'),
      states[item.reviewState] + (item.level ? ' cấp ' + item.level + '/3' : '')];
    if (admin) parts.unshift(item.ownerName);
    return parts.join(' · ');
  }

  /** Công tắc Riêng tư / Công khai, chủ hồ sơ đổi lúc nào cũng được. */
  function visibility(item) {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'doc-switch';
    b.setAttribute('role','switch');
    b.setAttribute('aria-label','Công khai ' + item.title);
    const draw = () => {
      b.setAttribute('aria-checked',String(item.visible));
      b.textContent = item.visible ? 'Công khai' : 'Riêng tư';
    };
    b.onclick = async () => {
      const attempt = session;
      b.disabled = true;
      try {
        await api('credentials/' + item.id + '/public','PUT',{visible:!item.visible});
        if (attempt !== session) return;
        item.visible = !item.visible;
        draw();
        notify(item.visible ? 'Đã công khai “' + item.title + '” trong hồ sơ.' : 'Đã chuyển “' + item.title + '” về riêng tư.');
      } catch (error) { if (attempt === session) notify(error.message,true); }
      b.disabled = false;
    };
    draw();
    return b;
  }

  function row(item, admin) {
    const line = node('div','doc-row','');
    const info = node('div','doc-summary','');
    info.append(node('strong','',item.title), node('p','doc-note',description(item,admin)));
    const open = button('Xem bản gốc', () => openDocument(item,admin));
    open.setAttribute('aria-label','Xem bản gốc ' + item.title);
    const actions = node('div','review-actions','');
    const label = item.reviewState === 'APPROVED' ? 'Xem chứng thực' : admin ? 'Thẩm định' : item.reviewState === 'NEW' ? 'Che thông tin' : 'Xem xét duyệt';
    const inspect = button(label, () => review.open(item,() => load(admin)));
    inspect.className = 'review-open';
    actions.append(open,inspect);
    line.append(node('span','doc-type',typeLabel[item.mediaType]),info,
        admin ? node('span','doc-private',item.visible ? 'Công khai' : 'Riêng tư') : visibility(item),actions);
    return line;
  }

  async function load(admin,page = 0) {
    const attempt = session;
    const list = el(admin ? 'admin-doc-list' : 'doc-list');
    const marker = node('p','doc-note','Đang tải…');
    list.replaceChildren(marker);
    try {
      const path = admin ? 'admin/credentials' : 'credentials/me';
      const result = await api(path + '?page=' + page + '&size=8');
      if (attempt !== session || !list.contains(marker)) return;
      list.replaceChildren(...result.items.map(item => row(item,admin)));
      if (!result.items.length) list.append(node('p','doc-empty',admin ? 'Chưa có hồ sơ.' : 'Bạn chưa tải lên chứng chỉ nào.'));
      if (page > 0 || result.hasNext) {
        const pager = node('div','doc-pager','');
        pager.append(button('Trước',() => load(admin,page-1),page === 0),
          node('span','','Trang ' + (page+1)), button('Sau',() => load(admin,page+1),!result.hasNext));
        list.append(pager);
      }
    } catch (error) {
      if (attempt === session && list.contains(marker)) {
        list.replaceChildren(node('p','doc-error',error.message),button('Thử lại',() => load(admin,page)));
      }
    }
  }

  function clearViewer() {
    current = null;
    view++;
    setImage('doc-page');
    for (const id of ['doc-view-title','doc-view-summary','doc-view-message','doc-position']) el(id).textContent = '';
  }

  async function openDocument(item,admin) {
    clearViewer();
    current = item;
    el('doc-view-title').textContent = item.title;
    el('doc-view-summary').textContent = description(item,admin);
    el('doc-download').disabled = false;
    dialog.showModal();
    await showPage(1);
  }

  async function showPage(page) {
    if (!current || page < 1 || page > current.pages) return;
    const attempt = ++view;
    setImage('doc-page');
    position = page;
    el('doc-position').textContent = page + ' / ' + current.pages;
    el('doc-prev').disabled = page === 1;
    el('doc-next').disabled = page === current.pages;
    el('doc-view-message').textContent = 'Đang tải bản xem trước…';
    try {
      const blob = await api('credentials/' + current.id + '/preview?page=' + page,'GET',null,true);
      if (attempt !== view) return;
      setImage('doc-page',blob);
      el('doc-view-message').textContent = '';
    } catch (error) {
      if (attempt === view) el('doc-view-message').textContent = error.message;
    }
  }

  async function download() {
    const item = current;
    if (!item) return;
    el('doc-download').disabled = true;
    try {
      const blob = await api('credentials/' + item.id + '/original','GET',null,true);
      if (item !== current) return;
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = 'chung-chi.' + typeLabel[item.mediaType].toLowerCase();
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    } catch (error) {
      if (item === current) el('doc-view-message').textContent = error.message;
    } finally {
      if (item === current) el('doc-download').disabled = false;
    }
  }

  form.addEventListener('submit',save);
  el('doc-file').addEventListener('change',e => choose(e.target.files));
  el('doc-remove').addEventListener('click',clearFile);
  el('doc-drop').addEventListener('dragover',e => {
    e.preventDefault();
    e.currentTarget.classList.add('dragging');
  });
  el('doc-drop').addEventListener('dragleave',e => e.currentTarget.classList.remove('dragging'));
  el('doc-drop').addEventListener('drop',e => {
    e.preventDefault();
    e.currentTarget.classList.remove('dragging');
    choose(e.dataTransfer.files);
  });
  el('doc-close').addEventListener('click',() => dialog.close());
  dialog.addEventListener('close',clearViewer);
  el('doc-prev').addEventListener('click',() => showPage(position - 1));
  el('doc-next').addEventListener('click',() => showPage(position + 1));
  el('doc-download').addEventListener('click',download);
  // resetPreview thay nội dung trang admin khi đổi tài khoản.
  document.addEventListener('click',event => {
    const button = event.target.closest('#admin-doc-open');
    if (!button) return;
    const panel = el('admin-doc-panel');
    panel.hidden = !panel.hidden;
    button.setAttribute('aria-expanded',String(!panel.hidden));
    if (!panel.hidden) {
      load(true);
      panel.scrollIntoView({block:'start'});
    } else el('admin-doc-list').replaceChildren();
  });
  return {
    load: () => load(false),
    reset() {
      session++;
      review.reset();
      if (dialog.open) dialog.close();
      clearViewer();
      clearFile();
      form.reset();
      lockForm(false);
      for (const id of ['doc-skill','doc-list','admin-doc-list']) el(id).replaceChildren();
    }
  };
}
