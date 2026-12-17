const api = require('../../utils/api');
const session = require('../../utils/session');

Page({
  data: {
    idCard: '',
    phone: '',
    submitting: false,
    error: ''
  },

  onIdCardInput: function (e) {
    this.setData({ idCard: e.detail.value, error: '' });
  },

  onPhoneInput: function (e) {
    this.setData({ phone: e.detail.value, error: '' });
  },

  onSubmit: function () {
    var idCard = (this.data.idCard || '').trim().toUpperCase();
    var phone = (this.data.phone || '').trim();
    if (!/^\d{17}[\dX]$/.test(idCard)) {
      this.setData({ error: '请输入正确的 18 位身份证号' });
      return;
    }
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      this.setData({ error: '请输入正确的 11 位手机号码' });
      return;
    }
    if (this.data.submitting) {
      return;
    }

    var that = this;
    this.setData({ submitting: true, error: '' });
    api.login(idCard, phone).then(function (profile) {
      session.saveToken(profile.token);
      session.save(profile);
      that.setData({ submitting: false });
      wx.showToast({ title: profile.autoCreated ? '已建档并登录' : '登录成功', icon: 'none' });
      setTimeout(function () {
        wx.switchTab({ url: '/mobile/pages/index/index' });
      }, 600);
    }).catch(function (err) {
      that.setData({ submitting: false, error: err.message });
    });
  }
});
