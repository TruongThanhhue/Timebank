// Rebuild only vendor assets. Application markup and logic live in Spring's static directory.
const fs = require('node:fs');
const path = require('node:path');
const {execFileSync} = require('node:child_process');
const root = path.resolve(__dirname, '../src/main/resources/static');
const out = path.join(root, 'assets');
const modules = path.dirname(path.dirname(require.resolve('tailwindcss/package.json')));
fs.mkdirSync(path.join(out, 'images'), {recursive: true});
fs.mkdirSync(path.join(out, 'files'), {recursive: true});
function copy(from,to) {
  fs.copyFileSync(path.join(modules, from), path.join(out,to));
}
copy('lucide/dist/umd/lucide.min.js','lucide.min.js');
copy('leaflet/dist/leaflet.js','leaflet.js');
copy('leaflet/dist/leaflet.css','leaflet.css');
for (const file of fs.readdirSync(path.join(modules,'leaflet/dist/images'))) {
  copy('leaflet/dist/images/'+file,'images/'+file);
}
let fonts = '';
for (const weight of [400,500,600,700,800]) {
  const source = '@fontsource/be-vietnam-pro/';
  fonts += fs.readFileSync(path.join(modules,source,weight+'.css'),'utf8')
    .replace(/, url\(.+?\.woff\) format\('woff'\)/g, '');
  for (const range of ['vietnamese','latin-ext','latin']) {
    const file = 'files/be-vietnam-pro-'+range+'-'+weight+'-normal.woff2';
    copy(source+file, file);
  }
}
fs.writeFileSync(path.join(out,'fonts.css'),fonts);
for (const pkg of ['leaflet','lucide','tailwindcss','@fontsource/be-vietnam-pro']) {
  copy(pkg+'/LICENSE',path.basename(pkg)+'-LICENSE.txt');
}
execFileSync(process.execPath,[require.resolve('tailwindcss/lib/cli.js'),
  '-c','tailwind.config.cjs','--minify','-o',path.join(out,'tailwind.css')],
  {cwd:__dirname, stdio:'inherit'});
