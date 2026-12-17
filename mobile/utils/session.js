const PROFILE_KEY = 'clinicMobilePatient';
const TOKEN_KEY = 'clinicMobileToken';

/**
 * 登录态：令牌由服务端签发，客户端持久化并随请求头上送，
 * 不依赖小程序 Cookie 会话，切换页面或重启小程序后仍然有效。
 */
function get() {
  return wx.getStorageSync(PROFILE_KEY) || null;
}

function save(profile) {
  wx.setStorageSync(PROFILE_KEY, profile);
}

function getToken() {
  return wx.getStorageSync(TOKEN_KEY) || '';
}

function saveToken(token) {
  if (token) {
    wx.setStorageSync(TOKEN_KEY, token);
  } else {
    wx.removeStorageSync(TOKEN_KEY);
  }
}

function clear() {
  wx.removeStorageSync(PROFILE_KEY);
  wx.removeStorageSync(TOKEN_KEY);
}

function isLoggedIn() {
  return !!getToken();
}

module.exports = {
  get: get,
  save: save,
  getToken: getToken,
  saveToken: saveToken,
  clear: clear,
  isLoggedIn: isLoggedIn
};
