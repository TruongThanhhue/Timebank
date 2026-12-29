'use strict';
const statusLine = document.getElementById('status'), heading = document.getElementById('heading');
const retry = document.getElementById('retry'), cancel = document.getElementById('cancel');
let finished = false;
async function send(value) {
  if (finished) return;
  finished = true;
  retry.hidden = cancel.hidden = true;
  try {
    const reply = await fetch('fix', {method:'POST',headers:{'X-TimeBank-Fix':'1'},body:value});
    if (!reply.ok) throw new Error();
    heading.textContent = value === 'cancel' ? 'Đã hủy định vị' : 'Đã nhận vị trí';
    statusLine.textContent = 'Bạn có thể đóng thẻ này và quay lại cửa sổ TimeBank.';
  } catch {
    heading.textContent = 'Yêu cầu đã hết hạn';
    statusLine.textContent = 'Quay lại TimeBank và bấm nút định vị để thử lại.';
  }
}
async function requestLocation() {
  retry.hidden = true;
  try {
    const at = await locate();
    await send([at.lat, at.lng, at.accuracy].join(','));
  } catch (error) {
    if (finished) return;
    statusLine.textContent = error.message + ' Bạn cũng có thể quay lại TimeBank để chọn trên bản đồ.';
    retry.hidden = false;
  }
}
retry.onclick = requestLocation;
cancel.onclick = () => send('cancel');
requestLocation();
