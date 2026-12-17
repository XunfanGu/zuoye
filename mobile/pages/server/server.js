const config = require('../../utils/config');
const api = require('../../utils/api');

Page({
  data: {
    url: '',
    testing: false,
    result: '',
    resultOk: false
  },

  onLoad: function () {
    this.setData({ url: config.getBaseUrl() });
  },

  onInput: function (e) {
    this.setData({ url: e.detail.value, result: '' });
  },

  onTest: function () {
    var that = this;
    var url = (this.data.url || '').trim().replace(/\/+$/, '');
    if (!/^https?:\/\/.+/.test(url)) {
      this.setData({ result: '地址需以 http:// 或 https:// 开头', resultOk: false });
      return;
    }
    config.setBaseUrl(url);
    this.setData({ testing: true, result: '' });
    api.ping().then(function (res) {
      that.setData({
        testing: false,
        resultOk: true,
        result: '连接成功，电脑端服务时间：' + (res.time || '-')
      });
    }).catch(function (err) {
      that.setData({ testing: false, resultOk: false, result: '连接失败：' + err.message });
    });
  },

  onReset: function () {
    config.setBaseUrl('');
    this.setData({ url: config.getBaseUrl(), result: '', resultOk: false });
  }
});
