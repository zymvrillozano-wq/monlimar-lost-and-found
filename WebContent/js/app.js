// app.js - SPLIT from Java StringBuilder + inline <script> in buildPage()
// Original JS was: FileReader -> dataURL -> #imageData + #imagePreview
// This file now does: login, search, render, add, claim - by calling Java API /api/items, /api/add, /api/claim

let state = { role: "", name: "", id: "" };

function login() {
  const role = document.getElementById('role').value;
  const name = document.getElementById('name').value.trim();
  const id = document.getElementById('id').value.trim();
  // Original loginPage() had no validation - we keep it simple, just require name
  if (!name) { alert('Enter Name'); return; }
  state = { role, name, id };
  document.getElementById('loginSection').style.display = 'none';
  document.getElementById('mainSection').style.display = 'block';
  document.getElementById('logoutBtn').style.display = 'inline';
  document.getElementById('loggedInLine').textContent = 'Logged in as: ' + role + ' - ' + name + ' (' + id + ')';
  document.getElementById('addSection').style.display = (role === 'Employee') ? 'block' : 'none';
  loadItems();
}

function logout() {
  state = { role: "", name: "", id: "" };
  document.getElementById('loginSection').style.display = 'block';
  document.getElementById('mainSection').style.display = 'none';
  document.getElementById('logoutBtn').style.display = 'none';
  document.getElementById('loggedInLine').textContent = 'Not logged in';
}

function showAll() {
  document.getElementById('search').value = '';
  loadItems();
}

async function loadItems() {
  const key = document.getElementById('search').value || '';
  const res = await fetch('/api/items?search=' + encodeURIComponent(key));
  const items = await res.json();
  const list = document.getElementById('itemsList');
  const noMatch = document.getElementById('noMatch');
  if (items.length === 0) {
    list.innerHTML = '';
    noMatch.style.display = 'block';
    return;
  }
  noMatch.style.display = 'none';
  list.innerHTML = items.map((it, idx) => {
    const status = it.claimed ? 'CLAIMED' : 'UNCLAIMED';
    const badgeCls = it.claimed ? 'claimed' : 'unclaimed';
    const claimBtn = (!it.claimed && state.role === 'Employee')
      ? ' <button class="claim-link" onclick="claimItem(' + it.index + ')">[Mark as Claimed]</button>' : '';
    const img = it.imageData ? '<img src="' + it.imageData + '">' : '';
    return '<div class="item"><span class="badge ' + badgeCls + '">[' + status + ']</span><b>' + escapeHtml(it.name) + '</b> (' + escapeHtml(it.category) + ') - '
      + escapeHtml(it.description) + ' | Found: ' + escapeHtml(it.dateFound) + claimBtn + img + '</div>';
  }).join('');
}

async function claimItem(num) {
  await fetch('/api/claim', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: 'num=' + num + '&role=' + encodeURIComponent(state.role) + '&name=' + encodeURIComponent(state.name) + '&id=' + encodeURIComponent(state.id)
  });
  loadItems();
}

async function addItem() {
  const name2 = document.getElementById('name2').value.trim();
  const category = document.getElementById('category').value;
  const description = document.getElementById('description').value;
  const date = document.getElementById('date').value;
  const image = document.getElementById('imageData').value || '';
  if (!name2) { alert('Enter item name'); return; }
  if (!date) { alert('Enter date found'); return; }
  // Original Java: date must match YYYY-MM-DD, HTML date input already gives that
  const body = 'role=' + encodeURIComponent(state.role)
    + '&name=' + encodeURIComponent(state.name)
    + '&id=' + encodeURIComponent(state.id)
    + '&name2=' + encodeURIComponent(name2)
    + '&category=' + encodeURIComponent(category)
    + '&description=' + encodeURIComponent(description)
    + '&date=' + encodeURIComponent(date)
    + '&image=' + encodeURIComponent(image);
  const res = await fetch('/api/add', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body });
  if (res.status === 403) { alert('Only Employee can add items.'); return; }
  document.getElementById('name2').value = '';
  document.getElementById('description').value = '';
  document.getElementById('date').value = '';
  document.getElementById('imageData').value = '';
  document.getElementById('imagePreview').style.display = 'none';
  loadItems();
}

function escapeHtml(s) {
  return String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

// Image preview - EXACT logic from PDF: FileReader.readAsDataURL -> #imageData + #imagePreview
document.getElementById('imageFile').addEventListener('change', function(e) {
  var f = e.target.files[0]; if (!f) return;
  var r = new FileReader();
  r.onload = function(ev) {
    document.getElementById('imageData').value = ev.target.result;
    var p = document.getElementById('imagePreview');
    p.src = ev.target.result; p.style.display = 'block';
  };
  r.readAsDataURL(f);
});
