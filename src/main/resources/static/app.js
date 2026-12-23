const el = id => document.getElementById(id);
const money = n => (n / 100).toLocaleString('en-IN', {style:'currency',currency:'INR'});
let page = 0, selected = null, original = null;

async function api(path,method='GET',body) {
  const response = await fetch('/api/'+path,{method,headers:{'Content-Type':'application/json'},body});
  if(response.status===204) return;
  const data = await response.json();
  if(!response.ok) throw Error(data.message || 'Could not complete the request.');
  return data;
}

async function perform(action) {
  el('panel').disabled = true;
  el('notice').textContent = '';
  try { await action(); }
  catch(error) { el('notice').textContent = error.message; }
  finally { el('panel').disabled = false; }
}

function display({firstDifference,steps}) {
  const last = steps.at(-1);
  el('naive').textContent = money(last.naive);
  el('guarded').textContent = money(last.guarded);
  el('delta').textContent = money(last.naive-last.guarded);
  el('status').textContent = firstDifference
    ? 'First difference at step '+firstDifference+' · '+steps[firstDifference-1].decision.replace('_',' ')
    : 'Both policies agree on all steps.';
  el('steps').replaceChildren();
  for(const s of steps){
    const row = el('steps').insertRow();
    if(s.position===firstDifference) row.className='hot';
    for(const v of [s.position,s.event.deliveryId,s.event.refundId,money(s.event.paise),
        s.decision,s.originalPosition??'—',money(s.naive),money(s.guarded)])
      row.insertCell().textContent=v;
  }
  el('isolate').disabled = !firstDifference || original!==null;
}

function select(item) {
  selected = item?.id ?? null;
  el('manage').hidden = !item;
  el('selected').textContent = 'Replay #'+selected;
  el('title').value = item?.title || '';
  for(const btn of el('list').children)
    btn.classList.toggle('selected',btn.dataset.id===String(selected));
}

function edit(trace,custom=true) {
  if(trace) el('trace').value = JSON.stringify(trace,null,2);
  if(custom) el('scenario').selectedIndex=4;
  select(null);
  original=null;
  el('undo').hidden=true;
  el('isolate').disabled=true;
  el('status').textContent='Run replay to see results.';
  el('steps').replaceChildren();
  for(const key of ['naive','guarded','delta']) el(key).textContent='—';
}

async function replay() {
  display(await api('replay','POST',el('trace').value));
}

async function example() {
  const i=el('scenario').selectedIndex;
  const events=[['R1',40000],['R2',20000],...[[['R1',40000]],[],[['R1',45000]],[['R3',50000]]][i]]
    .map(([refundId,paise],j)=>({deliveryId:'D'+(j+1),refundId,paise}));
  edit({captured:100000,events},false);
  await replay();
}

async function historyPage(index) {
  const {items,hasNext}=await api('incidents?page='+index);
  if(index && !items.length) return historyPage(index-1);
  page=index;
  el('list').replaceChildren();
  if(!items.length) el('list').textContent='Save a copy to replay it after a restart.';
  for(const item of items) {
    const btn=document.createElement('button');
    btn.dataset.id=item.id;
    btn.textContent='#'+item.id+'   '+item.title+'   ·   Paid '+money(item.captured);
    if(item.id===selected) btn.className='selected';
    btn.onclick=()=>perform(async()=>{
      const saved=await api('incidents/'+item.id);
      edit(saved.trace);
      display(saved.report);
      select(saved);
    });
    el('list').append(btn);
  }
  el('page').textContent='Page '+(page+1);
  el('prev').disabled=!page;
  el('next').disabled=!hasNext;
}

el('trace').oninput=()=>edit();
el('scenario').onchange=()=>perform(example);
el('run').onclick=()=>perform(replay);
el('isolate').onclick=()=>perform(async()=>{
  const full=el('trace').value;
  const trace=await api('isolate','POST',full);
  edit(trace);
  original=full;
  el('undo').hidden=false;
  await replay();
  el('status').textContent+=' · Isolated '+trace.events.length+' of '+JSON.parse(full).events.length+' deliveries';
});
el('undo').onclick=()=>perform(async()=>{edit(JSON.parse(original));await replay();});
el('save').onclick=()=>perform(async()=>{
  const saved=await api('incidents','POST',el('trace').value);
  display(saved.report);
  select(saved);
  await historyPage(0);
  el('status').textContent+=' · Saved #'+saved.id;
});
el('rename').onclick=()=>perform(async()=>{
  select(await api('incidents/'+selected,'PATCH',JSON.stringify({title:el('title').value})));
  await historyPage(page);
});
el('remove').onclick=()=>perform(async()=>{
  if(!confirm('Delete saved replay #'+selected+' and its deliveries?')) return;
  await api('incidents/'+selected,'DELETE');
  select(null);
  await historyPage(page);
  el('status').textContent='Saved copy deleted. Current trace remains in the editor.';
});
el('prev').onclick=()=>perform(()=>historyPage(page-1));
el('next').onclick=()=>perform(()=>historyPage(page+1));
perform(async()=>{await example();await historyPage(0);});
