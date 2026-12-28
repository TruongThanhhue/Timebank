// Chạy "node frontend/scheduling-check.cjs". Mô phỏng DOM và HTTP, không kiểm tra layout.
'use strict';
const fs = require('node:fs'), path = require('node:path'), vm = require('node:vm');
const assert = require('node:assert/strict');
const read = name => fs.readFileSync(path.join(__dirname, '../src/main/resources/static', name), 'utf8');
const html = read('index.html');
assert.ok(html.indexOf('/scheduling.js') < html.indexOf('/identity.js'));
assert.match(read('navigation.js'), /:not\(#view-scheduling\)/);
class Element {
  constructor() {
    this.children=[]; this.value=''; this.dataset={}; this.textContent='';
    this.classList={toggle(){},remove(){},add(){}};
  }
  setAttribute(k,v) {this[k]=v;}
  append(...items) {this.children.push(...items);}
  replaceChildren(...items) {this.children=items;if(items[0]?.option)this.value=items[0].value;}
  addEventListener(event,fn) {this['on'+event]=fn;}
  getBoundingClientRect() {return {top:120};}
  scrollIntoView() {}
  click() {}
  reset() {}
  get parentElement() {return {};}
  find(text) {
    if (this.textContent===text) return this;
    return this.children.map(x=>x.find?.(text)).find(Boolean);
  }
}
const nodes = new Map();
for (const [,id] of html.matchAll(/ id="(sc-[^"]+)"/g)) {
  assert.ok(!nodes.has(id), 'Duplicate '+id);
  nodes.set(id,new Element());
}
const document = {
  getElementById(id) {assert.ok(nodes.has(id),'Missing #'+id);return nodes.get(id);},
  createElement:()=>new Element(),querySelectorAll:()=>[]
};
const $ = key=>document.getElementById('sc-'+key);
class Option {constructor(name,value) {this.option=true;this.value=value;this.name=name;}}
let calendar;
const ctx = vm.createContext({document, Option, URLSearchParams, confirm:()=>true, TextEncoder, Blob,
  URL:{createObjectURL(data) {calendar=data;return 'blob:test';}},setTimeout(){} });
vm.runInContext(read('scheduling.js'),ctx);
const a='10000000-0000-4000-8000-000000000001', b='20000000-0000-4000-8000-000000000002';
let me=a, booking, availability=[], work=[], lastQuery, incoming;
const stamp=hours=>new Date(Math.floor(Date.now()/900000)*900000+hours*3600000).toISOString();
const slot = {startsAt:stamp(24),endsAt:stamp(25)};
const replacement = {startsAt:stamp(27),endsAt:stamp(28)};
async function api(url,verb='GET',body) {
  const [route,query]=url.split('?');
  if (route==='profiles/'+b)
    return {memberId:b,displayName:'Mai',skills:[{skillCode:'java',name:'Java'}],preferredMode:'ONLINE'};
  if (route==='scheduling/availability') {
    if (verb==='POST') availability.push({id:'f',...body});
    return availability;
  }
  if (route==='scheduling/work') return work;
  if (route==='scheduling/suggestions') {
    lastQuery=new URLSearchParams(query);
    return [lastQuery.has('replaceId')?replacement:slot];
  }
  if (route==='scheduling/bookings') {
    if (verb==='POST') booking={...body,requester:a,recipient:b,id:'one',status:'PENDING',version:0};
    return booking?[{...booking}]:[];
  }
  if (route==='scheduling/bookings/one/reschedule') {
    assert.equal(verb,'POST');
    assert.equal(body.version,booking.version);
    booking.change={author:me,...body};
    booking.status='RESCHEDULE_PENDING';booking.version++;
    return booking;
  }
  if (route==='scheduling/bookings/one') {
    assert.equal(verb,'PATCH');
    assert.equal(body.version,booking.version);
    if(body.decision==='ACCEPT_CHANGE') Object.assign(booking,replacement);
    if(body.decision.endsWith('_CHANGE')) booking.change=null;
    booking.status=body.decision==='CANCEL'?'CANCELLED':'CONFIRMED';
    booking.version++;
    return booking;
  }
  throw Error('Unexpected route '+route);
}
const app=ctx.createSchedulingWorkspace(api,()=>me,id=>incoming=id);
const settle=()=>new Promise(resolve=>setImmediate(resolve));
async function press(box,caption) {
  const button=$(box).find(caption);
  assert.ok(button,'Missing action '+caption+' / '+$('message').textContent);
  await button.onclick(); await settle();
}
async function submit(id) {
  $(id).onsubmit({preventDefault(){}});
  await settle();
}
async function login(id) {
  app.reset();me=id;app.load();await settle();
  assert.equal($('days').children.length,7);
  assert.equal($('own-id').textContent,id);
}
(async()=>{
  await login(a);
  $('free-busy').value='false';
  await submit('availability');
  assert.equal(availability.length,1);
  $('peer').value=a;
  await $('peer').oninput();
  assert.match($('profile').textContent,/khác/);
  $('peer').value='https://example.test/#member='+b;
  await $('peer').oninput();
  assert.equal($('skill').value,'java');
  $('title').value='Học OOP, thực hành; '.repeat(6);
  $('note').value='Nội dung riêng';
  $('duration').value='60';
  $('preferred').value=$('find-from').value;
  await submit('suggest');
  assert.equal(lastQuery.get('peerId'),b);
  assert.ok(lastQuery.has('preferredAt'));
  await press('suggestions','Gửi lời mời');
  assert.equal(booking.skillCode,'java');
  assert.equal(booking.mode,'ONLINE');
  assert.equal(booking.startsAt,slot.startsAt);
  assert.ok(!$('bookings').find('Xác nhận'));
  await press('bookings','Xem đối tác');
  assert.equal(incoming,b);
  await login(b);
  await press('bookings','Xác nhận');
  assert.equal(booking.status,'CONFIRMED');
  await press('bookings','Tải lịch .ics');
  const ics=await calendar.text();
  assert.ok(ics.includes('TRIGGER:-PT15M'));
  assert.ok(ics.includes('OOP\\, thực hành\\;'));
  assert.ok(!ics.includes('Nội dung riêng'));
  assert.ok(ics.split('\r\n').every(line=>Buffer.byteLength(line)<=75));
  const propose=async()=>{
    await press('bookings','Đổi giờ');
    await submit('suggest');
    assert.equal(lastQuery.get('replaceId'),'one');
    await press('suggestions','Đề nghị giờ này');
    assert.equal(booking.startsAt,slot.startsAt);
    assert.ok(!$('bookings').find('Nhận giờ mới'));
  };
  await propose();
  await press('bookings','Rút đề nghị đổi giờ'); // đổi ý thì giữ nguyên giờ cũ
  assert.equal(booking.status,'CONFIRMED');
  assert.equal(booking.startsAt,slot.startsAt);
  await propose();
  await login(a);
  await press('bookings','Nhận giờ mới');
  assert.equal(booking.startsAt,replacement.startsAt);
  await press('bookings','Hủy lịch');
  assert.equal(booking.status,'CANCELLED');
  app.reset();
  assert.equal($('bookings').children.length,0);
  assert.equal($('own-id').textContent,'');
  console.log('PASS F04 UI logic with mock DOM/API');
})().catch(error=>{console.error(error);process.exitCode=1;});
