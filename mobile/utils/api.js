const { request } = require('./request');

/**
 * 手机端接口：科室、医生、号源、患者档案、挂号与退号，全部读写 clinic 数据库。
 */
module.exports = {
  ping: function () {
    return request('/mapi/ping', 'GET');
  },

  getDepts: function () {
    return request('/mapi/depts', 'GET');
  },

  getDoctors: function (deptId) {
    return request('/mapi/doctors', 'GET', { deptId: deptId });
  },

  getSchedules: function (doctorId, date) {
    return request('/mapi/schedules', 'GET', { doctorId: doctorId, date: date });
  },

  login: function (idCard, phone) {
    return request('/mapi/login', 'POST', { idCard: idCard, phone: phone });
  },

  logout: function () {
    return request('/mapi/logout', 'POST');
  },

  getProfile: function () {
    return request('/mapi/profile', 'GET');
  },

  getRecords: function () {
    return request('/mapi/records', 'GET');
  },

  register: function (scheduleId) {
    return request('/mapi/register', 'POST', { scheduleId: scheduleId });
  },

  refund: function (regId, reason) {
    return request('/mapi/refund', 'POST', { regId: regId, reason: reason });
  }
};
