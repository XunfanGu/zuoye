const api = require('../../utils/api');
const session = require('../../utils/session');

Page({
  data: {
    patient: null,
    depts: [],
    loading: true,
    error: ''
  },

  onShow: function () {
    this.setData({ patient: session.isLoggedIn() ? session.get() : null });
    this.loadDepts();
    this.startPolling();
  },

  onHide: function () {
    this.stopPolling();
  },

  onUnload: function () {
    this.stopPolling();
  },

  /** 首页可见期间同步就诊人档案与医保余额 */
  startPolling: function () {
    var that = this;
    this.stopPolling();
    this.timer = setInterval(function () {
      if (!session.isLoggedIn()) {
        return;
      }
      api.getProfile().then(function (profile) {
        session.save(profile);
        that.setData({ patient: profile });
      }).catch(function () {
        // 网络异常时保持现有展示，等待下次轮询
      });
    }, 3000);
  },

  stopPolling: function () {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  },

  loadDepts: function () {
    var that = this;
    api.getDepts().then(function (list) {
      that.setData({ depts: list || [], loading: false, error: '' });
    }).catch(function (err) {
      that.setData({ depts: [], loading: false, error: err.message });
    });
  },

  goRegister: function () {
    wx.switchTab({ url: '/mobile/pages/register/register' });
  },

  goRecords: function () {
    wx.switchTab({ url: '/mobile/pages/records/records' });
  },

  goLogin: function () {
    wx.navigateTo({ url: '/mobile/pages/login/login' });
  },

  goServer: function () {
    wx.navigateTo({ url: '/mobile/pages/server/server' });
  }
});
