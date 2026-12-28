'use strict';

function createJobsWorkspace(api, memberId, catalog, showMember, report, negotiate) {
  const el = key => document.getElementById('jb-' + key);
  const dialog = el('dialog'), post = el('post'), apply = el('apply'), filters = el('filter');
  const results = el('results'), context = el('context'), detail = el('detail');
  // Đủ đơn, đã chọn người và chủ tự đóng đều là "Đã đóng" với người tìm việc, lý do cụ thể ghi ngay dưới.
  const labels = {OPEN:'Đang nhận đơn',FULL:'Đã đóng',EXPIRED:'Hết hạn',FILLED:'Đã đóng',
    CLOSED:'Đã đóng',SUBMITTED:'Chờ xét',ACCEPTED:'Được chọn',REJECTED:'Đã từ chối',WITHDRAWN:'Đã rút'};
  const closed = {FULL:'Đã đủ đơn chờ xét. Có người rút hoặc bị từ chối thì tin nhận đơn lại.', FILLED:'Chủ tin đã chọn được người.',
    CLOSED:'Chủ tin đã ngừng nhận đơn.', EXPIRED:'Đã quá hạn ứng tuyển.'};
  const modes = {ONLINE:'Trực tuyến', OFFLINE:'Trực tiếp'};
  const format = new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  const time = date => format.format(new Date(date));
  const local = date => new Date(date.getTime()-date.getTimezoneOffset()*60000).toISOString().slice(0,16);
  const matching = createMatching(api,openJob,id => showMember(id),() => switchTab('posts'),negotiate); // F02 tự vẽ trong #mt-panel
  let tab = 'board', page = 0, reviewing = null, suggesting = null, editing = null, applying = null;
  const place = createPlacePicker(post);
  let quota, wallet = null, request = 0, session = 0, saving = false;

  function node(type, text, name) {
    const element = document.createElement(type);
    if (text != null) element.textContent = text;
    if (name) element.className = name;
    return element;
  }
  function button(label, action, name) {
    const b = node('button',label,name);
    b.type = 'button';
    b.onclick = action;
    return b;
  }
  function icon(name) {
    const i = node('i');
    i.dataset.lucide = name;
    return i;
  }
  function badge(key) {
    return node('span',labels[key],'jb-tag jb-' + key);
  }
  function profile(id,name) {
    return button(name,() => { dialog.close(); showMember(id); },'jb-link');
  }
  function line(...children) {
    const row = node('div',null,'jb-line');
    row.append(...children);
    return row;
  }
  function message(text, bad = false) {
    el('status').textContent = text;
    el('status').classList.toggle('jb-failure',bad);
  }
  function modal(title, ...sections) {
    el('heading').textContent = title;
    el('error').textContent = '';
    for (const id of ['post','detail','apply','confirm']) el(id).hidden = !sections.includes(id);
    dialog.showModal();
    dialog.scrollTop = 0;
  }
  function confirmAction(title, warning, label, action, caution = false) {
    el('warning').textContent = warning;
    el('proceed').textContent = label;
    el('proceed').className = caution ? 'jb-danger' : 'jb-primary';
    el('proceed').onclick = action;
    modal(title,'confirm');
    el('cancel').focus();
  }
  function reset() {
    session++;
    request++;
    tab = 'board';
    reviewing = suggesting = editing = applying = quota = wallet = null;
    matching.hide();
    saving = false;
    page = 0;
    dialog.close();
    dialog.querySelectorAll('button').forEach(b => b.disabled = false);
    el('proceed').onclick = null;
    for (const id of ['results','context','quota','status','error','warning','heading','detail']) el(id).replaceChildren();
    for (const f of [apply,post,filters]) f.reset();
    el('pages').hidden = true;
  }
  function fillSkills(form,label) {
    form.elements.skillCode.replaceChildren(new Option(label,''),
      ...catalog().map(skill => new Option(skill.name,skill.code)));
  }
  /** value và note có khi chuyển từ tab Việc ở gần sang. */
  function load(value = 'board', note = '') {
    if (!memberId()) return;
    fillSkills(post,'Chọn kỹ năng');
    fillSkills(filters,'Tất cả kỹ năng');
    return switchTab(value,note);
  }
  function markTab(value) {
    for (const b of el('tabs').querySelectorAll('button')) b.setAttribute('aria-pressed',String(b.dataset.tab===value));
  }
  /** Việc ở gần có bản đồ riêng (place.js) nhưng dùng chung phần đầu trang, nên chỉ cần lượt nộp đơn và danh mục kỹ năng. */
  async function showQuota() {
    markTab('nearby');
    fillSkills(post,'Chọn kỹ năng');
    try { quota = await api('me/job-quota'); drawQuota(); } catch { /* bản đồ vẫn dùng được, máy chủ kiểm tra lại khi nộp đơn */ }
  }
  function switchTab(value, note = '') {
    if (value==='nearby') return navigate('nearby');
    if (state.currentView==='nearby') return navigate('jobs',{tab:value,note});
    tab = value;
    page = 0;
    reviewing = suggesting = null;
    filters.reset();
    filters.elements.state.value = tab === 'posts' ? 'ALL' : 'OPEN';
    return refresh(note);
  }
  function drawQuota() {
    const n = quota.dailyLimit - quota.used;
    const bars = node('div',null,'jb-bars');
    for (let i=0;i<quota.dailyLimit;i++) bars.append(node('span',null,i<n?'jb-left':''));
    el('quota').replaceChildren(node('strong','Còn '+n+'/'+quota.dailyLimit+' lượt hôm nay'),bars);
    el('quota').title = 'Làm mới lúc 00:00 theo giờ Việt Nam. Đơn rút vẫn tính lượt.';
  }
  function details(job) {
    const t = job.terms;
    const summary = node('div',null,'jb-meta');
    summary.append(node('span',job.skillName),node('span',modes[t.workMode]),
      node('span',t.requiredLevel ? 'Chứng thực từ cấp '+t.requiredLevel : 'Phổ thông'));
    return summary;
  }
  function slots(job) {
    const t=job.terms;
    const row=node('div',null,'jb-slots');
    row.append(icon('users'),node('span',job.pending+'/'+t.maxApplicants+' đơn chờ xét'));
    return row;
  }
  function price(job) {
    const reward = node('span',null,'jb-price');
    reward.append(icon('coins'),document.createTextNode(job.terms.price.toLocaleString('vi-VN')+' TimeCoin'));
    return reward;
  }
  function inspect(job) {
    const t = job.terms;
    const canSend = job.ownerId !== memberId() && !job.myStatus && job.state === 'OPEN' && quota.used < quota.dailyLimit;
    applying = canSend ? job : null;
    apply.reset();
    detail.replaceChildren(line(badge(job.state),price(job)),details(job),
      node('p',t.description,'jb-text'),line(profile(job.ownerId,job.ownerName),slots(job)),
      node('p','Hạn ứng tuyển · '+time(t.deadline),'jb-dim'));
    if (closed[job.state]) detail.append(node('p',closed[job.state],'jb-hint'));
    if (canSend || job.myRoom) detail.append(talk(job));
    if (job.myStatus) detail.append(badge(job.myStatus));
    else if (job.ownerId !== memberId() && job.state==='OPEN' && !canSend)
      detail.append(node('p','Đã hết lượt. Bạn có thể nộp đơn vào 0 giờ ngày mai theo giờ Việt Nam.','jb-hint'));
    modal(t.title,'detail',canSend ? 'apply' : '');
    window.lucide?.createIcons();
  }
  /** Thương lượng trong Tin nhắn trước khi quyết định, tin nhắn đầu tiên cũng là đơn ứng tuyển. */
  function talk(job) {
    return button(job.myRoom ? 'Mở tin nhắn' : 'Thương lượng',() => { dialog.close(); negotiate(job.id); });
  }
  async function openJob(id) {
    const ticket=request;
    try {
      const job=await api('jobs/'+id);
      if (ticket===request && !dialog.open) inspect(job);
    } catch (e) { if (ticket===request) message(e.message,true); }
  }
  /** Số coin còn đăng được: số dư cộng phần được nợ. Máy chủ tính lại y như vậy (LedgerJobBudget). */
  function drawBudget() {
    const price = Number(post.elements.price.value), box = el('budget'), coin = n => n.toLocaleString('vi-VN')+' TimeCoin';
    box.className = 'jb-wide';
    el('save').disabled = false;
    if (!wallet) { box.textContent = ''; return; }
    const most = wallet.balance<0 ? 0 : wallet.balance+wallet.creditLimit;
    box.textContent = 'Số dư của bạn: '+coin(wallet.balance)+(wallet.creditLimit ? ', được nợ thêm '+coin(wallet.creditLimit) : '')+'.';
    if (price>most && !(editing && price<=editing.terms.price)) { // sửa tin mà không tăng giá thì vẫn cho lưu
      box.classList.add('over');
      box.textContent = 'Không đủ TimeCoin. '+box.textContent+(most ? ' Hãy đặt thù lao tối đa '+coin(most)+'.' : wallet.balance<0 ? ' Hãy trả hết nợ trước khi đăng tin.'
        : ' Hãy xác minh email để nhận 50 TimeCoin hoặc nhận việc để kiếm thêm.');
      el('save').disabled = true;
    } else if (price>wallet.balance) {
      box.classList.add('low');
      box.textContent += ' Khi ký quỹ tin này, ví sẽ âm '+coin(price-wallet.balance)+'.';
    }
  }
  function edit(job) {
    editing = job || null;
    post.reset();
    place.clear();
    const fields = post.elements;
    if (job) {
      for (const [key,value] of Object.entries(job.terms))
        fields[key].value = key==='deadline' ? local(new Date(value)) : value ?? '';
    } else fields.deadline.value = local(new Date(Date.now()+7*86400000));
    el('save').textContent = job ? 'Lưu thay đổi' : 'Đăng tin';
    modal(job ? 'Sửa tin' : 'Đăng nhu cầu','post');
    fields.title.focus();
    place.show();
    drawBudget();
    const ticket = session;
    api('me/wallet').then(w => { if (ticket===session) { wallet = w; drawBudget(); } }).catch(() => {}); // không tải được thì máy chủ vẫn kiểm tra
  }
  function review(job) {
    reviewing = job;
    page = 0;
    refresh();
  }
  function jobCard(job) {
    const t = job.terms, owner = job.ownerId===memberId();
    const card = node('article',null,'jb-card');
    const heading = node('h2');
    heading.append(button(t.title,() => inspect(job),'jb-title'));
    const actions = node('div',null,'jb-actions');
    card.append(line(badge(job.state),price(job)),heading,details(job),
      node('p',t.description,'jb-excerpt'),line(profile(job.ownerId,job.ownerName),slots(job)),
      node('p','Hạn ứng tuyển · '+time(t.deadline)+(closed[job.state] ? '. '+closed[job.state] : ''),'jb-dim'));
    if (owner) {
      if (job.state==='OPEN') actions.append(button('Gợi ý người',()=>{ suggesting=job; refresh(); }));
      if (job.state==='OPEN') actions.append(button('Ca dự kiến',()=>identity.assistant.slot(job)));
      if (job.state==='OPEN' && !job.total) actions.append(button('Sửa tin',()=>edit(job)));
      if (!['CLOSED','FILLED'].includes(job.state)) actions.append(button('Đóng tin',()=>
        confirmAction('Đóng tin?', 'Tin sẽ ngừng nhận đơn và từ chối tất cả đơn đang chờ xét.','Đóng tin',
          ()=>save('jobs/'+job.id+'/close?revision='+job.revision,'POST',null,'Đã đóng tin.','posts'),true),'jb-quiet'));
      actions.append(button('Ứng viên ('+job.total+')',()=>review(job),'jb-primary'));
    } else {
      if (job.myStatus) actions.append(badge(job.myStatus));
      const canSend = !job.myStatus && job.state==='OPEN' && quota.used<quota.dailyLimit;
      actions.append(button('Tố cáo tin',()=>report(job),'jb-quiet'));
      if (canSend || job.myRoom) actions.append(talk(job));
      actions.append(button(canSend?'Ứng tuyển':'Xem chi tiết',()=>inspect(job),canSend?'jb-primary':''));
    }
    card.append(actions);
    return card;
  }
  function decide(record, action) {
    const options = {
      accept:['Chọn ứng viên?', 'Chọn '+record.workerName+' sẽ kết thúc tuyển và từ chối các đơn còn lại. Chưa chuyển TimeCoin.', 'Chấp nhận','Đã chọn ứng viên.'],
      reject:['Từ chối đơn?', 'Suất chờ xét sẽ được trả lại cho tin. Ứng viên này không thể nộp lại.', 'Từ chối','Đã từ chối đơn.'],
      drop:['Bỏ chọn người này?', 'Tin sẽ nhận đơn trở lại. '+record.workerName+' và những người đã bị từ chối không nộp lại được.', 'Bỏ chọn','Đã bỏ chọn, tin đang nhận đơn trở lại.'],
      withdraw:['Rút đơn?', 'Bạn sẽ không thể nộp lại cho tin này. Lượt đã dùng trong ngày vẫn được tính.', 'Rút đơn','Đã rút đơn.']
    };
    const [title,warn,label,ok] = options[action];
    confirmAction(title,warn,label,()=>save('job-applications/'+record.id+'/'+(action==='drop'?'reject':action),'POST',null,ok),action!=='accept');
  }
  function submissionCard(item) {
    const card = node('article',null,'jb-card');
    const title=reviewing ? profile(item.workerId,item.workerName) : node('h2',item.jobTitle);
    card.append(line(title,badge(item.status)),node('p','Đã gửi · '+time(item.submittedAt),'jb-dim'),
      node('p',item.message,'jb-text'));
    const actions = node('div',null,'jb-actions');
    if (!reviewing) actions.append(button('Xem tin',() => openJob(item.jobId)));
    if (item.undoable) // đã chọn nhưng chưa ký quỹ thì còn đổi ý được
      actions.append(button(reviewing?'Bỏ chọn':'Rút đơn',()=>decide(item,reviewing?'drop':'withdraw'),'jb-danger'));
    if (item.status==='SUBMITTED') {
      if (reviewing) actions.append(button('Từ chối',()=>decide(item,'reject'),'jb-danger'),
        button('Chấp nhận',()=>decide(item,'accept'),'jb-primary'));
      else actions.append(button('Rút đơn',()=>decide(item,'withdraw'),'jb-danger'));
    }
    if (actions.childNodes.length) card.append(actions);
    return card;
  }
  function empty() {
    const box = node('div',null,'jb-empty');
    const copy = reviewing ? ['Chưa có ứng viên','Đơn mới sẽ xuất hiện ở đây khi bạn làm mới.']
      : tab==='sent' ? ['Bạn chưa gửi đơn','Tìm một công việc phù hợp rồi gửi lời ứng tuyển.']
      : tab==='posts' ? ['Chưa có tin phù hợp','Thử bỏ bộ lọc hoặc đăng một nhu cầu mới.']
      : ['Chưa tìm thấy việc phù hợp','Thử đổi kỹ năng, trạng thái hoặc từ khóa tìm kiếm.'];
    box.append(icon('briefcase'),node('h2',copy[0]),node('p',copy[1]));
    box.append(button(reviewing?'Về tin của tôi':tab==='posts'?'Đăng nhu cầu':tab==='sent'?'Tìm việc':'Bỏ bộ lọc',
      ()=>tab==='posts' && !reviewing ? edit() : switchTab(reviewing?'posts':'board'),'jb-link'));
    return box;
  }
  async function refresh(success='') {
    const ticket = ++request;
    const sent=tab==='sent', ownerList=!!reviewing, match=tab==='match' || !!suggesting;
    markTab(tab);
    filters.hidden = sent || ownerList || match;
    results.hidden = match;
    matching.hide();
    context.hidden = !ownerList;
    context.replaceChildren();
    if (ownerList) context.append(line(node('h2',reviewing.terms.title),button('Về tin của tôi',()=>switchTab('posts'))));
    const params = new URLSearchParams(new FormData(filters));
    params.set('mine',String(tab==='posts'));
    let path = sent ? 'me/job-applications?' : ownerList ? 'jobs/'+reviewing.id+'/applications?' : 'jobs?'+params+'&';
    el('pages').hidden = true;
    results.setAttribute('aria-busy','true');
    results.replaceChildren();
    message('Đang tải…');
    try {
      const [list,usage] = await Promise.all([match ? {items:[]} : api(path+'page='+page+'&size=10'), api('me/job-quota')]);
      if (ticket!==request) return;
      if (page && !list.items.length) { page--; return refresh(success); }
      quota=usage;
      drawQuota();
      message(success);
      if (match) return matching.show(suggesting);
      results.replaceChildren(...list.items.map(sent||ownerList?submissionCard:jobCard));
      if (!list.items.length) results.append(empty());
      el('page').textContent='Trang '+(page+1);
      el('pages').hidden = !page && !list.hasNext;
      el('prev').disabled = page===0;
      el('next').disabled = !list.hasNext;
      window.lucide?.createIcons();
    } catch (e) {
      if (ticket===request) message((success ? success+' ' : '')+e.message,true);
    } finally {
      if (ticket===request) results.setAttribute('aria-busy','false');
    }
  }
  async function save(path,method,body,success,destination) {
    if (saving) return;
    const id = session;
    saving = true;
    el('error').textContent = '';
    dialog.querySelectorAll('button').forEach(b => b.disabled = true);
    try {
      await api(path,method,body);
      if (id!==session) return;
      dialog.close();
      if (destination && state.currentView==='nearby') return switchTab(destination,success);
      if (destination) {
        tab = destination;
        reviewing = suggesting = null;
        page = 0;
        filters.reset();
        filters.elements.state.value='ALL';
      }
      await refresh(success);
    } catch (e) {
      if (id===session) {
        el('error').textContent=e.message;
        el('error').scrollIntoView({block:'nearest'});
        refresh();
      }
    } finally {
      if (id===session) {
        saving = false;
        dialog.querySelectorAll('button').forEach(b => b.disabled = false);
        if (dialog.open && !post.hidden) drawBudget();
      }
    }
  }
  post.onsubmit = event => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(post));
    for (const key of ['price','requiredLevel','maxApplicants']) data[key]=Number(data[key]);
    data.deadline = new Date(data.deadline).toISOString();
    Object.assign(data,place.value());
    save(editing?'jobs/'+editing.id+'?revision='+editing.revision:'jobs',editing?'PATCH':'POST',data,
      editing?'Đã lưu thay đổi.':'Đã đăng nhu cầu.','posts');
  };
  apply.onsubmit = event => {
    event.preventDefault();
    if (applying) save('jobs/'+applying.id+'/applications','POST',
      {revision:applying.revision,message:apply.elements.message.value},'Đã gửi đơn ứng tuyển.','sent');
  };
  post.elements.price.oninput = drawBudget;
  dialog.oncancel = event => { if (saving) event.preventDefault(); };
  el('dismiss').onclick = el('cancel').onclick = () => dialog.close();
  el('create').onclick = () => edit();
  el('refresh').onclick = () => state.currentView==='nearby' ? navigate('nearby') : refresh();
  el('tabs').onclick = event => {
    const b=event.target.closest('[data-tab]');
    if (b) switchTab(b.dataset.tab);
  };
  filters.onsubmit = event => { event.preventDefault(); page=0; refresh(); };
  filters.onchange = event => { if (event.target.tagName==='SELECT') filters.requestSubmit(); };
  el('prev').onclick = () => { if (page>0) { page--; refresh(); } };
  el('next').onclick = () => { page++; refresh(); };
  /** F10: mở thẳng một tin từ khung chat. Chờ danh sách tải xong để biết còn mấy lượt nộp đơn. */
  async function open(id) { await load(); await openJob(id); }
  return {load,reset,open,peek:openJob,quota:showQuota};
}
