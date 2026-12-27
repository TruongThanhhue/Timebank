'use strict';

// QR chỉ đóng gói OTP. Máy chủ quyết định người dùng, trạng thái, thời hạn và số lượt thử.
const visitQr = {
  prefix(id, phase) { return 'TB1|' + id + '|' + phase + '|'; },
  image(id, phase, code) {
    const qr = qrcode(0, 'M');
    qr.addData(this.prefix(id, phase) + code);
    qr.make();
    return qr.createDataURL(6);
  },
  read(data, id, phase) {
    const prefix = this.prefix(id, phase);
    if (!data.startsWith(prefix)) return null;
    const value = data.slice(prefix.length);
    return /^[0-9]{6}$/.test(value) ? value : null;
  }
};

function createVisitDialog(api, refresh) {
  let active;
  function close() { if (active) active(); }

  function open(e, entering, issuing) {
    close();
    const phase = entering ? 'check-in' : 'check-out';
    const label = entering ? 'Check-in' : 'Check-out';
    const route = 'contracts/' + e.contractId + '/' + phase + '/otp';
    const el = (tag, text = '') => Object.assign(document.createElement(tag), {textContent:text});
    const dialog = el('dialog');
    dialog.className = 'tb-visit';
    dialog.setAttribute('aria-labelledby', 'visit-title');
    const heading = el('h3', label + (entering ? ' · Bắt đầu làm' : ' · Nộp kết quả'));
    heading.id = 'visit-title';
    const tip = el('p');
    const message = el('p');
    message.setAttribute('role', 'status');
    function note(text, error = false) {
      message.textContent = text;
      message.classList.toggle('visit-error', error);
    }
    function btn(name, handler) {
      return Object.assign(el('button', name), {type:'button', onclick:handler});
    }
    const contents = el('div');
    const primary = btn(issuing ? 'Tạo mã' : 'Xác nhận ' + label, submit);
    primary.className = 'visit-primary';
    const actions = el('div');
    actions.className = 'visit-actions';
    actions.append(primary, btn('Đóng', () => finish(true)));
    dialog.append(el('small', 'TẠI CHỖ  ·  ' + (entering ? '1 / 2' : '2 / 2')), heading,
      el('strong', e.jobTitle + ' · ' + e.partnerName), tip, contents, message, actions);

    const input = el('input');
    const video = el('video');
    const camera = btn('Quét QR', startCamera);
    const file = el('input');
    const canvas = el('canvas');
    let stream, frameTimer, expiryTimer, generation = 0, attempt, working = false;
    function stopCamera() {
      generation++;
      clearTimeout(frameTimer);
      stream?.getTracks().forEach(t => t.stop());
      stream = null;
      video.srcObject = null;
      video.hidden = true;
      camera.textContent = 'Quét QR';
    }
    function onHide() { if (document.hidden) stopCamera(); }
    function onLeave() { finish(false); }
    function finish(update) {
      if (active !== onLeave) return;
      active = null;
      stopCamera();
      clearInterval(expiryTimer);
      document.removeEventListener('visibilitychange', onHide);
      window.removeEventListener('pagehide', onLeave);
      dialog.close();
      dialog.remove();
      if (update) refresh();
    }
    function decode(source, width, height, limit = 960) {
      const scale = Math.min(1, limit / Math.max(width, height));
      const w = canvas.width = Math.max(1, Math.round(width * scale));
      const h = canvas.height = Math.max(1, Math.round(height * scale));
      const ctx = canvas.getContext('2d', {willReadFrequently:true});
      ctx.imageSmoothingQuality = 'high'; // thu nhỏ kỹ để bớt hạt nhiễu của ảnh chụp
      ctx.drawImage(source, 0, 0, w, h);
      const qr = jsQR(ctx.getImageData(0, 0, w, h).data, w, h);
      if (!qr) return false;
      stopCamera();
      input.value = visitQr.read(qr.data, e.contractId, phase) || '';
      if (input.value) note('Đã đọc QR. Kiểm tra thông tin rồi bấm xác nhận.');
      else note('Mã QR không đúng hợp đồng hoặc khác mốc xác nhận.', true);
      return true;
    }
    async function startCamera() {
      if (stream || camera.textContent !== 'Quét QR') return stopCamera();
      const token = ++generation;
      camera.textContent = 'Dừng quét';
      note('Hướng camera vào mã QR của người thuê.');
      try {
        const source = await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}}, audio:false});
        if (token !== generation) { source.getTracks().forEach(t => t.stop()); return; }
        stream = source;
        video.srcObject = stream;
        video.hidden = false;
        await video.play();
        const deadline = Date.now() + 60000;
        function scan() {
          if (token !== generation) return;
          try {
            if (video.readyState >= 2 && decode(video, video.videoWidth, video.videoHeight)) return;
            if (Date.now() < deadline) { frameTimer = setTimeout(scan, 180); return; }
          } catch { /* Giữ đường nhập tay khi trình duyệt không đọc được hình. */ }
          stopCamera();
          note('Chưa đọc được QR. Hãy quét lại hoặc nhập OTP.', true);
        }
        scan();
      } catch {
        if (token !== generation) return;
        stopCamera();
        note('Camera cần HTTPS hoặc localhost và quyền truy cập. Bạn có thể chọn ảnh hoặc nhập OTP.', true);
      }
    }
    async function readImage() {
      stopCamera();
      const token = generation;
      const image = file.files[0];
      file.value = '';
      if (!image) return;
      if (image.size > 20 * 1024 * 1024) return note('Ảnh QR tối đa 20 MB.', true); // ảnh chỉ đọc tại máy, không tải lên
      let bitmap;
      try {
        bitmap = await createImageBitmap(image);
        // Mã nhỏ trong ảnh lớn thì đọc thêm lượt nữa ở cỡ to hơn.
        if (token === generation && !decode(bitmap, bitmap.width, bitmap.height)
            && !decode(bitmap, bitmap.width, bitmap.height, 1440)) {
          note('Không tìm thấy QR. Thử ảnh rõ hơn hoặc nhập OTP.', true);
        }
      } catch {
        if (token === generation) note('Không đọc được ảnh. Hãy nhập OTP.', true);
      } finally { bitmap?.close(); }
    }
    function showCode(code, until) {
      const digits = el('output', code);
      const image = el('img');
      image.alt = 'QR ' + label;
      try { image.src = visitQr.image(e.contractId, phase, code); }
      catch { image.hidden = true; }
      contents.replaceChildren(image, digits);
      primary.textContent = 'Cấp lại mã';
      function tick() {
        const left = Math.ceil((until - Date.now()) / 1000);
        if (left <= 0) {
          clearInterval(expiryTimer);
          contents.replaceChildren();
          note('Mã đã hết hạn. Hãy cấp lại mã.', true);
        } else note('Còn ' + Math.floor(left / 60) + ' phút ' + (left % 60) + ' giây · Cấp lại sẽ hủy mã cũ.');
      }
      expiryTimer = setInterval(tick, 1000);
      tick();
    }
    async function submit() {
      if (working) return;
      stopCamera();
      const code = input.value.trim();
      if (!issuing && !/^[0-9]{6}$/.test(code)) {
        note('Cần nhập đúng 6 chữ số.', true);
        input.focus();
        return;
      }
      working = true;
      primary.disabled = input.disabled = camera.disabled = file.disabled = true;
      try {
        if (issuing) {
          clearInterval(expiryTimer);
          contents.replaceChildren();
          note('Đang tạo mã…');
          const until = Date.now() + 600000;
          const result = await api(route, 'POST');
          if (dialog.open) showCode(result.code, until);
        } else {
          if (!attempt || attempt.code !== code) attempt = {key:crypto.randomUUID(), code};
          const result = await api(route + '/verify', 'POST', {code}, false, {'Idempotency-Key':attempt.key});
          if (!dialog.open) return;
          if (result.accepted) return finish(true);
          attempt = null;
          input.value = '';
          note('Mã sai, đã hết hạn hoặc đã bị khóa. Kiểm tra lại với người thuê.', true);
        }
      } catch (err) {
        note(err instanceof TypeError || err.status >= 500
          ? 'Chưa nhận được phản hồi. Hãy thử lại.' : err.message, true);
      } finally {
        primary.disabled = input.disabled = camera.disabled = file.disabled = false;
        working = false;
      }
    }
    if (issuing) {
      tip.textContent = entering ? 'Chỉ đưa mã cho người làm khi cả hai đã có mặt.'
        : 'Chỉ đưa mã khi công việc đã xong. Sau khi xác nhận, hợp đồng sẽ chờ duyệt.';
    } else {
      tip.textContent = entering ? 'Xác nhận để bắt đầu. Hủy sau bước này có thể bị phạt.'
        : 'Xác nhận để nộp kết quả và chuyển sang chờ người thuê duyệt.';
      Object.assign(input, {type:'text', inputMode:'numeric', maxLength:6, autocomplete:'one-time-code', placeholder:'000000'});
      input.setAttribute('aria-label', 'OTP 6 số');
      input.oninput = () => { stopCamera(); note(''); };
      input.onkeydown = event => { if (event.key === 'Enter') submit(); };
      video.playsInline = video.muted = video.hidden = true;
      Object.assign(file, {type:'file', accept:'image/png,image/jpeg,image/webp,image/gif', hidden:true, onchange:readImage});
      const options = el('div');
      options.className = 'visit-actions';
      options.append(camera, btn('Chọn ảnh QR', () => file.click()), file);
      contents.append(options, video, el('p', 'Hoặc nhập OTP 6 số'), input);
    }
    active = onLeave;
    dialog.oncancel = event => { event.preventDefault(); finish(true); };
    document.addEventListener('visibilitychange', onHide);
    window.addEventListener('pagehide', onLeave);
    document.body.append(dialog);
    dialog.showModal();
  }
  return {open, close};
}
