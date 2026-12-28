'use strict';

// Dùng api của phiên F01. Mọi nội dung do người dùng nhập đi qua textContent.
function createDisputeWorkspace(api, member, isAdmin, ratings) {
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
    if (e instanceof TypeError) e=new Error('Mất kết nối. Hãy kiểm tra mạng rồi bấm lại.');
    message.className='ds-error';
    message.textContent=({413:'Ảnh quá lớn. Chọn ảnh nhỏ hơn 5 MB và tối đa 8 triệu điểm ảnh.',
      415:'Hãy chọn ảnh PNG hoặc JPEG hợp lệ.'})[e.status] || e.message;
    message.scrollIntoView({block:'nearest'});
  }
  function screen(rating) {
    reset();
    const title=node('div');
    title.append(node('h1','Đánh giá & Tố cáo'),node('p','Đánh giá đối tác sau khi xong việc, theo dõi phản ánh và kết quả xử lý của từng đơn.'));
    const head=row(title,button('+  Gửi tố cáo',()=>compose(),'primary'));
    head.classList.add('ds-spread');
    const tabs=row(button('Đơn của tôi',()=>load(),admin||rating?'':'active'));
    if (isAdmin()) tabs.append(button('Quản lý đơn',()=>load({kind:'REPORT'}),admin?'active':''));
    tabs.append(button('Đánh giá đối tác',()=>load({rate:''}),rating?'active':''));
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
    if (options.rate!=null) { screen(true); ratings.load(body,options.rate); } // F07, rate là mã hợp đồng cần mở sẵn
    else if (options.job || options.target) compose(options);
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
        card.append(heading(r),node('h2',r.title),node('p',r.target_id===member()?'Đối tác mở tranh chấp với bạn':reasons[r.category]),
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
        node('small','PNG hoặc JPEG. Ảnh chụp lớn được tự thu nhỏ. Hãy che thông tin riêng tư trước khi gửi.'));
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
  // Ảnh chụp dọc ghi chiều xoay trong EXIF, mà máy chủ bỏ EXIF. Vẽ lại ở trình duyệt thì ảnh đúng chiều và không quá 8 triệu điểm ảnh.
  async function redraw(file) {
    const image=await createImageBitmap(file).catch(()=>{ throw new Error('Hãy chọn ảnh PNG hoặc JPEG hợp lệ.'); });
    const ratio=Math.min(1,Math.sqrt(8e6/(image.width*image.height))), canvas=node('canvas');
    canvas.width=image.width*ratio;
    canvas.height=image.height*ratio;
    canvas.getContext('2d').drawImage(image,0,0,canvas.width,canvas.height);
    return new Promise(done=>canvas.toBlob(done,file.type,0.8));
  }
  async function payload(obj,input) {
    if (!input?.files[0]) return obj;
    const sender=member(), file=await redraw(input.files[0]);
    if (member()!==sender) throw new Error('Phiên đăng nhập đã thay đổi.');
    if (file.size>5242880) throw new Error('Ảnh vượt quá 5 MB.');
    const data=new FormData();
    data.append('entry',new Blob([JSON.stringify(obj)],{type:'application/json'}));
    data.append('image',file);
    return data;
  }
  function compose({target,job}={}) {
    admin=false;
    const v=screen();
    const form=node('form'), sidebar=node('aside');
    const layout=node('div',null,'layout');
    body.append(button('←  Đơn của tôi',()=>load()),layout);
    layout.append(form,sidebar);
    form.append(node('h2','Gửi tố cáo'));
    const type=select('Đối tượng',types,target?'targetId':'jobId');
    const choices=node('div',null,'choices');
    let selected, request=0;
    const preset=target||job;
    if (preset) {
      selected=node('input');
      selected.type='hidden';
      selected.value=preset.id;
      choices.append(node('strong',target?target.name:job.terms.title+' · '+job.ownerName),selected);
    } else {
      form.append(field('Đối tượng',type));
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
      const result=await api('disputes','POST',await payload(entry,fields.image));
      if (version===seq) await detail(result.id,'Đã gửi tố cáo.');
    });
  }
  // Bằng chứng của một tranh chấp: điều khoản, tệp kết quả và chat. Máy chủ chỉ trả cho ADMIN không liên quan.
  async function evidence(host,r,p) {
    const v=version, path='admin/disputes/'+r.id;
    try {
      const {contract:c,messages}=await api(path+'/evidence?page='+p);
      if (version!==v) return;
      message.textContent='';
      const terms=Object.entries(JSON.parse(c.terms||'{}')).map(([name,value])=>name+': '+value);
      host.replaceChildren(node('h3','Điều khoản đã ký quỹ'),node('p',[...terms,'Ký quỹ lúc: '+date(c.signed_at)].join('\n')),
        node('h3','Tệp kết quả'),
        node('p',c.submitted_at?'Nộp lúc '+date(c.submitted_at)+(c.file_size?'':'. Việc tại chỗ xác nhận bằng mã nên không có tệp.'):'Chưa nộp kết quả.'));
      if (c.file_size) host.append(node('small',c.file_size+' byte · SHA-256 '+c.file_sha256),button('Tải tệp kết quả',async ()=>{
        try {
          const blob=await api(path+'/file','GET',null,true);
          if (version!==v) return;
          const link=node('a');
          link.href=URL.createObjectURL(blob);
          urls.add(link.href);
          link.download='ket-qua-'+r.id.slice(0,8);
          link.click();
        } catch(e) { if (version===v) error(e); }
      }));
      const chat=node('div',null,'chat');
      host.append(node('h3','Chat của hai bên'),chat);
      if (!messages.length) chat.append(node('p','Không có tin nhắn.'));
      for (const m of messages.slice(0,100)) {
        const item=node('div',null,'event');
        item.append(node('small',date(m.sent_at)+' · '+(m.by_employer?'Người thuê':'Người làm')+
          (new Date(m.sent_at)>new Date(r.created_at)?' · sau khi mở tranh chấp':'')),
          node('p',m.body+(m.status==='ACCEPTED'?' (hai bên đã chốt)':'')));
        chat.append(item);
      }
      pager(host,p,messages.length>100,next=>evidence(host,r,next));
    } catch(e) { if (version===v) error(e); }
  }
  // Chỉ chuyển ảnh đã mở/đang tải sang lần vẽ lại của cùng đơn sau một thao tác.
  // Mở đơn khác, tải lại thủ công hay đổi phiên đều bắt đầu bằng Map mới.
  async function detail(id,notice='',images=new Map()) {
    const v=screen();
    body.append(button('←  Danh sách đơn',()=>list(page)),button('Tải lại',()=>detail(id)));
    message.textContent='Đang tải hồ sơ…';
    try {
      const {report:r,events}=await api('disputes/'+id);
      if (v!==version) return;
      message.textContent=notice;
      const layout=node('div',null,'layout'), history=node('article'), side=node('aside');
      const accused=r.target_id===member(), money=r.kind==='DISPUTE'; // accused: tôi là bên bị tranh chấp, chỉ được đọc
      body.append(layout);
      layout.append(history,side);
      history.append(heading(r),node('h2',r.title),node('p',reasons[r.category]+' · '+(r.target_name||'Thành viên')),
        node('small',r.contract_id?'Hợp đồng '+r.contract_id:r.booking_id?'Lịch hẹn '+r.booking_id:
          r.job_id?'Tin việc làm '+r.job_id:'Thành viên '+r.target_id),node('h3','Lịch sử xử lý'));
      for (const event of events) {
        const item=node('div',null,'event');
        const who=event.by_owner?(admin||accused?event.actor_name||'Người gửi':'Bạn'):'Quản trị viên';
        item.append(node('small',date(event.created_at)+' · '+who),
          node('strong',states[event.status]),node('p',event.note));
        if (event.image && accused) item.append(node('small','Có ảnh minh chứng gửi riêng cho quản trị viên.'));
        else if (event.image) {
          const view=button('Xem ảnh minh chứng',showImage);
          async function showImage() {
            view.disabled=true;
            try {
              if (!images.has(event.revision)) {
                images.set(event.revision,api('disputes/'+id+'/images/'+event.revision,'GET',null,true));
              }
              const blob=await images.get(event.revision);
              if (version!==v) return;
              const img=node('img');
              img.alt='Minh chứng đính kèm';
              img.src=URL.createObjectURL(blob);
              urls.add(img.src);
              view.replaceWith(img);
            } catch(e) {
              if (version!==v) return;
              images.delete(event.revision);
              view.disabled=false;
              error(e);
            }
          }
          item.append(view);
          if (images.has(event.revision)) void showImage();
        }
        history.append(item);
      }
      if (admin && money) {
        const proofs=node('div',null,'proofs');
        proofs.append(button('Xem chat và tệp kết quả',()=>evidence(proofs,r,0)));
        history.append(node('h3','Bằng chứng của hợp đồng'),proofs);
      }
      side.append(node('h3',admin?'Xử lý hồ sơ':'Bước tiếp theo'));
      if (money) {
        const opener=(events[0].actor_name||'Thành viên')+' (người mở)', other=r.target_name||'Thành viên';
        side.append(node('p','Người thuê · '+(r.by_employer?opener:other)),
          node('p','Người làm · '+(r.by_employer?other:opener)),
          node('p','Giá trị hợp đồng · '+r.amount+' TimeCoin'));
      }
      if (r.award!=null) side.append(node('p','Phần trả cho người làm · '+r.award+' TimeCoin'));
      const change=async (action,note,award,image,fine)=>{
        const path=(admin?'admin/':'')+'disputes/'+id+'/'+action;
        await api(path,'POST',await payload({revision:r.revision,note,award,fine},image));
        if (v===version) await detail(id,'Đã cập nhật hồ sơ.',images);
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
      const waiting=r.status==='NEED_MORE_INFO';
      if ((admin || accused) && waiting) side.append(node('p','Đang chờ người gửi bổ sung thông tin.'));
      if (accused && r.status!=='RESOLVED') side.append(
        node('p','Muốn trả lời, hãy nhắn trong chat của hợp đồng này. Quản trị viên đọc chat và tệp kết quả khi phân xử.'),
        button('Mở Tin nhắn',()=>navigate('negotiation')));
      if (admin && r.claimable && !r.mine) quick(r.status==='SUBMITTED'?'Tiếp nhận đơn':'Tiếp nhận thay','CLAIM');
      else if (admin && r.mine && (waiting || r.status==='UNDER_REVIEW')) {
        const form=node('form'), options=waiting?{}:{REQUEST_INFO:'Yêu cầu bổ sung'};
        options.RESOLVE=money?'Phân xử ký quỹ':'Xác nhận vi phạm';
        if (!money) options.REJECT='Từ chối tố cáo';
        const action=select('Hướng xử lý',options,Object.keys(options)[0]);
        form.append(field('Hướng xử lý',action));
        const award=node('input');
        award.type='number';
        award.min=0;
        award.max=r.amount;
        const line=field('Phần trả cho người làm (0 – '+r.amount+' TimeCoin)',award);
        if (money) form.append(line);
        // Chỉ xác nhận vi phạm mới phạt. Để cả ba ở mức không thì là chỉ ghi nhận vi phạm.
        const fine=node('fieldset',null,'fine'), coins=node('input'), lock=node('input');
        const stars=select('Trừ sao uy tín',{0:'Không trừ',0.5:'Trừ 0,5 sao',1:'Trừ 1 sao',2:'Trừ 2 sao'},'0');
        Object.assign(coins,{type:'number',min:0,max:100,step:1,value:0,required:true});
        lock.type='checkbox';
        const lockLine=node('label');
        lockLine.append(lock,'Khóa tài khoản (mở lại được ở Trang quản trị)');
        fine.append(node('legend','Hình phạt cho người bị tố cáo'),field('Trừ TimeCoin, cộng cho người tố cáo (0 – 100)',coins),
          field('Trừ sao uy tín',stars),lockLine,
          node('small','Chỉ trừ được trong số dư họ đang có. Người bị phạt nhận thông báo, không thấy tên người tố cáo.'));
        if (!money) form.append(fine);
        action.onchange=()=>{
          line.hidden=!(money && action.value==='RESOLVE');
          award.required=!line.hidden;
          fine.hidden=fine.disabled=action.value!=='RESOLVE';
        };
        action.onchange();
        note(form,money?'Lý do gửi cho cả hai bên':'Lý do gửi cho người nộp đơn',false);
        send(form,'Xác nhận xử lý',async fields=>{
          const amount=line.hidden?undefined:Number(award.value);
          const punish=!money && action.value==='RESOLVE'?{coins:Number(coins.value),stars:Number(stars.value),lock:lock.checked}:undefined;
          const parts=!punish?[]:[punish.coins && 'trừ '+punish.coins+' TimeCoin cộng cho người tố cáo',
            punish.stars && 'trừ '+String(punish.stars).replace('.',',')+' sao uy tín',punish.lock && 'khóa tài khoản'].filter(Boolean);
          if (action.value!=='REQUEST_INFO' && !window.confirm(amount!=null?
              'Trả '+amount+' TimeCoin cho người làm và hoàn '+(r.amount-amount)+' cho người thuê?':
              parts.length?'Phạt '+(r.target_name||'thành viên')+': '+parts.join(', ')+'?':
              punish?'Xác nhận vi phạm mà không phạt?':'Chốt kết quả xử lý đơn này?')) return;
          await change(action.value,fields.note.value,amount,undefined,punish);
        });
        side.append(form);
      } else if (!admin && !accused && waiting) {
        const form=node('form');
        note(form,money?'Thông tin bổ sung (bên kia cũng đọc được)':'Thông tin bổ sung',events.filter(e=>e.image).length<3);
        send(form,'Gửi bổ sung',fields=>change('supplement',fields.note.value,undefined,fields.image));
        side.append(form);
      } else if (!admin && r.status==='SUBMITTED' && !money) {
        side.append(node('p','Bạn có thể rút đơn trước khi quản trị viên tiếp nhận. Lượt gửi vẫn được tính.'));
        quick('Rút đơn','withdraw','Bạn muốn rút đơn tố cáo này?');
      } else if (!waiting) side.append(node('p',['SUBMITTED','UNDER_REVIEW'].includes(r.status)?
        'Đang chờ quản trị viên xử lý.':'Hồ sơ đã kết thúc.'));
    } catch(e) { if (v===version) error(e); }
  }
  return {load, reset};
}
