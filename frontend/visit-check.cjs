// Chromium thật, giả lập phản hồi cấp mã và luồng camera bằng ảnh QR do giao diện tạo.
const assert = require('node:assert/strict');
module.exports = async page => {
  await page.setViewportSize({width:390, height:844});
  await page.evaluate(() => {
    const record = {contractId:crypto.randomUUID(), jobTitle:'Dạy nhạc', partnerName:'An'};
    const calls = [];
    window.fixture = {
      calls, record,
      dialog:createVisitDialog(async (route,method,body,binary,headers) => {
        calls.push({route,body,headers});
        return body ? {accepted:body.code === '012345'} : {code:'012345'};
      }, () => {})
    };
    Object.defineProperty(navigator.mediaDevices,'getUserMedia',{configurable:true,value:async () => {
      const source = document.createElement('canvas');
      const img = new Image();
      img.src = fixture.qr;
      await img.decode();
      source.width = source.height = img.naturalWidth;
      source.getContext('2d').drawImage(img,0,0);
      fixture.track = source.captureStream(10).getVideoTracks()[0];
      return new MediaStream([fixture.track]);
    }});
  });
  const modal = page.locator('dialog.tb-visit');
  const click = name => modal.getByRole('button',{name,exact:true}).click();
  const input = modal.getByLabel('OTP 6 số');
  const opened = (entering,issuing) => page.evaluate(([a,b]) =>
    fixture.dialog.open(fixture.record,a,b),[entering,issuing]);
  const upload = async url => modal.locator('[type=file]').setInputFiles({
    name:'moc', mimeType:url.slice(5,url.indexOf(';')), buffer:Buffer.from(url.split(',')[1],'base64')
  });
  for (const entering of [true,false]) {
    const label = entering ? 'Check-in' : 'Check-out';
    await opened(entering,true);
    await click('Tạo mã');
    assert.equal(await modal.locator('output').textContent(),'012345');
    assert.ok(await modal.evaluate(d => d.scrollWidth <= d.clientWidth));
    const url = await page.evaluate(() => fixture.qr = document.querySelector('.tb-visit img').src);
    await click('Đóng');
    await opened(entering,false);
    await input.fill('123');
    await click('Xác nhận ' + label);
    await modal.getByText('Cần nhập đúng 6 chữ số.').waitFor();
    const wrong = await page.evaluate(a => visitQr.image(fixture.record.contractId, a ? 'check-out' : 'check-in','012345'), entering);
    await upload(wrong);
    await modal.getByText(/không đúng hợp đồng/).waitFor();
    assert.equal(await input.inputValue(),'');
    if (entering) {
      await click('Quét QR');
    } else await upload(await page.evaluate(async () => { // mã nhỏ trong ảnh chụp lớn, chỉ lượt đọc ở cỡ to hơn mới thấy
      const qr = new Image(), photo = Object.assign(document.createElement('canvas'),{width:3200,height:2000});
      qr.src = fixture.qr;
      await qr.decode();
      const draw = photo.getContext('2d');
      draw.fillStyle = '#777';
      draw.fillRect(0,0,3200,2000);
      draw.drawImage(qr,1500,800,165,165);
      return photo.toDataURL('image/jpeg',0.9);
    }));
    await modal.getByText(/Đã đọc QR/).waitFor();
    if (entering) assert.equal(await page.evaluate(() => fixture.track.readyState),'ended');
    assert.equal(await input.inputValue(),'012345');
    assert.equal(await page.evaluate(() => fixture.calls.at(-1).body),undefined);
    if (entering) await click('Xác nhận ' + label);
    else await input.press('Enter');
    await modal.waitFor({state:'detached'});
    const sent = await page.evaluate(() => fixture.calls.at(-1));
    assert.ok(sent.route.endsWith('/'+label.toLowerCase()+'/otp/verify'));
    assert.equal(sent.body.code,'012345');
    assert.ok(sent.headers['Idempotency-Key']);
  }
  assert.equal(await page.evaluate(() => fixture.calls.length),4);
  console.log('PASS F14 scan, image, small code in a large photo, wrong phase, manual validation, leading zero, explicit consent, mobile width');
};
