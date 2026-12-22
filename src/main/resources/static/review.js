'use strict';

// Only the server's stored raster can be submitted. The editing canvas is a local draft.
function createReviewWorkspace(api) {
  const $ = name => document.getElementById('rv' + (name ? '-' + name : ''));
  const dialog = $(''), canvas = $('canvas'), ctx = canvas.getContext('2d');
  const states = {NEW:'Chưa gửi', DRAFT:'Bản nháp', PENDING:'Chờ duyệt',
    RETURNED:'Cần chỉnh sửa', APPROVED:'Đã duyệt'};
  let task = null;

  function clearImage() {
    task?.image?.close();
    if (task) task.image = null;
    canvas.width = canvas.height = 1;
    canvas.hidden = true;
  }

  function reset() {
    clearImage();
    task = null;
    if (dialog.open) dialog.close();
    $('decision').reset();
    $('sharing').hidden = true;
    $('consent').checked = false;
    $('visibility').textContent = $('sharing-note').textContent = '';
    $('proof').hidden = true;
    $('proof-details').open = false;
    $('proof-reason').value = $('proof-note').textContent = $('proof-ref').textContent = $('valid').textContent = '';
    $('checked').checked = false;
    for (const name of ['details','feedback','state','msg','title','heading','count','mode','help','total']) {
      $(name).textContent = '';
    }
    for (const name of ['tools','toggle','edit','confirm','decision','feedback']) $(name).hidden = true;
  }

  function message(text, error = false) {
    $('msg').textContent = text;
    $('msg').classList.toggle('error',error);
  }

  function update(t) {
    const blocked = t.busy || !t.image;
    const full = t.seen.size === t.item.pages;
    $('prev').disabled = t.busy || t.page <= 1;
    $('next').disabled = t.busy || t.page >= t.item.pages;
    $('undo').disabled = blocked || !t.boxes[t.page-1].length;
    $('hints').disabled = blocked;
    $('toggle').disabled = t.busy;
    for (const button of $('proof').querySelectorAll('button')) button.disabled = t.busy;
    $('unshare').disabled = t.busy;
    $('publish').disabled = t.busy || !$('consent').checked;
    $('consent').disabled = t.busy;
    $('redo').disabled = t.busy;
    $('save').disabled = blocked || !full;
    $('checked').disabled = blocked || !full;
    $('submit').disabled = blocked || !full || !$('checked').checked;
    $('total').textContent = t.boxes[t.page-1].length + ' vùng';
    const accept = $('image').checked && $('evidence').checked;
    $('decide').textContent = accept ? 'Duyệt phiên bản này' : 'Trả lại để chỉnh sửa';
    $('reason').required = !accept;
    $('expiry').required = $('issuer').required = $('evidence').checked;
    $('decide').disabled = blocked || !full || t.originals.size !== t.item.pages;
  }

  async function run(action) {
    const t = task;
    if (!t || t.busy) return;
    t.busy = true;
    message('Đang xử lý…');
    update(t);
    try { await action(t); }
    catch (error) {
      if (task === t) {
        const retry = t.status?.state === 'APPROVED' && $('proof').hidden;
        message(error.message + (retry ? ' Mở lại hồ sơ để kiểm tra trạng thái.' : ''),true);
      }
    }
    finally {
      if (task === t) {
        t.busy = false;
        update(t);
      }
    }
  }

  function paint(t, extra) {
    ctx.drawImage(t.image,0,0);
    if (!t.editing) return;
    ctx.fillStyle = '#000';
    for (const b of t.boxes[t.page-1]) ctx.fillRect(b.x,b.y,b.right-b.x,b.bottom-b.y);
    if (extra) ctx.fillRect(extra.x,extra.y,extra.right-extra.x,extra.bottom-extra.y);
  }

  async function show(t, page, original = false) {
    clearImage();
    t.page = page;
    t.original = original;
    t.start = null;
    $('count').textContent = page + ' / ' + t.item.pages;
    $('mode').textContent = t.editing ? 'Khoanh vùng cần che' : original ? 'Bản gốc' : 'Ảnh đã xử lý';
    $('toggle').textContent = original ? 'Quay lại ảnh đã che' : 'Đối chiếu bản gốc';
    const unsubmitted = !t.status.owner && ['NEW','DRAFT'].includes(t.status.state);
    const path = unsubmitted || t.editing ? t.url + '/preview?page=' + page
      : t.url + '/review/' + t.status.revision + '/pages/' + page + '?original=' + original;
    const blob = await api(path,'GET',null,true);
    if (task !== t) return;
    const bitmap = await createImageBitmap(blob);
    if (task !== t) { bitmap.close(); return; }
    t.image = bitmap;
    canvas.width = bitmap.width;
    canvas.height = bitmap.height;
    canvas.hidden = false;
    canvas.classList.toggle('edit',t.editing);
    paint(t);
    (original ? t.originals : t.seen).add(page);
    message(t.seen.size < t.item.pages ? 'Hãy kiểm tra đủ ' + t.item.pages + ' trang.' : '');
  }

  async function present(t, status, redo = false) {
    if (task !== t) return;
    t.status = status;
    t.editing = status.owner && (redo || status.state === 'NEW' || status.state === 'RETURNED');
    t.seen.clear();
    t.originals.clear();
    $('checked').checked = false;
    const draft = status.state === 'DRAFT' && status.owner && !t.editing;
    const originalOnly = !status.owner && ['DRAFT','NEW'].includes(status.state);
    $('state').textContent = states[status.state] + (status.revision ? ' · v' + status.revision : '');
    $('tools').hidden = $('edit').hidden = !t.editing;
    $('confirm').hidden = !draft;
    $('decision').hidden = !status.canReview;
    $('toggle').hidden = t.editing || originalOnly;
    $('feedback').hidden = !status.decision;
    if (status.decision) {
      const d = status.decision;
      $('feedback').textContent = ['Minh chứng ' + (d.evidenceOk?'đạt':'chưa đạt'),
        'Ảnh đã che ' + (d.imageOk?'đạt':'chưa đạt'),d.issuer,
        d.validUntil && 'Có giá trị đến hết ' + d.validUntil.split('-').reverse().join('/'),d.feedback].filter(Boolean).join('\n');
    }
    const headings = {
      NEW:['Chưa gửi thẩm định','Chỉ chủ hồ sơ được tạo bản che.'],
      DRAFT:['Bản nháp riêng tư','Chủ hồ sơ chưa xác nhận phiên bản này.'],
      PENDING:['Đã gửi xét duyệt','Ảnh đã gửi được giữ nguyên trong khi chờ một quản trị viên khác xét duyệt.'],
      APPROVED:['Chứng thực kỹ năng','Quyền chia sẻ ảnh không ảnh hưởng đến quyền nhận việc.'],
      RETURNED:['Đã trả lại','Chờ chủ hồ sơ tạo lại bản đã che.']
    };
    const [heading,help] = t.editing ?
      ['Che thông tin cá nhân','Kéo trực tiếp trên ảnh để che từng vùng. Xem lại từng trang trước khi tạo bản mới.']
      : draft ? ['Xác nhận bản che','Đây là ảnh máy chủ đã tạo. Kiểm tra kỹ trước khi gửi. Tạo lại sẽ bắt đầu từ bản gốc.']
      : status.canReview ? ['Đối chiếu từng trang','Xem cả bản gốc lẫn ảnh đã che. Đánh dấu riêng từng mục đạt yêu cầu.']
      : headings[status.state];
    $('heading').textContent = heading;
    $('help').textContent = help;
    if (status.owner && status.state === 'APPROVED') {
      const setting = await api(t.url + '/sharing');
      if (t !== task) return;
      t.setting = setting;
      sharingControls(t);
    }
    await show(t,1,originalOnly);
    if (task === t && status.state === 'APPROVED') await verifyProof(t,false);
  }

  function renderProof(t, proof) {
    if (task !== t) return;
    t.proof = proof;
    message('');
    const labels = {UNISSUED:'Chờ cấp chứng thực', ACTIVE:'Đang có hiệu lực',
      SUSPENDED:'Đang đình chỉ', REVOKED:'Đã thu hồi', EXPIRED:'Đã hết hạn'};
    const {state,canManage,credentialId,sequence} = proof;
    const live = canManage && ['ACTIVE','SUSPENDED'].includes(state);
    $('valid').textContent = labels[state];
    $('seal').dataset.state = state;
    $('proof-note').textContent = [credentialId ? 'Đã kiểm tra chữ ký và chuỗi sự kiện.' :
      'Quyết định duyệt chưa cấp quyền nhận việc.',proof.reason].filter(Boolean).join('\n');
    $('proof-details').hidden = !credentialId;
    $('proof-details').open = false;
    $('proof-ref').textContent = credentialId ? [
      'Mã chứng thực ' + credentialId, 'Khóa ' + proof.keyId + ' · Sự kiện #' + sequence,
      new Date(proof.changedAt).toLocaleString('vi-VN',{timeZone:'Asia/Ho_Chi_Minh'}) + ' (giờ Việt Nam)',
      'SHA-256',proof.eventHash].join('\n') : '';
    $('issue').hidden = !canManage || state !== 'UNISSUED';
    $('suspend').hidden = !live || state !== 'ACTIVE';
    $('resume').hidden = !live || state !== 'SUSPENDED';
    $('proof-label').hidden = $('revoke').hidden = !live;
    $('proof-reason').value = '';
    $('proof').hidden = false;
    sharingControls(t);
  }

  function sharingControls(t) {
    if (!t.setting || task !== t) return;
    const active = t.proof?.state === 'ACTIVE';
    const visible = active && t.setting.enabled && t.setting.proofSequence === t.proof.sequence;
    $('visibility').textContent = visible ? 'Đang chia sẻ trên hồ sơ' :
      !t.proof && t.setting.enabled ? 'Đã bật chia sẻ · Chờ kiểm tra' : 'Ảnh chưa được chia sẻ';
    $('sharing-note').textContent = visible ? 'Thành viên đã đăng nhập có thể xem ảnh đã che.' :
      active ? 'Xem kỹ mọi trang trước khi chia sẻ. Người xem có thể lưu ảnh đã mở.' :
      'Chỉ chứng thực còn hiệu lực mới được hiển thị trên hồ sơ.';
    $('opt-in').hidden = $('publish').hidden = !active || visible;
    $('unshare').hidden = !t.setting.enabled;
    $('consent').checked = false;
    $('sharing').hidden = false;
  }

  $('consent').onchange = () => { if (task) update(task); };
  $('publish').onclick = () => run(async t => {
    if (!$('consent').checked || t.proof?.state !== 'ACTIVE') return;
    const setting = await api(t.url + '/sharing','PUT',{revision:t.status.revision,
      credentialId:t.proof.credentialId,expectedSequence:t.proof.sequence,expectedChange:t.setting.change});
    if (task !== t) return;
    t.setting = setting;
    sharingControls(t);
    message('Đã cập nhật hồ sơ thành viên.');
  });
  $('unshare').onclick = () => run(async t => {
    const setting = await api(t.url + '/sharing','DELETE');
    if (task !== t) return;
    t.setting = setting;
    sharingControls(t);
    message('Đã ngừng chia sẻ. Ảnh đã được người khác lưu vẫn có thể còn trên thiết bị của họ.');
  });

  async function verifyProof(t,refreshSetting = true) {
    $('proof').hidden = true;
    t.proof = null;
    sharingControls(t);
    if (t.setting && refreshSetting) {
      const setting = await api(t.url + '/sharing');
      if (t !== task) return;
      t.setting = setting;
      sharingControls(t);
    }
    renderProof(t,await api(t.url + '/proof'));
  }

  $('recheck').onclick = () => run(verifyProof);
  for (const action of ['issue','suspend','resume','revoke']) {
    $(action).onclick = () => run(async t => {
      const reason = $('proof-reason').value.trim();
      if (action !== 'issue' && !reason) return message('Vui lòng ghi lý do thay đổi.',true);
      if (action === 'revoke' && !window.confirm('Thu hồi vĩnh viễn chứng thực này? Không thể khôi phục sau khi thu hồi.'))
        return message('');
      $('proof').hidden = true;
      const proof = await api(t.url + '/proof','POST',{revision:t.status.revision,
        expectedSequence:t.proof.sequence,action:action.toUpperCase(),reason});
      renderProof(t,proof);
      if (task === t) message('');
    });
  }

  function open(item, refresh) {
    reset();
    task = {item,refresh,url:'credentials/' + item.id,page:1,seen:new Set(),originals:new Set(),
      boxes:Array.from({length:item.pages},()=>[])};
    $('title').textContent = item.title;
    $('details').textContent = [item.ownerName,item.skillName,'Cấp đề nghị ' + item.level + '/3'].join(' · ');
    dialog.showModal();
    dialog.scrollTop = 0;
    run(async t => present(t,await api(t.url + '/review')));
  }

  function point(event) {
    const rect = canvas.getBoundingClientRect();
    const x = Math.max(0,Math.min(canvas.width,(event.clientX-rect.left)*canvas.width/rect.width));
    const y = Math.max(0,Math.min(canvas.height,(event.clientY-rect.top)*canvas.height/rect.height));
    return {x,y};
  }
  function bounds(a,b) {
    return {x:Math.floor(Math.min(a.x,b.x)),y:Math.floor(Math.min(a.y,b.y)),
      right:Math.ceil(Math.max(a.x,b.x)),bottom:Math.ceil(Math.max(a.y,b.y))};
  }
  canvas.onpointerdown = event => {
    if (!task?.editing || task.busy || !task.image || !event.isPrimary || event.button !== 0) return;
    canvas.setPointerCapture(event.pointerId);
    task.start = point(event);
  };
  canvas.onpointermove = event => {
    if (task?.start && event.isPrimary) paint(task,bounds(task.start,point(event)));
  };
  canvas.onpointerup = event => {
    if (!task?.start || !event.isPrimary) return;
    const box = bounds(task.start,point(event));
    const areas = task.boxes[task.page-1];
    if (areas.length >= 128) message('Tối đa 128 vùng che trên mỗi trang.',true);
    else if (box.right > box.x && box.bottom > box.y) areas.push(box);
    task.start = null;
    paint(task);
    update(task);
  };
  canvas.onpointercancel = () => { if (task?.start) { task.start=null; paint(task); } };
  $('undo').onclick = () => {
    task.boxes[task.page-1].pop();
    paint(task);
    update(task);
  };
  $('hints').onclick = () => run(async t => {
    const hints = await api(t.url + '/review/hints?page=' + t.page);
    if (task !== t) return;
    const areas = t.boxes[t.page-1];
    const existing = new Set(areas.map(b => JSON.stringify(b)));
    for (const box of hints.boxes) {
      if (areas.length < 128 && !existing.has(JSON.stringify(box))) areas.push(box);
    }
    paint(t);
    message(hints.ocrAvailable ? 'Đã quét chữ và mã. Kiểm tra lại và che thêm bằng tay.'
      : 'OCR không khả dụng. Đã thử tìm mã. Hãy kiểm tra và che thủ công.', !hints.ocrAvailable);
  });
  function send(action, data) {
    return run(async t => {
      const result = await api(t.url + '/review/' + action,'POST',{revision:t.status.revision,...data});
      if (task !== t) return;
      t.refresh();
      await present(t,result);
    });
  }
  $('prev').onclick = () => run(t => show(t,t.page-1,t.original));
  $('next').onclick = () => run(t => show(t,t.page+1,t.original));
  $('toggle').onclick = () => run(t => show(t,t.page,!t.original));
  $('save').onclick = () => send('draft',{pages:task.boxes});
  $('redo').onclick = () => run(t => present(t,t.status,true));
  $('checked').onchange = () => update(task);
  $('submit').onclick = () => send('submit',{allPagesChecked:$('checked').checked});
  $('decision').oninput = () => update(task);
  $('decision').onsubmit = event => {
    event.preventDefault();
    send('decision',{evidenceOk:$('evidence').checked,imageOk:$('image').checked,
      issuer:$('issuer').value,validUntil:$('expiry').value || null,feedback:$('reason').value});
  };
  $('close').onclick = reset;
  dialog.oncancel = event => { event.preventDefault(); reset(); };
  return {open,reset};
}
