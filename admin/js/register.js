/*!
 * admin/js/register.js — 注册后台账号（管理员 / 内容编辑 / 审核员）
 * 依赖：axios（CDN）、admin/js/api.js（AdminApi）
 *
 * 接口：POST /api/admin/register { username, password, nickname, role, agreePrivacy }
 *   仅用于系统首次初始化：本机可注册 ADMIN / EDITOR / AUDITOR；
 *   系统已有管理员后接口返回 403，新账号由管理员在系统管理中创建。
 * 注册成功后跳转 login.html?registered=1。
 */
(function (window, document) {
  'use strict';

  var USERNAME_RE = /^[A-Za-z0-9_]{4,20}$/;
  var PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d)\S{8,20}$/;

  function $(selector) {
    return document.querySelector(selector);
  }

  function showError(message) {
    var error = $('[data-register-error]');
    var success = $('[data-register-success]');
    if (error) {
      error.textContent = message || '';
      error.hidden = !message;
    }
    if (success) success.hidden = true;
  }

  function showSuccess(message) {
    var error = $('[data-register-error]');
    var success = $('[data-register-success]');
    if (error) error.hidden = true;
    if (success) {
      success.textContent = message;
      success.hidden = false;
    }
  }

  function setLoading(loading) {
    var button = $('[data-register-submit]');
    if (!button) return;
    button.disabled = loading;
    button.textContent = loading ? '注册中…' : '注册账号';
  }

  function handleSubmit(event) {
    event.preventDefault();
    showError('');

    var form = event.target;
    var username = (form.username.value || '').trim();
    var nickname = (form.nickname.value || '').trim();
    var role = form.role.value || '';
    var password = form.password.value || '';
    var confirmPassword = form.confirmPassword.value || '';
    var agree = form.agree.checked;

    if (!USERNAME_RE.test(username)) {
      showError('账号需为 4–20 位字母、数字或下划线');
      form.username.focus();
      return;
    }
    if (!PASSWORD_RE.test(password)) {
      showError('密码需为 8–20 位，且同时包含字母和数字');
      form.password.focus();
      return;
    }
    if (password !== confirmPassword) {
      showError('两次输入的密码不一致');
      form.confirmPassword.focus();
      return;
    }
    if (['ADMIN', 'EDITOR', 'AUDITOR'].indexOf(role) === -1) {
      showError('请选择账号类型');
      form.role.focus();
      return;
    }
    if (!agree) {
      showError('请先勾选“我确认以上账号信息与角色无误”');
      form.agree.focus();
      return;
    }

    setLoading(true);

    // POST /api/admin/register：按所选角色注册后台账号
    window.AdminApi.http.post('/api/admin/register', {
      username: username,
      nickname: nickname || null,
      password: password,
      role: role,
      agreePrivacy: true
    }).then(function (response) {
      var body = response.data || {};
      showSuccess((body.message || '后台账号注册成功') + '，正在跳转登录页…');
      setLoading(false);
      setTimeout(function () {
        window.location.href = 'login.html?registered=1';
      }, 1200);
    }).catch(function (error) {
      showError(window.AdminApi.errorMessage(error, '注册失败，请稍后重试'));
      setLoading(false);
    });
  }

  function init() {
    var form = $('[data-register-form]');
    if (!form) return;
    form.addEventListener('submit', handleSubmit);
    form.username.focus();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
