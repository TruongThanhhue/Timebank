'use strict';

function createSchedulingWorkspace(api, currentMember, showProfile) {
  const el = name => document.getElementById('sc-' + name);
  const labels = {PENDING:'Chờ xác nhận',CONFIRMED:'Đã xác nhận',REJECTED:'Đã từ chối',
    CANCELLED:'Đã hủy',EXPIRED:'Hết hạn',RESCHEDULE_PENDING:'Chờ đổi giờ',COMPLETED:'Đã hoàn thành'};
  const dateFmt = new Intl.DateTimeFormat('vi-VN',{day:'2-digit',month:'2-digit',year:'numeric'});
  const timeFmt = new Intl.DateTimeFormat('vi-VN',{hour:'2-digit',minute:'2-digit',hourCycle:'h23'});
  let session = 0, profileRequest = 0, search = 0, working = false;
  let editing = null, day = '', bookings = [], availability = [], work = [], provider = null;

  const local = d => new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,16);
  const dateOf = d => local(d).slice(0,10);
  const asDate = key => new Date(key+'T00:00:00');
  function shift(d,n) {
    const result = new Date(d);
    result.setDate(result.getDate()+n);
    return result;
  }
  function iso(id) {
    const date = new Date(el(id).value);
    if (!Number.isFinite(date.getTime()) || local(date)!==el(id).value) throw Error('Chọn ngày giờ hợp lệ.');
    return date.toISOString();
  }
  // Kết thúc và số phút luôn đi cùng nhau: đổi giờ bắt đầu thì giữ số phút, đổi giờ kết thúc thì tính lại số phút.
  const minutes = () => (new Date(el('free-to').value)-new Date(el('free-from').value))/60000;
  function checkFree() {
    const n=minutes(), check=el('free-check');
    check.classList.toggle('sc-error',n<=0);
    check.textContent=Number.isNaN(n)?'':n<=0?'Giờ kết thúc phải sau giờ bắt đầu.':
      when({startsAt:el('free-from').value,endsAt:el('free-to').value})+' ('+n+' phút)';
    el('free-add').disabled=!(n>0);
  }
  function setEnd() {
    const start=new Date(el('free-from').value), n=Number(el('free-minutes').value);
    if (start.getTime() && n>0) el('free-to').value=local(new Date(start.getTime()+n*60000));
    checkFree();
  }
  function setMinutes() {
    const n=minutes();
    if (n>0) el('free-minutes').value=n;
    checkFree();
  }
  function when(b) {
    const start = new Date(b.startsAt), end = new Date(b.endsAt);
    return dateFmt.format(start)+' · '+timeFmt.format(start)+' – '+
      (dateOf(start)===dateOf(end)?'':dateFmt.format(end)+' · ')+timeFmt.format(end);
  }
  function message(text='',error=false) {
    el('message').textContent=text;
    el('message').classList.toggle('sc-error',error);
    if (text && el('message').getBoundingClientRect().top < 65) showToast(text,error?'error':'success');
  }
  function clearResults() {
    search++;
    el('suggestions').replaceChildren();
  }
  function defaultTimes() {
    const start=new Date(Math.ceil((Date.now()+60000)/900000)*900000);
    el('find-from').value=local(start);
    el('find-to').value=local(shift(start,7));
    el('preferred').value='';
    return start;
  }
  function selectWeek(date) {
    day='';
    el('calendar-date').value=dateOf(date);
    el('filter').value='';
  }
  function row(title,detail,status,actions=[],state='') {
    const outer=document.createElement('div');
    outer.className='sc-row';
    outer.dataset.state=state;
    const info=document.createElement('div'), strong=document.createElement('strong');
    const p=document.createElement('p'), tag=document.createElement('span');
    strong.textContent=title;
    p.textContent=detail;
    tag.className='sc-status';
    tag.textContent=status;
    info.append(strong,p,tag);
    const buttons=document.createElement('div');
    buttons.className='sc-actions';
    for (const [name,fn,kind] of actions) {
      const button=document.createElement('button');
      button.type='button';
      button.className=kind||'sc-secondary';
      button.textContent=name;
      button.addEventListener('click',()=>run(fn));
      buttons.append(button);
    }
    outer.append(info,buttons);
    return outer;
  }
  function renderList(id,items,fallback,render) {
    el(id).replaceChildren(...items.map(render));
    if (!items.length) {
      const p=document.createElement('p');
      p.className='sc-empty';
      p.textContent=fallback;
      el(id).append(p);
    }
  }
  function overlapsDay(item,date) {
    return new Date(item.startsAt)<shift(date,1) && new Date(item.endsAt)>date;
  }
  function partner(b) {return b.requester===currentMember()?b.recipient:b.requester;}
  // Lịch nhập thủ công vào ứng dụng lịch trên thiết bị. Không xuất ghi chú riêng tư.
  function downloadCalendar(b) {
    const stamp=d=>new Date(d).toISOString().replace(/[-:]/g,'').split('.')[0]+'Z';
    const clean=b.title.replace(/\\/g,'\\\\').replace(/[\r\n]+/g,' ').replace(/([,;])/g,'\\$1');
    const summary=['SUMMARY:'];
    const encoder=new TextEncoder();
    for (const ch of clean) {
      if (encoder.encode(summary.at(-1)+ch).length>75) summary.push(' ');
      summary[summary.length-1]+=ch;
    }
    const content=[
      'BEGIN:VCALENDAR','VERSION:2.0','PRODID:-//TimeBank//F04//VI','BEGIN:VEVENT',
      'UID:'+b.id+'@timebank.local','SEQUENCE:'+b.version,'DTSTAMP:'+stamp(Date.now()),
      'DTSTART:'+stamp(b.startsAt),'DTEND:'+stamp(b.endsAt),...summary,
      'BEGIN:VALARM','ACTION:DISPLAY','DESCRIPTION:TimeBank','TRIGGER:-PT15M','END:VALARM',
      'END:VEVENT','END:VCALENDAR',''
    ].join('\r\n');
    const link=document.createElement('a');
    link.download='TimeBank-'+b.id+'.ics';
    link.href=URL.createObjectURL(new Blob([content],{type:'text/calendar;charset=utf-8'}));
    link.click();
    setTimeout(()=>URL.revokeObjectURL(link.href),30000);
    message('Nhập tệp vào ứng dụng lịch để nhận nhắc trước 15 phút. Nếu đổi giờ, hãy cập nhật lịch trên thiết bị.');
  }
  function bookingRow(b) {
    const incoming=b.recipient===currentMember();
    const future=new Date(b.startsAt)>new Date();
    const done=incoming?b.recipientDone:b.requesterDone;
    const actions=[];
    const act=(label,decision,kind)=>[label,async()=>{
      if (decision==='CANCEL' && !confirm('Hủy lịch hẹn này?')) return;
      const saved=await api('scheduling/bookings/'+b.id,'PATCH',{decision,version:b.version});
      if (editing?.id===b.id) resetForm();
      if (decision==='ACCEPT_CHANGE') selectWeek(new Date(saved.startsAt));
      await reload();
      message('Đã cập nhật lịch hẹn.');
    },kind];
    if (future && b.status==='PENDING' && incoming)
      actions.push(act('Xác nhận','ACCEPT','sc-primary'),act('Từ chối','REJECT','sc-danger'));
    if (future && b.status==='CONFIRMED') actions.push(['Đổi giờ',()=>edit(b)]);
    if (future && (b.status==='CONFIRMED' || b.change)) actions.push(['Tải lịch .ics',()=>downloadCalendar(b)]);
    if (future && b.change && b.change.author!==currentMember())
      actions.push(act('Nhận giờ mới','ACCEPT_CHANGE','sc-primary'),act('Giữ giờ cũ','REJECT_CHANGE'));
    if (future && b.change?.author===currentMember()) actions.push(act('Rút đề nghị đổi giờ','REJECT_CHANGE'));
    if (future && ((b.status==='PENDING' && !incoming) || b.status==='CONFIRMED' || b.change))
      actions.push(act('Hủy lịch','CANCEL','sc-danger'));
    if (b.status==='CONFIRMED' && new Date(b.endsAt)<=new Date() && !done)
      actions.push(act('Xác nhận hoàn thành','COMPLETE','sc-primary'));
    actions.push(['Xem đối tác',()=>showProfile(partner(b))]);
    const detail=[when(b),(incoming?'Lời mời đến':'Bạn đã gửi')+' · '+b.skillCode+' · '+
      (b.mode==='ONLINE'?'Trực tuyến':'Trực tiếp')+' · '+partner(b).slice(0,8)];
    if (b.note) detail.push(b.note);
    if (b.change) detail.push((b.change.author===currentMember()?'Bạn đề nghị':'Đối tác đề nghị')+' → '+when(b.change));
    if (b.status==='CONFIRMED' && (b.requesterDone||b.recipientDone))
      detail.push(done?'Đợi đối tác xác nhận hoàn thành.':'Đối tác đã xác nhận hoàn thành.');
    return row(b.title,detail.join('\n'),labels[b.status],actions,b.status);
  }
  function renderCalendar() {
    const first=asDate(el('calendar-date').value);
    el('days').replaceChildren();
    for (let i=0;i<7;i++) {
      const d=shift(first,i), key=dateOf(d);
      const button=document.createElement('button'), date=document.createElement('b'), dot=document.createElement('i');
      button.type='button';
      button.setAttribute('aria-pressed',String(day===key));
      button.setAttribute('aria-label',dateFmt.format(d));
      date.textContent=d.getDate();
      if (work.some(w=>overlapsDay(w,d)) ||
          bookings.some(b=>overlapsDay(b,d) && ['CONFIRMED','PENDING','RESCHEDULE_PENDING'].includes(b.status)))
        dot.className='sc-dot';
      button.append(['CN','T2','T3','T4','T5','T6','T7'][d.getDay()],date,dot);
      button.onclick=()=>{
        day=day===key?'':key;
        if (day) {
          const old=el('free-from').value, end=el('free-to').value;
          el('free-from').value=key+(old.slice(10)||'T09:00');
          const nextDay=old.slice(0,10)<end.slice(0,10);
          el('free-to').value=(nextDay?dateOf(shift(d,1)):key)+(end.slice(10)||'T10:00');
          setMinutes();
        }
        renderCalendar();
      };
      el('days').append(button);
    }
    const visible=item=>!day || overlapsDay(item,asDate(day));
    const filter=el('filter').value;
    const list=bookings.filter(b=>visible(b) && (!filter || b.status===filter));
    el('period').textContent=(day?dateFmt.format(asDate(day)):'Cả tuần')+' · '+list.length+' lịch hẹn';
    renderList('bookings',list,'Chưa có lịch hẹn phù hợp trong khoảng này.',bookingRow);
    const rows=[...work.map(w=>({...w,auto:true})),...availability].filter(visible)
      .sort((a,b)=>new Date(a.startsAt)-new Date(b.startsAt));
    renderList('availability-list',rows,'Chưa có khung giờ nào trong khoảng này.',a=>a.auto?
      row('Bận (tự động)',when(a),'Từ việc “'+a.title+'” · '+(a.held?'đã ký quỹ':'đã chốt giờ')):
      row(a.busy?'Bận':'Rảnh',when(a),'',[
        ['Xóa', async()=>{
          if (!confirm('Xóa khung giờ này? Lịch đã xác nhận vẫn được giữ.')) return;
          await api('scheduling/availability/'+a.id,'DELETE');
          await reload();
          message('Đã xóa khung giờ.');
        },'sc-danger']
      ]));
  }
  async function reload() {
    clearResults();
    const first=asDate(el('calendar-date').value);
    if (!Number.isFinite(first.getTime())) throw Error('Chọn ngày bắt đầu tuần.');
    const query=new URLSearchParams({from:first.toISOString(),to:shift(first,7).toISOString()});
    const ticket=session;
    const data=await Promise.all([api('scheduling/availability?'+query),api('scheduling/bookings?'+query),api('scheduling/work')]);
    if (ticket!==session) return;
    [availability,bookings,work]=data;
    work=work.filter(w=>new Date(w.startsAt)<shift(first,7) && new Date(w.endsAt)>first);
    renderCalendar();
  }
  async function run(task) {
    if (working || !currentMember()) return;
    const ticket=session;
    working=true;
    message();
    const controls=[...document.querySelectorAll('#view-scheduling button:enabled,#sc-calendar-date')];
    controls.forEach(b=>b.disabled=true);
    try {await task();}
    catch (e) {if (ticket===session) message(e.message||'Không thể xử lý yêu cầu.',true);}
    finally {
      if (ticket===session) {
        working=false;
        controls.forEach(b=>b.disabled=false);
        checkFree();
      }
    }
  }
  function resetForm() {
    editing=provider=null;
    profileRequest++;
    clearResults();
    el('suggest').reset();
    el('back').hidden=true;
    el('heading').textContent='Tìm giờ chung';
    el('explain').textContent='Cả hai cùng thêm giờ rảnh, rồi chọn kỹ năng và thời lượng buổi hẹn.';
    for (const id of ['peer','title','mode','skill','note']) el(id).disabled=false;
    el('skill').replaceChildren(new Option('Nhập mã trước',''));
    el('profile').textContent='';
    defaultTimes();
  }
  function edit(b) {
    resetForm();
    editing=b;
    el('back').hidden=false;
    el('heading').textContent='Đề nghị đổi giờ';
    el('explain').textContent='Giữ lịch '+when(b)+' đến khi đối tác đồng ý giờ mới.';
    el('peer').value=partner(b);
    el('title').value=b.title;
    el('skill').replaceChildren(new Option(b.skillCode,b.skillCode));
    el('mode').value=b.mode;
    el('note').value=b.note||'';
    el('duration').value=(new Date(b.endsAt)-new Date(b.startsAt))/60000;
    const start=new Date(b.startsAt);
    el('find-from').value=local(new Date(Math.max(Date.now(), shift(start,-1).getTime())));
    el('find-to').value=local(new Date(Math.min(Date.now()+365*86400000,shift(start,6).getTime())));
    el('preferred').value=local(start);
    for (const id of ['peer','title','mode','skill','note']) el(id).disabled=true;
    el('planner').scrollIntoView({block:'start'});
  }
  async function loadPeer() {
    const ticket=++profileRequest;
    clearResults();
    provider=null;
    el('skill').replaceChildren(new Option('Nhập mã trước',''));
    el('profile').textContent='';
    const raw=el('peer').value.trim().split('#member=').pop().toLowerCase();
    if (!raw) return;
    el('profile').classList.remove('sc-error');
    try {
      if (!/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/.test(raw))
        throw Error('Dán đủ mã thành viên hoặc liên kết hồ sơ.');
      if (raw===currentMember()) throw Error('Hãy chọn một người khác.');
      el('profile').textContent='Đang tìm hồ sơ…';
      const person=await api('profiles/'+raw);
      if (ticket!==profileRequest) return;
      if (!person.skills.length) throw Error(person.displayName+' chưa thêm kỹ năng vào hồ sơ.');
      provider=person.memberId;
      el('profile').textContent=person.displayName+' · '+person.skills.length+' kỹ năng';
      el('skill').replaceChildren(...person.skills.map(s=>new Option(s.name,s.skillCode)));
      if (person.preferredMode==='ONLINE' || person.preferredMode==='OFFLINE') el('mode').value=person.preferredMode;
    } catch (e) {
      if (ticket===profileRequest) {
        el('profile').textContent=e.message;
        el('profile').classList.add('sc-error');
      }
    }
  }
  el('availability').onsubmit=e=>{
    e.preventDefault();
    run(async()=>{
      const startsAt=iso('free-from'), endsAt=iso('free-to');
      await api('scheduling/availability','POST',{startsAt,endsAt,busy:el('free-busy').value==='true'});
      selectWeek(new Date(startsAt));
      await reload();
      message('Đã thêm khung giờ.');
    });
  };
  el('suggest').onsubmit=e=>{
    e.preventDefault();
    run(async()=>{
      clearResults();
      const request=search, prior=editing;
      const peerId=prior?partner(prior):provider;
      if (!peerId) throw Error('Chọn đối tác có kỹ năng trên hồ sơ.');
      const fields={peerId,title:el('title').value.trim(),skillCode:el('skill').value,mode:el('mode').value,note:el('note').value.trim()};
      if (!fields.title) throw Error('Nhập nội dung buổi hẹn.');
      const params=new URLSearchParams({peerId,from:iso('find-from'),to:iso('find-to'),durationMinutes:el('duration').value,limit:'10'});
      if (el('preferred').value) params.set('preferredAt',iso('preferred'));
      if (prior) params.set('replaceId',prior.id);
      const slots=await api('scheduling/suggestions?'+params);
      if (request!==search) return;
      renderList('suggestions',slots,'Chưa có giờ chung. Kiểm tra lịch rảnh của hai người hoặc rút ngắn buổi hẹn.',(b,i)=>
        row(when(b),i===0?(params.has('preferredAt')?'Gần giờ ưu tiên nhất':'Sớm nhất'):'','',[
          [prior?'Đề nghị giờ này':'Gửi lời mời',async()=>{
            if (request!==search) return;
            const slot={startsAt:b.startsAt,endsAt:b.endsAt};
            if (prior) await api('scheduling/bookings/'+prior.id+'/reschedule','POST',{...slot,version:prior.version});
            else await api('scheduling/bookings','POST',{...fields,...slot});
            selectWeek(new Date(prior?prior.startsAt:b.startsAt));
            resetForm();
            await reload();
            message(prior?'Đã đề nghị đổi giờ. Lịch cũ vẫn được giữ.':'Đã gửi lời mời. Chờ đối tác xác nhận.');
          },'sc-primary']
        ]));
      el('suggestions').scrollIntoView({block:'nearest'});
    });
  };
  el('free-from').addEventListener('change',setEnd);
  el('free-to').addEventListener('change',setMinutes);
  el('free-minutes').oninput=setEnd;
  el('suggest').oninput=clearResults;
  el('peer').oninput=loadPeer;
  el('back').onclick=resetForm;
  el('filter').onchange=()=>{if(el('calendar-date').value)renderCalendar();};
  el('refresh').onclick=()=>run(reload);
  el('calendar-date').onchange=()=>run(async()=>{
    day='';
    try {await reload();}
    catch (e) {
      bookings=[]; availability=[]; work=[];
      for (const id of ['availability-list','days','bookings']) el(id).replaceChildren();
      el('period').textContent='Chưa tải được lịch';
      throw e;
    }
  });
  for (const [id,offset] of [['prev',-7],['next',7]]) el(id).onclick=()=>run(async()=>{
    const before=el('calendar-date').value;
    selectWeek(shift(asDate(before),offset));
    try {await reload();} catch(e) {el('calendar-date').value=before;renderCalendar();throw e;}
  });
  el('copy').onclick=()=>run(async()=>{
    try {await navigator.clipboard.writeText(currentMember());message('Đã sao chép mã thành viên.');}
    catch {el('own-id').parentElement.open=true;el('own-id').scrollIntoView();message('Sao chép mã ở cuối trang.');}
  });
  return {
    load() {
      if (!currentMember()) return;
      el('own-id').textContent=currentMember();
      el('zone').textContent='Giờ trên thiết bị · '+Intl.DateTimeFormat().resolvedOptions().timeZone.replaceAll('_',' ');
      if (!el('calendar-date').value) {
        const start=defaultTimes();
        el('free-from').value=local(start);
        el('free-minutes').value=60;
        setEnd();
        selectWeek(new Date());
      }
      run(reload);
    },
    choosePeer(id) {
      resetForm();
      el('peer').value=id;
      loadPeer();
      el('planner').scrollIntoView({block:'start'});
    },
    reset() {
      session++;
      working=false;
      day='';
      bookings=[];
      availability=[];
      work=[];
      resetForm();
      message();
      el('own-id').textContent='';
      el('own-id').parentElement.open=false;
      el('availability').reset();
      el('calendar-date').value='';
      for (const id of ['availability-list','days','bookings']) el(id).replaceChildren();
      document.querySelectorAll('#view-scheduling button,#sc-calendar-date').forEach(b=>b.disabled=false);
    }
  };
}
