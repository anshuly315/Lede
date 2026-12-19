// node render_png.js <svg> <size> <out.png>   (transparent background)
const {chromium}=require('playwright');const fs=require('fs');
(async()=>{const [svg,size,out]=process.argv.slice(2);const s=+size;const b=await chromium.launch();const p=await b.newPage({viewport:{width:s,height:s}});
await p.setContent(`<html><body style="margin:0;background:transparent">${fs.readFileSync(svg,'utf8').replace('width="108" height="108"',`width="${s}" height="${s}"`)}</body></html>`);
await p.screenshot({path:out,omitBackground:true,clip:{x:0,y:0,width:s,height:s}});await b.close();})();
