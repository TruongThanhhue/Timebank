'use strict';
const video=document.querySelector('video'), file=document.querySelector('input');
const camera=document.querySelector('#start'), message=document.querySelector('#note');
const canvas=document.createElement('canvas'), ctx=canvas.getContext('2d',{willReadFrequently:true});
let stream, interval, done=false, busy=false, serial=0;
function stop(){
  serial++;
  clearInterval(interval);
  if(stream)stream.getTracks().forEach(t=>t.stop());
  stream=null;video.srcObject=null;video.hidden=true;camera.textContent='Bật camera';
}
function finish(text){
  done=true;stop();message.textContent=text;
  document.querySelector('section').hidden=true;
  document.querySelector('section').style.display='none';
}
async function send(value){
  if(busy||done)return;
  busy=true;stop();
  try{
    const r=await fetch('fix',{method:'POST',headers:{'X-TimeBank-Fix':'1'},body:value});
    if(r.ok)finish(value==='cancel'?'Đã hủy. Bạn có thể đóng thẻ này.':'Đã đọc mã. Trở lại Swing để kiểm tra và xác nhận.');
    else message.textContent='Mã không đúng hợp đồng hoặc mốc xác nhận. Hãy thử lại.';
  }catch{finish('Phiên đã đóng. Hãy quét lại từ Swing.');}
  finally{busy=false;}
}
async function read(source,w,h){
  if(!w||!h||busy||done)return false;
  const scale=Math.min(1,1280/Math.max(w,h));
  canvas.width=Math.max(1,Math.round(w*scale));canvas.height=Math.max(1,Math.round(h*scale));
  ctx.drawImage(source,0,0,canvas.width,canvas.height);
  const qr=jsQR(ctx.getImageData(0,0,canvas.width,canvas.height).data,canvas.width,canvas.height);
  if(!qr)return false;
  if(!/^TB1\|[a-zA-Z0-9-]+\|check-(?:in|out)\|[0-9]{6}$/.test(qr.data)){
    stop();message.textContent='Hãy chọn mã QR xác nhận của TimeBank.';return true;
  }
  await send(qr.data);return true;
}
camera.onclick=async()=>{
  if(stream){stop();return;}
  const request=++serial;
  try{
    const media=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});
    if(done||request!==serial){media.getTracks().forEach(t=>t.stop());return;}
    stream=media;video.srcObject=media;video.hidden=false;await video.play();
    if(done||request!==serial)return;
    camera.textContent='Tắt camera';message.textContent='Hướng camera về phía mã QR của người thuê.';
    interval=setInterval(()=>read(video,video.videoWidth,video.videoHeight),250);
  }catch{stop();message.textContent='Không thể mở camera. Chọn ảnh hoặc nhập mã trên Swing.';}
};
document.querySelector('#pick').onclick=()=>{stop();file.value='';file.click();};
file.onchange=async()=>{
  const image=file.files[0];if(!image)return;
  if(image.size>20*1024*1024){message.textContent='Ảnh tối đa 20 MB.';return;}
  try{
    const bitmap=await createImageBitmap(image);
    try{if(!await read(bitmap,bitmap.width,bitmap.height))message.textContent='Chưa tìm thấy QR. Hãy chọn ảnh rõ hơn.';}
    finally{bitmap.close();}
  }catch{message.textContent='Không đọc được ảnh. Hãy chọn ảnh khác.';}
};
document.querySelector('#stop').onclick=()=>send('cancel');
window.addEventListener('pagehide',stop);
setTimeout(()=>{if(!done)finish('Phiên đã hết hạn. Mở lại trình quét từ Swing.');},65000);
