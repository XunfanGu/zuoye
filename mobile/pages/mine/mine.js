const api = require('../../utils/api');
const session = require('../../utils/session');
const config = require('../../utils/config');

Page({
  data: {
    patient: null,
    baseUrl: ''
  },

  onShow: function () {
    var cached = session.isLoggedIn() ? session.get() : null;
    this.setData({ patient: cached, baseUrl: config.getBaseUrl() });
    if (cached) {
      this.refresh();
      this.startPolling();
    }
  },

  onHide: function () {
    this.stopPolling();
  },

  onUnload: function () {
    this.stopPolling();
  },

  /** 页面可见期间每 3 秒刷新档案，结算扣减个人账户后余额自动变化 */
  startPolling: function () {
    var that = this;
    this.stopPolling();
    this.timer = setInterval(function () {
      if (session.isLoggedIn()) {
        that.refresh();
      }
    }, 3000);
  },

  stopPolling: function () {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  },

  refresh: function () {
    var that = this;
    api.getProfile().then(function (profile) {
      session.save(profile);
      that.setData({ patient: profile });
    }).catch(function (err) {
      if (err.statusCode === 401) {
        that.stopPolling();
        session.clear();
        that.setData({ patient: null });
      }
    });
  },

  goLogin: function () {
    wx.navigateTo({ url: '/mobile/pages/login/login' });
  },

  goServer: function () {
    wx.navigateTo({ url: '/mobile/pages/server/server' });
  },

  onLogout: function () {
    var that = this;
    wx.showModal({
      title: '退出登录',
      content: '确定要退出当前就诊人吗？',
      success: function (res) {
        if (!res.confirm) {
          return;
        }
        var done = function () {
          session.clear();
          that.setData({ patient: null });
          wx.showToast({ title: '已退出登录', icon: 'none' });
        };
        api.logout().then(done, done);
      }
    });
  },

  onServiceTap: function (e) {
    wx.showToast({ title: e.currentTarget.dataset.text, icon: 'none' });
  }
});
