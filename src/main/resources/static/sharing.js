'use strict';

// Only authenticated profile links contain the member id. Image URLs are never copied.
function createMemberProfile(api, currentMember, schedule, report, ratings, portfolio, openJob) {
  const $ = key => document.getElementById('member-' + key);
  const sheet = $('sheet'), viewer = $('viewer');
  let member = null, index = 0, page = 1, card = null;
  let request = 0, imageRequest = 0, blobUrl = null;

  function element(tag, text, className) {
    const node = document.createElement(tag);
    node.textContent = text;
    if (className) node.className = className;
    return node;
  }

  function clearImage() {
    imageRequest++;
    $('image').hidden = true;
    $('image').removeAttribute('src');
    if (blobUrl) URL.revokeObjectURL(blobUrl);
    blobUrl = null;
    $('position').textContent = $('image-msg').textContent = '';
  }

  function exit() {
    clearImage();
    card = null;
    $('caption').textContent = '';
    if (viewer.open) viewer.close();
  }

  function reset() {
    request++;
    exit();
    member = null;
    if (sheet.open) sheet.close();
    for (const name of ['title','initial','cover','bio','skills','work','rating','cards','status','copy-msg','count']) {
      $(name).replaceChildren();
    }
    $('copy-box').hidden = $('pager').hidden = true;
    $('link').value = '';
  }

  async function showPage(number) {
    if (!card || number < 1 || number > card.pages) return;
    clearImage();
    page = number;
    const attempt = imageRequest;
    $('image-msg').textContent = 'Đang kiểm tra hiệu lực…';
    $('position').textContent = page + ' / ' + card.pages;
    $('prev').disabled = $('next').disabled = true;
    try {
      const blob = await api('profiles/' + member + '/credentials/' + card.id + '/pages/' + number,'GET',null,true);
      if (attempt !== imageRequest) return;
      blobUrl = URL.createObjectURL(blob);
      $('image').src = blobUrl;
      await $('image').decode();
      if (attempt !== imageRequest) return;
      $('image').hidden = false;
      $('image-msg').textContent = '';
      $('prev').disabled = page === 1;
      $('next').disabled = page === card.pages;
    } catch (error) {
      if (attempt !== imageRequest) return;
      clearImage();
      $('image-msg').textContent = error.message;
      load(member,index);
    }
  }

  /** Chưa được chứng thực thì chỉ có tên và kỹ năng, không có cấp và không có ảnh. */
  function renderCard(item) {
    const entry = element('article','', 'member-cert'), info = element('div','');
    info.append(element('strong',item.title),element('p',item.level
      ? item.skillName + ' · Đã xác minh cấp ' + item.level + '/3 · ' + item.issuer + ' · đến hết ' + item.validUntil.split('-').reverse().join('/')
      : item.skillName + ' · Chưa xác minh'));
    entry.append(info);
    if (!item.pages) return entry;
    const open = element('button','Xem ảnh đã che');
    open.type = 'button';
    open.onclick = () => {
      card = item;
      $('caption').textContent = item.title;
      viewer.showModal();
      showPage(1);
    };
    entry.append(open);
    return entry;
  }

  async function load(id, number) {
    const attempt = ++request;
    index = number;
    $('cards').replaceChildren();
    $('pager').hidden = true;
    $('status').textContent = 'Đang kiểm tra chứng thực…';
    try {
      const path = 'profiles/' + id;
      const profile = await api(path);
      if (attempt !== request) return;
      $('title').textContent = profile.displayName;
      portfolio.avatar($('initial'),id,profile.displayName);
      portfolio.cover($('cover'),id);
      $('bio').textContent = profile.bio;
      const skills = profile.skills.filter(s => s.selfDeclaredLevel != null);
      $('skills').replaceChildren(...skills.map(s => element('span',s.name+' · Tự khai '+s.selfDeclaredLevel+'/5')));
      const result = await api(path + '/credentials?page=' + number);
      if (attempt !== request) return;
      if (number > 0 && !result.items.length) return load(id,0);
      $('cards').replaceChildren(...result.items.map(renderCard));
      $('status').textContent = result.items.length ? 'Chữ ký và hiệu lực vừa được kiểm tra.' :
        'Hiện chưa có chứng chỉ nào được công khai.';
      $('pager').hidden = !number && !result.hasNext;
      $('count').textContent = 'Trang ' + (number+1);
      $('back').disabled = !number;
      $('more').disabled = !result.hasNext;
    } catch (error) {
      if (attempt === request) $('status').textContent = error.message;
    }
  }

  function open(id) {
    reset();
    member = id;
    $('title').textContent = 'Hồ sơ thành viên';
    $('report').hidden = member === currentMember();
    $('schedule').hidden = member === currentMember();
    $('copy-box').hidden = member !== currentMember();
    if (!$('copy-box').hidden) $('link').value = location.origin + location.pathname + '#member=' + id;
    sheet.showModal();
    sheet.scrollTop = 0;
    load(member,0);
    ratings.profile($('rating'),member);
    portfolio.work($('work'),member,job => { reset(); openJob(job); });
  }

  $('copy').onclick = async () => {
    const current = member;
    try {
      await navigator.clipboard.writeText($('link').value);
      if (current === member) $('copy-msg').textContent = 'Đã sao chép liên kết hồ sơ.';
    } catch {
      if (current !== member) return;
      $('link').select();
      $('copy-msg').textContent = 'Hãy sao chép liên kết đang được chọn.';
    }
  };
  $('report').onclick = () => {
    const target = {id:member, name:$('title').textContent};
    reset();
    report(target);
  };
  $('schedule').onclick = () => {
    const partner = member;
    reset();
    schedule(partner);
  };
  $('preview').onclick = () => open(currentMember());
  $('reload').onclick = () => load(member,index);
  $('back').onclick = () => load(member,index-1);
  $('more').onclick = () => load(member,index+1);
  $('close').onclick = reset;
  $('exit').onclick = exit;
  $('prev').onclick = () => showPage(page-1);
  $('next').onclick = () => showPage(page+1);
  sheet.oncancel = e => { e.preventDefault(); reset(); };
  viewer.oncancel = e => { e.preventDefault(); exit(); };
  return {open,reset};
}
