let access=localStorage.getItem("access"),refresh=localStorage.getItem("refresh");
if(access)showApp();
async function login(){const r=await fetch("/api/auth/login",{method:"POST",headers:{'Content-Type':'application/json'},body:JSON.stringify({email:email.value,password:password.value})});if(!r.ok){alert(await r.text());return}const d=await r.json();access=d.accessToken;refresh=d.refreshToken;localStorage.setItem("access",access);localStorage.setItem("refresh",refresh);showApp()}
function showApp(){loginSection=document.getElementById("login");loginSection.classList.add("hidden");document.getElementById("app").classList.remove("hidden");loadEvents()}
async function loadEvents(){const p=new URLSearchParams({q:search.value,page:0,size:20});if(archived.value)p.set("archived",archived.value);const r=await fetch("/api/items?"+p,{headers:{Authorization:"Bearer "+access}});if(!r.ok)return;const d=await r.json();rows.innerHTML=d.content.map(e=>`<tr><td>${e.externalCode}</td><td>${e.title}</td><td>${e.eventType}</td><td>${e.eventStatus}</td><td>${e.budget}</td><td>${e.priority}</td><td>${e.archived?"Да":"Нет"}</td></tr>`).join("")}
function logout(){localStorage.clear();location.reload()}
