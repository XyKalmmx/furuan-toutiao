/*!
 * admin/js/login.js — 后台登录
 * 依赖：axios（CDN）、admin/js/api.js（AdminApi）
 *
 * 接口：POST /api/user/login  { username, password }
 * 允许 ADMIN / EDITOR / AUDITOR 进入后台，成功后写入 ft_token / ft_user 并按角色跳转：
 *   ADMIN → dashboard.html、EDITOR → publish.html、AUDITOR → audit-list.html
 * 失败（如“用户名或密码错误”）直接展示后端 message；
 * 普通用户（USER）提示“无后台访问权限”并清理会话。
 */
(function (window, document) {
  'use strict';

  // 后台角色对应登录后的落地页；普通用户不在其列
  var HOME_BY_ROLE = {
    ADMIN: 'dashboard.html',
    EDITOR: 'publish.html',
    AUDITOR: 'audit-list.html'
  };

  function $(selector) {
    return document.querySelector(selector);
  }

  function showError(message) {
    var box = $('[data-login-error]');
    if (!box) return;
    box.textContent = message || '';
    box.hidden = !message;
  }

  function setLoading(loading) {
    var button = $('[data-login-submit]');
    if (!button) return;
    button.disabled = loading;
    button.textContent = loading ? '登录中…' : '登录';
  }

  function handleSubmit(event) {
    event.preventDefault();
    showError('');

    var form = event.target;
    var username = (form.username.value || '').trim();
    var password = form.password.value || '';

    if (!username) {
      showError('请输入账号');
      form.username.focus();
      return;
    }
    if (!password) {
      showError('请输入密码');
      form.password.focus();
      return;
    }

    setLoading(true);

    // 管理员登录：失败提示直接取后端 message（如“用户名或密码错误”）
    window.AdminApi.http.post('/api/user/login', {
      username: username,
      password: password
    }).then(function (response) {
      var body = response.data || {};
      var data = body.data || {};
      var role = data.user && data.user.role;
      var home = HOME_BY_ROLE[role];

      // 仅管理员 / 内容编辑 / 审核员可进入后台，普通用户一律拒绝
      if (!home) {
        window.AdminApi.clearSession();
        showError('该账号为' + (window.AdminApi.ROLE_TEXT[role] || '普通用户') + '，无后台访问权限');
        return;
      }

      window.AdminApi.saveSession(data);
      // 按角色进入首个可用页面：管理员看板、编辑发布页、审核员审核页
      window.location.href = home;
    }).catch(function (error) {
      showError(window.AdminApi.errorMessage(error, '登录失败，请稍后重试'));
    }).then(function () {
      setLoading(false);
    });
  }

  function init() {
    var form = $('[data-login-form]');
    if (!form) return;

    // 已登录后台账号直接进入对应首页，避免重复登录
    var user = window.AdminApi.getCurrentUser();
    if (window.AdminApi.getToken() && user && HOME_BY_ROLE[user.role]) {
      window.location.replace(HOME_BY_ROLE[user.role]);
      return;
    }

    // 从注册页跳回时提示注册成功
    if (window.location.search.indexOf('registered=1') > -1) {
      var success = $('[data-login-success]');
      if (success) {
        success.textContent = '后台账号注册成功，请使用新账号登录。';
        success.hidden = false;
      }
    }

    form.addEventListener('submit', handleSubmit);
    form.username.focus();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
