/* 诊所挂号系统前端交互 */
(function () {
  'use strict';

  function ctx() {
    return document.body.getAttribute('data-ctx') || '';
  }

  function money(value) {
    var n = parseFloat(value || '0');
    return n.toFixed(2);
  }

  function escapeHtml(text) {
    return String(text == null ? '' : text)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  /* 单选卡片高亮 */
  function refreshCards() {
    document.querySelectorAll('.radio-card, .kiosk-schedule, .kiosk-pay label').forEach(function (card) {
      var input = card.querySelector('input');
      if (input) {
        card.classList.toggle('checked', input.checked);
      }
    });
  }

  /* 挂号费用与支付方式展示 */
  function updateFee() {
    var totalEl = document.getElementById('feeTotal');
    if (!totalEl) {
      return;
    }
    var fee = 0;
    var feeInput = document.querySelector('input[name="scheduleId"]:checked');
    if (feeInput) {
      fee = parseFloat(feeInput.getAttribute('data-fee') || '0');
    } else {
      var select = document.getElementById('scheduleSelect');
      if (select && select.selectedOptions.length > 0) {
        fee = parseFloat(select.selectedOptions[0].getAttribute('data-fee') || '0');
      }
    }
    var pay = document.querySelector('input[name="payType"]:checked');
    var isMedical = pay && pay.value === 'medical';
    var insurance = isMedical ? Math.round(fee * 0.7 * 100) / 100 : 0;
    var self = Math.round((fee - insurance) * 100) / 100;

    totalEl.textContent = '￥' + money(fee);
    var insEl = document.getElementById('feeIns');
    var selfEl = document.getElementById('feeSelf');
    if (insEl) {
      insEl.textContent = '￥' + money(insurance);
    }
    if (selfEl) {
      selfEl.textContent = '￥' + money(self);
    }
    var insRow = document.getElementById('insRow');
    if (insRow) {
      insRow.style.display = isMedical ? '' : 'none';
    }
  }

  /* ============ 前端按键级权限隔离 ============ */
  function applyPermissions() {
    var topbar = document.querySelector('.topbar[data-role]');
    if (!topbar) {
      return;
    }
    var role = topbar.getAttribute('data-role');
    var matrix = {
      'register.refund': ['window'],
      'settle.refund': ['window'],
      'window.overQuota': ['window'],
      'admin.recon': ['admin'],
      'admin.user': ['admin'],
      'admin.dept': ['admin']
    };
    var nodes = document.querySelectorAll('[data-perm]');
    for (var i = 0; i < nodes.length; i++) {
      var perm = nodes[i].getAttribute('data-perm');
      var allowed = (matrix[perm] || []).indexOf(role) >= 0;
      if (!allowed) {
        nodes[i].style.display = 'none';
        nodes[i].setAttribute('data-perm-denied', '1');
      }
    }
  }

  /* ============ 窗口/自助挂号：日期 -> 科室 -> 医生 -> 号源 联动 ============ */
  function visitDateValue() {
    var input = document.getElementById('visitDate');
    if (input && input.value) {
      return input.value;
    }
    var now = new Date();
    var month = String(now.getMonth() + 1).padStart(2, '0');
    var day = String(now.getDate()).padStart(2, '0');
    return now.getFullYear() + '-' + month + '-' + day;
  }

  function loadDoctors() {
    var deptSelect = document.getElementById('deptSelect');
    var doctorSelect = document.getElementById('doctorSelect');
    if (!deptSelect || !doctorSelect) {
      return;
    }
    var deptId = deptSelect.value;
    doctorSelect.innerHTML = '<option value="">加载中...</option>';
    fetch(ctx() + '/api/doctors?deptId=' + encodeURIComponent(deptId))
      .then(function (r) { return r.json(); })
      .then(function (list) {
        doctorSelect.innerHTML = '<option value="">请选择医生</option>';
        list.forEach(function (d) {
          var opt = document.createElement('option');
          opt.value = d.id;
          opt.textContent = d.name + '（' + d.title + '）';
          doctorSelect.appendChild(opt);
        });
        loadSchedules();
      })
      .catch(function () {
        doctorSelect.innerHTML = '<option value="">加载失败</option>';
      });
  }

  function loadSchedules() {
    var doctorSelect = document.getElementById('doctorSelect');
    var scheduleSelect = document.getElementById('scheduleSelect');
    if (!doctorSelect || !scheduleSelect) {
      return;
    }
    var doctorId = doctorSelect.value;
    if (!doctorId) {
      scheduleSelect.innerHTML = '<option value="">请先选择医生</option>';
      updateFee();
      return;
    }
    var overQuota = document.getElementById('overQuota');
    var allowOver = overQuota && overQuota.checked;
    var previous = scheduleSelect.value;
    scheduleSelect.innerHTML = '<option value="">加载中...</option>';
    fetch(ctx() + '/api/schedules?doctorId=' + encodeURIComponent(doctorId)
        + '&date=' + encodeURIComponent(visitDateValue()))
      .then(function (r) { return r.json(); })
      .then(function (list) {
        scheduleSelect.innerHTML = '';
        if (list.length === 0) {
          scheduleSelect.innerHTML = '<option value="">该医生所选日期暂无排班</option>';
          updateFee();
          return;
        }
        list.forEach(function (s) {
          var opt = document.createElement('option');
          opt.value = s.id;
          opt.textContent = s.periodText + '（余 ' + s.remainNum + ' / ' + s.totalNum + '）';
          opt.setAttribute('data-fee', s.regFee);
          opt.setAttribute('data-remain', s.remainNum);
          if (s.remainNum <= 0) {
            if (allowOver) {
              opt.textContent = s.periodText + '（已满，可强制加号）';
            } else {
              opt.disabled = true;
              opt.textContent = s.periodText + '（号源已满）';
            }
          } else if (previous && String(s.id) === previous) {
            opt.selected = true;
          }
          scheduleSelect.appendChild(opt);
        });
        if (!scheduleSelect.value) {
          scheduleSelect.insertAdjacentHTML('afterbegin', '<option value="">请选择时间段</option>');
        }
        updateFee();
      })
      .catch(function () {
        scheduleSelect.innerHTML = '<option value="">加载失败</option>';
      });
  }

  function loadDaySchedules() {
    var body = document.getElementById('dayScheduleBody');
    if (!body) {
      return;
    }
    var date = visitDateValue();
    var label = document.getElementById('dayScheduleDate');
    if (label) {
      label.textContent = date;
    }
    body.innerHTML = '<tr><td colspan="5" class="empty">加载中...</td></tr>';
    fetch(ctx() + '/api/schedules?date=' + encodeURIComponent(date))
      .then(function (r) { return r.json(); })
      .then(function (list) {
        body.innerHTML = '';
        if (!list.length) {
          body.innerHTML = '<tr><td colspan="5" class="empty">该日期暂无可挂号源，请更换日期或联系管理员排班</td></tr>';
          return;
        }
        list.forEach(function (s) {
          var row = document.createElement('tr');
          row.innerHTML =
            '<td>' + escapeHtml(s.deptName) + '</td>' +
            '<td class="strong">' + escapeHtml(s.doctorName) + '</td>' +
            '<td>' + escapeHtml(s.periodText) + '</td>' +
            '<td class="num">' + s.remainNum + ' / ' + s.totalNum + '</td>' +
            '<td class="num">￥' + Number(s.regFee).toFixed(2) + '</td>';
          body.appendChild(row);
        });
      })
      .catch(function () {
        body.innerHTML = '<tr><td colspan="5" class="empty">号源加载失败，请稍后重试</td></tr>';
      });
  }

  /* ============ 窗口挂号：患者查询 ============ */
  function searchPatient() {
    var input = document.getElementById('patientKeyword');
    if (!input) {
      return;
    }
    var keyword = input.value.trim();
    if (!keyword) {
      alert('请输入就诊号或身份证号');
      return;
    }
    fetch(ctx() + '/api/patient?keyword=' + encodeURIComponent(keyword))
      .then(function (r) { return r.json(); })
      .then(function (data) {
        var box = document.getElementById('patientBox');
        var hidden = document.getElementById('patientId');
        var submit = document.getElementById('submitReg');
        if (!data.found) {
          box.innerHTML = '<div class="empty"><div class="icon">🔍</div>未查询到患者档案，请先前往【患者建档】办理</div>';
          hidden.value = '';
          if (submit) { submit.disabled = true; }
          return;
        }
        box.innerHTML =
          '<div class="patient-card">' +
          '  <div class="patient-avatar">' + escapeHtml(data.name.substring(0, 1)) + '</div>' +
          '  <div>' +
          '    <div class="p-name">' + escapeHtml(data.name) +
          ' <span class="badge badge-info">' + escapeHtml(data.patientNo) + '</span>' +
          (data.medicalNo ? ' <span class="badge badge-muted">' + escapeHtml(data.medicalNo) + '</span>' : '') +
          (data.tempArchive ? ' <span class="badge badge-warning">无证件临时档案</span>' : '') + '</div>' +
          '    <div class="p-meta">身份证：' + escapeHtml(data.idCardMask) + ' ｜ 性别：' + escapeHtml(data.gender || '-') + ' ｜ 手机：' + escapeHtml(data.phoneMask) + '</div>' +
          '  </div>' +
          '</div>';
        hidden.value = data.id;
        if (submit) { submit.disabled = false; }
      })
      .catch(function () { alert('查询失败，请稍后重试'); });
  }

  /* ============ 医保结算 ============ */
  function updateSettle() {
    var form = document.getElementById('settleForm');
    if (!form) {
      return;
    }
    var treat = parseFloat(form.getAttribute('data-treat') || '0');
    var ratio = parseFloat(form.getAttribute('data-ratio') || '0');
    var pay = form.querySelector('input[name="payType"]:checked');
    var medical = pay && pay.value === 'medical';
    var insurance = medical ? Math.round(treat * ratio * 100) / 100 : 0;
    var self = Math.round((treat - insurance) * 100) / 100;

    var treatEl = document.getElementById('settleTreat');
    var insEl = document.getElementById('settleIns');
    var selfEl = document.getElementById('settleSelf');
    var collectEl = document.getElementById('settleCollect');
    var ratioEl = document.getElementById('settleRatioText');
    if (treatEl) { treatEl.textContent = '￥' + money(treat); }
    if (insEl) { insEl.textContent = '￥' + money(insurance); }
    if (selfEl) { selfEl.textContent = '￥' + money(self); }
    if (collectEl) { collectEl.textContent = '￥' + money(medical ? self : treat); }
    if (ratioEl) { ratioEl.textContent = Math.round(ratio * 100) + '%'; }

    var ratioRow = document.getElementById('settleRatioRow');
    var insRow = document.getElementById('settleInsRow');
    if (ratioRow) { ratioRow.style.display = medical ? '' : 'none'; }
    if (insRow) { insRow.style.display = medical ? '' : 'none'; }
  }

  /* ============ 自助机 ============ */
  function tickClock() {
    var clock = document.getElementById('kioskClock');
    if (!clock) {
      return;
    }
    var now = new Date();
    var pad = function (n) { return n < 10 ? '0' + n : '' + n; };
    clock.textContent = pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds());
  }

  function initKioskAlert() {
    var alertBox = document.getElementById('kioskAlert');
    if (!alertBox) {
      return;
    }
    var msg = alertBox.getAttribute('data-msg');
    if (msg) {
      alert(msg);
    }
  }

  function initKioskForm() {
    var form = document.getElementById('kioskRegForm');
    if (!form) {
      return;
    }
    form.addEventListener('submit', function (e) {
      var select = document.getElementById('scheduleSelect');
      var chosen = select
        ? select.value
        : (document.querySelector('input[name="scheduleId"]:checked') ? '1' : '');
      if (!chosen) {
        e.preventDefault();
        alert('请依次选择科室、医生和时间段');
      }
    });
  }

  /* ============ 实时数据刷新 ============ */
  function initRealtime() {
    var scope = document.body.getAttribute('data-realtime');
    if (!scope) {
      return;
    }
    var last = null;
    var pending = false;
    var busy = false;
    var tip = null;

    function editing() {
      var el = document.activeElement;
      if (!el) {
        return false;
      }
      var tag = el.tagName;
      return tag === 'INPUT' || tag === 'SELECT' || tag === 'TEXTAREA' || el.isContentEditable;
    }

    function showTip() {
      if (!tip) {
        tip = document.createElement('div');
        tip.className = 'realtime-tip';
        tip.textContent = '数据已更新，完成当前操作后自动刷新';
        document.body.appendChild(tip);
      }
      tip.classList.add('show');
    }

    function hideTip() {
      if (tip) {
        tip.classList.remove('show');
      }
    }

    function poll() {
      if (document.hidden || busy) {
        return;
      }
      fetch(ctx() + '/realtime/version?scope=' + encodeURIComponent(scope), { cache: 'no-store' })
        .then(function (res) { return res.json(); })
        .then(function (data) {
          if (!data || !data.version) {
            return;
          }
          if (last === null) {
            last = data.version;
            return;
          }
          if (data.version !== last) {
            last = data.version;
            pending = true;
          }
          if (!pending) {
            return;
          }
          if (editing()) {
            showTip();
          } else if (document.getElementById('kioskRegForm') && document.getElementById('scheduleSelect')) {
            // 自助机选号进行中：只刷新号源余量，避免整页刷新丢失已选科室与医生
            hideTip();
            pending = false;
            loadSchedules();
          } else {
            hideTip();
            window.location.reload();
          }
        })
        .catch(function () {});
    }

    setInterval(poll, 3000);
    document.addEventListener('submit', function () { busy = true; }, true);
    document.addEventListener('click', function (e) {
      var link = e.target && e.target.closest ? e.target.closest('a[href]') : null;
      if (link) {
        busy = true;
      }
    }, true);
    poll();
  }

  /* ============ 初始化 ============ */
  document.addEventListener('DOMContentLoaded', function () {
    refreshCards();
    applyPermissions();
    tickClock();
    initRealtime();
    if (document.getElementById('kioskClock')) {
      setInterval(tickClock, 1000);
    }
    initKioskAlert();
    initKioskForm();

    document.addEventListener('change', function (e) {
      var name = e.target.name;
      if (name === 'payType' || name === 'scheduleId') {
        refreshCards();
        updateFee();
        updateSettle();
      }
    });

    var deptSelect = document.getElementById('deptSelect');
    var doctorSelect = document.getElementById('doctorSelect');
    var scheduleSelect = document.getElementById('scheduleSelect');
    if (deptSelect) {
      deptSelect.addEventListener('change', loadDoctors);
      loadDoctors();
    }
    if (doctorSelect) {
      doctorSelect.addEventListener('change', loadSchedules);
    }
    if (scheduleSelect) {
      scheduleSelect.addEventListener('change', updateFee);
    }
    var overQuota = document.getElementById('overQuota');
    if (overQuota) {
      overQuota.addEventListener('change', loadSchedules);
    }
    var visitDate = document.getElementById('visitDate');
    if (visitDate) {
      visitDate.addEventListener('change', function () {
        loadSchedules();
        loadDaySchedules();
      });
      loadDaySchedules();
    }

    var searchBtn = document.getElementById('searchPatientBtn');
    if (searchBtn) {
      searchBtn.addEventListener('click', searchPatient);
    }
    var keyword = document.getElementById('patientKeyword');
    if (keyword) {
      keyword.addEventListener('keydown', function (e) {
        if (e.key === 'Enter') {
          e.preventDefault();
          searchPatient();
        }
      });
    }

    updateFee();
    updateSettle();
  });
})();
