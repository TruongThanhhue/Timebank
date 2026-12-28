'use strict';

// Vị trí thật của người dùng (GPS). Chỉ nằm trong bộ nhớ của trang, gửi lên để tính khoảng cách, máy chủ không lưu lại.
function locate() {
  const reasons = {
    1:'Trình duyệt đang chặn quyền vị trí. Bấm biểu tượng cạnh thanh địa chỉ, cho phép Vị trí rồi thử lại.',
    2:'Thiết bị chưa xác định được vị trí. Hãy bật dịch vụ vị trí của máy.',
    3:'Tìm vị trí quá lâu. Hãy thử lại.'
  };
  return new Promise((done, fail) => {
    if (!window.isSecureContext || !navigator.geolocation) return fail(new Error('Trình duyệt chỉ cho lấy vị trí khi mở web bằng localhost hoặc HTTPS.'));
    navigator.geolocation.getCurrentPosition(
      ({coords}) => done({lat:coords.latitude, lng:coords.longitude, accuracy:Math.round(coords.accuracy)}),
      error => fail(new Error(reasons[error.code] || reasons[2])),
      {enableHighAccuracy:true, timeout:10000, maximumAge:60000});
  });
}
const HANOI = {lat:21.0285, lng:105.8342}; // chỉ để mở bản đồ khi chưa biết vị trí, không dùng để tính khoảng cách

/** Bản đồ có thể bấm để chọn điểm. Không tải được Leaflet thì trả về null, danh sách vẫn dùng được. */
function pickMap(element, at, zoom, pick) {
  if (!window.L) return null;
  const map = L.map(element).setView([at.lat,at.lng],zoom);
  L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}',
    {attribution:'Tiles © Esri', maxZoom:18})
    .on('tileerror',() => { if (map.getContainer().id === 'nearby-map') document.getElementById('map-fallback').hidden = false; }).addTo(map);
  map.on('click',e => pick({lat:e.latlng.lat, lng:e.latlng.lng}));
  return map;
}

// Tab "Việc ở gần" trong trang Việc làm của thành viên. Khách vẫn xem bản mẫu trong preview.js.
function createNearby(api, card, radius) {
  const el = id => document.getElementById(id);
  let me = null, jobs = [], map = null, layer = null, runs = 0, timer = null;

  const say = (text, bad = false) => {
    el('nearby-place').textContent = text;
    el('nearby-place').classList.toggle('gps-bad',bad);
  };
  function empty(text) {
    const box = document.createElement('div');
    box.className = 'gps-empty';
    box.textContent = text;
    return box;
  }

  async function find() {
    const run = ++runs;
    say('Đang tìm vị trí của bạn…');
    el('nearby-gps').disabled = true;
    try {
      const at = await locate();
      if (run !== runs) return;
      const far = at.accuracy > 1000 ? '. Máy này chỉ định vị gần đúng, bấm lên bản đồ để chỉnh lại' : '';
      await move(at,'Vị trí thật của bạn, sai số ' + (at.accuracy < 1000 ? at.accuracy + ' m' : (at.accuracy / 1000).toFixed(1).replace('.',',') + ' km') + far);
    } catch (error) {
      if (run !== runs) return;
      say(error.message + (me ? '' : ' Bạn cũng có thể bấm lên bản đồ để chọn vị trí.'),true);
      if (!me) el('nearby-jobs-list').replaceChildren(empty('Chưa biết bạn đang ở đâu nên chưa tính được khoảng cách.'));
    } finally { if (el('nearby-gps')) el('nearby-gps').disabled = false; }
  }
  function move(at, text) {
    me = at;
    say(text);
    map?.setView([at.lat,at.lng],Math.max(map.getZoom(),12));
    return refresh();
  }
  async function refresh() {
    el('nearby-radius-label').textContent = el('nearby-radius').value + ' km';
    if (!me) return;
    const run = ++runs;
    try {
      const found = await api('jobs/nearby?' + new URLSearchParams({latitude:me.lat, longitude:me.lng, radius:el('nearby-radius').value}));
      if (run !== runs) return;
      jobs = found;
      draw();
    } catch (error) {
      if (run === runs) say(error instanceof TypeError ? 'Không thể kết nối tới máy chủ.' : error.message,true);
    }
  }
  function draw() {
    const skill = el('nearby-category').value, least = Number(el('nearby-min-coin').value);
    const shown = jobs.filter(({job}) => (!skill || job.terms.skillCode === skill) && job.terms.price >= least);
    el('nearby-jobs-list').replaceChildren(...shown.map(({job,km}) => {
      const item = card(job,km);
      item.addEventListener('click',() => map?.setView([job.terms.latitude,job.terms.longitude],15,{animate:true}));
      return item;
    }));
    if (!shown.length) el('nearby-jobs-list').append(empty(jobs.length ? 'Không có việc nào khớp bộ lọc.'
      : 'Chưa có việc trực tiếp nào trong ' + el('nearby-radius').value + ' km. Tin chỉ hiện ở đây khi người đăng đã chọn nơi làm việc.'));
    if (map) {
      layer.clearLayers();
      const at = [me.lat,me.lng];
      L.circle(at,{color:'#19b3b1',fillOpacity:.08,radius:el('nearby-radius').value * 1000,interactive:false}).addTo(layer);
      L.circleMarker(at,{radius:8,fillColor:'#0f172a',color:'#fff',weight:2,fillOpacity:1}).bindPopup('Vị trí của bạn').addTo(layer);
      for (const {job,km} of shown)
        L.circleMarker([job.terms.latitude,job.terms.longitude],{radius:9,fillColor:'#19b3b1',color:'#fff',weight:2.5,fillOpacity:.95})
          .bindPopup(card(job,km),{minWidth:230}).addTo(layer);
    }
    window.lucide?.createIcons();
  }
  function changed() { // kéo thanh bán kính liên tục thì chỉ hỏi máy chủ một lần
    el('nearby-radius-label').textContent = el('nearby-radius').value + ' km';
    clearTimeout(timer);
    timer = setTimeout(refresh,250);
  }

  function load(skills) {
    const pick = el('nearby-category'), coin = el('nearby-min-coin');
    if (!pick.dataset.real) { // màn hình vừa dựng lại sau khi đăng nhập
      pick.dataset.real = 'yes';
      pick.replaceChildren(new Option('Tất cả kỹ năng',''),...skills.map(s => new Option(s.name,s.code)));
      coin.replaceChildren(new Option('Mọi mức Coin',0),...[10,30,50,100].map(n => new Option('Từ ' + n + ' Coin trở lên',n)));
      el('nearby-radius').value = radius();
      el('nearby-gps').hidden = false;
      el('nearby-title').hidden = true; // tiêu đề và các tab đã có ở phần đầu trang Việc làm
      el('nearby-gps').onclick = find;
    }
    setTimeout(() => { // chờ màn hình hiện ra thì Leaflet mới đo đúng kích thước
      if (el('view-nearby').classList.contains('hidden')) return;
      map ??= pickMap(el('nearby-map'),me || HANOI,12,at => { runs++; move(at,'Vị trí bạn chọn trên bản đồ'); });
      if (map) { layer ??= L.layerGroup().addTo(map); map.invalidateSize(); }
      if (me) refresh(); else find();
    },60);
  }
  function reset() {
    runs++;
    clearTimeout(timer);
    map?.remove();
    me = map = layer = null;
    jobs = [];
  }
  function clear() {
    el('nearby-radius').value = radius();
    el('nearby-category').value = '';
    el('nearby-min-coin').value = 0;
    refresh();
  }
  return {load, reset, changed, clear, here:() => me};
}

/** Ô "Nơi làm việc" trong tin tuyển trực tiếp: lấy GPS hoặc bấm bản đồ. Vị trí được làm tròn khoảng 100 m trước khi gửi. */
function createPlacePicker(form) {
  const el = id => document.getElementById('jb-' + id), fields = form.elements;
  let map = null, pin = null, runs = 0;
  const at = () => fields.latitude.value ? {lat:Number(fields.latitude.value), lng:Number(fields.longitude.value)} : null;

  function set(place, text) {
    fields.latitude.value = place ? place.lat.toFixed(3) : '';
    fields.longitude.value = place ? place.lng.toFixed(3) : '';
    el('place-text').textContent = text || (place ? 'Đã chọn nơi làm việc.' : 'Chưa chọn. Tin sẽ không hiện ở tab Việc ở gần.');
    el('noplace').hidden = !place;
    drawPin();
  }
  function drawPin() {
    pin?.remove();
    pin = at() && map ? L.marker(at(),{keyboard:false}).addTo(map) : null;
  }
  async function here() {
    const run = ++runs;
    el('place-text').textContent = 'Đang tìm vị trí của bạn…';
    try {
      const place = await locate();
      if (run !== runs) return;
      set(place,'Đã lấy vị trí hiện tại, sai số ' + place.accuracy + ' m. Bấm lên bản đồ nếu muốn chỉnh.');
      map?.setView([place.lat,place.lng],15);
    } catch (error) { if (run === runs) el('place-text').textContent = error.message; }
  }
  /** Gọi khi mở biểu mẫu và khi đổi hình thức làm việc. */
  function show() {
    const direct = fields.workMode.value === 'OFFLINE';
    runs++;
    el('place').hidden = !direct;
    if (!direct) return;
    set(at());
    setTimeout(() => { // chờ hộp thoại hiện ra thì bản đồ mới biết kích thước
      if (el('place').hidden || !el('dialog').open) return;
      map ??= pickMap(el('map'),HANOI,12,place => { runs++; set(place); });
      map?.invalidateSize();
      if (at()) map?.setView(at(),14);
      drawPin();
    },60);
  }
  el('here').onclick = here;
  el('noplace').onclick = () => { runs++; set(null); };
  fields.workMode.addEventListener('change',show);
  return {show, clear:() => { fields.latitude.value = fields.longitude.value = ''; },
    value:() => { const place = fields.workMode.value === 'OFFLINE' ? at() : null; return {latitude:place?.lat ?? null, longitude:place?.lng ?? null}; }};
}
