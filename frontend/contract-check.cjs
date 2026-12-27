// F14 trên trình duyệt thật: người thuê duyệt ở phiên khác thì người làm chỉ cần đổi tab là mọi số dư trên trang ví cùng đúng.
// Phiên kia được giả lập bằng cách đổi số dư trong câu trả lời của API. Luồng tiền thật do ContractHttpTest và EscrowHttpTest thử.
const assert = require('node:assert/strict');
const {randomUUID} = require('node:crypto');

module.exports = async (browser, origin) => {
  const page = await browser.newPage({viewport:{width:1440,height:1024},locale:'vi-VN',reducedMotion:'reduce'});
  const failures = [];
  let paid = 0;
  page.setDefaultTimeout(8000);
  page.on('pageerror',error => failures.push(error.message));
  try {
    await page.route('**/*',route => route.request().url().startsWith(origin+'/') ? route.continue() : route.abort());
    for (const [path,field] of [['me/wallet','balance'],['me/summary','earned']]) {
      await page.route('**/api/v1/'+path,async route => {
        const response = await route.fetch();
        await route.fulfill({response,json:{...await response.json(),[field]:paid}});
      });
    }
    await page.goto(origin+'/');
    await page.click('#header-login-btn');
    await page.click('#auth-tab-register');
    await page.fill('#reg-email','contract-'+randomUUID()+'@example.test');
    await page.fill('#reg-name','Người làm F14');
    await page.fill('#reg-pass','TrangThai123');
    await page.fill('#reg-pass2','TrangThai123');
    await page.click('#form-register [type=submit]');
    await page.waitForSelector('#view-profile');

    const shows = (coin,tab) => page.waitForFunction(([c,tab]) => document.querySelector('#wallet-balance-val').textContent === c
      && document.querySelector('#wallet-earned-val').textContent === c + ' Coin'
      && !document.querySelector('#wpanel-' + tab).classList.contains('hidden')
      && (tab !== 'escrow' || document.querySelector('#escrow-list').textContent.includes('(số dư ' + c + ',')),[String(coin),tab]);
    await page.click('[data-nav="wallet"]');
    await shows(0,'escrow');
    paid = 48;
    await page.click('#wtab-history');
    await shows(48,'history');
    paid = 96;
    await page.click('#wtab-escrow');
    await shows(96,'escrow');
    await require('./visit-check.cjs')(page);
    assert.deepEqual(failures,[]);
    console.log('PASS F14 wallet cards and escrow list agree after switching tabs');
  } finally {
    await page.unrouteAll({behavior:'ignoreErrors'}); // lần tải ví cuối cùng có thể còn đang chạy
    await page.close();
  }
};
