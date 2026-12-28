'use strict';
// [tên, method, đường dẫn, trường body]; {x} trong đường dẫn thành ô nhập.
const OPS = [
    ['Hỏi trợ lý', 'POST', 'assistant', ['question']],
    ['Số dư', 'GET', 'me/wallet'], ['Sao kê', 'GET', 'me/statement'],
    ['Thông báo', 'GET', 'me/notifications'], ['Việc hợp với tôi', 'GET', 'matching/jobs'],
    ['Bắt đầu làm trực tuyến', 'POST', 'contracts/{contractId}/start'],
    ['Mở tranh chấp', 'POST', 'contracts/{contractId}/dispute', ['reason']],
    ['Tạo mã Check-in', 'POST', 'contracts/{contractId}/check-in/otp'],
    ['Nhập mã Check-in', 'POST', 'contracts/{contractId}/check-in/otp/verify', ['code']],
    ['Tạo mã Check-out', 'POST', 'contracts/{contractId}/check-out/otp'],
    ['Nhập mã Check-out', 'POST', 'contracts/{contractId}/check-out/otp/verify', ['code']],
    ['Đánh giá', 'POST', 'contracts/{contractId}/rating', ['stars', 'tags', 'comment']],
    ['Điểm uy tín', 'GET', 'members/{memberId}/reputation'],
    ['Tố cáo', 'POST', 'contracts/{contractId}/report', ['reason']],
    ['Danh sách quà', 'GET', 'rewards'], ['Đổi quà', 'POST', 'rewards/{rewardId}/redeem'], ['Phiếu quà của tôi', 'GET', 'rewards/mine'],
    ['Admin: hủy phiếu quà', 'POST', 'admin/redemptions/{voucherId}/cancel', ['reason']],
    ['Admin: đơn tố cáo', 'GET', 'admin/reports'],
    ['Admin: phân xử', 'POST', 'admin/reports/{contractId}/resolve', ['award', 'reason']],
    ['Admin: cặp đáng ngờ', 'GET', 'admin/suspects'],
    ['Admin: tài khoản nghi trùng', 'GET', 'admin/clones']
];
const $ = id => document.getElementById(id);
let token = '';
OPS.forEach((op, i) => $('op').add(new Option(op[0], i)));
function render() {
    const [, , path, body = []] = OPS[$('op').value];
    const names = [...[...path.matchAll(/\{(\w+)\}/g)].map(m => m[1]), ...body];
    $('fields').replaceChildren(...names.map(n => Object.assign(document.createElement('input'), {name: n, placeholder: n})));
}
async function call(method, path, body) {
    const headers = {'Content-Type': 'application/json'};
    if (token) headers.Authorization = 'Bearer ' + token;
    if (method === 'POST') headers['Idempotency-Key'] = crypto.randomUUID();
    const res = await fetch('/api/v1/' + path, {method, headers, body: body && JSON.stringify(body)});
    const text = await res.text();
    if (!res.ok) throw new Error(res.status + ' ' + text);
    return text ? JSON.parse(text) : 'Thành công';
}
async function show(work) {
    try { $('out').textContent = JSON.stringify(await work(), null, 2); }
    catch (e) { $('out').textContent = e.message; }
}
$('op').onchange = render;
$('login').onsubmit = e => {
    e.preventDefault();
    show(async () => {
        const session = await call('POST', 'auth/login', Object.fromEntries(new FormData(e.target)));
        token = session.accessToken;
        return 'Đã đăng nhập. memberId của bạn: ' + session.memberId;
    });
};
$('run').onclick = () => {
    let [, method, path, body] = OPS[$('op').value];
    const values = {};
    $('fields').querySelectorAll('input').forEach(i => values[i.name] = i.value.trim() || null);
    if (values.tags) values.tags = values.tags.split(',').map(tag => tag.trim()); // F07 nhận danh sách
    path = path.replace(/\{(\w+)\}/g, (_, n) => encodeURIComponent(values[n]));
    show(async () => {
        const result = await call(method, path, body && Object.fromEntries(body.map(n => [n, values[n]])));
        const phase = /\/(check-in|check-out)\/otp$/.exec(path)?.[1];
        if (phase && result?.code) return {...result, phase, contractId:values.contractId.toLowerCase()};
        return result;
    });
};
render();

// Nộp và tải file nghiệm thu (tối đa 1 MB).
async function fileCall(method, body) {
    const id = encodeURIComponent($('contract').value.trim());
    const headers = {Authorization: 'Bearer ' + token, 'Content-Type': 'application/octet-stream'};
    if (body) headers['Idempotency-Key'] = crypto.randomUUID();
    const res = await fetch('/api/v1/contracts/' + id + '/file', {method, headers, body});
    if (!res.ok) throw new Error(res.status + ' ' + await res.text());
    return res;
}
$('upload').onclick = () => show(async () => {
    const file = $('file').files[0];
    if (!file) throw new Error('Chưa chọn file');
    await fileCall('POST', file);
    return 'Đã nộp';
});
$('download').onclick = () => show(async () => {
    const link = Object.assign(document.createElement('a'),
        {href: URL.createObjectURL(await (await fileCall('GET')).blob()), download: 'bang-chung'});
    link.click();
    URL.revokeObjectURL(link.href);
    return 'Đã tải';
});

// QR cho mã OTP: hiện khi kết quả có trường code.
new MutationObserver(() => {
    const image = $('qr');
    image.hidden = true;
    image.removeAttribute('src');
    let result;
    try { result = JSON.parse($('out').textContent); } catch { return; }
    if (result?.phase && result.contractId && /^[0-9]{6}$/.test(result.code)) {
        image.src = visitQr.image(result.contractId, result.phase, result.code);
        image.hidden = false;
    }
}).observe($('out'), {childList: true});
// Gần thời gian thực bằng cách hỏi lại mỗi 3 giây, chỉ với lệnh đọc.
setInterval(() => {
    if ($('live').checked && token && OPS[$('op').value][1] === 'GET') $('run').click();
}, 3000);
