'use strict';

function showToast(message, type = 'info') {
  const colors = {success:'bg-emerald-700', error:'bg-rose-700', session:'bg-rose-700', info:'bg-slate-800'};
  const toast = document.createElement('div');
  toast.className = 'px-4 py-3 rounded-2xl shadow-lg text-sm text-white font-medium fade-in ' +
    (colors[type] || colors.info);
  const realEvents = state.currentView === 'events' && identity.loggedIn() && typeof identity.loadRewards === 'function';
  const real = ['profile','admin','scheduling','jobs','negotiation','disputes'].includes(state.currentView) ||
    (state.currentView === 'wallet' && identity.loggedIn()) || realEvents || type === 'session';
  toast.textContent = real ? message : 'Mô phỏng · ' + message;
  document.getElementById('toast-container').appendChild(toast);
  if (type !== 'session') setTimeout(() => toast.remove(), 3600); // báo hết phiên thì giữ tới khi đăng nhập lại
}

// Tải `pages` trang, mỗi trang 100 dòng, và tải tiếp tới khi thấy dòng `need` đang mở. Trả về {rows, more}.
async function loadPages(api, path, pages, id, need) {
  let rows = [], size = 100;
  for (let i = 0; size === 100 && (i < pages || need && !rows.some(r => r[id] === need)); i++) {
    const page = await api(path + (rows.length ? (path.includes('?') ? '&' : '?') + 'before=' + rows.at(-1)[id] : ''));
    size = page.length;
    rows = rows.concat(page);
  }
  return {rows, more:size === 100};
}

function toggleMobileMenu(force) {
  const menu = document.getElementById('mobile-menu');
  menu.classList.toggle('hidden', typeof force === 'boolean' ? !force : !menu.classList.contains('hidden'));
  document.querySelector('[data-click="toggleMobileMenu"]').setAttribute('aria-expanded', String(!menu.classList.contains('hidden')));
}

function navigate(view, options) {
  if (view === 'review' && identity.loggedIn()) view = 'disputes';
  // Guests keep the isolated posting preview. Signed-in members use F12.
  if (view === 'post' && identity.loggedIn()) view = 'jobs';
  if (view === 'chat' && identity.loggedIn()) view = 'negotiation'; // F03 thật, khách xem bản mẫu
  if (['profile','scheduling','jobs','negotiation','disputes'].includes(view) && !identity.loggedIn()) {
    identity.openAuthScreen('login');
    return;
  }
  if (view === 'admin' && !identity.isAdmin()) {
    identity.denyAdmin();
    return;
  }
  if (!document.getElementById('view-' + view)) return;
  toggleMobileMenu(false);
  if (view !== 'admin') identity.closeRisk?.();
  state.currentView = view;
  document.getElementById('auth-screen').classList.add('hidden');
  document.getElementById('app-shell').hidden = false;
  const realView = ['profile','admin','scheduling','jobs','negotiation','disputes'].includes(view);
  const realEvents = view === 'events' && identity.loggedIn() && typeof identity.loadRewards === 'function';
  document.getElementById('preview-note').hidden = realView || (view === 'wallet' && identity.loggedIn()) || realEvents;
  document.getElementById('ai-widget-wrapper').hidden = realView && !identity.loggedIn();
  document.getElementById('ai-chat-panel').classList.add('hidden');
  document.querySelectorAll('.page-view').forEach(v => v.classList.toggle('hidden',v.id !== 'view-' + view));
  document.querySelectorAll('header [data-click="navigate"]').forEach(b => {
    if (b.dataset.arg === ({jobs:'post',negotiation:'chat',disputes:'review'}[view] || view)) b.setAttribute('aria-current','page');
    else b.removeAttribute('aria-current');
  });
  switch (view) {
    case 'home': renderHomeJobs(); break;
    case 'nearby': setTimeout(() => { if (state.currentView === view) initOrUpdateNearbyMap(); },60); break;
    case 'chat': renderChatList(); renderActiveChat(); break;
    case 'wallet':
      if (identity.loggedIn()) {
        if (options?.tab) switchWalletTab(options.tab);
        identity.loadEscrow(options?.room);
      } else { renderEscrows(); renderTransactions(); }
      break;
    case 'events':
      if (identity.loggedIn() && typeof identity.loadRewards === 'function') identity.loadRewards();
      else { renderVouchers(); renderEvents(); }
      break;
    case 'disputes': identity.loadDisputes(options); break;
    case 'review': renderSubmittedReviews(); renderDisputes(); break;
    case 'admin':
      identity.loadAdmin();
      if (typeof identity.loadGiftAdmin === 'function') identity.loadGiftAdmin();
      break;
    case 'jobs': if (options?.jobId) identity.openJob(options.jobId); else identity.loadJobs(); break;
    case 'negotiation': identity.loadNegotiation(options?.room); break;
    case 'scheduling': identity.loadScheduling(); break;
  }
  window.scrollTo({top:0});
  window.lucide?.createIcons();
}

// Các thuộc tính data-* chỉ chọn hành động có trong danh sách, không thực thi mã trong HTML.
const clicks = {
  reviewCases: kind => navigate('disputes',{kind}),
  navigate, toggleMobileMenu, openJobModal, closeJobModal, startNegotiationFromJob,
  selectCategory, focusJobOnMap, resetNearbyFilters, selectConversation, sendNegotiationProposal,
  // Chuyển tab trong Ký quỹ & Ví: tải đồng bộ cả thẻ số dư ví lẫn danh sách hợp đồng để không lệch với API.
  switchWalletTab: tab => {
    switchWalletTab(tab);
    if (!identity.loggedIn()) return;
    if (tab === 'escrow') identity.loadEscrow();
    else identity.loadWallet().catch(() => showToast('Không tải được ví.','error'));
  },
  refreshWallet: () => identity.loadEscrow(), // Làm mới: số dư, sao kê mới và hợp đồng cùng lúc
  releaseEscrow, openDisputeFromEscrow, copyVoucherCode,
  switchReviewTab,
  toggleAiChat: () => identity.loggedIn() ? identity.assistant.toggle() : toggleAiChat(),
  askAiQuick: text => identity.loggedIn() ? identity.assistant.ask(text) : askAiQuick(text),
  acceptProposal: value => {
    const [id,index] = value.split(',');
    acceptProposal(id,Number(index));
  },
  toggleRegisterEvent: value => toggleRegisterEvent(Number(value)),
  toggleSaveVoucher: value => toggleSaveVoucher(Number(value)),
  setRating: value => setRating(Number(value)),
  toggleQuickTag: (_,button) => toggleQuickTag(button),
  resetPost: () => { document.getElementById('post-job-form').reset(); updatePostPreview(); },
  joinPreview: () => showToast('Đã tham gia thử thách trong bản xem trước.'),
  openAuthScreen: identity.openAuthScreen,
  switchAuthMode: identity.switchAuthMode,
  openEditProfileModal: identity.edit,
  closeEditProfileModal: () => document.getElementById('edit-profile-modal').close(),
  handleLogout: () => identity.logout(),
  sendVerification: () => identity.sendVerification(),
  downloadStatement: () => identity.downloadStatement(),
  closeAccount: () => identity.closeAccount(),
  handleMobileAuthClick: () => identity.loggedIn() ? identity.logout() : identity.openAuthScreen(),
  browseAsGuest: identity.guest,
  toggleRegSkill: (_,button) => button.setAttribute('aria-pressed', String(button.getAttribute('aria-pressed') !== 'true')),
  togglePasswordVisibility: (id,button) => {
    const input = document.getElementById(id);
    input.type = input.type === 'password' ? 'text' : 'password';
    button.setAttribute('aria-label',input.type === 'password' ? 'Hiện mật khẩu' : 'Ẩn mật khẩu');
  }
};
const submits = {
  handleLoginSubmit: identity.login, handleRegisterSubmit: identity.register,
  requestReset: identity.requestReset, completeForgotPassword: identity.resetPassword,
  saveProfileEdit: identity.saveProfile, savePreferences: identity.savePreferences,
  handleAddProfileSkill: identity.addSkill,
  handlePostJobSubmit, handleSendPeerMessage, handleReviewSubmit,
  handleReportSubmit, handleAiSubmit: event => identity.loggedIn() ? identity.assistant.ask() : handleAiSubmit(event)
};
const updates = {renderHomeJobs, renderChatList,
  filterTransactions: () => identity.loggedIn()
    ? identity.loadWallet().catch(() => showToast('Không tải được ví.','error')) : renderTransactions(),
  updatePostPreview, updateNearbyFilters};

document.addEventListener('click', event => {
  const button = event.target.closest('[data-click]');
  if (!button || button.disabled) return;
  const action = button.dataset.click;
  if (Object.hasOwn(clicks,action)) clicks[action](button.dataset.arg,button);
});
document.addEventListener('submit', event => {
  event.preventDefault();
  const action = event.target.dataset.submit;
  if (Object.hasOwn(submits,action)) submits[action](event);
});
for (const type of ['change','input']) {
  document.addEventListener(type, event => {
    const action = event.target.dataset[type];
    if (Object.hasOwn(updates,action)) updates[action]();
  });
}
document.addEventListener('keydown', event => {
  if (event.key !== 'Escape') return;
  toggleMobileMenu(false);
  closeJobModal();
  document.getElementById('ai-chat-panel').classList.add('hidden');
});

// Làm mới cả nội dung đã nhập trong bản xem trước khi chuyển tài khoản.
const previewTemplates = Array.from(
  document.querySelectorAll('.page-view:not(#view-profile):not(#view-scheduling):not(#view-jobs):not(#view-disputes):not(#view-negotiation),#ai-widget-wrapper,#job-modal'),
  node => node.cloneNode(true)
);
function resetPreview() {
  document.getElementById('toast-container').replaceChildren();
  if (nearbyMap) nearbyMap.remove();
  nearbyMap = nearbyMarkersLayer = nearbyCircle = null;
  state = structuredClone(initialPreview);
  for (const template of previewTemplates) {
    document.getElementById(template.id).replaceWith(template.cloneNode(true));
  }
  renderCategoryPills();
  updatePostPreview();
  switchWalletTab('escrow');
  switchReviewTab('review');
  syncWalletDisplays();
  renderAiMessages();
}
resetPreview();
identity.start();
window.lucide?.createIcons();
