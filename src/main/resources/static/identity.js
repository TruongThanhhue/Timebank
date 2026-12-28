'use strict';

// Dữ liệu F01 và F09 thuộc phiên hiện tại. Bản xem trước không sử dụng token hay hồ sơ này.
const identity = (() => {
  const el = id => document.getElementById(id);
  const modes = {EITHER: 'Linh hoạt', ONLINE: 'Trực tuyến', OFFLINE: 'Trực tiếp'};
  let token = null;
  let profile = null;
  let catalog = [];
  let busy = false;
  const isAdmin = () => profile?.role === 'ADMIN';
  // F15 chạy nền, nên hết phiên thì chỉ báo, không đăng xuất làm mất nội dung đang gõ.
  const inbox = createInbox((path,method,data) => api(path,method,data,false,{},true), isAdmin,
    signal => fetch('/api/v1/me/notifications/events', {
      headers:{Authorization:'Bearer '+token,Accept:'text/event-stream'},cache:'no-store',signal
    }), id => members.open(id));
  const documents = createCredentialWorkspace(api);
  const portfolio = createPortfolio(api,() => profile?.memberId);
  const ratings = createRatings(api,() => profile?.memberId,() => isAdmin());
  const disputes = createDisputeWorkspace(api,() => profile?.memberId,() => isAdmin());
  const jobs = createJobsWorkspace(api,() => profile?.memberId,() => catalog,id => members.open(id),
    job => navigate('disputes',{job}),id => home.negotiate(id));
  const assistant = createAssistantWorkspace(api, id => navigate('jobs',{jobId:id}), id => {
    el('ai-chat-panel').classList.add('hidden');
    members.open(id);
  }, () => profile?.skills.filter(s=>s.selfDeclaredLevel!=null) || []);
  const scheduling = createSchedulingWorkspace(api,() => profile?.memberId, id => members.open(id));
  const negotiation = createNegotiationWorkspace(api,() => profile?.memberId,portfolio.avatar,id => members.open(id));
  const home = createHome(api,() => profile?.memberId,() => catalog);
  const nearby = createNearby(api,(job,km) => home.card(job,km,jobs.peek),display.radius);
  const escrow = createEscrowWorkspace(api,() => loadWallet(),ratings);
  const rewards = createRewards(api,() => loadWallet());
  const members = createMemberProfile(api,() => profile?.memberId, id => {
    navigate('scheduling');
    scheduling.choosePeer(id);
  },target => navigate('disputes',{target}),ratings,portfolio,id => navigate('jobs',{jobId:id}));
  let pendingMember = null;

  function followProfileLink() {
    const match = /^#member=([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$/i.exec(location.hash);
    if (!match) return false;
    history.replaceState(null,'',location.pathname);
    if (profile) {
      members.open(match[1]);
    } else {
      pendingMember = match[1];
      openAuthScreen('login');
      notify('auth-message','Đăng nhập để xem hồ sơ thành viên.');
    }
    return true;
  }
  let resetToken = new URLSearchParams(location.hash.slice(1)).get('reset');
  const verifyToken = new URLSearchParams(location.hash.slice(1)).get('verify');
  if (resetToken || verifyToken) history.replaceState(null, '', location.pathname);

  function notify(id, message = '', error = false) {
    const target = el(id);
    target.textContent = message;
    target.classList.toggle('text-rose-700', error);
    target.classList.toggle('text-brand-700', !error);
  }

  // Còn mở trang thì báo mỗi 45 giây, máy chủ coi là ngoại tuyến sau 2 phút không thấy báo.
  let pulse = null;
  function beat() {
    api('account/presence','POST',{online:true},false,{},true).catch(error => { if (error.status === 401) clearInterval(pulse); });
  }
  function leave() { // keepalive để lời báo vẫn gửi xong khi trang đang đóng
    clearInterval(pulse);
    if (token) fetch('/api/v1/account/presence',{method:'POST',keepalive:true,body:'{"online":false}',
      headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}}).catch(() => {});
  }

  function clearSession() {
    leave();
    token = profile = resetToken = null;
    pendingMember = null;
    inbox.reset();
    members.reset();
    documents.reset();
    portfolio.reset();
    scheduling.reset();
    jobs.reset();
    disputes.reset();
    assistant.reset();
    negotiation.reset();
    home.reset();
    nearby.reset();
    escrow.reset();
    rewards.reset();
    walletRun++;
    walletQuery = null;
    resetPreview();
    catalog = [];
    if (el('edit-profile-modal').open) el('edit-profile-modal').close();
    for (const id of ['form-login','form-register','fp-step-1','fp-step-3','preferences-form','skills-form','edit-form','email-form','password-form']) {
      el(id).reset();
    }
    for (const id of ['prof-name','prof-avatar','prof-bio','prof-skills-list','verified-list','prof-status',
        'prof-headline','prof-mode','prof-count','prof-verified','prof-preferred','header-user-name',
        'header-avatar-initials','preferred','new-skill-input','profile-message','edit-error','skill-count',
        'admin-accounts','admin-message','settings-message','email-now','email-state','email-wait',
        'profile-work','profile-rating','reg-skill-chips','reg-preferred']) {
      el(id).replaceChildren();
    }
    profileTab('overview');
    syncHeader();
  }

  function logout(message = 'Đã đăng xuất.') {
    clearSession();
    openAuthScreen('login');
    notify('auth-message', message);
  }

  async function api(path, method = 'GET', data, binary = false, extraHeaders = {}, background = false) {
    const session = token;
    const multipart = data instanceof FormData;
    const file = data instanceof Blob;
    const headers = {...extraHeaders};
    if (token) headers.Authorization = 'Bearer ' + token;
    if (data && !multipart) headers['Content-Type'] = file ? 'application/octet-stream' : 'application/json';
    const response = await fetch('/api/v1/' + path, {
      method, headers, body: multipart || file || data == null ? data : JSON.stringify(data), cache: 'no-store'
    });
    const body = binary && response.ok ? await response.blob()
      : response.status === 204 ? null : await response.json().catch(() => null);
    if (session !== token) throw new Error('Phiên đăng nhập đã thay đổi.');
    if (response.status === 401 && token) {
      if (!background) logout('Phiên đã hết hạn. Hãy đăng nhập lại.');
      throw Object.assign(new Error('Phiên đã hết hạn. Hãy đăng nhập lại.'),{status:401});
    }
    if (response.status === 403) {
      // Đã đăng nhập hợp lệ nhưng không đủ quyền: giữ phiên, không đăng xuất.
      if (!isAdmin() && !el('view-admin').classList.contains('hidden')) navigate('home');
      if (body?.code === 'SKILL_NOT_VERIFIED') throw new Error(body.message);
      throw new Error('Bạn không có quyền thực hiện thao tác này.');
    }
    if (!response.ok) throw Object.assign(new Error(body?.message || 'Không thể xử lý yêu cầu. Vui lòng thử lại.'),{status:response.status});
    return body;
  }

  async function perform(id, task) {
    if (busy) return;
    busy = true;
    notify(id);
    const buttons = Array.from(document.querySelectorAll('button:not(:disabled)'));
    buttons.forEach(b => b.disabled = true);
    try {
      await task();
    } catch (error) {
      const target = !el('auth-screen').classList.contains('hidden') ? 'auth-message'
        : el('edit-profile-modal').open ? 'edit-error'
        : !el('view-admin').classList.contains('hidden') ? 'admin-message'
        : !el('view-settings').classList.contains('hidden') ? 'settings-message' : 'profile-message';
      const text = error instanceof TypeError ? 'Không thể kết nối tới máy chủ. Hãy thử lại.' : error.message;
      notify(target, text, true);
      if (!['auth-message','edit-error'].includes(target)) showToast(text, 'error');
    } finally {
      buttons.forEach(b => b.disabled = false);
      busy = false;
    }
  }

  function forgotStep(step) {
    for (const n of [1,2,3]) {
      el('fp-step-' + n).classList.toggle('hidden', n !== step);
      el('fp-badge-' + n).className = 'flex items-center gap-1.5 px-2.5 py-1 rounded-full ' +
        (n <= step ? 'bg-brand-600 text-white' : 'bg-slate-100 text-slate-500');
    }
  }

  function switchAuthMode(mode) {
    for (const id of ['login','register','forgot']) {
      el('form-' + id).classList.toggle('hidden', id !== mode);
      const tab = el('auth-tab-' + id);
      tab.setAttribute('aria-pressed', String(mode === id));
      tab.className = 'flex-1 py-2 px-3 rounded-lg text-sm font-semibold transition ' +
        (mode === id ? 'bg-white text-brand-700 shadow-sm' : 'text-slate-500 hover:text-slate-800');
    }
    notify('auth-message');
    el('login-password').type = 'password';
    document.querySelector('[data-click="togglePasswordVisibility"]').setAttribute('aria-label','Hiện mật khẩu');
    el('login-password').value = '';
    el('reg-pass').value = el('reg-pass2').value = '';
    el('fp-step-3').reset();
    if (mode === 'register') fillRegister();
    if (mode === 'forgot') {
      if (!el('fp-email').value) el('fp-email').value = el('login-email').value;
      forgotStep(resetToken ? 3 : 1);
    } else {
      resetToken = null;
    }
  }

  function openAuthScreen(mode = 'login') {
    el('toast-container').replaceChildren();
    toggleMobileMenu(false);
    el('app-shell').hidden = true;
    el('ai-widget-wrapper').hidden = true;
    el('auth-screen').classList.remove('hidden');
    switchAuthMode(mode);
    window.scrollTo({top: 0});
  }

  /** Kỹ năng xếp theo nhóm. */
  const grouped = () => [...new Set(catalog.map(s => s.category))].map(name => [name,catalog.filter(s => s.category === name)]);
  function fillSelect(id, first) {
    el(id).replaceChildren(new Option(first,''),...grouped().map(([name, skills]) => {
      const group = document.createElement('optgroup');
      group.label = name;
      group.append(...skills.map(s => new Option(s.name,s.code)));
      return group;
    }));
  }
  /** Biểu mẫu đăng ký: chọn kỹ năng và tùy chọn gợi ý. Danh mục tải khi mở biểu mẫu. */
  async function fillRegister() {
    if (el('reg-skill-chips').childElementCount) return;
    try {
      if (!catalog.length) catalog = await api('skills');
      fillSelect('reg-preferred','Không ưu tiên');
      el('reg-skill-chips').replaceChildren(...grouped().map(([name, skills]) => {
        const box = document.createElement('div'), title = document.createElement('strong');
        title.textContent = name;
        box.append(title,...skills.map(s => {
          const b = document.createElement('button');
          b.type = 'button';
          b.className = 'reg-skill-btn rounded-full border px-3 py-1 text-xs font-medium';
          b.dataset.click = 'toggleRegSkill';
          b.dataset.code = s.code;
          b.setAttribute('aria-pressed','false');
          b.textContent = s.name;
          return b;
        }));
        return box;
      }));
    } catch { el('reg-skill-chips').textContent = 'Chưa tải được danh mục kỹ năng. Bạn có thể thêm kỹ năng trong hồ sơ sau khi đăng ký.'; }
  }

  function syncHeader() {
    el('header-login-btn').hidden = !!profile;
    el('header-profile-btn').hidden = el('header-settings-btn').hidden = !profile;
    for (const id of ['header-admin-btn','header-admin-badge','mobile-admin-btn','prof-role']) {
      el(id).hidden = !isAdmin();
    }
    el('mobile-auth-btn').textContent = profile ? 'Đăng xuất tài khoản' : 'Đăng nhập / Đăng ký';
    el('mobile-auth-btn').className = 'flex-1 py-2 rounded-xl text-xs font-semibold ' +
      (profile ? 'border border-rose-200 bg-rose-50 text-rose-700' : 'bg-brand-600 text-white');
    if (!profile) return;
    for (const id of ['prof-avatar','header-avatar-initials']) portfolio.avatar(el(id),profile.memberId,profile.displayName);
    portfolio.cover(el('prof-cover'),profile.memberId);
    el('prof-name').textContent = el('header-user-name').textContent = profile.displayName;
  }

  function fillOptions() {
    fillSelect('doc-skill','Chọn kỹ năng');
    fillSelect('preferred','Không ưu tiên');
    fillSelect('new-skill-input','Chọn kỹ năng');
    el('preferred').value = profile.preferredSkill || '';
    el('showEmployer').checked = profile.showEmployer;
  }

  // Luật chống bỏ tài khoản: xác minh email mới có coin chào mừng, hủy tài khoản phải hết nợ.
  async function showAccount() {
    const account = await api('account'), verified = account.emailVerified;
    el('email-now').textContent = account.email;
    el('verify-email').hidden = verified;
    el('email-state').textContent = verified ? 'Đã xác minh' : 'Chưa xác minh. Xác minh để nhận 50 TimeCoin';
    el('email-state').classList.toggle('wait',!verified);
    el('email-wait').hidden = !account.newEmail;
    el('email-wait').textContent = 'Đang chờ xác nhận email mới: ' + account.newEmail + '. Hãy mở liên kết trong hộp thư đó.';
  }
  /** Menu bên trái chọn mục, bên phải chỉ hiện mục đó. */
  function settingsTab(name) {
    notify('settings-message');
    el('close-account').textContent = 'Hủy tài khoản'; // rời mục rồi quay lại thì phải bấm đủ hai lần
    for (const b of el('set-menu').children) {
      b.setAttribute('aria-pressed',String(b.dataset.arg === name));
      el('set-' + b.dataset.arg).hidden = b.dataset.arg !== name;
    }
  }
  function loadSettings(name = 'email') {
    settingsTab(name);
    showAccount().catch(error => notify('settings-message',error instanceof TypeError ? 'Không thể kết nối tới máy chủ.' : error.message,true));
  }
  function sendVerification() {
    return perform('settings-message', async () => {
      await api('account/verification','POST');
      notify('settings-message','Đã gửi liên kết xác minh. Hãy mở email trong 30 phút.');
    });
  }
  function changeEmail() {
    const form = el('email-form'), {email, password} = form.elements;
    return perform('settings-message', async () => {
      await api('account/email','POST',{password:password.value,newEmail:email.value.trim()});
      form.reset();
      await showAccount();
      notify('settings-message','Đã gửi liên kết tới hộp thư mới. Email cũ vẫn dùng để đăng nhập tới khi bạn bấm liên kết đó.');
    });
  }
  function changePassword() {
    const {old, fresh, again} = el('password-form').elements;
    return perform('settings-message', async () => {
      if (fresh.value !== again.value) throw new Error('Mật khẩu nhập lại không khớp.');
      await api('account/password','POST',{oldPassword:old.value,newPassword:fresh.value});
      token = null; // phiên cũ đã hết hiệu lực
      logout('Đã đổi mật khẩu. Hãy đăng nhập bằng mật khẩu mới.');
    });
  }
  function verifyEmail() {
    return perform('auth-message', async () => {
      await api('auth/email/verify','POST',{token:verifyToken});
      notify('auth-message','Đã xác minh email. Hãy đăng nhập bằng email này.');
    });
  }
  function closeAccount() {
    const button = el('close-account');
    if (button.textContent === 'Hủy tài khoản') { // bấm lần hai mới hủy
      button.textContent = 'Bấm lần nữa để hủy';
      notify('settings-message','Hủy rồi vẫn mở lại được bằng Quên mật khẩu. Ví và lịch sử giữ nguyên.');
      return;
    }
    return perform('settings-message', async () => {
      await api('account/close','POST');
      logout('Đã hủy tài khoản. Muốn quay lại, hãy dùng Quên mật khẩu.');
    });
  }

  function skillSelected() {
    const s = profile.skills.find(s => s.skillCode === el('new-skill-input').value);
    el('level').value = String(s?.selfDeclaredLevel || 1);
    el('save-skill').textContent = s?.selfDeclaredLevel ? 'Cập nhật' : 'Thêm';
  }

  function badge(skill, verified) {
    const chip = document.createElement('span');
    chip.className = 'inline-flex gap-2 items-center rounded-full border px-3 py-1.5 text-xs font-semibold ' +
      (verified ? 'text-emerald-800 border-emerald-200 bg-emerald-50' : 'text-brand-800 border-brand-200 bg-brand-50');
    if (verified) {
      chip.textContent = skill.name + ' · Cấp ' + skill.verifiedLevel + '/3';
    } else {
      const select = document.createElement('button');
      select.textContent = skill.name + ' · ' + skill.selfDeclaredLevel + '/5';
      select.title = 'Cập nhật mức tự khai';
      select.addEventListener('click', () => {
        el('new-skill-input').value = skill.skillCode;
        skillSelected();
        el('level').focus();
      });
      const remove = document.createElement('button');
      remove.className = 'text-base leading-none px-1 hover:text-rose-700';
      remove.textContent = '×';
      remove.setAttribute('aria-label', 'Gỡ mức tự khai ' + skill.name);
      remove.addEventListener('click', () => changeSkill(skill.skillCode));
      chip.append(select,remove);
    }
    return chip;
  }

  // ---------- Các tab của trang Hồ sơ ----------
  /** contract: hợp đồng cần mở sẵn biểu mẫu đánh giá, khi đi từ trang Kí quỹ. */
  function profileTab(name, contract) {
    for (const tab of ['overview','work','rating','credentials']) {
      el(tab + '-tab').setAttribute('aria-pressed',String(tab === name));
      el('profile-' + tab).hidden = tab !== name;
    }
    if (!profile) return;
    if (name === 'work') portfolio.work(el('profile-work'),profile.memberId,id => navigate('jobs',{jobId:id}));
    if (name === 'rating') ratings.load(el('profile-rating'),contract);
    if (name === 'credentials') documents.load();
  }

  function render(p) {
    profile = p;
    syncHeader();
    const declared = p.skills.filter(s => s.selfDeclaredLevel != null);
    const verified = p.skills.filter(s => s.verifiedLevel != null);
    el('prof-status').textContent = p.accountStatus === 'ACTIVE' ? 'Đang hoạt động' : 'Đã vô hiệu hóa';
    el('prof-headline').textContent = p.skills.slice(0,3).map(s => s.name).join(' • ') || 'Thành viên TimeBank';
    el('prof-count').textContent = declared.length;
    el('prof-verified').textContent = verified.length;
    el('prof-mode').textContent = modes[p.preferredMode];
    el('prof-preferred').textContent = catalog.find(s => s.code === p.preferredSkill)?.name || 'Không ưu tiên';
    el('prof-bio').textContent = p.bio || 'Hãy giới thiệu ngắn về bản thân để cộng đồng hiểu thêm về bạn.';
    el('skill-count').textContent = declared.length + '/30';
    el('prof-skills-list').replaceChildren(...declared.map(s => badge(s, false)));
    if (!declared.length) el('prof-skills-list').textContent = 'Bạn chưa khai báo kỹ năng nào.';
    el('verified-list').replaceChildren(...verified.map(s => badge(s, true)));
    if (!verified.length) el('verified-list').textContent = 'Chưa có chứng thực kỹ năng còn hiệu lực.';
    skillSelected();
  }

  async function signIn(credentials, onboarding) {
    const session = await api('auth/login','POST',credentials);
    token = session.accessToken;
    try {
      catalog = await api('skills');
      let warning = '';
      if (onboarding) {
        try {
          await api('profile/me','PUT',onboarding.info);
          await api('profile/me/preferences','PUT',onboarding.tips);
          for (const skillCode of onboarding.skills) {
            await api('profile/me/skills','POST',{skillCode,level:1});
          }
        } catch {
          if (!token) throw new Error('Đã tạo tài khoản. Vui lòng đăng nhập lại.');
          warning = 'Tài khoản đã tạo. Một số thông tin chưa lưu được. Hãy kiểm tra và bổ sung trong hồ sơ.';
        }
      }
      const p = await api('profile/me');
      if (p.memberId !== session.memberId) throw new Error('Không thể tải hồ sơ tài khoản.');
      el('form-login').reset();
      el('form-register').reset();
      resetPreview();
      render(p);
      fillOptions();
      assistant.start();
      navigate(onboarding ? 'profile' : display.start());
      inbox.start();
      beat();
      pulse = setInterval(beat,45000);
      loadWallet().catch(() => showToast('Không tải được ví. Hãy đăng nhập lại để thử.', 'error'));
      if (pendingMember) {
        members.open(pendingMember);
        pendingMember = null;
      }
      notify('profile-message',warning,!!warning);
      // Chưa xác minh email thì chưa được tặng coin, nên gửi thư xác minh ngay khi vừa đăng ký.
      const mailed = onboarding && await api('account/verification','POST').then(() => true,() => false);
      showToast(warning || (onboarding ? 'Đã tạo tài khoản. ' + (mailed ? 'Hãy mở liên kết trong email' : 'Hãy xác minh email ở Cài đặt') +
        ' để nhận 50 TimeCoin.' : 'Đăng nhập thành công.'),warning ? 'error' : 'success');
    } catch (error) {
      clearSession();
      throw error;
    }
  }

  // F06: dữ liệu thật cho màn Ký quỹ & Ví.
  let walletRun = 0, walletQuery = null; // walletQuery: bộ lọc và mốc sổ của bảng đang hiện, dùng chung cho trang sau và CSV
  function walletPeriod() { // ngày trên màn hình là giờ máy người xem; "đến ngày" tính hết ngày đó
    const query = new URLSearchParams(), from = el('tx-from').value, to = el('tx-to').value;
    if (from) query.set('from',new Date(from + 'T00:00').toISOString());
    if (to) {
      const end = new Date(to + 'T00:00');
      end.setDate(end.getDate() + 1);
      query.set('to',end.toISOString());
    }
    if (el('tx-filter').value !== 'all') query.set('reason',el('tx-filter').value);
    return query;
  }
  async function loadWallet(beforeId) {
    const run = ++walletRun, more = el('tx-more'); // chỉ lần tải mới nhất được ghi lên màn hình
    const again = (text, id, note = '') => {
      el('tx-note').textContent = note;
      more.textContent = text;
      more.hidden = !text;
      more.onclick = () => loadWallet(id).catch(() => {});
    };
    if (!beforeId) { // xóa số của bản xem trước, để tải lỗi thì hiện '—' chứ không hiện số mẫu
      state.transactions = [];
      state.walletCoin = state.escrowCoin = '—';
      state.txNote = 'Đang tải…';
      walletQuery = null;
      el('wallet-earned-val').textContent = el('tx-balance').textContent = '—';
      el('tx-tools').classList.remove('hidden');
      syncWalletDisplays();
      renderTransactions();
    }
    again('');
    el('tx-status').textContent = '';
    // Số dư và tiền đang khóa tải riêng, nên sao kê lỗi (ví dụ chọn ngày sai) không làm mất số dư.
    const totals = Promise.all([api('me/wallet'),api('me/summary')]).then(([wallet, summary]) => {
      if (run !== walletRun) return;
      state.walletCoin = wallet.balance;
      state.escrowCoin = summary.held;
      el('wallet-earned-val').textContent = summary.earned + ' Coin';
      syncWalletDisplays();
    });
    const from = el('tx-from').value, to = el('tx-to').value;
    if (!beforeId && from && to && from > to) {
      state.txNote = 'Chọn lại ngày.';
      el('tx-status').textContent = '"Từ ngày" phải trước hoặc bằng "Đến ngày".';
      renderTransactions();
      return totals;
    }
    try {
      const period = walletQuery || walletPeriod(), query = new URLSearchParams(period);
      query.set('limit',100);
      if (beforeId) query.set('beforeId',beforeId);
      const page = await api('me/statement?' + query);
      if (run !== walletRun) return;
      period.set('snapshotId',page.snapshotId);
      walletQuery = period;
      state.txNote = 'Không có giao dịch phù hợp.';
      state.transactions = state.transactions.concat(page.entries.map(e => ({id:e.postingId, type:e.reason, amount:e.delta,
        time:new Date(e.postedAt).toLocaleString('vi-VN'), desc:'Số dư sau: ' + e.balanceAfter})));
      el('tx-balance').textContent = 'Đầu kỳ ' + page.openingBalance + ' • Cuối kỳ ' + page.closingBalance;
      again(page.nextBeforeId ? 'Tải thêm giao dịch' : '',page.nextBeforeId);
    } catch (error) {
      if (run !== walletRun) return;
      state.txNote = 'Không tải được giao dịch. ' + (error instanceof TypeError ? 'Mất kết nối.' : error.message);
      again('Thử lại',beforeId,beforeId ? state.txNote : ''); // bảng trống thì lý do hiện trong bảng
      el('tx-status').textContent = state.txNote;
      throw error;
    } finally {
      if (run === walletRun) { syncWalletDisplays(); renderTransactions(); }
      await totals.catch(() => {}); // lỗi số dư đã hiện dấu '—'
    }
  }
  async function downloadStatement() {
    if (!walletQuery) return showToast('Chưa tải xong sao kê, hãy thử lại.','error');
    try {
      const link = document.createElement('a');
      link.href = URL.createObjectURL(await api('me/statement.csv?' + walletQuery,'GET',null,true));
      link.download = 'sao-ke.csv';
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href),1000);
    } catch (error) { showToast(error instanceof TypeError ? 'Mất kết nối, chưa tải được CSV.' : error.message,'error'); }
  }

  function register() {
    return perform('auth-message', async () => {
      const password = el('reg-pass').value;
      if (password !== el('reg-pass2').value) throw new Error('Mật khẩu xác nhận không khớp.');
      const displayName = el('reg-name').value.trim();
      if (Array.from(displayName).length < 2) throw new Error('Họ và tên cần ít nhất 2 ký tự.');
      const credentials = {email:el('reg-email').value.trim(),password};
      const info = {displayName, bio:'', preferredMode:el('reg-mode').value};
      const skills = [...document.querySelectorAll('.reg-skill-btn[aria-pressed=true]')].map(b => b.dataset.code);
      const tips = {preferredSkill:el('reg-preferred').value || null, showEmployer:el('reg-showEmployer').checked};
      await api('auth/register','POST',credentials);
      try {
        await signIn(credentials, {info,skills,tips});
      } catch {
        openAuthScreen('login');
        el('login-email').value = credentials.email;
        throw new Error('Đã tạo tài khoản. Hãy đăng nhập để kiểm tra hồ sơ và kỹ năng.');
      }
    });
  }

  function changeSkill(removeCode) {
    return perform('profile-message', async () => {
      const p = removeCode
        ? await api('profile/me/skills/' + encodeURIComponent(removeCode),'DELETE')
        : await api('profile/me/skills','POST',{skillCode:el('new-skill-input').value,level:Number(el('level').value)});
      render(p);
      showToast(removeCode ? 'Đã gỡ mức tự khai.' : 'Đã lưu kỹ năng.', 'success');
    });
  }

  function edit() {
    el('edit-prof-name').value = profile.displayName;
    el('edit-prof-bio').value = profile.bio;
    el('edit-mode').value = profile.preferredMode;
    portfolio.edit(profile.displayName);
    notify('edit-error');
    el('edit-profile-modal').showModal();
  }

  function saveProfile() {
    return perform('edit-error', async () => {
      await portfolio.save();
      render(await api('profile/me','PUT',{
        displayName:el('edit-prof-name').value, bio:el('edit-prof-bio').value, preferredMode:el('edit-mode').value
      }));
      el('edit-profile-modal').close();
      showToast('Đã cập nhật hồ sơ.','success');
    });
  }

  function savePreferences() {
    return perform('settings-message', async () => {
      render(await api('profile/me/preferences','PUT',{
        preferredSkill:el('preferred').value || null, showEmployer:el('showEmployer').checked
      }));
      notify('settings-message','Đã lưu tùy chọn.');
      showToast('Đã lưu tùy chọn.','success');
    });
  }

  function formatDate(value) {
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? '' : date.toLocaleDateString('vi-VN');
  }

  /** Danh sách tài khoản, mở khóa được tài khoản đã bị phạt khóa. Dữ liệu đưa vào bảng bằng textContent, không dùng innerHTML. */
  function loadAdmin() {
    return perform('admin-message', async () => {
      const accounts = await api('admin/accounts?page=0&size=20');
      const rows = accounts.map(a => {
        const tr = document.createElement('tr');
        tr.className = 'border-t border-slate-100';
        const status = {ACTIVE:'Bình thường',LOCKED:'Bị khóa',CLOSED:'Đã hủy'}[a.accountStatus];
        const seen = a.online ? 'Trực tuyến' : 'Ngoại tuyến' + (a.seenAt ? ', lần cuối ' + new Date(a.seenAt).toLocaleString('vi-VN',{dateStyle:'short',timeStyle:'short'}) : '');
        const cells = [a.email, a.role === 'ADMIN' ? 'Quản trị viên' : 'Thành viên', status, seen, formatDate(a.createdAt), ''];
        for (const text of cells) {
          const td = document.createElement('td');
          td.className = 'py-2 pr-4 break-all';
          td.textContent = text;
          tr.append(td);
        }
        tr.children[3].className += a.online ? ' online yes' : ' online';
        if (a.accountStatus === 'LOCKED') {
          const unlock = document.createElement('button');
          unlock.type = 'button';
          unlock.textContent = 'Mở khóa';
          unlock.onclick = async () => {
            await perform('admin-message',() => api('admin/accounts/' + a.memberId + '/unlock','POST'));
            await loadAdmin();
          };
          tr.lastChild.append(unlock);
        }
        return tr;
      });
      el('admin-accounts').replaceChildren(...rows);
    });
  }

  /** Khách được đưa tới đăng nhập; USER nhận thông báo và ở lại trang hiện tại. */
  function denyAdmin() {
    if (!profile) {
      openAuthScreen('login');
      return;
    }
    showToast('Bạn không có quyền truy cập trang quản trị.', 'error');
  }

  function requestReset() {
    return perform('auth-message', async () => {
      await api('auth/password/forgot','POST',{email:el('fp-email').value.trim()});
      forgotStep(2);
    });
  }

  function resetPassword() {
    return perform('auth-message', async () => {
      const password = el('fp-newpass').value;
      if (password !== el('fp-newpass2').value) throw new Error('Mật khẩu xác nhận không khớp.');
      await api('auth/password/reset','POST',{token:resetToken,password});
      resetToken = null;
      switchAuthMode('login');
      notify('auth-message','Đã đặt lại mật khẩu. Hãy đăng nhập với mật khẩu mới.');
    });
  }

  el('new-skill-input').addEventListener('change',skillSelected);
  el('edit-profile-modal').addEventListener('cancel',e => { if (busy) e.preventDefault(); });
  window.addEventListener('hashchange',followProfileLink);
  window.addEventListener('pagehide', () => { clearSession(); openAuthScreen('login'); });
  return {
    openAuthScreen, switchAuthMode, logout, register,
    guest() { clearSession(); navigate('home'); }, requestReset, resetPassword, sendVerification, closeAccount, edit, saveProfile, savePreferences,
    loadSettings, settingsTab, changeEmail, changePassword, profileTab,
    loadHome: () => home.load(), searchHome: home.search,
    loadNearby: () => { jobs.quota(); nearby.load(catalog); }, filterNearby: nearby.changed, clearNearby: nearby.clear,
    login: () => perform('auth-message', () => signIn({email:el('login-email').value.trim(),password:el('login-password').value})),
    addSkill: () => changeSkill(),
    loggedIn: () => !!profile, assistant, openJob: jobs.open,
    isAdmin, loadAdmin, denyAdmin, closeRisk: inbox.closeRisk, loadScheduling: scheduling.load, loadJobs: jobs.load, loadDisputes: disputes.load, loadNegotiation: negotiation.load,
    loadRewards: rewards.load, loadGiftAdmin: rewards.loadAdmin,
    loadWallet, downloadStatement, reloadEscrow: () => escrow.load(), loadEscrow: room => { escrow.load(room); loadWallet().catch(() => showToast('Không tải được ví.', 'error')); },
    start() {
      syncHeader();
      if (resetToken) openAuthScreen('forgot');
      else if (verifyToken) { openAuthScreen('login'); verifyEmail(); }
      else if (!followProfileLink()) openAuthScreen('login'); // vào web là tới đăng nhập, khách bấm “Xem với tư cách Khách”
    }
  };
})();
