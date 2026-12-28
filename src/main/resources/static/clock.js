'use strict';

/**
 * Trình duyệt tiếng Anh hiện ô datetime-local theo 12 giờ, trong đó "12:44 AM" là 0 giờ 44 đêm nên rất dễ chọn nhầm.
 * clock24 thay phần nhìn thấy bằng ngày, giờ 00–23 và phút. Ô gốc bị ẩn nhưng vẫn giữ giá trị cho các màn hình khác đọc, ghi.
 */
function clock24(input) {
  const native = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');
  const box = document.createElement('span'), day = document.createElement('input');
  const label = input.getAttribute('aria-label') || '', must = input.required;
  function list(count, name) {
    const select = document.createElement('select');
    select.setAttribute('aria-label',(label + ' ' + name).trim());
    select.add(new Option('--',''));
    for (let i = 0; i < count; i++) select.add(new Option(String(i).padStart(2,'0')));
    return select;
  }
  const hour = list(24,'giờ (00–23)'), minute = list(60,'phút');
  day.type = 'date';
  if (label) day.setAttribute('aria-label',label + ' ngày');
  for (const limit of ['min','max']) {
    if (input[limit]) day[limit] = input[limit].slice(0,10);
    input.removeAttribute(limit); // ô ẩn mà còn điều kiện thì trình duyệt chặn gửi mà không báo được
  }
  box.className = 'clock24';
  box.append(day,hour,node(':'),minute);
  function node(text) { return document.createTextNode(text); }

  function draw() {
    const [date = '', time = ''] = native.get.call(input).split('T');
    [day.value,hour.value,minute.value] = [date,time.slice(0,2),time.slice(3,5)];
    check();
  }
  function check() { // bỏ trống cả ba hoặc chọn đủ cả ba
    day.required = hour.required = minute.required = must || !!(day.value || hour.value || minute.value);
  }
  box.onchange = () => {
    check();
    native.set.call(input,day.value && hour.value && minute.value ? day.value + 'T' + hour.value + ':' + minute.value : '');
    input.dispatchEvent(new Event('change'));
  };
  Object.defineProperty(input,'value',{get:() => native.get.call(input), set(value) { native.set.call(input,value); draw(); }});
  input.form?.addEventListener('reset',() => setTimeout(draw));
  input.required = false;
  input.hidden = true;
  input.dataset.clock = '24';
  input.before(box); // đứng trước ô gốc để bấm vào nhãn là tới ô ngày
  draw();
}
function clockAll(root = document) {
  root.querySelectorAll('input[type=datetime-local]:not([data-clock])').forEach(clock24);
}
