const fs=require('fs');
const sup=(()=>{let p='';for(let i=0;i<=200;i++){const t=i/200*2*Math.PI,c=Math.cos(t),s=Math.sin(t);const x=54+36*Math.sign(c)*Math.pow(Math.abs(c),2/5),y=54+36*Math.sign(s)*Math.pow(Math.abs(s),2/5);p+=(i?'L':'M')+x.toFixed(2)+','+y.toFixed(2);}return p+'Z';})();
const cookie=(()=>{let p='';for(let i=0;i<=360;i++){const t=i/360*2*Math.PI,r=33.5+2.5*Math.cos(9*t);p+=(i?'L':'M')+(54+r*Math.cos(t)).toFixed(2)+','+(54+r*Math.sin(t)).toFixed(2);}return p+'Z';})();
const SHAPES={circle:'<circle cx="54" cy="54" r="36"/>',squircle:`<path d="${sup}"/>`,rounded:'<rect x="18" y="18" width="72" height="72" rx="17"/>',cookie:`<path d="${cookie}"/>`};

const OR='<defs><linearGradient id="Ao" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FFB547"/><stop offset="1" stop-color="#F2641C"/></linearGradient></defs>';
const page=(x,c,lc)=>`<rect x="${x}" y="27" width="38" height="54" rx="7" fill="${c}"/>`;
const lines=(x,c)=>`<rect x="${x+7}" y="53" width="24" height="4.2" rx="2.1" fill="${c}"/><rect x="${x+7}" y="61" width="24" height="4.2" rx="2.1" fill="${c}"/><rect x="${x+7}" y="69" width="15" height="4.2" rx="2.1" fill="${c}"/>`;
const bar=(x,c)=>`<rect x="${x-6}" y="36" width="34" height="9.5" rx="4.75" fill="${c}"/>`;
const barGap=(x)=>`<rect x="${x-8.5}" y="33.5" width="39" height="14.5" rx="7.25" fill="#000"/>`;
const rss=(cx,cy,c,w,r1,r2,dr)=>`<circle cx="${cx}" cy="${cy}" r="${dr}" fill="${c}"/><path d="M${cx},${cy-r1} A${r1},${r1} 0 0 1 ${cx+r1},${cy}" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round"/><path d="M${cx},${cy-r2} A${r2},${r2} 0 0 1 ${cx+r2},${cy}" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round"/>`;
const monoPage=(x,id,c,extra='')=>`<defs><mask id="${id}"><rect x="${x}" y="27" width="38" height="54" rx="7" fill="#fff"/>${barGap(x)}${lines(x,'#000')}${extra}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#${id})"/>${bar(x,c)}`;

const BGA=`<defs><linearGradient id="Ab" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2B62EE"/><stop offset="1" stop-color="#0B2577"/></linearGradient><radialGradient id="Ar" cx="0.32" cy="0.28" r="0.6"><stop offset="0" stop-color="#7FA6FF" stop-opacity=".35"/><stop offset="1" stop-color="#7FA6FF" stop-opacity="0"/></radialGradient></defs><rect width="108" height="108" fill="url(#Ab)"/><rect width="108" height="108" fill="url(#Ar)"/>`;
const BGO=`<defs><linearGradient id="Ob" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFAE45"/><stop offset="1" stop-color="#EE5A17"/></linearGradient></defs><rect width="108" height="108" fill="url(#Ob)"/>`;
const BGN=`<defs><linearGradient id="Nb" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#1B2440"/><stop offset="1" stop-color="#05070F"/></linearGradient></defs><rect width="108" height="108" fill="url(#Nb)"/>`;
const arc=(cx,cy,r,deg,c,w,op=1)=>{const t=deg*Math.PI/180,x=cx+r*Math.cos(t),y1=cy-r*Math.sin(t),y2=cy+r*Math.sin(t);return `<path d="M${x.toFixed(2)},${y1.toFixed(2)} A${r},${r} 0 0 1 ${x.toFixed(2)},${y2.toFixed(2)}" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round" opacity="${op}"/>`};
const pg=(x,c)=>`<rect x="${x}" y="27" width="38" height="54" rx="7" fill="${c}"/>`;
const ln=(x,c)=>`<rect x="${x+7}" y="53" width="24" height="4.2" rx="2.1" fill="${c}"/><rect x="${x+7}" y="61" width="24" height="4.2" rx="2.1" fill="${c}"/><rect x="${x+7}" y="69" width="15" height="4.2" rx="2.1" fill="${c}"/>`;
const br=(x,w,c)=>`<rect x="${x}" y="36" width="${w}" height="9.5" rx="4.75" fill="${c}"/>`;
const gap=(x,w)=>`<rect x="${x-2.5}" y="33.5" width="${w+5}" height="14.5" rx="7.25" fill="#000"/>`;
const mono=(id,px,bx,bw,lines,waves)=>c=>`<defs><mask id="${id}"><rect x="${px}" y="27" width="38" height="54" rx="7" fill="#fff"/>${gap(bx,bw)}${lines?ln(px,'#000'):''}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#${id})"/>${br(bx,bw,c)}${waves(c,1)}`;
const OG='<defs><linearGradient id="Ao" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FFB547"/><stop offset="1" stop-color="#F2641C"/></linearGradient></defs>';
const w0=(c,m)=>`<path d="M66,33.5 A9,9 0 0 1 66,48" fill="none" stroke="${c}" stroke-width="4.5" stroke-linecap="round"/><path d="M73,28 A16,16 0 0 1 73,53.5" fill="none" stroke="${c}" stroke-width="4.5" stroke-linecap="round"/>`;
const w1=(c,m,c2,c3)=>arc(58,40.75,10,42,c,4.2)+arc(58,40.75,17,42,m?c:(c2||'#FFBE7A'),4.2)+arc(58,40.75,24,42,m?c:(c3||'#FFDDB5'),4.2);
const w2=(c,m)=>arc(70,40.75,8,45,c,4.2)+arc(70,40.75,14.5,45,c,4.2);
const w4=(c,m)=>arc(58,40.75,10,42,c,4.2)+arc(58,40.75,17,42,c,4.2);
const wv=(cx,cy,rs,deg,cs,w)=>rs.map((r,i)=>arc(cx,cy,r,deg,cs[i],w)).join('');
const OW=['#FF9A3A','#FFBE7A','#FFDDB5'];
const lnB=(x,c)=>`<rect x="${x+7}" y="56" width="24" height="5.5" rx="2.75" fill="${c}"/><rect x="${x+7}" y="66" width="16" height="5.5" rx="2.75" fill="${c}"/>`;
const mk=(id,px,bx,bw,by,bh,lines,waves)=>c=>`<defs><mask id="${id}"><rect x="${px}" y="27" width="38" height="54" rx="7" fill="#fff"/><rect x="${bx-2.5}" y="${by-2.5}" width="${bw+5}" height="${bh+5}" rx="${(bh+5)/2}" fill="#000"/>${lines(px,'#000')}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#${id})"/><rect x="${bx}" y="${by}" width="${bw}" height="${bh}" rx="${bh/2}" fill="${c}"/>${waves(c)}`;
const LIGHT=`<defs><linearGradient id="Lb" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#E6EDFF"/><stop offset="1" stop-color="#BFD0FF"/></linearGradient></defs><rect width="108" height="108" fill="url(#Lb)"/>`;
const SHEEN=`<path d="M0,0 L80,0 L40,60 L0,60 Z" fill="#FFFFFF" opacity=".10"/>`;
const wA=c=>wv(58,40.75,[10,17,24],42,c?[c,c,c]:OW,4.2);
const SHEENL=`<path d="M0,0 L80,0 L40,60 L0,60 Z" fill="#FFFFFF" opacity=".35"/>`;
const bold=(pageExtra,shadow,lc,wc)=>OG+shadow+pg(26,'#FFFFFF')+pageExtra+`<rect x="19" y="35" width="36" height="12" rx="6" fill="url(#Ao)"/>`+lnB(26,lc)+wv(58,41,[10.5,19],45,wc,5.6);
const bm=id=>mk(id,26,19,36,35,12,lnB,c=>wv(58,41,[10.5,19],45,[c,c],5.6));
const OUT=`<rect x="26" y="27" width="38" height="54" rx="7" fill="none" stroke="#2B62EE" stroke-width="2"/>`;
const tilt=(deg,inner)=>`<g transform="rotate(${deg} 45 54)">${inner}</g>`;
const pageB=(lc)=>`<rect x="27.5" y="29.5" width="38" height="54" rx="7" fill="#06154A" opacity=".3"/>`+pg(26,'#FFFFFF')+`<rect x="19" y="35" width="36" height="12" rx="6" fill="url(#Ao)"/>`+lnB(26,lc);
const mT=(id,deg,waves)=>c=>tilt(deg,mk(id,26,19,36,35,12,lnB,()=>'')(c))+waves(c);
const W2=c=>wv(58,41,[10.5,19],45,c?[c,c]:['#FF9A3A','#FFC690'],5.6);
const W3=c=>wv(58,41,[10,17,24],42,c?[c,c,c]:['#FF9A3A','#FFBE7A','#FFDDB5'],5);
const pageC=(pc,lc)=>`<rect x="27.5" y="29.5" width="38" height="54" rx="7" fill="#06154A" opacity=".3"/>`+pg(26,pc)+`<rect x="19" y="35" width="36" height="12" rx="6" fill="url(#Ao)"/>`+lnB(26,lc);
const BACK=`<g transform="rotate(8 45 54)"><rect x="31" y="27" width="38" height="54" rx="7" fill="#9DB8FF"/></g>`;
const SHEENN=`<path d="M0,0 L80,0 L40,60 L0,60 Z" fill="#FFFFFF" opacity=".06"/>`;
const backP=c=>`<g transform="rotate(4 45 54)"><rect x="22" y="31" width="38" height="52" rx="7" fill="${c}"/></g>`;
const WW=wv(58,41,[10.5,19],45,['#FFFFFF','#9DB8FF'],5.6);
const fgX=(bc)=>OG+backP(bc)+tilt(-7,pageC('#FFF4E4','#C9B9A0'))+WW;
const bp=(deg,x,y,c,extra='')=>`<g transform="rotate(${deg} 45 54)"><rect x="${x}" y="${y}" width="38" height="52" rx="7" fill="${c}"/>${extra}</g>`;
const front=()=>tilt(-7,pageC('#FFF4E4','#C9B9A0'));
const VIOLET=`<defs><linearGradient id="Vb" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4B3FE0"/><stop offset="1" stop-color="#1A1266"/></linearGradient></defs><rect width="108" height="108" fill="url(#Vb)"/>`;
const backLines=`<rect x="25" y="58" width="9" height="3.6" rx="1.8" fill="#6F8FE6"/><rect x="25" y="65" width="9" height="3.6" rx="1.8" fill="#6F8FE6"/><rect x="25" y="72" width="9" height="3.6" rx="1.8" fill="#6F8FE6"/>`;
const BL=(x)=>`<rect x="${x}" y="58" width="9" height="3.6" rx="1.8" fill="#6F8FE6"/><rect x="${x}" y="65" width="9" height="3.6" rx="1.8" fill="#6F8FE6"/><rect x="${x}" y="72" width="9" height="3.6" rx="1.8" fill="#6F8FE6"/>`;
const WOW=wv(58,41,[10.5,19],45,['#FF9A3A','#FFFFFF'],5.6);
const DX=6, DY=-1.5;
const sh=x=>`<g transform="translate(${DX} ${DY})">${x}</g>`;
const fanA=(c1,c2,l1,l2)=>bp(12,20,33,c1,l1)+bp(4,22,31,c2,l2);
const TILE=(id,c1,c2)=>`<defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${c1}"/><stop offset="1" stop-color="${c2}"/></linearGradient></defs><rect width="108" height="108" fill="url(#${id})"/>`;
const nightFg=(b1,b2,lc)=>OG+sh(fanA(b1,b2,'',BL(25).replace(/#6F8FE6/g,lc))+front()+WOW);
const TXT=(x,y,fs,c)=>`<text x="${x}" y="${y}" font-family="Inter" font-weight="800" font-size="${fs}" letter-spacing="0.2" text-anchor="middle" fill="${c}">Lede</text>`;
const frontT=(big)=>tilt(-7,`<rect x="27.5" y="29.5" width="38" height="54" rx="7" fill="#06154A" opacity=".3"/>`+pg(26,'#FFF4E4')+(big?`<rect x="17" y="34" width="42" height="15" rx="7.5" fill="url(#Ao)"/>`+TXT(38,45.2,11,'#FFFFFF'):`<rect x="19" y="35" width="36" height="12" rx="6" fill="url(#Ao)"/>`+TXT(37,44.3,8.6,'#FFFFFF'))+lnB(26,'#C9B9A0').replace(/y="56"/,big?'y="57"':'y="56"'));
const monoT=(id,big)=>c=>sh(tilt(-7,`<defs><mask id="${id}"><rect x="26" y="27" width="38" height="54" rx="7" fill="#fff"/>${big?'<rect x="14.5" y="31.5" width="47" height="20" rx="10" fill="#000"/><rect x="17" y="34" width="42" height="15" rx="7.5" fill="#fff"/>'+TXT(38,45.2,11,'#000'):'<rect x="16.5" y="32.5" width="41" height="17" rx="8.5" fill="#000"/><rect x="19" y="35" width="36" height="12" rx="6" fill="#fff"/>'+TXT(37,44.3,8.6,'#000')}${lnB(26,'#000')}</mask><mask id="${id}b"><rect width="108" height="108" fill="#fff"/>${big?TXT(38,45.2,11,'#000'):TXT(37,44.3,8.6,'#000')}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#${id})"/>${big?'<rect x="17" y="34" width="42" height="15" rx="7.5"':'<rect x="19" y="35" width="36" height="12" rx="6"'} fill="${c}" mask="url(#${id}b)"/>`)+W2(c));
const dayF=big=>OG+sh(fanA('#6F95F5','#C3D3FF','',BL(25))+frontT(big)+WOW);
const vioF=big=>OG+sh(fanA('#7A5BE0','#B9A6F5','',BL(25).replace(/#6F8FE6/g,'#6E52D6'))+frontT(big)+WOW);
const VT=TILE('Pb','#4A2A9A','#170B40')+SHEENN;
const star=(cx,cy,r,c)=>`<path d="M${cx},${cy-r} Q${cx+r*0.15},${cy-r*0.15} ${cx+r},${cy} Q${cx+r*0.15},${cy+r*0.15} ${cx},${cy+r} Q${cx-r*0.15},${cy+r*0.15} ${cx-r},${cy} Q${cx-r*0.15},${cy-r*0.15} ${cx},${cy-r} Z" fill="${c}"/>`;
const GOLD='#FFE59A';
const GL={
S:c=>star(37,41.5,6.2,c)+star(44.5,37.8,2.6,c),
T:c=>star(36,42,5.6,c)+star(43.2,37.6,2.4,c)+star(44,45.6,1.9,c),
O:c=>star(38,41.5,7,c),
E:c=>star(52,41.5,5.2,c==='#FFFFFF'?GOLD:c),
Y:c=>star(37,41.5,6.2,c==='#FFFFFF'?GOLD:c)+star(44.5,37.8,2.6,c==='#FFFFFF'?GOLD:c),
X:c=>star(37,41.5,6.2,c)+star(44.5,37.8,2.6,c),
R:c=>star(46,41.8,4.8,c)+star(51,38.4,2.1,c)+star(51.4,45.2,1.7,c),
RG:c=>GL.R(c==='#FFFFFF'?GOLD:c),
Lf:c=>star(24.5,42,4.8,c)+star(30,38.2,2.1,c)+star(30.6,45.4,1.7,c),
RB:c=>star(45,41.8,5.4,c)+star(51.2,38,2.4,c)+star(51.6,45.6,2,c),
MX:c=>star(46,41.8,4.8,c==='#FFFFFF'?GOLD:c)+star(51,38.4,2.1,c)+star(51.4,45.2,1.7,c),
MX2:c=>star(46,41.8,4.8,c==='#FFFFFF'?'#FFF2C2':c)+star(51,38.4,2.1,c)+star(51.4,45.2,1.7,c),
RBG:c=>GL.RB(c==='#FFFFFF'?GOLD:c)
};
const frontG=(g)=>tilt(-7,`<rect x="27.5" y="29.5" width="38" height="54" rx="7" fill="#06154A" opacity=".3"/>`+pg(26,'#FFF4E4')+`<rect x="17" y="34" width="42" height="15" rx="7.5" fill="url(#Ao)"/>`+GL[g]('#FFFFFF')+lnB(26,'#C9B9A0').replace(/y="56"/,'y="57"'));
const monoG=(id,g)=>c=>sh(tilt(-7,`<defs><mask id="${id}"><rect x="26" y="27" width="38" height="54" rx="7" fill="#fff"/><rect x="14.5" y="31.5" width="47" height="20" rx="10" fill="#000"/><rect x="17" y="34" width="42" height="15" rx="7.5" fill="#fff"/>${GL[g]('#000')}${lnB(26,'#000')}</mask><mask id="${id}b"><rect width="108" height="108" fill="#fff"/>${GL[g]('#000')}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#${id})"/><rect x="17" y="34" width="42" height="15" rx="7.5" fill="${c}" mask="url(#${id}b)"/>`)+W2(c));
const dayG=g=>OG+sh(fanA('#6F95F5','#C3D3FF','',BL(25))+frontG(g)+WOW);
const vioG=g=>OG+sh(fanA('#7A5BE0','#B9A6F5','',BL(25).replace(/#6F8FE6/g,'#6E52D6'))+frontG(g)+WOW);
const EXTRA=c=>star(21,27,4.2,c)+star(29,21.5,2,c);
const O={
A:{name:'Big gold + two small white',note:'Big sparkle in soft gold, the two small ones white.',bg:BGA+SHEEN,fg:dayG('MX'),mono:monoG('Am','MX'),night:vioG('MX')},
B:{name:'Big pale gold + two small white',note:'A lighter gold, a bit more contrast on the orange.',bg:BGA+SHEEN,fg:dayG('MX2'),mono:monoG('Bm','MX2'),night:vioG('MX2')}
};
let uid=0;const G=x=>`<g transform="translate(54 54) scale(0.8) translate(-54 -54)">${x}</g>`;
function icon(k,shape,size,mode){const o=O[k];const id='c'+(uid++);let body;
 if(mode==='light')body=`<rect width="108" height="108" fill="#DCE2FF"/>`+G(o.mono('#24305E')).replace(/id="(\w+)"/g,`id="$1${id}"`).replace(/url\(#(\w+)\)/g,`url(#$1${id})`);
 else if(mode==='dark')body=`<rect width="108" height="108" fill="#232838"/>`+G(o.mono('#C2CBFF')).replace(/id="(\w+)"/g,`id="$1${id}"`).replace(/url\(#(\w+)\)/g,`url(#$1${id})`);
 else if(mode==='night')body=(VT+G(o.night)).replace(/id="(\w+)"/g,`id="$1${id}"`).replace(/url\(#(\w+)\)/g,`url(#$1${id})`);
 else body=(o.bg+G(o.fg)).replace(/id="(\w+)"/g,`id="$1${id}"`).replace(/url\(#(\w+)\)/g,`url(#$1${id})`);
 return `<svg width="${size}" height="${size}" viewBox="18 18 72 72"><defs><clipPath id="s${id}">${SHAPES[shape]}</clipPath></defs><g clip-path="url(#s${id})">${body}</g></svg>`;}
function layers(k){const o=O[k];return `<svg width="150" height="150" viewBox="0 0 108 108">${o.bg+G(o.fg)}<rect x="0.5" y="0.5" width="107" height="107" fill="none" stroke="#fff" stroke-opacity=".5" stroke-dasharray="2 2"/><circle cx="54" cy="54" r="33" fill="none" stroke="#fff" stroke-opacity=".8" stroke-dasharray="2 2"/><rect x="18" y="18" width="72" height="72" fill="none" stroke="#fff" stroke-opacity=".5"/></svg>`.replace(/id="(\w+)"/g,`id="$1L${k}"`).replace(/url\(#(\w+)\)/g,`url(#$1L${k})`);}

const sup2=sup;
const ph=(c,g,l)=>`<div class="app"><svg width="52" height="52" viewBox="18 18 72 72"><path d="${sup}" fill="${c}"/>${g}</svg><span>${l}</span></div>`;
const others=[ph('#E8EAF0','<circle cx="54" cy="54" r="15" fill="none" stroke="#555" stroke-width="4"/>','Clock'),ph('#3DAA6B','<rect x="38" y="42" width="32" height="24" rx="5" fill="#fff"/>','Camera'),ph('#FFD54A','<rect x="40" y="38" width="28" height="32" rx="4" fill="#fff"/>','Notes')];
let cards='';
for(const k of 'AB'){const o=O[k];
cards+=`<section><h2>${o.name}</h2><p>${o.note}</p><div class="big">${icon(k,'squircle',120)}<div class="col">${icon(k,'circle',56)}${icon(k,'cookie',56)}</div><div class="col">${icon(k,'circle',56,'light')}${icon(k,'circle',56,'dark')}</div><div class="col sm">${icon(k,'squircle',32)}${icon(k,'squircle',22)}</div>${icon(k,'squircle',120,'night')}</div>
<div style="display:flex;gap:10px"><div class="home wall1" style="flex:1">${others[0]}<div class="app">${icon(k,'squircle',52)}<span>Lede</span></div>${others[1]}</div><div class="home wall2" style="flex:1">${others[0]}<div class="app">${icon(k,'squircle',52,'night')}<span>Lede</span></div>${others[1]}</div></div></section>`;}
fs.writeFileSync('sheet21.html',`<!doctype html><html><head><style>body{margin:0;background:#F1F3F8;font-family:Inter,sans-serif;color:#1b1f2a;padding:28px 32px;width:1180px}h1{font-size:26px;margin:0 0 4px}.sub{color:#5a6275;margin:0 0 18px;font-size:15px}.grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}section{background:#fff;border-radius:20px;padding:16px 18px}h2{margin:0;font-size:18px}section p{margin:4px 0 12px;color:#5a6275;font-size:13px;min-height:34px}.big{display:flex;gap:12px;align-items:center}.col{display:flex;flex-direction:column;gap:8px;align-items:center}.home{margin-top:14px;border-radius:14px;padding:12px 6px 10px;display:flex;justify-content:space-around}.wall1{background:linear-gradient(135deg,#8FA8E8,#D9B8D9 60%,#F4D3B5)}.wall2{background:linear-gradient(135deg,#141A2B,#2A2140)}.app{display:flex;flex-direction:column;align-items:center;gap:5px}.app span{font-size:11px;color:#fff;text-shadow:0 1px 3px #000c}</style></head><body><h1>Lede icon: big gold sparkle + two small white</h1><p class="sub">Each card: launcher icon, circle and Android 16 cookie shapes, themed icon (light / dark), small sizes, and a home-screen row.</p><div class="grid">${cards}</div></body></html>`);
// themed icon variants with the back pages
const W=(b)=>`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108">${b}</svg>`;
const frontRect=(ex,fill)=>`<g transform="rotate(-7 45 54)"><rect x="${26-ex}" y="${27-ex}" width="${38+2*ex}" height="${54+2*ex}" rx="${7+ex}" fill="${fill}"/></g>`;
const backs=(op1,op2,lines)=>`<g transform="rotate(12 45 54)"><rect x="20" y="33" width="38" height="52" rx="7" fill="#fff" opacity="${op1}"/></g><g transform="rotate(4 45 54)"><rect x="22" y="31" width="38" height="52" rx="7" fill="#fff" opacity="${op2}"/>${lines}</g>`;
const gapB=`<g transform="rotate(4 45 54)"><rect x="19.5" y="28.5" width="43" height="57" rx="9.5" fill="#000"/></g>`;
const BLk=BL(25).replace(/#6F8FE6/g,'#000');
// variant: solid pages separated by gaps
const solid=c=>`<defs><mask id="ms"><g transform="rotate(12 45 54)"><rect x="20" y="33" width="38" height="52" rx="7" fill="#fff"/></g>${gapB}<g transform="rotate(4 45 54)"><rect x="22" y="31" width="38" height="52" rx="7" fill="#fff"/>${BLk}</g>${frontRect(2.5,'#000')}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#ms)"/>`;
const faded=c=>`<defs><mask id="mf"><g transform="rotate(12 45 54)"><rect x="20" y="33" width="38" height="52" rx="7" fill="#fff" opacity=".35"/></g><g transform="rotate(4 45 54)"><rect x="22" y="31" width="38" height="52" rx="7" fill="#000"/><rect x="22" y="31" width="38" height="52" rx="7" fill="#fff" opacity=".6"/>${BLk}</g>${frontRect(2.5,'#000')}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#mf)"/>`;
const outline=c=>`<defs><mask id="mo"><g transform="rotate(12 45 54)"><rect x="21.2" y="34.2" width="35.6" height="49.6" rx="5.8" fill="none" stroke="#fff" stroke-width="2.4"/></g><g transform="rotate(4 45 54)"><rect x="22" y="31" width="38" height="52" rx="7" fill="#000"/><rect x="23.2" y="32.2" width="35.6" height="49.6" rx="5.8" fill="none" stroke="#fff" stroke-width="2.4"/>${BL(25).replace(/#6F8FE6/g,'#fff')}</g>${frontRect(2.5,'#000')}</mask></defs><rect width="108" height="108" fill="${c}" mask="url(#mo)"/>`;
const mono2=(id,back)=>c=>G(sh(back(c))+monoG(id,'MX2')(c).replace(/^<g transform="translate\(6 -1.5\)">/,'<g>'));
fs.mkdirSync('mv',{recursive:true});
for(const [n,f] of [['solid',solid],['faded',faded],['outline',outline],['now',null]]){
 const body=f?G(sh(f('#FFFFFF')))+G(monoG('M'+n,'MX2')('#FFFFFF')):G(monoG('Mnow','MX2')('#FFFFFF'));
 fs.writeFileSync(`mv/${n}.svg`,W(body));
}
