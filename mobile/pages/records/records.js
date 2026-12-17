const api = require('../../utils/api');
const session = require('../../utils/session');

Page({
  data: {
    tabs: [
      { label: '全部', value: 0 },
      { label: '候诊', value: 1 },
      { label: '就诊中', value: 4 },
      { label: '已接诊', value: 2 },
      { label: '已退号', value: 3 }
    ],
    filter: 0,
    loggedIn: false,
    loading: false,
    error: '',
    records: [],
    visibleRecords: []
  },

  onShow: function () {
    var loggedIn = session.isLoggedIn();
    this.setData({ loggedIn: loggedIn });
    if (loggedIn) {
      this.load();
    } else {
      this.setData({ records: [], visibleRecords: [], error: '' });
    }
  },

  load: function () {
    var that = this;
    this.setData({ loading: true, error: '' });
    api.getRecords().then(function (list) {
      that.setData({ records: list || [], loading: false });
      that.applyFilter(that.data.filter);
    }).catch(function (err) {
      if (err.statusCode === 401) {
        session.clear();
        that.setData({ loggedIn: false, records: [], visibleRecords: [], loading: false });
        return;
      }
      that.setData({ loading: false, error: err.message });
    });
  },

  onFilter: function (e) {
    this.applyFilter(Number(e.currentTarget.dataset.value));
  },

  applyFilter: function (value) {
    var records = this.data.records;
    var visible = value === 0
      ? records
      : records.filter(function (item) { return item.status === value; });
    this.setData({ filter: value, visibleRecords: visible });
  },

  onRecordTap: function (e) {
    var id = Number(e.currentTarget.dataset.id);
    var record = null;
    this.data.records.forEach(function (item) {
      if (item.id === id) {
        record = item;
      }
    });
    if (!record) {
      return;
    }
    var content = record.deptName + ' · ' + record.doctorName
      + '\n' + record.workDate + ' ' + record.periodText
      + '\n挂号费 ￥' + record.regFee + '（' + record.payTypeText + '）'
      + '\n结算方式：' + record.settleTypeText + ' · ' + record.settleStatusText;
    if (record.diseaseName) {
      content += '\n诊断：' + record.diseaseName;
    }
    if (record.diagnosis) {
      content += '\n医嘱：' + record.diagnosis;
    }
    if (record.refundReason) {
      content += '\n退号原因：' + record.refundReason;
    }
    wx.showModal({
      title: record.regNo,
      content: content,
      showCancel: false,
      confirmText: '知道了'
    });
  },

  onRefund: function (e) {
    var that = this;
    var id = Number(e.currentTarget.dataset.id);
    wx.showModal({
      title: '申请退号',
      editable: true,
      placeholderText: '请填写退号原因（必填）',
      confirmText: '提交',
      success: function (res) {
        if (!res.confirm) {
          return;
        }
        var reason = (res.content || '').trim();
        if (!reason) {
          wx.showToast({ title: '请填写退号原因', icon: 'none' });
          return;
        }
        api.refund(id, reason).then(function (result) {
          wx.showToast({ title: result.message || '退号成功', icon: 'none' });
          that.load();
        }).catch(function (err) {
          wx.showToast({ title: err.message, icon: 'none' });
        });
      }
    });
  },

  goLogin: function () {
    wx.navigateTo({ url: '/mobile/pages/login/login' });
  },

  goServer: function () {
    wx.navigateTo({ url: '/mobile/pages/server/server' });
  }
});
