'use strict';

// F15. Không giữ nội dung thông báo hoặc token trong bộ nhớ trình duyệt sau khi đăng xuất.
function createInbox(api, isAdmin, subscribe, showMember) {
  const el=id=>document.getElementById(id);
  const root='me/notifications';
  // Nhãn, trang cần mở và tham số để vào đúng cuộc trò chuyện, hợp đồng hoặc tin.
  const pages={
    JOBS:['Việc làm','jobs',ref=>({jobId:ref})],CHAT:['Tin nhắn','negotiation',ref=>({room:ref})],
    WALLET:['Ví TimeCoin','wallet',()=>({tab:'history'})],ESCROW:['Ký quỹ','wallet',ref=>({tab:'escrow',room:ref})],
    REVIEW:['Đánh giá','wallet',()=>({tab:'escrow'})],SCHEDULE:['Đặt lịch','scheduling'],REWARD:['Ưu đãi','events'],
    REPORT:['Tố cáo','disputes'],CREDENTIAL:['Chứng chỉ','profile'],RISK:['Cảnh báo','admin'],GENERAL:['TimeBank',null]
  };
  const time=new Intl.DateTimeFormat('vi-VN',{dateStyle:'short',timeStyle:'short'});
  const money=new Intl.NumberFormat('vi-VN');
  const size=12;
  let session=0, enabled=false, stream, retry, timer, missed=0, sync=0;
  let unread=false, busy=false, displayed=[], newest=null, changing=false, ended=false;
  let review=0, alerts=[], shown='NEW', limit=10;
  const active=key=>enabled && session===key;
  function node(tag,text,style) {
    const n=document.createElement(tag);
    if(text!=null) n.textContent=text;
    if(style) n.className=style;
    return n;
  }
  function button(label,fn) {
    const b=node('button',label);
    b.type='button';
    b.onclick=fn;
    return b;
  }
  function failure(e) {
    return e instanceof TypeError?'Mất kết nối. Hãy thử làm mới.':e.message;
  }
  function row(item) {
    const [label,view,options]=pages[item.category]||pages.GENERAL;
    const line=node('li',null,item.readAt?'nt-read':'nt-new');
    const head=node('div',null,'nt-meta');
    const at=node('time',time.format(new Date(item.at)));
    at.dateTime=item.at;
    head.append(node('strong',label),at);
    line.append(head,node('p',item.body));
    const controls=node('div',null,'nt-links');
    if(!item.readAt) controls.append(button('Đánh dấu đã đọc',()=>mark(item,line)));
    if(view) controls.append(button('Mở '+label,async()=>{
      if(!item.readAt && !await mark(item,line)) return;
      el('nt-dialog').close();
      navigate(view,options?.(item.ref));
    }));
    line.append(controls);
    return line;
  }
  function badge(state) {
    const b=el('nt-count');
    b.textContent=state.unread>99?'99+':String(state.unread);
    b.hidden=!state.unread;
    el('nt-bell').setAttribute('aria-label','Thông báo, '+state.unread+' chưa đọc');
    el('nt-unread').textContent='Chưa đọc ('+state.unread+')';
    el('nt-mark').disabled=!state.unread || !newest || changing;
  }
  async function refresh(append=false) {
    if(!enabled) return;
    const key=session, request=++sync, open=el('nt-dialog').open;
    const current=()=>active(key) && request===sync;
    busy=true;
    el('nt-more').disabled=true;
    try {
      const state=await api(root+'/status');
      if(!current()) return;
      badge(state);
      if(!open || !el('nt-dialog').open) return;
      const params='?size='+(size+1)+'&unread='+unread;
      const before=append && displayed.length?'&before='+displayed.at(-1).id:'';
      const result=await api(root+params+before);
      if(!current() || !el('nt-dialog').open) return;
      const list=el('nt-list');
      const page=result.slice(0,size);
      if(!append) { displayed=[]; list.replaceChildren(); }
      displayed.push(...page);
      list.append(...page.map(row));
      if(!append) newest=state.newest; // "Đọc tất cả" chỉ tính đến lúc danh sách này được tải
      badge(state);
      el('nt-more').hidden=result.length<=size;
      el('nt-status').textContent=displayed.length?'':unread?'Bạn đã đọc hết thông báo.':'Chưa có thông báo nào.';
    } catch(e) {
      if(current()) {
        el('nt-status').textContent=failure(e);
        el('nt-connection').textContent='Chưa đồng bộ được hộp thư';
        expired(e);
      }
    } finally {
      if(current()) { busy=false; el('nt-more').disabled=false; }
    }
  }
  function queue() {
    clearTimeout(timer);
    timer=setTimeout(()=>{
      if(changing || busy) { queue(); return; }
      if(el('nt-dialog').open && displayed.length>size) {
        // Đang đọc tin cũ, không kéo người dùng về đầu danh sách.
        const key=session;
        api(root+'/status').then(state=>{
          if(!active(key)) return;
          badge(state);
          if(state.newest!==newest) el('nt-status').textContent='Hộp thư đã thay đổi. Bấm Làm mới để cập nhật.';
        }).catch(expired);
      } else refresh();
    },100);
  }
  // Hết phiên thì ngừng cập nhật và báo một lần. Trang và nội dung đang gõ được giữ nguyên.
  function expired(e) {
    if(e.status!==401 || ended) return;
    ended=true;
    clearTimeout(retry);
    stream?.abort();
    el('nt-connection').textContent='Phiên đã hết hạn';
    showToast('Phiên đã hết hạn. Hãy sao chép nội dung đang nhập trước khi đăng nhập lại.','session');
  }
  /** Có item thì đánh dấu một tin và chỉ sửa đúng dòng đó. Không có thì đánh dấu đến mốc của danh sách đang hiện. */
  async function mark(item,line) {
    if(changing || !enabled) return false;
    const key=session;
    changing=true;
    el('nt-mark').disabled=true;
    try {
      // 404: tin chat này vừa được gộp vào tin mới hơn, coi như đã xử lý.
      if(item) await api(root+'/'+item.id+'/read','PUT').catch(e=>{ if(e.status!==404) throw e; });
      else await api(root+'/read-all?through='+newest,'PUT');
      if(!active(key)) return false;
      changing=false;
      if(!item) await refresh();
      else {
        item.readAt=new Date().toISOString();
        if(unread) { displayed=displayed.filter(i=>i!==item); line.remove(); }
        else {
          const next=row(item);
          line.replaceWith(next);
          next.querySelector('button')?.focus({preventScroll:true});
        }
        if(displayed.length) badge(await api(root+'/status'));
        else await refresh();
      }
      return active(key);
    } catch(e) {
      if(active(key)) {
        changing=false;
        el('nt-status').textContent=failure(e);
        el('nt-mark').disabled=!newest;
        expired(e);
      }
      return false;
    }
  }
  function filter(value) {
    unread=value;
    el('nt-all').setAttribute('aria-pressed',String(!value));
    el('nt-unread').setAttribute('aria-pressed',String(value));
    el('nt-scroll').scrollTop=0;
    el('nt-list').replaceChildren();
    displayed=[];
    el('nt-more').hidden=true;
    el('nt-status').textContent='Đang tải…';
    refresh();
  }

  // Dùng fetch để gửi JWT trong header. SSE chỉ nhận tín hiệu làm mới, luôn tra lại bằng JWT.
  // Tab bị ẩn thì đóng luồng: trình duyệt chỉ mở được 6 kết nối HTTP/1.1 tới một máy chủ.
  async function connect(key) {
    clearTimeout(retry);
    stream?.abort();
    if(!active(key) || document.hidden || ended) return;
    const abort=new AbortController();
    stream=abort;
    try {
      const r=await subscribe(abort.signal);
      if(!r.ok || !r.body) throw Object.assign(new Error('SSE'),{status:r.status});
      if(!active(key)) return;
      const reader=r.body.pipeThrough(new TextDecoderStream()).getReader();
      let buffer='';
      missed=0;
      el('nt-connection').textContent='Đang cập nhật trực tiếp';
      for (;;) {
        const {value,done}=await reader.read();
        if(done || !active(key)) break;
        buffer+=value;
        const lines=buffer.split('\n');
        buffer=lines.pop();
        if(lines.some(l=>l.trim()==='data:refresh')) queue();
      }
    } catch(e) {
      if(!active(key) || abort.signal.aborted) return;
      missed=Math.min(missed+1,4);
      expired(e);
    } finally {
      if(active(key) && !abort.signal.aborted) {
        el('nt-connection').textContent='Đang kết nối lại…';
        queue();
        retry=setTimeout(()=>connect(key),1000*2**missed);
      }
    }
  }

  // Bảng cảnh báo gian lận của quản trị viên.
  const kinds={PAIR:'Thuê qua lại',REPEAT:'Thuê một chiều từ 10 lần',RING:'Vòng tròn ba người',
    FUNNEL:'Nhiều người dồn xu cho một người',CLONE:'Chung hộp thư'};
  const states={NEW:'new',ACKNOWLEDGED:'seen',HANDLED:'handled',DISMISSED:'dismissed'};
  function closeRisk() {
    ++review;
    alerts=[]; shown='NEW'; limit=10;
    el('risk-panel').hidden=true;
    el('risk-open').setAttribute('aria-expanded','false');
    for(const name of ['list','status']) el('risk-'+name).replaceChildren();
  }
  async function decide(alert,state,reason=null) {
    try {
      await api('admin/alerts/'+alert.id,'PUT',{state,reason});
      showToast(state==='DISMISSED'?'Đã bỏ qua cảnh báo.':'Đã chuyển sang mục Đã xem.','success');
      await loadRisk(false);
    } catch(e) { el('risk-status').textContent=failure(e); }
  }
  /** Biểu mẫu xử lý một người trong cảnh báo. Bỏ trống hết hình phạt thì chỉ gửi nhắc nhở. */
  function punishForm(alert,m) {
    const form=node('form',null,'risk-punish'), coins=node('input'), stars=node('select'), lock=node('input'), reason=node('textarea');
    const line=(text,input)=>{ const label=node('label',text); label.append(input); return label; };
    Object.assign(coins,{type:'number',min:0,max:Math.min(100,m.coins),step:1,value:0,required:true});
    for(const [value,text] of [[0,'Không trừ'],[0.5,'Trừ 0,5 sao'],[1,'Trừ 1 sao'],[2,'Trừ 2 sao']]) stars.add(new Option(text,value));
    lock.type='checkbox';
    Object.assign(reason,{required:true,minLength:10,maxLength:1000,rows:2,placeholder:'Bằng chứng và lý do, từ 10 ký tự. Người bị xử lý không thấy phần này.'});
    const send=button('Xác nhận xử lý');
    send.type='submit';
    form.append(node('strong','Xử lý '+m.name),line('Trừ TimeCoin về quỹ (0 – '+coins.max+')',coins),line('Trừ sao uy tín',stars));
    const lockLine=node('label',null,'risk-lock');
    lockLine.append(lock,'Khóa tài khoản, mở lại được ở bảng Tài khoản');
    form.append(lockLine,line('Lý do',reason),send,button('Đóng',()=>form.remove()));
    form.onsubmit=async e=>{
      e.preventDefault();
      const body={member:m.id,coins:Number(coins.value),stars:Number(stars.value),lock:lock.checked,reason:reason.value};
      const parts=[body.coins && 'trừ '+body.coins+' TimeCoin',body.stars && 'trừ '+String(body.stars).replace('.',',')+' sao uy tín',
        body.lock && 'khóa tài khoản'].filter(Boolean);
      if(!confirm(parts.length?'Phạt '+m.name+': '+parts.join(', ')+'?':'Chỉ gửi nhắc nhở cho '+m.name+'?')) return;
      send.disabled=true;
      try {
        await api('admin/alerts/'+alert.id+'/penalties','POST',body);
        showToast('Đã xử lý '+m.name+'. Xem lại ở mục Đã xử lý.','success');
        await loadRisk(false);
      } catch(err) { send.disabled=false; el('risk-status').textContent=failure(err); showToast(failure(err),'error'); }
    };
    return form;
  }
  function alertCard(alert) {
    const li=node('li');
    li.append(node('strong',kinds[alert.kind]),node('span',alert.kind==='CLONE'?alert.members.length+' tài khoản':
      alert.total+' hợp đồng · '+money.format(BigInt(alert.volume))+' TC','risk-tag'));
    if(alert.mailbox) li.append(node('p',alert.mailbox));
    const people=node('div',null,'nt-links');
    alert.members.forEach((m,i)=>people.append(m.active?
      button(m.name+' · '+m.id.slice(0,8)+(alert.kind==='FUNNEL' && !i?' (người nhận)':''),()=>showMember(m.id)):
      node('span',m.name+' · '+m.id.slice(0,8)+' (đã đóng hoặc bị khóa)')));
    li.append(people);
    if(alert.state!=='DISMISSED') {
      const todo=node('div',null,'nt-links');
      for(const m of alert.members) if(!m.admin && !m.handled) {
        const open=button('Xử lý '+m.name,()=>{ li.querySelector('.risk-punish')?.remove(); todo.after(punishForm(alert,m)); });
        open.className='risk-act';
        todo.append(open);
      }
      if(todo.childNodes.length) li.append(todo);
    }
    for(const p of alert.penalties) li.append(node('p','Đã xử lý '+p.name+' lúc '+time.format(new Date(p.at))+': '+
      ([p.coins && 'trừ '+p.coins+' TimeCoin',p.stars && 'trừ '+String(p.stars).replace('.',',')+' sao',p.locked && 'khóa tài khoản']
        .filter(Boolean).join(', ') || 'nhắc nhở')+'. Lý do: '+p.reason,'risk-done'));
    if(alert.contracts) {
      const proof=node('details');
      proof.append(node('summary','Hợp đồng làm bằng chứng'),...alert.contracts.map(c=>
        node('p',c.from+' trả '+c.to+' '+money.format(c.amount)+' TC · '+c.title+' · '+time.format(new Date(c.at)))));
      if(alert.total>alert.contracts.length) proof.append(node('p','Chỉ hiện '+alert.contracts.length+' hợp đồng gần nhất.'));
      li.append(proof);
    }
    li.append(node('small','Phát hiện '+time.format(new Date(alert.foundAt))));
    if(alert.reason) li.append(node('p',(alert.state==='DISMISSED'?'Lý do: ':'Lần trước bỏ qua: ')+alert.reason+' · '+alert.reviewer));
    if(alert.state==='DISMISSED' || alert.state==='HANDLED') return li;
    const form=node('form',null,'risk-form'), reason=node('input');
    reason.required=true; reason.minLength=10; reason.maxLength=500;
    reason.placeholder='Lý do bỏ qua, từ 10 ký tự';
    reason.setAttribute('aria-label','Lý do bỏ qua');
    const skip=button('Bỏ qua');
    skip.type='submit';
    form.append(reason,skip);
    if(alert.state==='NEW') form.append(button('Đã xem',()=>decide(alert,'ACKNOWLEDGED')));
    form.onsubmit=e=>{ e.preventDefault(); decide(alert,'DISMISSED',reason.value); };
    li.append(form);
    return li;
  }
  function riskList() {
    for(const [state,name] of Object.entries(states)) {
      el('risk-'+name).setAttribute('aria-pressed',String(state===shown));
      el('risk-'+name+'-count').textContent=alerts.filter(a=>a.state===state).length;
    }
    const data=alerts.filter(a=>a.state===shown);
    el('risk-list').replaceChildren(...data.slice(0,limit).map(alertCard));
    if(!data.length) el('risk-list').append(node('li','Không có cảnh báo nào.'));
    el('risk-more').hidden=data.length<=limit;
  }
  async function loadRisk(scan=true) {
    if(!enabled || !isAdmin()) return;
    const now=++review;
    const live=()=>enabled && isAdmin() && now===review;
    el('risk-status').textContent='Đang kiểm tra…';
    try {
      if(scan) await api('admin/alerts/scan','POST');
      const data=await api('admin/alerts');
      if(!live()) return;
      alerts=data;
      el('risk-status').textContent='Cập nhật lúc '+time.format(new Date());
      riskList();
    } catch(e) {
      if(live()) el('risk-status').textContent=failure(e);
    }
  }
  function reset() {
    session++; sync++; enabled=false;
    clearTimeout(timer); clearTimeout(retry);
    stream?.abort();
    stream=null; missed=0; displayed=[]; newest=null; changing=busy=ended=false;
    el('nt-dialog').close();
    el('nt-bell').hidden=true;
    el('nt-list').replaceChildren();
    el('nt-status').textContent='';
    el('nt-connection').textContent='';
    badge({unread:0});
    closeRisk();
  }
  function start() {
    reset();
    enabled=true;
    el('nt-bell').hidden=false;
    el('nt-bell').onclick=()=>{
      el('nt-dialog').showModal();
      filter(false);
    };
    el('nt-close').onclick=()=>el('nt-dialog').close();
    el('nt-all').onclick=()=>filter(false);
    el('nt-unread').onclick=()=>filter(true);
    el('nt-mark').onclick=()=>mark();
    el('nt-sync').onclick=()=>refresh();
    el('nt-more').onclick=()=>refresh(true);
    el('risk-open').onclick=()=>{
      if(!el('risk-panel').hidden) return closeRisk();
      el('risk-panel').hidden=false;
      el('risk-open').setAttribute('aria-expanded','true');
      el('risk-title').focus();
      loadRisk();
    };
    el('risk-refresh').onclick=()=>loadRisk();
    for(const [state,name] of Object.entries(states)) el('risk-'+name).onclick=()=>{shown=state;limit=10;riskList();};
    el('risk-more').onclick=()=>{limit+=10;riskList();};
    refresh();
    connect(session);
  }
  document.addEventListener('visibilitychange',()=>{if(enabled) { connect(session); if(!document.hidden) queue(); }});
  return {start,reset,closeRisk};
}
