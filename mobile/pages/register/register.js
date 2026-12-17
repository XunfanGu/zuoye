const api = require('../../utils/api');
const session = require('../../utils/session');

function pad(value) {
  return value < 10 ? '0' + value : '' + value;
}

function today() {
  var now = new Date();
  return now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate());
}

Page({
  data: {
    today: today(),
    date: today(),
    patient: null,
    loading: false,
    submitting: false,
    error: '',
    depts: [],
    deptNames: [],
    deptIndex: -1,
    doctors: [],
    doctorNames: [],
    doctorIndex: -1,
    schedules: [],
    scheduleId: 0,
    selectedFee: '0.00'
  },

  onShow: function () {
    this.setData({ patient: session.isLoggedIn() ? session.get() : null });
    if (this.data.depts.length === 0) {
      this.loadDepts();
    } else if (this.data.doctorIndex >= 0) {
      this.loadSchedules();
    }
  },

  loadDepts: function () {
    var that = this;
    api.getDepts().then(function (list) {
      var names = (list || []).map(function (item) { return item.name; });
      that.setData({ depts: list || [], deptNames: names, error: '' });
    }).catch(function (err) {
      that.setData({ error: err.message });
    });
  },

  onDeptChange: function (e) {
    var index = Number(e.detail.value);
    var dept = this.data.depts[index];
    if (!dept) {
      return;
    }
    var that = this;
    this.setData({
      deptIndex: index,
      doctorIndex: -1,
      doctors: [],
      doctorNames: [],
      schedules: [],
      scheduleId: 0,
      selectedFee: '0.00',
      error: ''
    });
    api.getDoctors(dept.id).then(function (list) {
      var names = (list || []).map(function (item) {
        return item.name + '（' + item.title + '）';
      });
      that.setData({ doctors: list || [], doctorNames: names });
    }).catch(function (err) {
      that.setData({ error: err.message });
    });
  },

  onDoctorChange: function (e) {
    var index = Number(e.detail.value);
    if (!this.data.doctors[index]) {
      return;
    }
    this.setData({ doctorIndex: index, schedules: [], scheduleId: 0, selectedFee: '0.00' });
    this.loadSchedules();
  },

  onDateChange: function (e) {
    this.setData({ date: e.detail.value, schedules: [], scheduleId: 0, selectedFee: '0.00' });
    this.loadSchedules();
  },

  goServer: function () {
    wx.navigateTo({ url: '/mobile/pages/server/server' });
  },

  loadSchedules: function () {
    var doctor = this.data.doctors[this.data.doctorIndex];
    if (!doctor) {
      return;
    }
    var that = this;
    this.setData({ loading: true, error: '' });
    api.getSchedules(doctor.id, this.data.date).then(function (list) {
      that.setData({ schedules: list || [], loading: false });
    }).catch(function (err) {
      that.setData({ schedules: [], loading: false, error: err.message });
    });
  },

  onSelectSchedule: function (e) {
    var id = Number(e.currentTarget.dataset.id);
    var target = null;
    this.data.schedules.forEach(function (item) {
      if (item.id === id) {
        target = item;
      }
    });
    if (!target) {
      return;
    }
    if (target.remainNum <= 0) {
      wx.showToast({ title: '该时段号源已满', icon: 'none' });
      return;
    }
    this.setData({ scheduleId: id, selectedFee: Number(target.regFee || 0).toFixed(2) });
  },

  onSubmit: function () {
    var that = this;
    if (!session.isLoggedIn()) {
      wx.showModal({
        title: '尚未登录',
        content: '挂号前需完成身份证与手机号核验',
        confirmText: '去登录',
        success: function (res) {
          if (res.confirm) {
            wx.navigateTo({ url: '/mobile/pages/login/login' });
          }
        }
      });
      return;
    }

    var scheduleId = this.data.scheduleId;
    var schedule = null;
    this.data.schedules.forEach(function (item) {
      if (item.id === scheduleId) {
        schedule = item;
      }
    });
    if (!schedule) {
      wx.showToast({ title: '请先选择号源', icon: 'none' });
      return;
    }
    if (this.data.submitting) {
      return;
    }

    this.setData({ submitting: true });
    api.register(schedule.id).then(function (res) {
      var data = res.data || {};
      that.setData({ submitting: false, scheduleId: 0, selectedFee: '0.00' });
      wx.showModal({
        title: '挂号成功',
        content: data.regNo + '\n' + data.deptName + ' · ' + data.doctorName
          + '\n' + data.workDate + ' ' + data.periodText
          + '\n挂号费 ￥' + data.regFee
          + '\n请到院后凭门诊号候诊',
        showCancel: false,
        confirmText: '知道了'
      });
      that.loadSchedules();
    }).catch(function (err) {
      that.setData({ submitting: false });
      if (err.statusCode === 401) {
        session.clear();
        that.setData({ patient: null });
        wx.showModal({
          title: '登录已失效',
          content: '请重新登录后再挂号',
          confirmText: '去登录',
          success: function (res) {
            if (res.confirm) {
              wx.navigateTo({ url: '/mobile/pages/login/login' });
            }
          }
        });
        return;
      }
      wx.showToast({ title: err.message, icon: 'none' });
    });
  }
});
