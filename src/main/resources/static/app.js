/* 实验室设备预约系统 — 前端（vanilla JS + fetch，无构建步骤） */
(function () {
  'use strict';

  var API = '/api';
  var LABS = { 1: '电子信息实验室', 2: '机械制造实验室', 3: '化学分析实验室', 4: '3D打印创新实验室' };
  var EQ_TYPES = ['示波器', '信号发生器', '电源', '3D打印机', '激光雕刻机', '离心机', '分析天平', '数控机床', '万用表', '逻辑分析仪'];
  var EQ_STATUS = { AVAILABLE: ['可用', 'green'], IN_USE: ['使用中', 'blue'], MAINTENANCE: ['维修中', 'amber'], SCRAPPED: ['报废', 'gray'] };
  var RES_STATUS = { PENDING: ['待审批', 'amber'], APPROVED: ['已通过', 'green'], REJECTED: ['已驳回', 'red'], CANCELLED: ['已取消', 'gray'], COMPLETED: ['已完成', 'blue'], NOSHOW: ['爽约', 'red'] };
  var REPAIR_STATUS = { REPORTED: ['已报修', 'amber'], ASSIGNED: ['已指派', 'blue'], REPAIRING: ['维修中', 'blue'], COMPLETED: ['已修好', 'green'], ACCEPTED: ['已验收', 'green'] };
  var REPAIR_NEXT = { REPORTED: 'ASSIGNED', ASSIGNED: 'REPAIRING', REPAIRING: 'COMPLETED', COMPLETED: 'ACCEPTED' };
  var REPAIR_NEXT_LABEL = { ASSIGNED: '指派', REPAIRING: '开始维修', COMPLETED: '标记修好', ACCEPTED: '验收' };

  var state = { user: null, token: null, view: 'dashboard', eqPage: 1, resPage: 1, conPage: 1, repairPage: 1, creditPage: 1, equipmentCache: [], consumableCache: [] };

  function $(id) { return document.getElementById(id); }
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function fmtTime(s) { return s ? String(s).replace('T', ' ').slice(0, 16) : '—'; }
  function toBackendTime(v) { return v ? v.replace('T', ' ') + ':00' : ''; }
  function badge(map, key) { var m = map[key] || [key, 'gray']; return '<span class="badge ' + m[1] + '">' + esc(m[0]) + '</span>'; }
  function empty(msg) { return '<p class="empty">' + esc(msg) + '</p>'; }

  var toastTimer = null;
  function toast(msg, kind) {
    var t = $('toast');
    t.textContent = msg;
    t.className = 'toast' + (kind ? ' ' + kind : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { t.classList.add('hidden'); }, 3200);
  }

  async function api(path, opts) {
    opts = opts || {};
    var headers = { 'Content-Type': 'application/json' };
    if (state.token) headers['Authorization'] = 'Bearer ' + state.token;
    var res = await fetch(API + path, { method: opts.method || 'GET', headers: headers, body: opts.body ? JSON.stringify(opts.body) : undefined });
    var json;
    try { json = await res.json(); } catch (e) { throw new Error('服务器返回异常（HTTP ' + res.status + '）'); }
    if (res.status === 401 || json.code === 401) { logout(); throw new Error('登录已过期，请重新登录'); }
    if (json.code !== 200) throw new Error(json.message || ('请求失败（' + json.code + '）'));
    return json.data;
  }

  function setAuthed(user, token) {
    state.user = user; state.token = token;
    localStorage.setItem('lab_token', token);
    localStorage.setItem('lab_user', JSON.stringify(user));
    $('userName').textContent = user.realName || user.username;
    $('userRole').textContent = user.role === 'TEACHER' ? '老师' : user.role === 'ADMIN' ? '管理员' : '学生';
    $('userCredit').textContent = user.creditScore == null ? '—' : user.creditScore;
    $('authScreen').classList.add('hidden');
    $('app').classList.remove('hidden');
    var isTeacher = user.role === 'TEACHER' || user.role === 'ADMIN';
    $('pendingCard').classList.toggle('hidden', !isTeacher);
    $('eqAddBtn').style.display = isTeacher ? '' : 'none';
    showView('dashboard');
  }

  function logout() {
    state.user = null; state.token = null;
    localStorage.removeItem('lab_token'); localStorage.removeItem('lab_user');
    $('app').classList.add('hidden');
    $('authScreen').classList.remove('hidden');
  }

  function showView(name) {
    state.view = name;
    document.querySelectorAll('.tab').forEach(function (b) { b.classList.toggle('active', b.dataset.view === name); });
    document.querySelectorAll('.view').forEach(function (v) { v.classList.add('hidden'); });
    $('view-' + name).classList.remove('hidden');
    if (name === 'dashboard') loadDashboard();
    if (name === 'equipment') loadEquipment();
    if (name === 'reservations') { loadMyReservations(); loadPending(); loadEquipOptions(); }
    if (name === 'consumables') { loadConsumables(); loadMyConRecords(); loadConOptions(); }
    if (name === 'repairs') { loadRepairs(); loadEquipOptions(); }
    if (name === 'credit') loadCredit();
  }

  /* ---------- 总览 ---------- */
  async function loadDashboard() {
    try {
      var score = await api('/credit/score');
      $('statCredit').textContent = score;
      $('userCredit').textContent = score;
      $('statCreditHint').textContent = score < 60 ? '低于 60 分，无法新建预约' : '信用良好，可以正常预约';
    } catch (e) { $('statCredit').textContent = '—'; }
    try {
      var my = await api('/reservations/my?page=1&size=1');
      $('statRes').textContent = my.total;
      var approved = 0;
      try { var all = await api('/reservations/my?page=1&size=100'); approved = all.records.filter(function (r) { return r.status === 'APPROVED'; }).length; } catch (e2) {}
      $('statResHint').textContent = '其中 ' + approved + ' 条已通过审批';
    } catch (e) { $('statRes').textContent = '—'; }
    try {
      var eq = await api('/equipment?page=1&size=100');
      $('statEquipTotal').textContent = eq.total;
      $('statEquip').textContent = eq.records.filter(function (x) { return x.status === 'AVAILABLE'; }).length;
    } catch (e) { $('statEquip').textContent = '—'; }
    try {
      var low = await api('/consumables/low-stock');
      $('statLow').textContent = low.length;
    } catch (e) { $('statLow').textContent = '—'; }
    try {
      await loadEquipOptions(true); // 先拿到设备名，预约列表才能显示设备名称而不是编号
      var recent = await api('/reservations/my?page=1&size=5');
      $('dashboardRecent').innerHTML = recent.records.length ? recent.records.map(resItem).join('') : empty('暂无预约记录，先去预约一台设备吧。');
    } catch (e) { $('dashboardRecent').innerHTML = empty('预约记录加载失败：' + e.message); }
    if (state.user && (state.user.role === 'TEACHER' || state.user.role === 'ADMIN')) {
      try {
        var p = await api('/reservations/pending?page=1&size=5');
        $('pendingHint').textContent = p.total ? '（共 ' + p.total + ' 条待审批）' : '';
        $('dashboardPending').innerHTML = p.records.length ? p.records.map(resItem).join('') : empty('暂无待审批预约。');
      } catch (e) { $('dashboardPending').innerHTML = empty('待审批列表加载失败：' + e.message); }
    } else {
      $('dashboardPending').innerHTML = empty('你是学生账号，待审批列表仅老师可见。');
    }
  }

  /* ---------- 设备 ---------- */
  function fillLabSelects() {
    var opts = Object.keys(LABS).map(function (id) { return '<option value="' + id + '">' + esc(LABS[id]) + '</option>'; }).join('');
    $('eqLab').innerHTML = '<option value="">全部实验室</option>' + opts;
    $('eqAddLab').innerHTML = opts;
    $('eqType').innerHTML = '<option value="">全部类型</option>' + EQ_TYPES.map(function (t) { return '<option>' + esc(t) + '</option>'; }).join('');
  }

  async function loadEquipment() {
    var q = new URLSearchParams({ page: state.eqPage, size: 10 });
    if ($('eqKeyword').value.trim()) q.set('keyword', $('eqKeyword').value.trim());
    if ($('eqLab').value) q.set('labId', $('eqLab').value);
    if ($('eqType').value) q.set('type', $('eqType').value);
    if ($('eqStatus').value) q.set('status', $('eqStatus').value);
    $('eqList').innerHTML = '<p class="muted">加载中…</p>';
    try {
      var data = await api('/equipment?' + q.toString());
      state.equipmentCache = data.records;
      $('eqList').innerHTML = data.records.length ? data.records.map(function (e) {
        return '<div class="item"><div><div class="item-name">' + esc(e.name) + badge(EQ_STATUS, e.status) + '</div>' +
          '<div class="item-meta">' + esc(LABS[e.labId] || ('实验室 ' + e.labId)) + ' · ' + esc(e.type || '') + ' · ' + esc(e.model || '') + '</div>' +
          '<div class="item-meta">' + esc(e.description || '') + '</div></div>' +
          '<div class="item-actions"><button class="btn btn-sm" data-detail="' + e.id + '">详情</button>' +
          '<button class="btn btn-sm btn-primary" data-book="' + e.id + '">预约</button>' +
          '<button class="btn btn-sm" data-repair="' + e.id + '">报修</button></div></div>';
      }).join('') : empty('没有符合条件的设备，换个关键词试试。');
      var pages = Math.max(1, Math.ceil(data.total / data.size));
      $('eqPageInfo').textContent = '第 ' + data.page + ' / ' + pages + ' 页，共 ' + data.total + ' 台';
      $('eqPrev').disabled = data.page <= 1;
      $('eqNext').disabled = data.page >= pages;
    } catch (e) { $('eqList').innerHTML = empty('设备列表加载失败：' + e.message); }
  }

  async function loadEquipOptions(quiet) {
    try {
      var data = await api('/equipment?page=1&size=100');
      state.equipmentCache = data.records;
      var opts = data.records.map(function (e) { return '<option value="' + e.id + '">' + esc(e.name) + '（' + esc(LABS[e.labId] || '') + '）' + (e.status !== 'AVAILABLE' ? ' · ' + (EQ_STATUS[e.status] || [''])[0] : '') + '</option>'; }).join('');
      $('resEquip').innerHTML = opts;
      $('repairEquip').innerHTML = opts;
    } catch (e) { if (!quiet) toast('设备下拉加载失败：' + e.message, 'error'); }
  }

  function openEquipDetail(id) {
    var e = state.equipmentCache.find(function (x) { return x.id === id; });
    if (!e) return;
    $('modalTitle').textContent = e.name;
    $('modalBody').innerHTML = '<dl class="kv">' +
      '<dt>实验室</dt><dd>' + esc(LABS[e.labId] || e.labId) + '</dd>' +
      '<dt>类型</dt><dd>' + esc(e.type || '—') + '</dd>' +
      '<dt>型号</dt><dd>' + esc(e.model || '—') + '</dd>' +
      '<dt>状态</dt><dd>' + badge(EQ_STATUS, e.status) + '</dd>' +
      '<dt>描述</dt><dd>' + esc(e.description || '—') + '</dd></dl>' +
      '<div style="margin-top:16px;display:flex;gap:8px"><button class="btn btn-primary" id="modalBook">预约这台设备</button>' +
      '<button class="btn" id="modalRepair">报修</button></div>';
    $('modal').classList.remove('hidden');
    $('modalBook').onclick = function () { closeModal(); $('resEquip').value = String(id); showView('reservations'); };
    $('modalRepair').onclick = function () { closeModal(); $('repairEquip').value = String(id); showView('repairs'); };
  }
  function closeModal() { $('modal').classList.add('hidden'); }

  /* ---------- 预约 ---------- */
  function resItem(r) {
    var eq = state.equipmentCache.find(function (x) { return x.id === r.equipmentId; });
    var name = eq ? eq.name : ('设备 #' + r.equipmentId);
    var acts = '';
    if (r.status === 'PENDING' || r.status === 'APPROVED') acts += '<button class="btn btn-sm" data-cancel="' + r.id + '">取消</button>';
    if (r.status === 'APPROVED' && !r.checkedIn) acts += '<button class="btn btn-sm btn-primary" data-checkin="' + r.id + '">签到</button>';
    if (state.user && (state.user.role === 'TEACHER' || state.user.role === 'ADMIN') && r.status === 'PENDING') {
      acts += '<button class="btn btn-sm btn-primary" data-approve="' + r.id + '">通过</button>' +
        '<button class="btn btn-sm" data-reject="' + r.id + '">驳回</button>';
    }
    return '<div class="item"><div><div class="item-name">' + esc(name) + badge(RES_STATUS, r.status) + (r.checkedIn ? '<span class="badge blue">已签到</span>' : '') + '</div>' +
      '<div class="item-meta">' + fmtTime(r.startTime) + ' 至 ' + fmtTime(r.endTime) + '</div>' +
      '<div class="item-meta">' + esc(r.purpose || '') + '</div></div>' +
      '<div class="item-actions">' + acts + '</div></div>';
  }

  async function loadMyReservations() {
    $('myResList').innerHTML = '<p class="muted">加载中…</p>';
    try {
      if (!state.equipmentCache.length) await loadEquipOptions(true);
      var data = await api('/reservations/my?page=' + state.resPage + '&size=10');
      $('myResList').innerHTML = data.records.length ? data.records.map(resItem).join('') : empty('暂无预约记录。');
      var pages = Math.max(1, Math.ceil(data.total / data.size));
      $('resPageInfo').textContent = '第 ' + data.page + ' / ' + pages + ' 页，共 ' + data.total + ' 条';
      $('resPrev').disabled = data.page <= 1;
      $('resNext').disabled = data.page >= pages;
    } catch (e) { $('myResList').innerHTML = empty('加载失败：' + e.message); }
  }

  async function loadPending() {
    if (!state.user || (state.user.role !== 'TEACHER' && state.user.role !== 'ADMIN')) return;
    try {
      if (!state.equipmentCache.length) await loadEquipOptions(true);
      var data = await api('/reservations/pending?page=1&size=10');
      $('pendingList').innerHTML = data.records.length ? data.records.map(resItem).join('') : empty('暂无待审批预约。');
    } catch (e) { $('pendingList').innerHTML = empty('加载失败：' + e.message); }
  }

  async function approveRes(id, approved) {
    var reason = '';
    if (!approved) { reason = prompt('驳回理由（必填）：'); if (reason == null) return; if (!reason.trim()) { toast('驳回必须填写理由', 'error'); return; } }
    try { await api('/reservations/' + id + '/approve', { method: 'POST', body: { approved: approved, reason: reason } }); toast(approved ? '已通过审批' : '已驳回', 'ok'); loadPending(); loadMyReservations(); } catch (e) { toast(e.message, 'error'); }
  }

  /* ---------- 耗材 ---------- */
  async function loadConsumables() {
    var q = new URLSearchParams({ page: state.conPage, size: 10 });
    if ($('conKeyword').value.trim()) q.set('keyword', $('conKeyword').value.trim());
    $('conList').innerHTML = '<p class="muted">加载中…</p>';
    try {
      var data;
      if ($('conLowOnly').checked) {
        var low = await api('/consumables/low-stock');
        data = { total: low.length, page: 1, size: low.length || 10, records: low };
      } else {
        data = await api('/consumables?' + q.toString());
      }
      state.consumableCache = data.records;
      $('conList').innerHTML = data.records.length ? data.records.map(function (c) {
        var low = c.stock <= (c.lowThreshold == null ? 10 : c.lowThreshold);
        var isTeacher = state.user && (state.user.role === 'TEACHER' || state.user.role === 'ADMIN');
        var restockBtn = isTeacher ? '<button class="btn btn-sm" data-restock="' + c.id + '">补充</button>' : '';
        return '<div class="item"><div><div class="item-name">' + esc(c.name) + (low ? '<span class="badge amber">低库存</span>' : '') + '</div>' +
          '<div class="item-meta">' + esc(LABS[c.labId] || '') + ' · 单位：' + esc(c.unit || '') + ' · 库存：' + c.stock + ' · 低于 ' + (c.lowThreshold == null ? 10 : c.lowThreshold) + ' 提醒</div></div>' +
          '<div class="item-actions">' + restockBtn + '<button class="btn btn-sm btn-primary" data-issue="' + c.id + '">领用</button></div></div>';
      }).join('') : empty('没有符合条件的耗材。');
      var pages = Math.max(1, Math.ceil(data.total / data.size));
      $('conPageInfo').textContent = '第 ' + data.page + ' / ' + pages + ' 页，共 ' + data.total + ' 种';
      $('conPrev').disabled = data.page <= 1;
      $('conNext').disabled = data.page >= pages;
    } catch (e) { $('conList').innerHTML = empty('加载失败：' + e.message); }
  }

  async function loadConOptions() {
    try {
      var data = await api('/consumables?page=1&size=100');
      $('issueConsumable').innerHTML = data.records.map(function (c) { return '<option value="' + c.id + '">' + esc(c.name) + '（库存 ' + c.stock + ' ' + esc(c.unit || '') + '）</option>'; }).join('');
    } catch (e) { /* 领用表单下拉失败时提示即可 */ }
  }

  async function loadMyConRecords() {
    try {
      var data = await api('/consumables/records/my?page=1&size=10');
      var names = {};
      state.consumableCache.forEach(function (c) { names[c.id] = c.name; });
      $('conRecords').innerHTML = data.records.length ? data.records.map(function (r) {
        return '<div class="item"><div><div class="item-name">' + esc(names[r.consumableId] || ('耗材 #' + r.consumableId)) + '</div>' +
          '<div class="item-meta">领用 ' + r.quantity + ' · ' + esc(r.purpose || '') + ' · ' + fmtTime(r.createdAt) + '</div></div></div>';
      }).join('') : empty('暂无领用记录。');
    } catch (e) { $('conRecords').innerHTML = empty('加载失败：' + e.message); }
  }

  /* ---------- 维修 ---------- */
  async function loadRepairs() {
    var q = new URLSearchParams({ page: state.repairPage, size: 10 });
    if ($('repairStatus').value) q.set('status', $('repairStatus').value);
    $('repairList').innerHTML = '<p class="muted">加载中…</p>';
    try {
      if (!state.equipmentCache.length) await loadEquipOptions(true);
      var data = await api('/repairs?' + q.toString());
      $('repairList').innerHTML = data.records.length ? data.records.map(function (o) {
        var eq = state.equipmentCache.find(function (x) { return x.id === o.equipmentId; });
        var next = REPAIR_NEXT[o.status];
        var acts = '';
        if (next && state.user && (state.user.role === 'TEACHER' || state.user.role === 'ADMIN')) {
          acts = '<button class="btn btn-sm btn-primary" data-repair-next="' + o.id + '" data-next-status="' + next + '">' + REPAIR_NEXT_LABEL[next] + '</button>';
        }
        return '<div class="item"><div><div class="item-name">' + esc(eq ? eq.name : ('设备 #' + o.equipmentId)) + badge(REPAIR_STATUS, o.status) + '</div>' +
          '<div class="item-meta">' + esc(o.faultDesc || '') + (o.resultDesc ? ' · 处理结果：' + esc(o.resultDesc) : '') + '</div>' +
          '<div class="item-meta">报修时间：' + fmtTime(o.createdAt) + '</div></div>' +
          '<div class="item-actions">' + acts + '</div></div>';
      }).join('') : empty('暂无维修工单。');
      var pages = Math.max(1, Math.ceil(data.total / data.size));
      $('repairPageInfo').textContent = '第 ' + data.page + ' / ' + pages + ' 页，共 ' + data.total + ' 单';
      $('repairPrev').disabled = data.page <= 1;
      $('repairNext').disabled = data.page >= pages;
    } catch (e) { $('repairList').innerHTML = empty('加载失败：' + e.message); }
  }

  /* ---------- 信用分 ---------- */
  async function loadCredit() {
    try { var s = await api('/credit/score'); $('creditScore').textContent = s; } catch (e) { $('creditScore').textContent = '—'; }
    try {
      var data = await api('/credit/records?page=' + state.creditPage + '&size=10');
      $('creditRecords').innerHTML = data.records.length ? data.records.map(function (r) {
        var cls = r.changeValue < 0 ? 'score-neg' : 'score-pos';
        var sign = r.changeValue > 0 ? '+' : '';
        return '<div class="item"><div><div class="item-name"><span class="' + cls + '">' + sign + r.changeValue + ' 分</span></div>' +
          '<div class="item-meta">' + esc(r.reason || '') + ' · ' + fmtTime(r.createdAt) + '</div></div></div>';
      }).join('') : empty('暂无信用分变动记录。');
      var pages = Math.max(1, Math.ceil(data.total / data.size));
      $('creditPageInfo').textContent = '第 ' + data.page + ' / ' + pages + ' 页，共 ' + data.total + ' 条';
      $('creditPrev').disabled = data.page <= 1;
      $('creditNext').disabled = data.page >= pages;
    } catch (e) { $('creditRecords').innerHTML = empty('加载失败：' + e.message); }
  }

  /* ---------- 事件绑定 ---------- */
  function bind() {
    $('tabs').addEventListener('click', function (e) { var b = e.target.closest('.tab'); if (b) showView(b.dataset.view); });
    $('logoutBtn').addEventListener('click', function () { logout(); toast('已退出登录'); });

    $('tabLogin').addEventListener('click', function () { $('tabLogin').classList.add('active'); $('tabRegister').classList.remove('active'); $('loginForm').classList.remove('hidden'); $('registerForm').classList.add('hidden'); });
    $('tabRegister').addEventListener('click', function () { $('tabRegister').classList.add('active'); $('tabLogin').classList.remove('active'); $('registerForm').classList.remove('hidden'); $('loginForm').classList.add('hidden'); });

    $('loginForm').addEventListener('submit', async function (e) {
      e.preventDefault();
      var f = new FormData(e.target);
      try {
        var data = await api('/auth/login', { method: 'POST', body: { username: f.get('username'), password: f.get('password') } });
        setAuthed({ userId: data.userId, username: data.username, realName: data.realName, role: data.role, creditScore: data.creditScore }, data.token);
        toast('登录成功，欢迎回来', 'ok');
      } catch (err) { toast(err.message, 'error'); }
    });

    $('registerForm').addEventListener('submit', async function (e) {
      e.preventDefault();
      var f = new FormData(e.target);
      try {
        await api('/auth/register', { method: 'POST', body: { username: f.get('username'), password: f.get('password'), realName: f.get('realName'), role: f.get('role'), college: f.get('college') || '', phone: f.get('phone') || '' } });
        var data = await api('/auth/login', { method: 'POST', body: { username: f.get('username'), password: f.get('password') } });
        setAuthed({ userId: data.userId, username: data.username, realName: data.realName, role: data.role, creditScore: data.creditScore }, data.token);
        toast('注册成功，已自动登录', 'ok');
      } catch (err) { toast(err.message, 'error'); }
    });

    // 设备
    $('eqSearchBtn').addEventListener('click', function () { state.eqPage = 1; loadEquipment(); });
    $('eqResetBtn').addEventListener('click', function () { $('eqKeyword').value = ''; $('eqLab').value = ''; $('eqType').value = ''; $('eqStatus').value = ''; state.eqPage = 1; loadEquipment(); });
    $('eqPrev').addEventListener('click', function () { if (state.eqPage > 1) { state.eqPage--; loadEquipment(); } });
    $('eqNext').addEventListener('click', function () { state.eqPage++; loadEquipment(); });
    $('eqAddBtn').addEventListener('click', function () { $('eqAddCard').classList.toggle('hidden'); });
    $('eqAddForm').addEventListener('submit', async function (e) {
      e.preventDefault();
      var f = new FormData(e.target);
      try {
        await api('/equipment', { method: 'POST', body: { labId: Number(f.get('labId')), name: f.get('name'), type: f.get('type') || '', model: f.get('model') || '', status: f.get('status'), description: f.get('description') || '' } });
        toast('设备已新增', 'ok'); e.target.reset(); $('eqAddCard').classList.add('hidden'); loadEquipment();
      } catch (err) { toast(err.message, 'error'); }
    });
    $('eqList').addEventListener('click', function (e) {
      var b = e.target.closest('button'); if (!b) return;
      var id = Number(b.dataset.detail || b.dataset.book || b.dataset.repair);
      if (b.dataset.detail) openEquipDetail(id);
      if (b.dataset.book) { $('resEquip').value = String(id); showView('reservations'); }
      if (b.dataset.repair) { $('repairEquip').value = String(id); showView('repairs'); }
    });
    $('modalClose').addEventListener('click', closeModal);
    $('modal').addEventListener('click', function (e) { if (e.target === $('modal')) closeModal(); });

    // 预约
    $('resForm').addEventListener('submit', async function (e) {
      e.preventDefault();
      var f = new FormData(e.target);
      var start = toBackendTime(f.get('startTime')), end = toBackendTime(f.get('endTime'));
      if (start >= end) { toast('结束时间必须晚于开始时间', 'error'); return; }
      try {
        await api('/reservations', { method: 'POST', body: { equipmentId: Number(f.get('equipmentId')), startTime: start, endTime: end, purpose: f.get('purpose') || '' } });
        toast('预约已提交，等待老师审批', 'ok'); e.target.reset(); loadMyReservations();
      } catch (err) { toast(err.message, 'error'); }
    });
    $('resPrev').addEventListener('click', function () { if (state.resPage > 1) { state.resPage--; loadMyReservations(); } });
    $('resNext').addEventListener('click', function () { state.resPage++; loadMyReservations(); });
    document.addEventListener('click', async function (e) {
      var b = e.target.closest('button'); if (!b) return;
      if (b.dataset.cancel) { try { await api('/reservations/' + b.dataset.cancel + '/cancel', { method: 'POST', body: {} }); toast('预约已取消', 'ok'); loadMyReservations(); loadPending(); } catch (err) { toast(err.message, 'error'); } }
      if (b.dataset.checkin) { try { await api('/reservations/' + b.dataset.checkin + '/check-in', { method: 'POST', body: {} }); toast('签到成功', 'ok'); loadMyReservations(); } catch (err) { toast(err.message, 'error'); } }
      if (b.dataset.approve) approveRes(Number(b.dataset.approve), true);
      if (b.dataset.reject) approveRes(Number(b.dataset.reject), false);
      if (b.dataset.repairNext) {
        try { await api('/repairs/' + b.dataset.repairNext + '/handle', { method: 'POST', body: { status: b.dataset.nextStatus, assigneeId: state.user ? state.user.userId : null } }); toast('工单已更新', 'ok'); loadRepairs(); } catch (err) { toast(err.message, 'error'); }
      }
      if (b.dataset.issue) { $('issueConsumable').value = b.dataset.issue; showView('consumables'); }
      if (b.dataset.restock) {
        var qty = prompt('补充数量（' + (b.dataset.restockName || '该耗材') + '）：', '10');
        if (qty === null) return;
        var n = Number(qty);
        if (!n || n < 1) { toast('请输入大于 0 的数量', 'error'); return; }
        try { await api('/consumables/' + b.dataset.restock + '/restock', { method: 'POST', body: { quantity: n } }); toast('补充成功，库存已增加 ' + n, 'ok'); loadConsumables(); } catch (err) { toast(err.message, 'error'); }
      }
    });

    // 耗材
    $('conSearchBtn').addEventListener('click', function () { state.conPage = 1; loadConsumables(); });
    $('conLowOnly').addEventListener('change', function () { state.conPage = 1; loadConsumables(); });
    $('conPrev').addEventListener('click', function () { if (state.conPage > 1) { state.conPage--; loadConsumables(); } });
    $('conNext').addEventListener('click', function () { state.conPage++; loadConsumables(); });
    $('issueForm').addEventListener('submit', async function (e) {
      e.preventDefault();
      var f = new FormData(e.target);
      try {
        await api('/consumables/issue', { method: 'POST', body: { consumableId: Number(f.get('consumableId')), quantity: Number(f.get('quantity')), purpose: f.get('purpose') || '' } });
        toast('领用成功', 'ok'); e.target.reset(); loadConsumables(); loadMyConRecords();
      } catch (err) { toast(err.message, 'error'); }
    });

    // 维修
    $('repairSearchBtn').addEventListener('click', function () { state.repairPage = 1; loadRepairs(); });
    $('repairPrev').addEventListener('click', function () { if (state.repairPage > 1) { state.repairPage--; loadRepairs(); } });
    $('repairNext').addEventListener('click', function () { state.repairPage++; loadRepairs(); });
    $('repairForm').addEventListener('submit', async function (e) {
      e.preventDefault();
      var f = new FormData(e.target);
      try {
        await api('/repairs', { method: 'POST', body: { equipmentId: Number(f.get('equipmentId')), faultDesc: f.get('faultDesc') } });
        toast('报修已提交', 'ok'); e.target.reset(); loadRepairs();
      } catch (err) { toast(err.message, 'error'); }
    });

    // 信用分
    $('creditPrev').addEventListener('click', function () { if (state.creditPage > 1) { state.creditPage--; loadCredit(); } });
    $('creditNext').addEventListener('click', function () { state.creditPage++; loadCredit(); });
  }

  /* ---------- 启动 ---------- */
  fillLabSelects();
  bind();
  var savedToken = localStorage.getItem('lab_token');
  var savedUser = localStorage.getItem('lab_user');
  if (savedToken && savedUser) {
    try { setAuthed(JSON.parse(savedUser), savedToken); } catch (e) { logout(); }
  }
})();
