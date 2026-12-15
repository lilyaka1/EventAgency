let access=localStorage.getItem("access"),refresh=localStorage.getItem("refresh");
let clients=[],eventsById=new Map();
const byId=id=>document.getElementById(id);
if(access)showApp();

async function api(url,options={}){
  let response=await authorizedFetch(url,options);
  if(response.status===401&&refresh){
    const renewed=await fetch("/api/auth/refresh",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({refreshToken:refresh})});
    if(renewed.ok){const data=await renewed.json();access=data.accessToken;refresh=data.refreshToken;localStorage.setItem("access",access);localStorage.setItem("refresh",refresh);response=await authorizedFetch(url,options)}
    else{localStorage.clear();access=null;refresh=null;byId("app").classList.add("hidden");byId("login").classList.remove("hidden");throw new Error("Сеанс истёк. Войдите снова.")}
  }
  if(!response.ok)throw new Error((await response.text())||`Ошибка ${response.status}`);
  return response.status===204?null:response.json();
}
function authorizedFetch(url,options){
  const headers={...(options.headers||{}),Authorization:"Bearer "+access};
  return fetch(url,{...options,headers});
}
async function login(){
  try{
    const response=await fetch("/api/auth/login",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({email:byId("email").value,password:byId("password").value})});
    if(!response.ok)throw new Error((await response.text())||"Не удалось войти");
    const data=await response.json();access=data.accessToken;refresh=data.refreshToken;
    localStorage.setItem("access",access);localStorage.setItem("refresh",refresh);await showApp();
  }catch(error){alert(error.message)}
}
async function showApp(){
  byId("login").classList.add("hidden");byId("app").classList.remove("hidden");
  try{clients=await api("/api/clients");byId("event-client").innerHTML=clients.map(c=>`<option value="${c.id}">${escapeHtml(c.name)}</option>`).join("");await loadEvents()}
  catch(error){alert("Не удалось загрузить данные: "+error.message)}
}
async function loadEvents(){
  const params=new URLSearchParams({q:byId("search").value,page:0,size:100});
  if(byId("archived").value)params.set("archived",byId("archived").value);
  try{
    const data=await api("/api/items?"+params);eventsById=new Map(data.content.map(e=>[e.id,e]));
    byId("rows").innerHTML=data.content.map(e=>`<tr><td>${escapeHtml(e.externalCode)}</td><td>${escapeHtml(e.title)}</td><td>${escapeHtml(e.eventType)}</td><td>${escapeHtml(e.eventStatus)}</td><td>${e.budget}</td><td>${escapeHtml(e.priority)}</td><td>${e.archived?"Да":"Нет"}</td><td class="actions">${e.archived?"":`<button onclick="editEvent('${e.id}')">Изменить</button><button onclick="archiveEvent('${e.id}')">В архив</button>`}</td></tr>`).join("");
  }catch(error){alert("Не удалось загрузить мероприятия: "+error.message)}
}
function newEvent(){
  byId("event-form").reset();byId("event-id").value="";byId("event-version").value="";byId("form-title").textContent="Новое мероприятие";
  byId("event-code").value="EV-"+Date.now();byId("event-date").value=new Date().toISOString().slice(0,10);byId("event-form").classList.remove("hidden");
}
function editEvent(id){
  const e=eventsById.get(id);if(!e)return;
  byId("event-id").value=e.id;byId("event-version").value=e.version;byId("event-code").value=e.externalCode;byId("event-client").value=e.clientId;
  byId("event-name").value=e.title;byId("event-type").value=e.eventType;byId("event-status").value=e.eventStatus;byId("event-date").value=e.eventDate;
  byId("event-budget").value=e.budget;byId("event-guests").value=e.guestCount;byId("event-paid").checked=e.paid;byId("event-description").value=e.description||"";
  byId("form-title").textContent="Изменить мероприятие";byId("event-form").classList.remove("hidden");byId("event-form").scrollIntoView({behavior:"smooth"});
}
async function saveEvent(event){
  event.preventDefault();const id=byId("event-id").value;
  const body={externalCode:byId("event-code").value,clientId:Number(byId("event-client").value),eventType:byId("event-type").value,eventStatus:byId("event-status").value,title:byId("event-name").value,eventDate:byId("event-date").value,budget:Number(byId("event-budget").value),guestCount:Number(byId("event-guests").value||0),paid:byId("event-paid").checked,description:byId("event-description").value||null,version:id?Number(byId("event-version").value):null,tags:null};
  try{await api(id?`/api/items/${id}`:"/api/items",{method:id?"PUT":"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify(body)});closeForm();await loadEvents()}
  catch(error){alert("Не удалось сохранить: "+error.message)}
}
async function archiveEvent(id){
  if(!confirm("Переместить мероприятие в архив?"))return;
  try{await api("/api/items/"+id,{method:"DELETE"});await loadEvents()}catch(error){alert("Не удалось архивировать: "+error.message)}
}
function closeForm(){byId("event-form").classList.add("hidden")}
function logout(){localStorage.clear();location.reload()}
function escapeHtml(value){return String(value??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
