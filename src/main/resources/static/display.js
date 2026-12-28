'use strict';

// Tùy chọn hiển thị trong trang Cài đặt. Chỉ lưu trên trình duyệt này, không có dữ liệu cá nhân.
const display = (() => {
  const form = document.getElementById('display-form'), root = document.documentElement;
  const values = {theme:'light', size:'100', start:'profile', radius:'8'};
  try { Object.assign(values,JSON.parse(localStorage.getItem('timebank.display'))); } catch { /* bị chặn lưu trữ thì dùng mặc định */ }
  function apply() {
    root.dataset.theme = values.theme;
    root.style.fontSize = values.size + '%';
  }
  for (const key in values) {
    form.elements[key].value = values[key];
    if (!form.elements[key].value) form.elements[key].selectedIndex = 0; // giá trị cũ không còn trong danh sách
    values[key] = form.elements[key].value;
  }
  form.onchange = () => {
    Object.assign(values,Object.fromEntries(new FormData(form)));
    apply();
    try { localStorage.setItem('timebank.display',JSON.stringify(values)); } catch { /* vẫn áp dụng cho lần mở này */ }
  };
  apply();
  return {start:() => values.start, radius:() => values.radius};
})();
