'use strict';
// Các màn hình minh họa của nhóm chỉ dùng bộ nhớ của trang, tách khỏi dữ liệu F01/F09.
function asText(value) {
  const span = document.createElement('span');
  span.textContent = String(value);
  return span.innerHTML;
}
// ==================== STATE & GROUNDED DATA ====================
const CATEGORIES = ['Tất cả', 'Công nghệ & IT', 'Gia sư & Học tập', 'Thiết kế & Media', 'Sửa chữa & Gia đình', 'Dịch thuật'];

// Tọa độ minh họa từ bản thiết kế của nhóm.
const DISTRICT_COORDS = {
  'Tây Hồ, Hà Nội': [21.0689, 105.8105],
  'Ba Đình, Hà Nội': [21.0341, 105.8145],
  'Cầu Giấy, Hà Nội': [21.0323, 105.8007],
  'Hoàn Kiếm, Hà Nội': [21.0278, 105.8342],
  'Thanh Xuân, Hà Nội': [20.9947, 105.7998],
  'Làm việc Online': [21.0689, 105.8105]
};

const initialPreview = {

  currentView: 'home',
  selectedCategory: 'Tất cả',
  walletCoin: 480,
  escrowCoin: 220,
  selectedTopup: { coin: 100, vnd: 100000, bonus: 0 },
  selectedRating: 5,
user: { name: 'Minh Nguyễn', initials: 'MN' },
  jobs: [
    {
      id: 'job-1',
      type: 'hire',
      title: 'Cần hỗ trợ sửa lỗi đồ án Java Spring Boot & kết nối MySQL',
      category: 'Công nghệ & IT',
      desc: 'Nhóm mình đang làm chức năng kí quỹ Escrow nhưng bị lỗi transaction rollback. Cần bạn có kinh nghiệm kèm trực tiếp 3 giờ tại quán cafe khu Tây Hồ hoặc Cầu Giấy.',
      hours: 3,
      coin: 240,
      negotiable: true,
      mode: 'Trực tiếp',
      location: 'Cầu Giấy, Hà Nội',
      coords: [21.0323, 105.8007],
      distanceKm: 4.2,
      author: 'Trần Hải Đăng',
      authorInitials: 'HĐ',
      rating: 4.9
    },
    {
      id: 'job-2',
      type: 'hire',
      title: 'Tìm gia sư luyện nói Tiếng Anh giao tiếp 2 buổi/tuần',
      category: 'Gia sư & Học tập',
      desc: 'Cần bạn phát âm chuẩn luyện phản xạ giao tiếp chủ đề công sở và phỏng vấn thực tập. Có thể trao đổi trực tiếp gần Hồ Tây.',
      hours: 2,
      coin: 140,
      negotiable: true,
      mode: 'Trực tiếp',
      location: 'Tây Hồ, Hà Nội',
      coords: [21.0689, 105.8105],
      distanceKm: 1.1,
      author: 'Lê Thu Hà',
      authorInitials: 'TH',
      rating: 5.0
    },
    {
      id: 'job-3',
      type: 'offer',
      title: 'Nhận thiết kế slide thuyết trình Canva / PowerPoint chuẩn bố cục',
      category: 'Thiết kế & Media',
      desc: 'Mình chuyên làm slide đồ án, báo cáo thực tập phong cách tối giản, sạch chữ, không lỗi font. Hoàn thành nhanh trong 24h.',
      hours: 2,
      coin: 120,
      negotiable: true,
      mode: 'Online',
      location: 'Ba Đình, Hà Nội',
      coords: [21.0341, 105.8145],
      distanceKm: 3.9,
      author: 'Phạm Ngọc Mai',
      authorInitials: 'NM',
      rating: 4.8
    },
    {
      id: 'job-4',
      type: 'hire',
      title: 'Cần người vệ sinh laptop, tra keo tản nhiệt & cài song song Ubuntu',
      category: 'Sửa chữa & Gia đình',
      desc: 'Máy Dell Latitude 7480 dạo này hơi nóng, mình cần bạn rành phần cứng và Linux hỗ trợ vệ sinh sạch sẽ và phân vùng dual-boot an toàn.',
      hours: 2,
      coin: 160,
      negotiable: true,
      mode: 'Trực tiếp',
      location: 'Hoàn Kiếm, Hà Nội',
      coords: [21.0278, 105.8342],
      distanceKm: 5.2,
      author: 'Nguyễn Hoàng Nam',
      authorInitials: 'HN',
      rating: 4.7
    },
    {
      id: 'job-5',
      type: 'hire',
      title: 'Dịch tài liệu kỹ thuật bảo mật web Anh - Việt (khoảng 10 trang)',
      category: 'Dịch thuật',
      desc: 'Tài liệu về lỗ hổng OWASP Top 10, cần giữ đúng thuật ngữ chuyên ngành CNTT. Có thể trao đổi online hoặc gặp trực tiếp.',
      hours: 4,
      coin: 260,
      negotiable: true,
      mode: 'Linh hoạt',
      location: 'Thanh Xuân, Hà Nội',
      coords: [20.9947, 105.7998],
      distanceKm: 8.3,
      author: 'Đỗ Khánh Linh',
      authorInitials: 'KL',
      rating: 4.9
    },
    {
      id: 'job-6',
      type: 'offer',
      title: 'Nhận chụp ảnh kỷ yếu mini & chỉnh màu Lightroom khu vực Hồ Tây',
      category: 'Thiết kế & Media',
      desc: 'Mình có sẵn máy Sony A6400 + ống kính chân dung, nhận chụp 2 tiếng cuối tuần và giao ảnh chỉnh màu ngay trong ngày.',
      hours: 2,
      coin: 200,
      negotiable: false,
      mode: 'Trực tiếp',
      location: 'Tây Hồ, Hà Nội',
      coords: [21.0662, 105.8185],
      distanceKm: 1.5,
      author: 'Vũ Gia Bảo',
      authorInitials: 'GB',
      rating: 5.0
    }
  ],
  conversations: [
    {
      id: 'conv-1',
      partner: 'Trần Hải Đăng',
      initials: 'HĐ',
      roleBadge: 'Bạn nhận việc',
      jobTitle: 'Sửa lỗi đồ án Java Spring Boot & MySQL',
      status: 'Đang thương lượng',
      unread: 1,
      messages: [
        { sender: 'partner', text: 'Chào Minh, mình thấy hồ sơ bạn chuyên Java. Tối nay 19h bạn rảnh xem giúp mình lỗi transaction được không?', time: '14:10' },
        { sender: 'me', text: 'Chào Đăng! Tối nay 19h mình rảnh nhé. Lỗi rollback thường do cấu hình @Transactional hoặc engine bảng MySQL.', time: '14:12' },
        { sender: 'partner', text: 'Tuyệt quá! Mình đề xuất chốt 3 giờ với mức 220 Coin nhé, bạn thấy ổn không?', time: '14:15' },
        { sender: 'proposal', hours: 3, coin: 220, status: 'pending', by: 'partner', time: '14:15' }
      ]
    },
    {
      id: 'conv-2',
      partner: 'Lê Thu Hà',
      initials: 'TH',
      roleBadge: 'Bạn thuê',
      jobTitle: 'Thiết kế slide thuyết trình nhóm',
      status: 'Đã kí quỹ Escrow',
      unread: 1,
      messages: [
        { sender: 'me', text: 'Hà ơi, mình đã khóa 120 Coin vào kí quỹ Escrow rồi nhé. Bạn gửi mình bản nháp 5 slide đầu trước nha.', time: '10:05' },
        { sender: 'partner', text: 'Mình nhận được thông báo Escrow rồi! Tầm 16h chiều nay mình gửi bạn bản nháp để góp ý màu sắc nhé.', time: '10:08' }
      ]
    }
  ],
  activeConvId: 'conv-1',
  escrows: [
    {
      id: 'HD-2026-089',
      title: 'Thiết kế slide thuyết trình đồ án TimeBank',
      partner: 'Lê Thu Hà',
      role: 'Bạn thuê',
      hours: 2,
      coin: 120,
      step: 3, // 1: Thỏa thuận, 2: Khóa Coin, 3: Đang làm, 4: Giải ngân
      status: 'Đang thực hiện',
      deadline: '18/12/2026'
    },
    {
      id: 'HD-2026-092',
      title: 'Hỗ trợ cài đặt Ubuntu & vệ sinh laptop',
      partner: 'Nguyễn Hoàng Nam',
      role: 'Bạn nhận việc',
      hours: 2,
      coin: 100,
      step: 2,
      status: 'Đã khóa Coin Escrow',
      deadline: '19/12/2026'
    }
  ],
  transactions: [
    { id: 'GD-9041', desc: 'Kí quỹ Escrow hợp đồng HD-2026-089 (Lê Thu Hà)', type: 'escrow', time: '17/12/2026 10:04', amount: -120 },
    { id: 'GD-9038', desc: 'Nhận giải ngân hoàn thành: Sửa bug Java Swing', type: 'release', time: '15/12/2026 20:30', amount: +210 },
    { id: 'GD-9025', desc: 'Nạp gói 200 Coin qua VietQR (+10 Coin thưởng)', type: 'topup', time: '12/12/2026 09:15', amount: +210 },
    { id: 'GD-9019', desc: 'Rút Coin về Vietcombank (*5012)', type: 'withdraw', time: '09/12/2026 16:40', amount: -150 }
  ],
  vouchers: [
    { code: 'TIMEBANK50', title: 'Miễn 100% phí kí quỹ Escrow', desc: 'Áp dụng cho hợp đồng có giá trị từ 100 Coin trở lên.', exp: '31/12/2026', saved: false },
    { code: 'HOANTRA20', title: 'Hoàn 20 Coin khi thuê lần đầu', desc: 'Tự động cộng vào ví ngay sau khi hoàn thành đánh giá 5★.', exp: '25/12/2026', saved: true },
    { code: 'BANMOI30', title: 'Tặng 30 Coin khi mời bạn bè', desc: 'Cả hai cùng nhận thưởng khi bạn bè xác thực CCCD/SV.', exp: '15/01/2027', saved: false }
  ],
  events: [
    { id: 'ev-1', title: 'Workshop: Định giá kỹ năng & Thương lượng hiệu quả', date: '20/12/2026 • 14:00', loc: 'Không gian sáng tạo Cầu Giấy', joined: 64, registered: false },
    { id: 'ev-2', title: 'Ngày hội Trao đổi Thời gian Sinh viên Hà Nội', date: '24/12/2026 • 08:30', loc: 'Phố đi bộ Trịnh Công Sơn, Tây Hồ', joined: 142, registered: true },
    { id: 'ev-3', title: 'Thử thách 10 Giờ Thiện Nguyện Cuối Năm', date: '28/12/2026 • Cả ngày', loc: 'Online & Trực tiếp toàn Hà Nội', joined: 89, registered: false }
  ],
  submittedReviews: [
    { job: 'Hướng dẫn cài đặt Linux & Docker', partner: 'Đặng Quỳnh Anh', rating: 5, tags: ['Đúng giờ', 'Giao tiếp rõ ràng'], comment: 'Đối tác chuẩn bị sẵn câu hỏi rất rõ ràng, hợp tác cực kỳ thoải mái!', date: '14/12/2026' }
  ],
  disputes: [
    { id: 'KN-2026-014', contract: 'HD-2026-071 • Tài khoản demo', reason: 'Không hoàn thành đúng thời hạn cam kết', freeze: true, status: 'Đã hoàn 100% Coin về ví', date: '05/12/2026' }
  ],
  aiMessages: [
    { role: 'ai', text: 'Xin chào! Mình là Trợ lý AI của TimeBank. Mình có thể giúp bạn định giá Coin, giải thích cơ chế kí quỹ Escrow, hoặc tìm việc phù hợp quanh Tây Hồ.' }
  ]
};

let state;
let nearbyMap = null;
let nearbyMarkersLayer = null;
let nearbyCircle = null;

function syncWalletDisplays() {
  const homeCoin = document.getElementById('home-kpi-coin');
  if (homeCoin) homeCoin.textContent = state.walletCoin;
  const homeEscrow = document.getElementById('home-kpi-escrow');
  if (homeEscrow) homeEscrow.textContent = state.escrowCoin;
  const wBal = document.getElementById('wallet-balance-val');
  if (wBal) wBal.textContent = state.walletCoin;
  const wVnd = document.getElementById('wallet-vnd-val');
  if (wVnd) wVnd.textContent = (state.walletCoin * 1000).toLocaleString('vi-VN');
  const wEsc = document.getElementById('wallet-escrow-val');
  if (wEsc) wEsc.textContent = state.escrowCoin;
}
// ==================== 1. HOME JOBS ====================
function renderCategoryPills() {
  const wrap = document.getElementById('home-category-pills');
  wrap.innerHTML = CATEGORIES.map(cat => {
    const active = state.selectedCategory === cat;
    return `<button type="button" data-click="selectCategory" data-arg="${cat}" class="shrink-0 px-3.5 py-1.5 rounded-full text-xs font-semibold transition ${
      active ? 'bg-brand-500 text-white shadow-xs' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
    }">${cat}</button>`;
  }).join('');
}

function selectCategory(cat) {
  state.selectedCategory = cat;
  renderCategoryPills();
  renderHomeJobs();
}

function renderHomeJobs() {
  const q = (document.getElementById('home-search-input')?.value || '').toLowerCase().trim();
  const type = document.getElementById('home-type-filter')?.value || 'all';
  const sort = document.getElementById('home-sort')?.value || 'newest';

  let list = state.jobs.filter(j => {
    const matchCat = state.selectedCategory === 'Tất cả' || j.category === state.selectedCategory;
    const matchType = type === 'all' || j.type === type;
    const matchQ = !q || j.title.toLowerCase().includes(q) || j.desc.toLowerCase().includes(q) || j.location.toLowerCase().includes(q);
    return matchCat && matchType && matchQ;
  });

  if (sort === 'coin_desc') list = [...list].sort((a, b) => b.coin - a.coin);
  if (sort === 'distance') list = [...list].sort((a, b) => a.distanceKm - b.distanceKm);

  document.getElementById('home-job-count').textContent = `Hiển thị ${list.length} công việc`;
  const grid = document.getElementById('home-jobs-grid');
  if (!list.length) {
    grid.innerHTML = `<div class="col-span-full bg-white p-10 rounded-2xl border border-slate-200 text-center text-sm text-slate-500">Không tìm thấy công việc nào khớp bộ lọc. Hãy thử từ khóa khác!</div>`;
    return;
  }

  grid.innerHTML = list.map(j => `
    <article class="bg-white rounded-2xl border border-slate-200/80 shadow-sm hover:shadow-md hover:border-brand-300 transition p-5 flex flex-col justify-between gap-4">
      <div class="space-y-3">
        <div class="flex items-center justify-between gap-2">
          <span class="px-2.5 py-1 rounded-full text-[11px] font-bold ${j.type === 'hire' ? 'bg-brand-50 text-brand-700' : 'bg-indigo-50 text-indigo-700'}">
            ${j.type === 'hire' ? 'Cần thuê' : 'Nhận làm'} • ${j.category}
          </span>
          ${j.negotiable ? '<span class="text-[11px] font-semibold text-emerald-600">Thương lượng</span>' : '<span class="text-[11px] font-semibold text-slate-400">Giá cố định</span>'}
        </div>
        <h3 class="text-base font-bold text-slate-900 leading-snug line-clamp-2">${asText(j.title)}</h3>
        <p class="text-xs text-slate-600 leading-relaxed line-clamp-2">${asText(j.desc)}</p>
      </div>

      <div class="space-y-3 pt-2 border-t border-slate-100">
        <div class="flex items-center justify-between text-xs">
          <span class="inline-flex items-center gap-1 font-extrabold text-amber-700 bg-amber-50 px-2.5 py-1 rounded-lg">
            <i data-lucide="coins" class="w-3.5 h-3.5 text-amber-500"></i> ${j.coin} Coin
          </span>
          <span class="text-slate-600 font-medium flex items-center gap-1"><i data-lucide="clock" class="w-3.5 h-3.5 text-slate-400"></i> ${j.hours} giờ</span>
          <span class="text-slate-500 flex items-center gap-1"><i data-lucide="map-pin" class="w-3.5 h-3.5 text-brand-500"></i> ${j.distanceKm} km</span>
        </div>

        <div class="flex items-center justify-between">
          <div class="flex items-center gap-2 min-w-0">
            <div class="w-7 h-7 rounded-full bg-slate-800 text-white text-[11px] font-bold flex items-center justify-center shrink-0">${asText(j.authorInitials)}</div>
            <div class="min-w-0">
              <div class="text-xs font-semibold text-slate-800 truncate">${asText(j.author)}</div>
              <div class="text-[11px] text-amber-500 font-semibold">★ ${j.rating}</div>
            </div>
          </div>
          <div class="flex items-center gap-1.5 shrink-0">
            <button type="button" data-click="openJobModal" data-arg="${j.id}" class="px-2.5 py-1.5 rounded-lg border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-600 transition">Chi tiết</button>
            <button type="button" data-click="startNegotiationFromJob" data-arg="${j.id}" class="px-3 py-1.5 rounded-lg bg-brand-500 hover:bg-brand-600 text-white text-xs font-semibold transition">Thương lượng</button>
          </div>
        </div>
      </div>
    </article>
  `).join('');
  if (window.lucide) lucide.createIcons();
}

function openJobModal(jobId) {
  const j = state.jobs.find(x => x.id === jobId);
  if (!j) return;
  document.getElementById('modal-job-cat').textContent = `${j.type === 'hire' ? 'Cần thuê' : 'Nhận làm'} • ${j.category}`;
  document.getElementById('modal-job-title').textContent = j.title;
  document.getElementById('modal-job-desc').textContent = j.desc;
  document.getElementById('modal-job-coin').textContent = `${j.coin} Coin`;
  document.getElementById('modal-job-hours').textContent = `${j.hours} giờ`;
  document.getElementById('modal-job-dist').textContent = `${j.distanceKm} km`;
  document.getElementById('modal-job-author').textContent = `${asText(j.author)} (★ ${j.rating})`;
  document.getElementById('modal-job-loc').textContent = `${asText(j.location)} • ${j.mode}`;
  document.getElementById('modal-negotiate-btn').onclick = () => {
    closeJobModal();
    startNegotiationFromJob(j.id);
  };
  document.getElementById('job-modal').classList.remove('hidden');
  if (window.lucide) lucide.createIcons();
}

function closeJobModal() {
  document.getElementById('job-modal').classList.add('hidden');
}

function startNegotiationFromJob(jobId) {
  if (identity.loggedIn()) { navigate('jobs'); return; } // đã đăng nhập thì ứng tuyển tin thật
  const j = state.jobs.find(x => x.id === jobId);
  if (!j) return;
  let existing = state.conversations.find(c => c.partner === j.author);
  if (!existing) {
    existing = {
      id: 'conv-' + Date.now(),
      partner: j.author,
      initials: j.authorInitials,
      roleBadge: j.type === 'hire' ? 'Bạn nhận việc' : 'Bạn thuê',
      jobTitle: j.title,
      status: 'Đang thương lượng',
      unread: 0,
      messages: [
        { sender: 'me', text: `Chào ${j.author}, mình quan tâm đến bài "${j.title}". Chúng ta trao đổi thêm về thời gian và mức ${j.coin} Coin nhé!`, time: 'Vừa xong' }
      ]
    };
    state.conversations.unshift(existing);
  }
  state.activeConvId = existing.id;
  document.getElementById('prop-hours').value = j.hours;
  document.getElementById('prop-coin').value = j.coin;
  navigate('chat');
  showToast(`Đã mở khung chat thương lượng với ${asText(j.author)}`, 'info');
}

// ==================== 2. NEARBY MAP & JOBS ====================
function initOrUpdateNearbyMap() {
  try {
    if (!nearbyMap && window.L) {
      nearbyMap = L.map('nearby-map').setView([21.045, 105.815], 12);
      L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}', {
        attribution: 'Tiles © Esri',
        maxZoom: 18
      }).on('tileerror', () => { document.getElementById('map-fallback').hidden = false; }).addTo(nearbyMap);
      nearbyMarkersLayer = L.layerGroup().addTo(nearbyMap);
    }
    if (nearbyMap) {
      nearbyMap.invalidateSize();
    }
  } catch (err) {
    // Fallback if Leaflet unavailable
  }
  updateNearbyFilters();
}

function updateNearbyFilters() {
  const radius = Number(document.getElementById('nearby-radius').value);
  const cat = document.getElementById('nearby-category').value;
  const minCoin = Number(document.getElementById('nearby-min-coin').value);
  document.getElementById('nearby-radius-label').textContent = `${radius} km`;

  const filtered = state.jobs.filter(j =>
    j.distanceKm <= radius &&
    (cat === 'Tất cả' || j.category === cat) &&
    j.coin >= minCoin
  ).sort((a, b) => a.distanceKm - b.distanceKm);

  const listEl = document.getElementById('nearby-jobs-list');
  if (!filtered.length) {
    listEl.innerHTML = `<div class="bg-white p-6 rounded-2xl border border-slate-200 text-center text-sm text-slate-500">Không có công việc nào trong bán kính ${radius} km khớp bộ lọc.</div>`;
  } else {
    listEl.innerHTML = filtered.map(j => `
      <div data-click="focusJobOnMap" data-arg="${j.id}" class="bg-white p-4 rounded-2xl border border-slate-200/80 hover:border-brand-400 shadow-xs cursor-pointer transition space-y-2">
        <div class="flex items-center justify-between gap-2">
          <span class="text-[11px] font-bold text-brand-700 bg-brand-50 px-2 py-0.5 rounded-md">${j.category}</span>
          <span class="text-xs font-bold text-slate-500">${j.distanceKm} km</span>
        </div>
        <h4 class="text-sm font-bold text-slate-900 leading-snug">${asText(j.title)}</h4>
        <div class="flex items-center justify-between text-xs text-slate-500">
          <span>${asText(j.location)}</span>
          <span class="font-extrabold text-amber-700">${j.coin} Coin / ${j.hours}h</span>
        </div>
        <div class="pt-2 border-t border-slate-100 flex justify-end gap-2">
          <button type="button" data-click="startNegotiationFromJob" data-arg="${j.id}" class="px-3 py-1 rounded-lg bg-brand-500 hover:bg-brand-600 text-white text-xs font-semibold">Thương lượng</button>
        </div>
      </div>
    `).join('');
  }

  if (nearbyMap && nearbyMarkersLayer && window.L) {
    nearbyMarkersLayer.clearLayers();
    if (nearbyCircle) nearbyMap.removeLayer(nearbyCircle);
    nearbyCircle = L.circle([21.0689, 105.8105], {
      color: '#19b3b1',
      fillColor: '#19b3b1',
      fillOpacity: 0.08,
      radius: radius * 1000
    }).addTo(nearbyMap);

    // User location marker
    L.circleMarker([21.0689, 105.8105], {
      radius: 7,
      fillColor: '#0f172a',
      color: '#ffffff',
      weight: 2,
      fillOpacity: 1
    }).bindPopup('<strong>Vị trí của bạn</strong><br/>Tây Hồ, Hà Nội').addTo(nearbyMarkersLayer);

    filtered.forEach(j => {
      const m = L.circleMarker(j.coords, {
        radius: 9,
        fillColor: '#19b3b1',
        color: '#ffffff',
        weight: 2.5,
        fillOpacity: 0.95
      }).bindPopup(`
        <div style="font-family:inherit;min-width:180px">
          <div style="font-weight:700;font-size:13px;margin-bottom:4px">${asText(j.title)}</div>
          <div style="font-size:12px;color:#b45309;font-weight:700">${j.coin} Coin • ${j.hours} giờ</div>
          <div style="font-size:11px;color:#64748b;margin:3px 0 6px">${asText(j.location)} (${j.distanceKm} km)</div>
          <button data-click="startNegotiationFromJob" data-arg="${j.id}" style="background:#19b3b1;color:#fff;border:none;padding:5px 10px;border-radius:8px;font-size:11px;font-weight:600;cursor:pointer;width:100%">Thương lượng ngay</button>
        </div>
      `);
      m.addTo(nearbyMarkersLayer);
    });
  }
}

function focusJobOnMap(jobId) {
  const j = state.jobs.find(x => x.id === jobId);
  if (j && nearbyMap) {
    nearbyMap.setView(j.coords, 14, { animate: true });
  }
}

function resetNearbyFilters() {
  document.getElementById('nearby-radius').value = 8;
  document.getElementById('nearby-category').value = 'Tất cả';
  document.getElementById('nearby-min-coin').value = 0;
  updateNearbyFilters();
}

// ==================== 3. POST JOB ====================
function updatePostPreview() {
  const type = document.querySelector('input[name="postType"]:checked')?.value || 'hire';
  const title = document.getElementById('post-title').value.trim() || 'Tiêu đề công việc sẽ hiển thị tại đây';
  const cat = document.getElementById('post-category').value;
  const loc = document.getElementById('post-location').value;
  const hours = document.getElementById('post-hours').value || 1;
  const coin = document.getElementById('post-coin').value || 0;
  const mode = document.getElementById('post-mode').value;
  const desc = document.getElementById('post-desc').value.trim() || 'Mô tả chi tiết yêu cầu của bạn sẽ giúp cộng tác viên hiểu rõ khối lượng công việc và thời gian thực hiện.';
  const neg = document.getElementById('post-negotiable').checked;

  document.getElementById('prev-badge').textContent = `${type === 'hire' ? 'Cần thuê' : 'Nhận làm'} • ${cat}`;
  document.getElementById('prev-neg').textContent = neg ? 'Có thương lượng' : 'Giá cố định';
  document.getElementById('prev-title').textContent = title;
  document.getElementById('prev-desc').textContent = desc;
  document.getElementById('prev-coin').textContent = `${coin} Coin`;
  document.getElementById('prev-hours').textContent = `${hours} giờ`;
  document.getElementById('prev-mode').textContent = mode;
  document.getElementById('prev-loc').textContent = loc;
}

function handlePostJobSubmit(e) {
  e.preventDefault();
  const type = document.querySelector('input[name="postType"]:checked')?.value || 'hire';
  const loc = document.getElementById('post-location').value;
  const newJob = {
    id: 'job-' + Date.now(),
    type,
    title: document.getElementById('post-title').value.trim(),
    category: document.getElementById('post-category').value,
    desc: document.getElementById('post-desc').value.trim(),
    hours: Number(document.getElementById('post-hours').value),
    coin: Number(document.getElementById('post-coin').value),
    negotiable: document.getElementById('post-negotiable').checked,
    mode: document.getElementById('post-mode').value,
    location: loc,
    coords: DISTRICT_COORDS[loc] || [21.0689, 105.8105],
    distanceKm: loc === 'Tây Hồ, Hà Nội' ? 0.8 : 3.5,
    author: state.user.name,
    authorInitials: state.user.initials,
    rating: 4.9
  };
  state.jobs.unshift(newJob);
  document.getElementById('post-job-form').reset();
  updatePostPreview();
  renderHomeJobs();
  showToast('Đã thêm bài vào bản xem trước.', 'success');
  navigate('home');
}

// ==================== 4. PEER NEGOTIATION CHAT ====================
function renderChatList() {
  const q = (document.getElementById('chat-search')?.value || '').toLowerCase();
  const wrap = document.getElementById('chat-conversation-list');

  wrap.innerHTML = state.conversations
    .filter(c => !q || c.partner.toLowerCase().includes(q) || c.jobTitle.toLowerCase().includes(q))
    .map(c => {
      const active = c.id === state.activeConvId;
      const lastMsg = c.messages[c.messages.length - 1];
      const preview = lastMsg?.sender === 'proposal' ? `[Đề xuất ${lastMsg.hours}h • ${lastMsg.coin} Coin]` : (lastMsg?.text || '');
      return `
        <button type="button" data-click="selectConversation" data-arg="${c.id}" class="w-full text-left p-3.5 flex items-start gap-3 transition ${active ? 'bg-brand-50/80' : 'hover:bg-slate-50'}">
          <div class="w-10 h-10 rounded-full ${active ? 'bg-brand-500' : 'bg-slate-700'} text-white text-xs font-bold flex items-center justify-center shrink-0">${c.initials}</div>
          <div class="min-w-0 flex-1">
            <div class="flex items-center justify-between gap-2">
              <span class="text-sm font-bold text-slate-900 truncate">${asText(c.partner)}</span>
              ${c.unread ? `<span class="w-5 h-5 rounded-full bg-rose-500 text-white text-[10px] font-bold flex items-center justify-center shrink-0">${c.unread}</span>` : ''}
            </div>
            <div class="text-[11px] font-semibold text-brand-700 truncate">${c.roleBadge} • ${asText(c.jobTitle)}</div>
            <div class="text-xs text-slate-500 truncate mt-0.5">${asText(preview)}</div>
          </div>
        </button>
      `;
    }).join('');
}

function selectConversation(id) {
  state.activeConvId = id;
  const conv = state.conversations.find(c => c.id === id);
  if (conv) conv.unread = 0;
  renderChatList();
  renderActiveChat();
}

function renderActiveChat() {
  const conv = state.conversations.find(c => c.id === state.activeConvId) || state.conversations[0];
  if (!conv) return;
  document.getElementById('chat-header').innerHTML = `
    <div class="flex items-center gap-3 min-w-0">
      <div class="w-10 h-10 rounded-full bg-brand-500 text-white text-xs font-bold flex items-center justify-center shrink-0">${conv.initials}</div>
      <div class="min-w-0">
        <div class="text-sm font-bold text-slate-900 truncate">${asText(conv.partner)} <span class="ml-1 px-2 py-0.5 rounded-full text-[10px] bg-slate-100 text-slate-600">${conv.roleBadge}</span></div>
        <div class="text-xs text-slate-500 truncate">${asText(conv.jobTitle)}</div>
      </div>
    </div>
    <div class="flex items-center gap-2">
      <span class="px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700">${conv.status}</span>
      <button type="button" data-click="navigate" data-arg="wallet" class="px-3 py-1.5 rounded-lg border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-700">Xem Kí quỹ</button>
    </div>
  `;

  const area = document.getElementById('chat-messages-area');
  area.innerHTML = conv.messages.map((m, idx) => {
    if (m.sender === 'proposal') {
      const accepted = m.status === 'accepted';
      return `
        <div class="flex justify-center">
          <div class="w-full max-w-sm bg-white rounded-2xl border-2 ${accepted ? 'border-emerald-400' : 'border-brand-300'} p-4 shadow-xs space-y-2.5">
            <div class="flex items-center justify-between text-xs font-bold ${accepted ? 'text-emerald-700' : 'text-brand-700'}">
              <span class="flex items-center gap-1.5"><i data-lucide="file-signature" class="w-4 h-4"></i> Đề xuất thỏa thuận TimeBank</span>
              <span>${m.time}</span>
            </div>
            <div class="grid grid-cols-2 gap-2 text-center">
              <div class="p-2 rounded-xl bg-slate-50"><div class="text-[11px] text-slate-500">Thời lượng</div><div class="text-sm font-bold">${m.hours} giờ</div></div>
              <div class="p-2 rounded-xl bg-amber-50"><div class="text-[11px] text-amber-700">Ngân sách</div><div class="text-sm font-extrabold text-amber-800">${m.coin} Coin</div></div>
            </div>
            ${accepted
              ? `<div class="text-center py-1.5 rounded-xl bg-emerald-50 text-emerald-700 text-xs font-bold">✓ Đã chốt & Khóa Coin vào Kí quỹ Escrow</div>`
              : `<button type="button" data-click="acceptProposal" data-arg="${conv.id}, ${idx}" class="w-full py-2 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-xs font-bold transition">Chấp nhận & Khóa Kí quỹ Escrow</button>`
            }
          </div>
        </div>
      `;
    }
    const isMe = m.sender === 'me';
    return `
      <div class="flex ${isMe ? 'justify-end' : 'justify-start'}">
        <div class="max-w-[80%] rounded-2xl px-4 py-2.5 text-sm leading-relaxed ${
          isMe ? 'bg-brand-500 text-white rounded-br-sm' : 'bg-white border border-slate-200 text-slate-800 rounded-bl-sm'
        }">
          <div>${asText(m.text)}</div>
          <div class="text-[10px] mt-1 ${isMe ? 'text-brand-100 text-right' : 'text-slate-400'}">${m.time}</div>
        </div>
      </div>
    `;
  }).join('');
  area.scrollTop = area.scrollHeight;
  if (window.lucide) lucide.createIcons();
}

function handleSendPeerMessage(e) {
  e.preventDefault();
  const input = document.getElementById('peer-chat-input');
  const text = input.value.trim();
  if (!text) return;
  const conv = state.conversations.find(c => c.id === state.activeConvId);
  if (!conv) return;
  conv.messages.push({ sender: 'me', text, time: 'Vừa xong' });
  input.value = '';
  renderActiveChat();
  renderChatList();

  const snapshot = state;
  setTimeout(() => {
    if (snapshot !== state) return;
    conv.messages.push({
      sender: 'partner',
      text: 'Ok mình đã nắm rõ! Nếu bạn thấy hợp lý thì bấm "Gửi đề xuất" ở thanh phía trên để hai bên chốt kí quỹ Escrow nhé.',
      time: 'Vừa xong'
    });
    renderActiveChat();
    renderChatList();
  }, 700);
}

function sendNegotiationProposal() {
  const hours = Number(document.getElementById('prop-hours').value) || 2;
  const coin = Number(document.getElementById('prop-coin').value) || 100;
  const conv = state.conversations.find(c => c.id === state.activeConvId);
  if (!conv) return;
  conv.messages.push({ sender: 'proposal', hours, coin, status: 'pending', by: 'me', time: 'Vừa xong' });
  renderActiveChat();
  renderChatList();
  showToast(`Đã gửi đề xuất ${hours} giờ • ${coin} Coin trong khung chat.`, 'info');
}

function acceptProposal(convId, msgIdx) {
  const conv = state.conversations.find(c => c.id === convId);
  if (!conv) return;
  const prop = conv.messages[msgIdx];
  if (!prop || prop.status === 'accepted') return;
  if (state.walletCoin < prop.coin) {
    showToast('Số dư Coin không đủ để kí quỹ! Vui lòng nạp thêm Coin.', 'error');
    return;
  }
  prop.status = 'accepted';
  conv.status = 'Đã kí quỹ Escrow';
  state.walletCoin -= prop.coin;
  state.escrowCoin += prop.coin;
  const newId = 'HD-2026-' + Math.floor(100 + Math.random() * 899);
  state.escrows.unshift({
    id: newId,
    title: conv.jobTitle,
    partner: conv.partner,
    role: conv.roleBadge,
    hours: prop.hours,
    coin: prop.coin,
    step: 2,
    status: 'Đã khóa Coin Escrow',
    deadline: '20/12/2026'
  });
  state.transactions.unshift({
    id: 'GD-' + Math.floor(9100 + Math.random() * 899),
    desc: `Khóa Kí quỹ Escrow ${newId} (${asText(conv.partner)})`,
    type: 'escrow',
    time: 'Vừa xong',
    amount: -prop.coin
  });
  syncWalletDisplays();
  renderActiveChat();
  renderChatList();
  showToast(`Đã khóa ${prop.coin} Coin vào hợp đồng Kí quỹ ${newId}!`, 'success');
}

// ==================== 5. WALLET, ESCROW & PAYMENT ====================
function switchWalletTab(tab) {
  ['escrow', 'payment', 'history'].forEach(t => {
    document.getElementById('wpanel-' + t).classList.toggle('hidden', t !== tab);
    const btn = document.getElementById('wtab-' + t);
    btn.className = t === tab
      ? 'wtab-btn px-4 py-2 rounded-xl text-sm font-bold bg-brand-500 text-white shadow-xs transition'
      : 'wtab-btn px-4 py-2 rounded-xl text-sm font-semibold text-slate-600 bg-white border border-slate-200 hover:bg-slate-50 transition';
  });
}

function renderEscrows() {
  const wrap = document.getElementById('escrow-list');
  if (!state.escrows.length) {
    wrap.innerHTML = `<div class="bg-white p-8 rounded-2xl border border-slate-200 text-center text-sm text-slate-500">Hiện không có hợp đồng kí quỹ nào đang mở.</div>`;
    return;
  }
  const steps = ['Thỏa thuận', 'Khóa Coin', 'Đang làm', 'Giải ngân'];
  wrap.innerHTML = state.escrows.map(es => `
    <div class="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-sm space-y-4">
      <div class="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div class="flex items-center gap-2 text-xs">
            <span class="font-bold text-brand-700 bg-brand-50 px-2.5 py-0.5 rounded-full">${es.id}</span>
            <span class="text-slate-500">${es.role} • Đối tác: <strong>${asText(es.partner)}</strong></span>
          </div>
          <h4 class="text-base font-bold text-slate-900 mt-1.5">${asText(es.title)}</h4>
        </div>
        <div class="text-right">
          <div class="text-lg font-extrabold text-amber-700">${es.coin} Coin</div>
          <div class="text-xs text-slate-500">${es.hours} giờ • Hạn: ${es.deadline}</div>
        </div>
      </div>

      <!-- 4-step Progress -->
      <div class="grid grid-cols-4 gap-2">
        ${steps.map((st, idx) => {
          const done = idx + 1 <= es.step;
          return `
            <div class="space-y-1">
              <div class="h-1.5 rounded-full ${done ? 'bg-brand-500' : 'bg-slate-200'}"></div>
              <div class="text-[11px] font-semibold ${done ? 'text-brand-700' : 'text-slate-400'}">${idx + 1}. ${st}</div>
            </div>
          `;
        }).join('')}
      </div>

      <div class="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-100">
        <span class="text-xs font-semibold ${es.step === 4 ? 'text-emerald-600' : 'text-amber-600'}">Trạng thái: ${es.status}</span>
        <div class="flex flex-wrap gap-2">
          ${es.step < 4 ? `
            <button type="button" data-click="releaseEscrow" data-arg="${es.id}" class="px-3.5 py-1.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold transition">Xác nhận hoàn thành & Giải ngân</button>
            <button type="button" data-click="openDisputeFromEscrow" data-arg="${es.id}" class="px-3.5 py-1.5 rounded-xl border border-rose-200 bg-rose-50 hover:bg-rose-100 text-rose-700 text-xs font-semibold transition">Mở khiếu nại</button>
          ` : `
            <button type="button" data-click="navigate" data-arg="review" class="px-3.5 py-1.5 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-xs font-semibold transition">Đánh giá đối tác ★</button>
          `}
        </div>
      </div>
    </div>
  `).join('');
}

function releaseEscrow(id) {
  const es = state.escrows.find(x => x.id === id);
  if (!es || es.step === 4) return;
  es.step = 4;
  es.status = 'Đã giải ngân hoàn tất';
  state.escrowCoin = Math.max(0, state.escrowCoin - es.coin);
  if (es.role === 'Bạn nhận việc') {
    state.walletCoin += es.coin;
  }
  state.transactions.unshift({
    id: 'GD-' + Math.floor(9200 + Math.random() * 799),
    desc: `Giải ngân hoàn tất hợp đồng ${es.id} (${asText(es.partner)})`,
    type: 'release',
    time: 'Vừa xong',
    amount: es.role === 'Bạn nhận việc' ? +es.coin : 0
  });
  syncWalletDisplays();
  renderEscrows();
  renderTransactions();
  showToast(`Đã giải ngân hợp đồng ${es.id}! Hãy để lại đánh giá cho đối tác nhé.`, 'success');
}

function openDisputeFromEscrow(id) {
  navigate('review');
  switchReviewTab('report');
  showToast(`Đã chuyển sang mục Khiếu nại cho hợp đồng ${id}.`, 'info');
}

function selectTopupPackage(coin, vnd, bonus, btn) {
  state.selectedTopup = { coin, vnd, bonus };
  document.querySelectorAll('.pkg-btn').forEach(b => {
    b.className = 'pkg-btn p-3 rounded-xl border-2 border-slate-200 hover:border-brand-300 text-left transition';
  });
  btn.className = 'pkg-btn p-3 rounded-xl border-2 border-brand-500 bg-brand-50 text-left transition';
  document.getElementById('topup-summary-coin').textContent = `${coin + bonus} Coin${bonus ? ` (gồm +${bonus} thưởng)` : ''}`;
  document.getElementById('topup-summary-vnd').textContent = vnd.toLocaleString('vi-VN') + 'đ';
}

function confirmTopupPayment() {
  const method = document.querySelector('input[name="payMethod"]:checked')?.value || 'VietQR';
  const total = state.selectedTopup.coin + state.selectedTopup.bonus;
  state.walletCoin += total;
  state.transactions.unshift({
    id: 'GD-' + Math.floor(9300 + Math.random() * 699),
    desc: `Nạp ${state.selectedTopup.coin} Coin qua ${method}${state.selectedTopup.bonus ? ` (+${state.selectedTopup.bonus} thưởng)` : ''}`,
    type: 'topup',
    time: 'Vừa xong',
    amount: +total
  });
  syncWalletDisplays();
  renderTransactions();
  showToast(`Ví mẫu tăng ${total} Coin. Không có thanh toán thực.`, 'success');
}

function handleWithdrawSubmit(e) {
  e.preventDefault();
  const amount = Number(document.getElementById('withdraw-amount').value);
  const bank = document.getElementById('withdraw-bank').value;
  if (amount > state.walletCoin) {
    showToast('Số dư khả dụng không đủ để rút!', 'error');
    return;
  }
  state.walletCoin -= amount;
  state.transactions.unshift({
    id: 'GD-' + Math.floor(9400 + Math.random() * 599),
    desc: `Rút ${amount} Coin về ngân hàng ${bank}`,
    type: 'withdraw',
    time: 'Vừa xong',
    amount: -amount
  });
  syncWalletDisplays();
  renderTransactions();
  showToast(`Rút thử ${amount} Coin (${(amount * 1000).toLocaleString('vi-VN')}đ) về ${bank}.`, 'success');
}

function renderTransactions() {
  const filter = document.getElementById('tx-filter')?.value || 'all';
  const tbody = document.getElementById('tx-table-body');
  const labels = { topup: 'Nạp Coin', escrow: 'Kí quỹ', release: 'Giải ngân', withdraw: 'Rút tiền', refund: 'Hoàn tiền', penalty: 'Tiền phạt', fee: 'Phí' };
  const rows = state.transactions.filter(t => filter === 'all' || t.type === filter);
  if (!rows.length) { tbody.innerHTML = '<tr><td colspan="5" class="px-4 py-3 text-slate-500">Chưa có giao dịch.</td></tr>'; return; }
  tbody.innerHTML = rows.map(t => `
    <tr class="hover:bg-slate-50/70">
      <td class="px-4 py-3 font-mono text-xs font-semibold text-slate-600">${t.id}</td>
      <td class="px-4 py-3 text-slate-800 font-medium">${asText(t.desc)}</td>
      <td class="px-4 py-3"><span class="px-2 py-0.5 rounded-md text-xs font-semibold bg-slate-100 text-slate-600">${labels[t.type] || t.type}</span></td>
      <td class="px-4 py-3 text-xs text-slate-500 whitespace-nowrap">${t.time}</td>
      <td class="px-4 py-3 text-right font-extrabold whitespace-nowrap ${t.amount > 0 ? 'text-emerald-600' : t.amount < 0 ? 'text-rose-600' : 'text-slate-500'}">
        ${t.amount > 0 ? '+' + t.amount : t.amount} Coin
      </td>
    </tr>
  `).join('');
}

// ==================== 6. EVENTS & VOUCHERS ====================
function renderVouchers() {
  document.getElementById('vouchers-grid').innerHTML = state.vouchers.map((v, idx) => `
    <div class="bg-white p-5 rounded-2xl border border-dashed border-brand-300 shadow-xs flex flex-col justify-between gap-3">
      <div class="space-y-1.5">
        <div class="flex items-center justify-between">
          <span class="px-2.5 py-0.5 rounded-lg bg-brand-50 text-brand-700 font-mono text-xs font-extrabold">${v.code}</span>
          <span class="text-[11px] text-slate-400">HSD: ${v.exp}</span>
        </div>
        <h4 class="text-sm font-bold text-slate-900">${v.title}</h4>
        <p class="text-xs text-slate-600 leading-relaxed">${v.desc}</p>
      </div>
      <div class="flex gap-2 pt-2">
        <button type="button" data-click="toggleSaveVoucher" data-arg="${idx}" class="flex-1 py-2 rounded-xl text-xs font-semibold transition ${
          v.saved ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' : 'bg-brand-500 hover:bg-brand-600 text-white'
        }">${v.saved ? '✓ Đã lưu vào ví' : 'Lưu ưu đãi'}</button>
        <button type="button" data-click="copyVoucherCode" data-arg="${v.code}" class="px-3 py-2 rounded-xl border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-600">Sao chép</button>
      </div>
    </div>
  `).join('');
}

function toggleSaveVoucher(idx) {
  state.vouchers[idx].saved = !state.vouchers[idx].saved;
  renderVouchers();
  showToast(state.vouchers[idx].saved ? `Đã lưu mã ${state.vouchers[idx].code}!` : 'Đã bỏ lưu mã ưu đãi.', 'success');
}

function copyVoucherCode(code) {
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(code);
    } else {
      const ta = document.createElement('textarea');
      ta.value = code;
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      ta.remove();
    }
  } catch (e) {}
  showToast(`Đã sao chép mã ưu đãi ${code}`, 'success');
}

function renderEvents() {
  document.getElementById('events-grid').innerHTML = state.events.map((ev, idx) => `
    <div class="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-sm flex flex-col justify-between gap-4">
      <div class="space-y-2">
        <div class="text-xs font-semibold text-brand-600">${ev.date}</div>
        <h4 class="text-base font-bold text-slate-900 leading-snug">${ev.title}</h4>
        <div class="text-xs text-slate-500 flex items-center gap-1.5"><i data-lucide="map-pin" class="w-3.5 h-3.5 text-brand-500"></i> ${ev.loc}</div>
      </div>
      <div class="flex items-center justify-between pt-3 border-t border-slate-100">
        <span class="text-xs text-slate-500 font-medium">${ev.joined} người tham gia</span>
        <button type="button" data-click="toggleRegisterEvent" data-arg="${idx}" class="px-3.5 py-1.5 rounded-xl text-xs font-semibold transition ${
          ev.registered ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' : 'bg-slate-900 hover:bg-slate-800 text-white'
        }">${ev.registered ? '✓ Đã đăng ký' : 'Đăng ký ngay'}</button>
      </div>
    </div>
  `).join('');
  if (window.lucide) lucide.createIcons();
}

function toggleRegisterEvent(idx) {
  const ev = state.events[idx];
  ev.registered = !ev.registered;
  ev.joined += ev.registered ? 1 : -1;
  renderEvents();
  showToast(ev.registered ? `Đăng ký tham gia "${ev.title}" thành công!` : 'Đã hủy đăng ký sự kiện.', 'info');
}

// ==================== 7. REVIEWS & REPORTS ====================
function switchReviewTab(tab) {
  ['review', 'report'].forEach(t => {
    document.getElementById('rpanel-' + t).classList.toggle('hidden', t !== tab);
    const btn = document.getElementById('rtab-' + t);
    btn.className = t === tab
      ? `rtab-btn px-4 py-2 rounded-xl text-sm font-bold text-white shadow-xs transition ${t === 'report' ? 'bg-rose-600' : 'bg-brand-500'}`
      : 'rtab-btn px-4 py-2 rounded-xl text-sm font-semibold text-slate-600 bg-white border border-slate-200 hover:bg-slate-50 transition';
  });
}

function setRating(val) {
  state.selectedRating = val;
  const labels = ['', '1/5 — Rất tệ', '2/5 — Chưa đạt yêu cầu', '3/5 — Bình thường', '4/5 — Tốt', '5/5 — Rất hài lòng'];
  document.querySelectorAll('.star-btn').forEach((b, idx) => {
    b.className = `star-btn text-2xl transition ${idx < val ? 'text-amber-400' : 'text-slate-300'}`;
  });
  document.getElementById('star-label').textContent = labels[val];
}

function toggleQuickTag(btn) {
  const active = btn.classList.contains('bg-brand-50');
  btn.className = active
    ? 'rev-tag px-3 py-1 rounded-full text-xs font-medium border border-slate-200 bg-white text-slate-600'
    : 'rev-tag px-3 py-1 rounded-full text-xs font-medium border border-brand-500 bg-brand-50 text-brand-700';
}

function handleReviewSubmit(e) {
  e.preventDefault();
  const [job, partner] = document.getElementById('rev-job-select').value.split('|');
  const comment = document.getElementById('rev-comment').value.trim();
  const tags = Array.from(document.querySelectorAll('.rev-tag.bg-brand-50')).map(b => b.textContent);
  state.submittedReviews.unshift({ job, partner, rating: state.selectedRating, tags, comment, date: 'Vừa xong' });
  document.getElementById('rev-comment').value = '';
  renderSubmittedReviews();
  showToast(`Đã tạo đánh giá mẫu ${state.selectedRating}★ cho ${partner}.`, 'success');
}

function renderSubmittedReviews() {
  document.getElementById('submitted-reviews-list').innerHTML = state.submittedReviews.map(r => `
    <div class="bg-white p-4 rounded-2xl border border-slate-200/80 shadow-xs space-y-2">
      <div class="flex items-center justify-between gap-2">
        <div>
          <div class="text-sm font-bold text-slate-900">${asText(r.partner)}</div>
          <div class="text-xs text-slate-500">${asText(r.job)}</div>
        </div>
        <span class="text-xs font-bold text-amber-500">${'★'.repeat(r.rating)} ${r.rating}.0</span>
      </div>
      <div class="flex flex-wrap gap-1.5">
        ${r.tags.map(t => `<span class="px-2 py-0.5 rounded-full bg-brand-50 text-brand-700 text-[11px] font-semibold">${t}</span>`).join('')}
      </div>
      <p class="text-xs text-slate-600 leading-relaxed">${asText(r.comment)}</p>
      <div class="text-[11px] text-slate-400">${r.date}</div>
    </div>
  `).join('');
}

function handleReportSubmit(e) {
  e.preventDefault();
  const contract = document.getElementById('rep-contract').value;
  const reason = document.getElementById('rep-reason').value;
  const freeze = document.getElementById('rep-freeze').checked;
  const id = 'KN-2026-' + Math.floor(100 + Math.random() * 899);
  state.disputes.unshift({
    id,
    contract,
    reason,
    freeze,
    status: freeze ? 'Đã đóng băng Escrow • Chờ xử lý (24h)' : 'Đang tiếp nhận xử lý (24h)',
    date: 'Vừa xong'
  });
  document.getElementById('rep-desc').value = '';
  renderDisputes();
  showToast(`Đã tạo bản minh họa ${id}. Đơn chưa được gửi.`, 'success');
}

function renderDisputes() {
  document.getElementById('disputes-list').innerHTML = state.disputes.map(d => `
    <div class="bg-white p-4 rounded-2xl border border-slate-200/80 shadow-xs space-y-1.5">
      <div class="flex items-center justify-between">
        <span class="text-xs font-extrabold text-rose-700 bg-rose-50 px-2.5 py-0.5 rounded-full">${d.id}</span>
        <span class="text-[11px] text-slate-400">${d.date}</span>
      </div>
      <div class="text-sm font-bold text-slate-900">${asText(d.contract)}</div>
      <div class="text-xs text-slate-600">Lý do: ${asText(d.reason)}</div>
      <div class="text-xs font-semibold text-amber-700 pt-1">Trạng thái: ${d.status}</div>
    </div>
  `).join('');
}

// ==================== FLOATING AI ASSISTANT ====================
function toggleAiChat() {
  const panel = document.getElementById('ai-chat-panel');
  panel.classList.toggle('hidden');
  if (!panel.classList.contains('hidden')) {
    renderAiMessages();
    document.getElementById('ai-chat-input').focus();
  }
}

function renderAiMessages() {
  const box = document.getElementById('ai-messages');
  box.innerHTML = state.aiMessages.map(m => `
    <div class="flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}">
      <div class="max-w-[85%] rounded-2xl px-3.5 py-2 text-xs leading-relaxed ${
        m.role === 'user' ? 'bg-brand-500 text-white rounded-br-sm' : 'bg-white border border-slate-200 text-slate-700 rounded-bl-sm'
      }">${asText(m.text)}</div>
    </div>
  `).join('');
  box.scrollTop = box.scrollHeight;
}

function askAiQuick(question) {
  document.getElementById('ai-chat-input').value = question;
  handleAiSubmit(new Event('submit'));
}

function handleAiSubmit(e) {
  if (e && e.preventDefault) e.preventDefault();
  const input = document.getElementById('ai-chat-input');
  const q = input.value.trim();
  if (!q) return;
  state.aiMessages.push({ role: 'user', text: q });
  input.value = '';
  renderAiMessages();

  const ql = q.toLowerCase();
  let reply = 'Mình đã ghi nhận câu hỏi của bạn! Bạn có thể dùng thanh điều hướng phía trên để Đăng bài, tìm Việc ở gần hoặc kiểm tra hợp đồng Kí quỹ Escrow.';
  if (ql.includes('escrow') || ql.includes('kí quỹ') || ql.includes('ký quỹ')) {
    reply = 'Cơ chế Kí quỹ Escrow trên TimeBank gồm 4 bước: (1) Hai bên thương lượng giờ & Coin trong box chat → (2) Hệ thống tạm khóa Coin từ ví người thuê → (3) Người nhận việc thực hiện → (4) Hai bên xác nhận hoàn thành để giải ngân tự động. Nếu xảy ra tranh chấp, bạn có thể đóng băng giải ngân ngay lập tức.';
  } else if (ql.includes('giá') || ql.includes('coin') || ql.includes('gia sư')) {
    reply = 'Ví dụ minh họa của nhóm tại Hà Nội: Gia sư / luyện nói thường dao động 60–80 Coin/giờ (khoảng 120–160 Coin cho 2 giờ). Các việc lập trình, sửa bug hoặc thiết kế chuyên sâu khoảng 80–120 Coin/giờ.';
  } else if (ql.includes('tố cáo') || ql.includes('khiếu nại') || ql.includes('bùng')) {
    reply = 'Nếu đối tác vi phạm cam kết, bạn vào mục "Đánh giá" → chọn tab "Tố cáo & Khiếu nại", chọn mã hợp đồng và tích chọn "Đóng băng giải ngân Escrow". Ban quản trị sẽ đối chiếu lịch sử chat và xử lý trong 24 giờ.';
  } else if (ql.includes('gần') || ql.includes('tây hồ')) {
    reply = 'Hiện đang có 2 công việc ngay gần Tây Hồ (dưới 2 km): Gia sư Tiếng Anh giao tiếp (140 Coin/2h) và Chụp ảnh khu vực Hồ Tây (200 Coin/2h). Bạn có thể mở tab "Việc ở gần" để xem trực tiếp trên bản đồ!';
  }

  const snapshot = state;
  setTimeout(() => {
    if (snapshot !== state) return;
    state.aiMessages.push({ role: 'ai', text: reply });
    renderAiMessages();
  }, 400);
}
