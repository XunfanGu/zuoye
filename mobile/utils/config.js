const STORAGE_KEY = 'clinicServerUrl';

/**
 * 电脑端服务地址。
 * 真机调试不能使用 localhost（那指向手机自身），需填写电脑的局域网 IP，
 * 例如 http://192.168.1.8:8080/clinic；可在小程序「我的 → 服务器地址」中修改。
 */
const DEFAULT_BASE_URL = 'http://localhost:8080/clinic';

function getBaseUrl() {
  return wx.getStorageSync(STORAGE_KEY) || DEFAULT_BASE_URL;
}

function setBaseUrl(url) {
  var value = (url || '').trim().replace(/\/+$/, '');
  if (value) {
    wx.setStorageSync(STORAGE_KEY, value);
  } else {
    wx.removeStorageSync(STORAGE_KEY);
  }
}

module.exports = {
  STORAGE_KEY: STORAGE_KEY,
  DEFAULT_BASE_URL: DEFAULT_BASE_URL,
  getBaseUrl: getBaseUrl,
  setBaseUrl: setBaseUrl
};
