const config = require('./config');
const session = require('./session');

/**
 * 统一请求封装：地址每次实时读取，登录令牌随请求头上送服务端校验。
 */
function request(path, method, data) {
  return new Promise(function (resolve, reject) {
    wx.request({
      url: config.getBaseUrl() + path,
      method: method || 'GET',
      data: data || {},
      header: {
        'content-type': 'application/x-www-form-urlencoded',
        'X-Mobile-Token': session.getToken()
      },
      timeout: 8000,
      success: function (res) {
        var body = res.data || {};
        if (res.statusCode >= 200 && res.statusCode < 300 && body.success !== false) {
          resolve(body);
          return;
        }
        var error = new Error(body.message || ('请求失败（' + res.statusCode + '）'));
        error.statusCode = res.statusCode;
        reject(error);
      },
      fail: function () {
        reject(new Error('连接不上电脑端服务，请检查网络并在「服务器地址」中填写电脑局域网 IP'));
      }
    });
  });
}

module.exports = { request: request };
