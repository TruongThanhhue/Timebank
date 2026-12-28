// Dùng chung cho các kịch bản trình duyệt trong thư mục này.
let poster = 0;

/** Người thuê đã có 50 coin (tests/roles.sql), mỗi lần gọi trả một người khác. Người mới đăng ký có 0 coin nên không đăng tin được. */
exports.poster = () => ({email:'thue'+(++poster)+'@example.test',password:'TrangThai123'});

/** Chọn ngày, giờ, phút như người dùng. value là 2030-01-31T17:00, input là ô gốc đang bị clock.js ẩn. */
exports.setTime = async (input, value) => {
  const box = input.locator('xpath=preceding-sibling::span[1]'), [day,time] = value.split('T'), [hour,minute] = time.split(':');
  await box.locator('input').fill(day);
  await box.locator('select').nth(0).selectOption(hour);
  await box.locator('select').nth(1).selectOption(minute);
};

exports.logout = async page => {
  await page.click('#header-profile-btn');
  await page.click('#account-menu [data-click=handleLogout]');
};
