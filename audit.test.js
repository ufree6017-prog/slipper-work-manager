const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const html = fs.readFileSync(path.join(__dirname, '..', 'index.html'), 'utf8');
let js = html.split('<script>')[1].split('</script>')[0];
js = js.replace("document.querySelectorAll('.tab').forEach(b=>b.addEventListener('click',()=>setPage(b.dataset.page)));", '');
js = js.replace("render();if('serviceWorker'in navigator)window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));", '');
const store = {};
const elements = {};
const alerts = [];
let importedText = '';
class FakeFileReader { readAsText() { this.result = importedText; this.onload(); } }
const context = {
  console, Date, Math, Number, String, Array, Object, JSON, Set, RegExp, Error, Intl, Blob,
  FileReader: FakeFileReader, crypto: require('node:crypto').webcrypto, globalThis: null,
  localStorage: { getItem: key => store[key] || null, setItem: (key, value) => { store[key] = value; } },
  document: {
    querySelectorAll: () => [],
    getElementById: id => elements[id] || (elements[id] = { textContent: '', innerHTML: '', files: [] })
  },
  alert: message => alerts.push(String(message)), confirm: () => true, window: {}
};
context.globalThis = context;
vm.createContext(context);
vm.runInContext(js, context);
const result = vm.runInContext(`(() => {
  const c = {id:'c1',number:1,startedAt:'2026-12-10',workerRate:2,brotherRate:.75,status:'active',closedAt:null,sessions:[{id:'s1',date:'2026-12-10',endedAt:null,sacks:[
    {id:'a1',number:1,color:'Black',pairs:100,completed:true,completedAt:'2026-12-10',sessionDate:'2026-12-10'},
    {id:'a2',number:2,color:'Red',pairs:400,completed:true,completedAt:'2026-12-10',sessionDate:'2026-12-10'}
  ]}],payments:[]};
  db.cycles=[c];db.currentCycleId='c1';db.currentSessionId='s1';
  const initial=sums(c);
  if(initial.pairs!==500||initial.gross!==1000||initial.brother!==375||initial.net!==625||initial.outstanding!==1000) throw Error('500-pair financial test failed');
  c.payments.push({id:'p1',amount:400,date:'2026-12-10',note:''});
  if(sums(c).outstanding!==600) throw Error('Partial payment test failed');
  if(!validateDatabase(db)) throw Error('Valid data rejected');
  const duplicate=JSON.parse(JSON.stringify(db));duplicate.cycles[0].sessions[0].sacks[1].id='a1';if(validateDatabase(duplicate))throw Error('Duplicate IDs accepted');
  const unsafe=JSON.parse(JSON.stringify(db));unsafe.cycles[0].sessions[0].sacks[0].id=\"bad');alert(1);//\";if(validateDatabase(unsafe))throw Error('Unsafe ID accepted');
  const badColor=JSON.parse(JSON.stringify(db));badColor.cycles[0].sessions[0].sacks[0].color='<img src=x onerror=alert(1)>';if(validateDatabase(badColor))throw Error('Markup colour accepted');
  const badDate=JSON.parse(JSON.stringify(db));badDate.cycles[0].startedAt='2026-02-31';if(validateDatabase(badDate))throw Error('Invalid date accepted');
  if(!validDate('2026-12-10'))throw Error('Local date incorrectly rejected');
  const advance=JSON.parse(JSON.stringify(db));advance.cycles[0].payments[0].amount=1200;if(!validateDatabase(advance)||sums(advance.cycles[0]).outstanding!==0||sums(advance.cycles[0]).overpaid!==200)throw Error('Advance-payment handling failed');
  return {pairs:initial.pairs,workerEarnings:initial.gross,brotherPayable:initial.brother,netEarnings:initial.net,outstandingBeforePayment:initial.outstanding,outstandingAfter400Payment:sums(c).outstanding,backupValidation:'passed',injectionAndDataValidation:'passed',advancePaymentHandling:'passed'};
})()`, context);

(async () => {
  let exported = null;
  vm.runInContext('download = (blob, name) => { globalThis.__lastExport = {blob, name}; }', context);
  vm.runInContext('exportJSON()', context);
  exported = context.__lastExport;
  const backup = JSON.parse(await exported.blob.text());
  if (exported.name.indexOf('work-manager-backup-') !== 0 || !context.validateDatabase) throw new Error('JSON export failed');
  vm.runInContext('exportCSV()', context);
  const csv = await context.__lastExport.blob.text();
  if (!csv.includes('Worker Earnings') || !csv.includes('\"200\"') || !csv.includes('\"75\"') || (csv.match(/\"PAYMENT\"/g) || []).length !== 1) throw new Error('CSV export failed or duplicated manufacturer payments');

  // Invalid import must leave existing data intact.
  const before = vm.runInContext('JSON.stringify(db)', context);
  const damaged = JSON.parse(JSON.stringify(backup));
  damaged.cycles[0].sessions[0].sacks[0].pairs = -5;
  importedText = JSON.stringify(damaged);
  elements.importFile = { files: [{ size: importedText.length }] };
  vm.runInContext('importJSON()', context);
  const after = vm.runInContext('JSON.stringify(db)', context);
  if (before !== after) throw new Error('Invalid import changed existing data');

  console.log(JSON.stringify({...result, jsonExport:'passed', csvExport:'passed', invalidImportPreservesExistingData:'passed'}, null, 2));
})().catch(e => { console.error(e); process.exitCode = 1; });
