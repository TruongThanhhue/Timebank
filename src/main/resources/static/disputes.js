'use strict';

// Dùng api của phiên F01. Mọi nội dung do người dùng nhập đi qua textContent.
function createDisputeWorkspace(api, member, isAdmin) {
  const root = document.getElementById('view-disputes');
  const states = {SUBMITTED:'Đã gửi', UNDER_REVIEW:'Đang xem xét', NEED_MORE_INFO:'Cần bổ sung',
    RESOLVED:'Đã xử lý', REJECTED:'Đã từ chối', WITHDRAWN:'Đã rút'};
  const reasons = {NO_SHOW:'Vắng mặt theo lịch hẹn', HARASSMENT:'Quấy rối, xúc phạm', FRAUD:'Gian lận',
    PAYMENT_DISPUTE:'Vấn đề thanh toán', MISREPRESENTATION:'Thông tin sai lệch', OTHER:'Vi phạm khác'};
  const kinds = {REPORT:'Tố cáo', DISPUTE:'Tranh chấp ký quỹ'};
  const types = {jobId:'Tin việc làm', bookingId:'Lịch hẹn', contractId:'Hợp đồng', targetId:'Thành viên'};
  const date = stamp => new Date(stamp).toLocaleString('vi-VN',{dateStyle:'short',timeStyle:'short'});
  const urls = new Set();
  let version=0, admin=false, kind='', status='', page=0, body, message;
  function node(tag,text,style) {
    const n=document.createElement(tag);
    if (text!=null) n.textContent=text;
    if (style) n.className='ds-'+style;
    return n;
  }
  function row(...items) {
    const n=node('div',null,'row');
    n.append(...items);
    return n;
  }
  function button(text,fn,style) {
    const n=node('button',text,style);
    n.type='button';
    n.onclick=fn;
    return n;
  }
  function select(label, values, value) {
    const n=node('select');
    n.setAttribute('aria-label',label);
    Object.entries(values).forEach(([key,text])=>n.add(new Option(text,key)));
    n.value=value;
    n.required=true;
    return n;
  }
  function field(label,input) {
    const n=node('label',label);
    n.append(input);
    return n;
  }
  function reset() {
    ++version;
    urls.forEach(url=>URL.revokeObjectURL(url));
    urls.clear();
    root.replaceChildren();
    message=body=null;
  }
  function error(e) {
    message.className='ds-error';
    message.textContent=({413:'Ảnh quá lớn. Chọn ảnh nhỏ hơn 5 MB và tối đa 8 triệu điểm ảnh.',
      415:'Hãy chọn ảnh PNG hoặc JPEG hợp lệ.'})[e.status] || e.message;
    message.scrollIntoView({block:'nearest'});
  }
  function screen() {
    reset();
    const title=node('div');
    title.append(node('h1','Đánh giá & Tố cáo'),node('p','Theo dõi phản ánh và kết quả xử lý của từng đơn.'));
    const head=row(title,button('+  Gửi tố cáo',()=>compose(),'primary'));
    head.classList.add('ds-spread');
    const tabs=row(button('Đơn của tôi',()=>load(),admin?'':'active'));
    if (isAdmin()) tabs.append(button('Quản lý đơn',()=>load({kind:'REPORT'}),admin?'active':''));
    tabs.append(button('Đánh giá đối tác',()=>compose({rating:true})));
    tabs.classList.add('ds-tabs');
    message=node('p',null,'success');
    message.setAttribute('role','status');
    body=node('div',null,'body');
    root.append(head,tabs,message,body);
    return version;
  }
  function pager(host,p,hasNext,go) {
    if (!p && !hasNext) return;
    const back=button('Trước',()=>go(p-1)), next=button('Sau',()=>go(p+1));
    back.disabled=!p;
    next.disabled=!hasNext;
    host.append(row(back,node('span','Trang '+(p+1)),next));
  }
  function badge(value) {
    const n=node('span',states[value],'badge');
    n.dataset.state=value;
    return n;
  }
  function heading(r) {
    return row(badge(r.status),node('small',kinds[r.kind]+' · #'+r.id.slice(0,8)));
  }
  function load(options={}) {
    admin=!!options.kind && isAdmin();
    kind=admin?options.kind:'';
    status='';
    page=0;
    if (options.job || options.target) compose(options);
    else list(0);
  }
  async function list(p) {
    page=p;
    const v=screen();
    const filter=select('Lọc trạng thái',{'':'Mọi trạng thái',...states},status);
    filter.onchange=()=>{ status=filter.value; list(0); };
    const controls=row(filter,button('Làm mới',()=>list(page)));
    if (admin) {
      const type=select('Loại hồ sơ',{'':'Tất cả hồ sơ',...kinds},kind);
      type.onchange=()=>{ kind=type.value; list(0); };
      controls.prepend(type);
    }
    body.append(controls);
    const grid=node('div',null,'grid');
    body.append(grid);
    message.textContent='Đang tải hồ sơ…';
    try {
      const rows=await api((admin?'admin':'me')+'/disputes?'+new URLSearchParams({status,page,kind}));
      if (version!==v) return;
      if (!rows.length && p>0) return list(p-1);
      message.textContent='';
      if (!rows.length) {
        const empty=node('div',null,'empty');
        empty.append(node('h2',status || admin?'Chưa có đơn phù hợp':'Bạn chưa gửi đơn nào'),
          node('p',admin?'Hãy kiểm tra lại bộ lọc hoặc làm mới danh sách.':
            'Bạn có thể báo vi phạm từ tin việc làm, hồ sơ thành viên hoặc chọn Gửi tố cáo.'));
        body.append(empty);
      }
      for (const r of rows.slice(0,20)) {
        const card=node('article');
        card.append(heading(r),node('h2',r.title),node('p',reasons[r.category]),
          node('small','Cập nhật '+date(r.updated_at)),button('Xem hồ sơ',()=>detail(r.id)));
        grid.append(card);
      }
      pager(body,p,rows.length>20,list);
    } catch(e) { if (version===v) error(e); }
  }
  function note(form,label,withImage) {
    const text=node('textarea');
    text.name='note';
    text.required=true;
    text.minLength=10;
    text.maxLength=1000;
    text.rows=4;
    text.placeholder='Viết từ 10 đến 1.000 ký tự. Không gửi mật khẩu, mã OTP hoặc thông tin ngân hàng.';
    form.append(field(label,text));
    if (withImage) {
      const file=node('input');
      file.type='file';
      file.name='image';
      file.accept='image/png,image/jpeg';
      form.append(field('Ảnh minh chứng (không bắt buộc)',file),
        node('small','PNG hoặc JPEG, tối đa 5 MB và 8 triệu điểm ảnh. Hãy che thông tin riêng tư trước khi gửi.'));
    }
  }
  function send(form,caption,task) {
    const submit=node('button',caption,'primary');
    submit.type='submit';
    form.append(submit);
    const v=version;
    form.onsubmit=async e=>{
      e.preventDefault();
      if (submit.disabled || version!==v) return;
      submit.disabled=true;
      message.textContent='';
      try { await task(form.elements,v); }
      catch(err) { if (version===v) error(err); }
      finally { submit.disabled=false; }
    };
  }
  function payload(obj,input) {
    const file=input?.files[0];
    if (!file) return obj;
    if (file.size>5242880) throw new Error('Ảnh vượt quá 5 MB.');
    const data=new FormData();
    data.append('entry',new Blob([JSON.stringify(obj)],{type:'application/json'}));
    data.append('image',file);
    return data;
  }
  function compose({target,job,rating}={}) {
    admin=false;
    const v=screen();
    const form=node('form'), sidebar=node('aside');
    const layout=node('div',null,'layout');
    body.append(button('←  Đơn của tôi',()=>load()),layout);
    layout.append(form,sidebar);
    form.append(node('h2',rating?'Đánh giá đối tác':'Gửi tố cáo'));
    const type=select('Đối tượng',types,target?'targetId':rating?'contractId':'jobId');
    const choices=node('div',null,'choices');
    let selected, request=0;
    const preset=target||job;
    if (preset) {
      selected=node('input');
      selected.type='hidden';
      selected.value=preset.id;
      choices.append(node('strong',target?target.name:job.terms.title+' · '+job.ownerName),selected);
    } else {
      if (!rating) form.append(field('Đối tượng',type));
      type.onchange=populate;
      populate();
    }
    function populate() {
      ++request;
      choices.replaceChildren();
      if (type.value==='targetId') {
        selected=node('input');
        selected.placeholder='Dán mã hoặc liên kết hồ sơ TimeBank';
        selected.required=true;
        choices.append(field('Mã thành viên hoặc liên kết hồ sơ',selected));
        return;
      }
      const q=node('input'), found=node('div');
      q.placeholder='Tên, tiêu đề hoặc mã';
      q.maxLength=160;
      const submit=button('Tìm',()=>search(0));
      q.onkeydown=e=>{ if (e.key==='Enter') { e.preventDefault(); search(0); } };
      choices.append(row(q,submit),found);
      async function search(p) {
        const seq=++request;
        selected=null;
        found.textContent='Đang tìm…';
        try {
          const results=await api('disputes/subjects?'+new URLSearchParams({type:type.value,q:q.value,page:p}));
          if (version!==v || seq!==request) return;
          found.replaceChildren();
          selected=select('Chọn đối tượng',{'':results.length?'Chọn một mục':'Không tìm thấy mục phù hợp'},'');
          for (const r of results.slice(0,20))
            selected.add(new Option(r.title+' · '+r.name+' · '+date(r.stamp)+' · '+r.id.slice(0,8),r.id));
          found.append(selected);
          pager(found,p,results.length>20,search);
        } catch(err) { if (version===v && seq===request) { found.replaceChildren(); error(err); } }
      }
      search(0);
    }
    form.append(choices);
    if (rating) {
      const stars=select('Số sao',{'':'Chọn số sao',1:'1 sao',2:'2 sao',3:'3 sao',4:'4 sao',5:'5 sao'},'');
      form.append(field('Mức độ hài lòng',stars));
      sidebar.append(node('h3','Đánh giá hợp đồng'),node('p','Mỗi bên được đánh giá một lần sau khi hợp đồng đã giải ngân hoặc phân xử.'));
      send(form,'Gửi đánh giá',async (_,seq)=>{
        if (!selected?.value) throw new Error('Chọn hợp đồng.');
        await api('contracts/'+selected.value+'/rating','POST',{stars:Number(stars.value)});
        if (version===seq) { form.replaceChildren(node('h2','Đã gửi đánh giá.')); }
      });
      return;
    }
    const category=select('Loại vi phạm',{'':'Chọn loại vi phạm',...reasons},'');
    form.append(field('Loại vi phạm',category));
    note(form,'Nội dung sự việc',true);
    sidebar.append(node('h3','Ai xem được đơn?'),
      node('p','Bạn và quản trị viên không liên quan đến vụ việc có thể xem hồ sơ. Người bị tố cáo không được xem nội dung.'),
      node('h3','Nếu cần giữ tiền ký quỹ'),
      node('p','Tố cáo không đóng băng tiền. Vào Kí quỹ & Ví, chọn hợp đồng và mở tranh chấp khi đủ điều kiện.'),
      button('Đến Kí quỹ & Ví',()=>navigate('wallet')),node('small','Tối đa 5 tố cáo trong 24 giờ, kể cả đơn đã rút.'));
    send(form,'Gửi tố cáo',async (fields,seq)=>{
      if (!selected?.value) throw new Error('Chọn đối tượng cần tố cáo.');
      const id=selected.value.trim().split('#member=').pop();
      if (!/^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(id)) throw new Error('Kiểm tra lại mã thành viên.');
      const entry={[type.value]:id,category:category.value,reason:fields.note.value};
      const result=await api('disputes','POST',payload(entry,fields.image));
      if (version===seq) await detail(result.id,'Đã gửi tố cáo.');
    });
  }
  async function detail(id,notice='') {
    const v=screen();
    body.append(button('←  Danh sách đơn',()=>list(page)),button('Tải lại',()=>detail(id)));
    message.textContent='Đang tải hồ sơ…';
    try {
      const {report:r,events}=await api('disputes/'+id);
      if (v!==version) return;
      message.textContent=notice;
      const layout=node('div',null,'layout'), history=node('article'), side=node('aside');
      body.append(layout);
      layout.append(history,side);
      history.append(heading(r),node('h2',r.title),node('p',reasons[r.category]+' · '+(r.target_name||'Thành viên')),
        node('small',r.contract_id?'Hợp đồng '+r.contract_id:r.booking_id?'Lịch hẹn '+r.booking_id:
          r.job_id?'Tin việc làm '+r.job_id:'Thành viên '+r.target_id),node('h3','Lịch sử xử lý'));
      for (const event of events) {
        const item=node('div',null,'event');
        const who=event.by_owner?(admin?event.actor_name||'Người gửi':'Bạn'):'Quản trị viên';
        item.append(node('small',date(event.created_at)+' · '+who),
          node('strong',states[event.status]),node('p',event.note));
        if (event.image) {
          const view=button('Xem ảnh minh chứng',async ()=>{
            view.disabled=true;
            try {
              const blob=await api('disputes/'+id+'/images/'+event.revision,'GET',null,true);
              if (version!==v) return;
              const img=node('img');
              img.alt='Minh chứng đính kèm';
              img.src=URL.createObjectURL(blob);
              urls.add(img.src);
              view.replaceWith(img);
            } catch(e) { if (version===v) { view.disabled=false; error(e); } }
          });
          item.append(view);
        }
        history.append(item);
      }
      side.append(node('h3',admin?'Xử lý hồ sơ':'Bước tiếp theo'));
      const money=r.kind==='DISPUTE';
      if (money) side.append(node('p','Giá trị hợp đồng · '+r.amount+' TimeCoin'));
      if (r.award!=null) side.append(node('p','Phần phân xử cho người làm trước phí · '+r.award+' TimeCoin'));
      const change=async (action,note,award,image)=>{
        const path=(admin?'admin/':'')+'disputes/'+id+'/'+action;
        await api(path,'POST',payload({revision:r.revision,note,award},image));
        if (v===version) await detail(id,'Đã cập nhật hồ sơ.');
      };
      function quick(label,action,warning) {
        const actionBtn=button(label,async ()=>{
          if (warning && !window.confirm(warning)) return;
          actionBtn.disabled=true;
          try { await change(action); }
          catch(e) { if (v===version) { error(e); actionBtn.disabled=false; } }
        },warning?'danger':'primary');
        side.append(actionBtn);
      }
      if (admin && r.status==='SUBMITTED') quick('Tiếp nhận đơn','CLAIM');
      else if (admin && r.status==='UNDER_REVIEW' && r.reviewer_id===member()) {
        const form=node('form'), options={REQUEST_INFO:'Yêu cầu bổ sung',RESOLVE:money?'Phân xử ký quỹ':'Xác nhận vi phạm'};
        if (!money) options.REJECT='Từ chối tố cáo';
        const action=select('Hướng xử lý',options,'REQUEST_INFO');
        form.append(field('Hướng xử lý',action));
        const award=node('input');
        award.type='number';
        award.min=0;
        award.max=r.amount;
        const line=field('Phần cho người làm trước phí (0 – '+r.amount+' TimeCoin)',award);
        if (money) form.append(line);
        action.onchange=()=>{
          line.hidden=!(money && action.value==='RESOLVE');
          award.required=!line.hidden;
        };
        action.onchange();
        note(form,'Lý do gửi cho người nộp đơn',false);
        send(form,'Xác nhận xử lý',async fields=>{
          const amount=line.hidden?undefined:Number(award.value);
          if (action.value!=='REQUEST_INFO' && !window.confirm(amount==null?'Chốt kết quả xử lý đơn này?':
              'Phân xử '+amount+' TimeCoin cho người làm trước phí và hoàn '+(r.amount-amount)+' cho người thuê?')) return;
          await change(action.value,fields.note.value,amount);
        });
        side.append(form);
      } else if (!admin && r.status==='NEED_MORE_INFO') {
        const form=node('form');
        note(form,'Thông tin bổ sung',events.filter(e=>e.image).length<3);
        send(form,'Gửi bổ sung',fields=>change('supplement',fields.note.value,undefined,fields.image));
        side.append(form);
      } else if (!admin && r.status==='SUBMITTED' && !money) {
        side.append(node('p','Bạn có thể rút đơn trước khi quản trị viên tiếp nhận. Lượt gửi vẫn được tính.'));
        quick('Rút đơn','withdraw','Bạn muốn rút đơn tố cáo này?');
      } else side.append(node('p',r.status==='NEED_MORE_INFO'?'Đang chờ người gửi bổ sung thông tin.':
        ['SUBMITTED','UNDER_REVIEW'].includes(r.status)?'Đang chờ quản trị viên xử lý.':'Hồ sơ đã kết thúc.'));
    } catch(e) { if (v===version) error(e); }
  }
  return {load, reset};
}
