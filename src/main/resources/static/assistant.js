'use strict';

// F10. Dữ liệu theo phiên F01. Không lưu câu hỏi hoặc JWT ở localStorage.
function createAssistantWorkspace(api, openJob, openMember, skills) {
  const el = id => document.getElementById(id);
  const pages = {WALLET:'wallet', CONTRACTS:'wallet', GIFTS:'events', CALENDAR:'scheduling'};
  const samples = ['Ký quỹ là gì?', 'Tìm việc theo lịch rảnh', 'Tìm người dạy Java', 'Ví của tôi', 'Quà nào đổi được?'];
  let turn=0, threadId=null, revision=0, talk=[], waiting=false, modal;

  function node(tag,text,style) {
    const n=document.createElement(tag);
    if(text!=null) n.textContent=text;
    if(style) n.className='as-'+style;
    return n;
  }
  function button(text,action,style) {
    const n=node('button',text,style);
    n.type='button';
    n.onclick=action;
    return n;
  }
  function closeModal() { if(modal) { modal.close(); modal.remove(); modal=null; } }
  function dialog(title) {
    closeModal();
    const d=node('dialog',null,'dialog');
    d.setAttribute('aria-label',title);
    const heading=node('div',null,'row');
    heading.append(node('h2',title),button('Đóng',closeModal));
    const message=node('p',null,'error');
    message.setAttribute('role','alert');
    d.append(heading,message);
    d.oncancel=closeModal;
    document.body.append(d);
    modal=d;
    d.showModal();
    return d;
  }
  async function run(d,task) {
    const now=turn;
    if(d.dataset.loading) return;
    d.dataset.loading='true';
    try { await task(()=>now===turn && modal===d); }
    catch(e) { if(now===turn && modal===d) d.querySelector('.as-error').textContent=error(e); }
    finally { delete d.dataset.loading; }
  }
  function error(e) { return e instanceof TypeError?'Mất kết nối. Hãy thử lại.':e.message; }
  function reset() {
    ++turn;
    closeModal();
    talk=[]; waiting=false; threadId=null; revision=0;
    el('ai-chat-input').value='';
    el('ai-messages').replaceChildren();
  }
  function card({kind,id,title,note}) {
    const info=node('div',null,'card');
    if(kind==='HELP') {
      const details=node('details');
      details.append(node('summary',title),node('p',note));
      info.append(details);
    } else {
      info.append(button(title,()=>{
        if(kind==='JOBS') openJob(id);
        else if(kind==='PERSON') openMember(id);
        else if(pages[kind]) navigate(pages[kind]);
      },'link'),node('p',note));
    }
    return info;
  }
  function clearFilter(label) {
    if (/^(Từ |Tối đa )/.test(label)) return 'Bỏ lọc giá';
    if (/^Rảnh /.test(label)) return 'Bỏ lọc lịch';
    if (/^(Trực tuyến|Tại chỗ)$/.test(label)) return 'Bỏ hình thức';
    if (/^Cấp /.test(label)) return 'Bỏ lọc cấp';
    if (/^Giá /.test(label)) return 'Bỏ sắp xếp';
    if (/^\d/.test(label)) return 'Bỏ lọc giờ';
    return 'Bỏ lọc kỹ năng';
  }
  function bubble({mine,text,cards=[],ai,filters=[],more,status},active=false) {
    const b=node('div',null,mine?'mine':'reply');
    b.append(node('p',text));
    if(filters.length) {
      const line=node('div',null,'tags');
      for(const f of filters) {
        if(active) {
          const chip=button(f+' ×',()=>ask(clearFilter(f)),'chip');
          chip.setAttribute('aria-label',clearFilter(f)+' · '+f);
          line.append(chip);
        } else line.append(node('span',f));
      }
      b.append(line);
    }
    for(const c of cards) b.append(card(c));
    if(cards.length) b.append(node('small',ai?'AI đoán ý câu hỏi, có thể nhầm · Dữ liệu TimeBank':'Nguồn: TimeBank'));
    if(active && more) b.append(button('Xem thêm',()=>ask('Xem thêm'),'more'));
    if(active && (status==='NO_CALENDAR'||status==='NO_MATCH'&&filters.length)) b.append(button('Thử lại',()=>ask('Thử lại'),'more'));
    return b;
  }
  function draw() {
    const box=el('ai-messages');
    const intro=bubble({text:'Bạn muốn tìm việc, tìm người dạy hay hỏi về TimeCoin?'});
    intro.prepend(node('strong','Chào bạn!'));
    intro.append(node('small','Đừng nhập mật khẩu hay thông tin riêng. Câu khó có thể được gửi cho AI bên ngoài sau khi bỏ tên, email và số dài.'));
    box.replaceChildren(...(talk.length?talk.map((message,i)=>bubble(message,!waiting && i===talk.length-1)):[intro]));
    if(waiting) box.append(bubble({text:'Đang tra dữ liệu…'}));
    el('ai-chat-panel').querySelector('[type=submit]').disabled=waiting;
    const last=box.lastElementChild;
    box.scrollTop=last.offsetHeight>box.clientHeight?last.offsetTop-box.offsetTop:box.scrollHeight;
    const quick=el('ai-quick');
    const prompts=talk.length && talk.at(-1).filters?.length?
      ['Chỉ online','Rẻ hơn','Giá thấp','Thử lại',...samples]:samples;
    quick.scrollLeft=0;
    quick.replaceChildren(...prompts.map(s=>button(s,()=>ask(s),'chip')));
  }
  /** Thay khung chat bằng hội thoại h đã lưu trên máy chủ. */
  function show(h) {
    threadId=h.id; revision=h.revision;
    talk=h.turns.flatMap(r=>[{mine:true,text:r.display},{text:r.answer,cards:r.cards,filters:r.filters}]);
  }
  async function ask(text) {
    const input=el('ai-chat-input'), question=(text||input.value).trim(), now=turn;
    if(!question || waiting) return;
    input.value='';
    talk.push({mine:true,text:question});
    waiting=true;
    draw();
    try {
      const r=await api('assistant','POST',{question,threadId,revision});
      if(now!==turn) return;
      threadId=r.threadId; revision=r.revision;
      talk.push({...r,text:r.answer});
      talk=talk.slice(-80);
    } catch(e) {
      // Mất mạng lúc nhận trả lời thì máy chủ đã lưu câu này rồi, đọc lại để câu sau không bị báo lệch phiên bản.
      const saved=threadId && await api('assistant/threads/'+threadId).catch(()=>null);
      if(now!==turn) return;
      const newer=saved && saved.revision>revision;
      if(newer) show(saved);
      if(newer && e instanceof TypeError) return;
      talk.push({text:error(e)});
      if(!input.value) input.value=question;
    } finally {
      if(now===turn) { waiting=false; draw(); }
    }
  }
  function threads() {
    const d=dialog('Hội thoại gần đây');
    d.append(node('p','Giữ tối đa 20 hội thoại trong 7 ngày. Kết quả cũ có thể đã thay đổi. Hãy hỏi lại để cập nhật.'));
    run(d,async live=>{
      const rows=await api('assistant/threads');
      if(!live()) return;
      if(!rows.length) d.append(node('p','Bạn chưa có hội thoại nào.'));
      for(const item of rows) {
        const row=node('div',null,'row');
        const path='assistant/threads/'+item.id;
        row.append(button(item.title,()=>run(d,async current=>{
          const h=await api(path);
          if(!current()) return;
          reset();
          show(h);
          draw();
        }),'link'),button('Xóa',()=>run(d,async current=>{
          if(!confirm('Xóa hội thoại này?')) return;
          await api(path,'DELETE');
          if(!current()) return;
          if(threadId===item.id) {reset();draw();} else row.remove();
        })));
        d.append(row);
      }
    });
  }
  function field(form,label,type,options) {
    const wrap=node('label',label), n=node(options?'select':'input');
    if(options) options.forEach(([key,text])=>n.add(new Option(text,key)));
    else n.type=type;
    n.required=true; wrap.append(n); form.append(wrap);
    return n;
  }
  function save(form,label) {
    const n=node('button',label,'save');
    n.type='submit';
    form.append(n);
  }
  function offers() {
    const d=dialog('Dịch vụ của tôi');
    d.append(node('p','Mỗi kỹ năng có một dịch vụ. Khi công bố, người khác có thể tìm thấy tên, kỹ năng và giá bạn đặt.'));
    run(d,async live=>{
      const rows=await api('assistant/offers');
      if(!live()) return;
      for (const r of rows.filter(o=>o.published)) {
        const line=node('div',null,'row');
        line.append(node('strong',r.title+' · '+r.price+' coin'),button('Ngừng công bố',()=>run(d,async current=>{
          await api('assistant/offers','PUT',{...r,published:false});
          if(current()) offers();
        })));
        d.append(line);
      }
      if(!skills().length) {d.append(node('p','Thêm kỹ năng vào Hồ sơ để đăng dịch vụ.'));return;}
      const form=node('form');
      const skill=field(form,'Kỹ năng',null,skills().map(s=>[s.skillCode,s.name]));
      const title=field(form,'Tên dịch vụ','text');
      title.maxLength=160;
      const mode=field(form,'Hình thức',null,[['ONLINE','Trực tuyến'],['OFFLINE','Tại chỗ']]);
      const price=field(form,'TimeCoin mỗi 60 phút','number');
      price.min=1; price.max=1000000000;
      const teaching=field(form,'Loại dịch vụ',null,[['yes','Nhận dạy'],['no','Hỗ trợ']]);
      skill.onchange=()=>{
        const old=rows.find(o=>o.skill===skill.value);
        title.value=old?.title||''; mode.value=old?.mode||'ONLINE';
        price.value=old?.price||''; teaching.value=old?.teaching===false?'no':'yes';
      };
      skill.onchange();
      save(form,'Công bố dịch vụ');
      form.onsubmit=e=>{
        e.preventDefault();
        run(d,async current=>{
          await api('assistant/offers','PUT',{skill:skill.value,title:title.value,mode:mode.value,price:Number(price.value),
            teaching:teaching.value==='yes',published:true});
          if(current()) offers();
        });
      };
      d.append(form);
    });
  }
  function slot(job) {
    const d=dialog('Ca dự kiến');
    d.append(node('strong',job.terms.title),node('p','Giờ Việt Nam. Trợ lý dùng ca này để tìm việc theo lịch rảnh. Hai bên vẫn chốt giờ trong Tin nhắn.'));
    const form=node('form');
    const from=field(form,'Bắt đầu','datetime-local'),to=field(form,'Kết thúc','datetime-local');
    [from,to].forEach(clock24);
    const path='assistant/jobs/'+job.id+'/slot';
    const local=time=>new Date(Date.parse(time)+7*3600000).toISOString().slice(0,16); // giờ Việt Nam cho ô datetime-local
    run(d,async live=>{
      const old=await api(path);
      if(live() && old.start && !from.value && !to.value) { from.value=local(old.start); to.value=local(old.end); }
    });
    save(form,'Lưu ca dự kiến');
    function change(method,data) {
      run(d,async live=>{
        await api(path,method,data);
        if(live()) { closeModal(); showToast(method==='DELETE'?'Đã bỏ ca dự kiến.':'Đã lưu ca dự kiến.','success'); }
      });
    }
    form.onsubmit=e=>{
      e.preventDefault();
      change('PUT',{start:from.value+':00+07:00',end:to.value+':00+07:00'});
    };
    d.append(form,button('Bỏ ca dự kiến',()=>change('DELETE')));
  }
  function start() {
    reset();
    el('ai-chat-panel').classList.add('as-panel');
    el('ai-title').textContent='Trợ lý TimeBank';
    el('ai-status').textContent='Tra cứu theo tài khoản';
    el('ai-label').textContent='Trợ lý';
    el('ai-chat-input').placeholder='Hỏi về việc làm, lịch, ví…';
    const tools=el('ai-tools');
    tools.hidden=false;
    tools.replaceChildren(button('+ Mới',()=>{reset();draw();}),button('Lịch sử',threads),button('Dịch vụ của tôi',offers));
    draw();
  }
  function toggle() {
    if(!el('ai-chat-panel').classList.toggle('hidden')) { draw(); el('ai-chat-input').focus(); }
  }
  return {start,reset,toggle,ask,slot};
}
