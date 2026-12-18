/*!
 * auth.js — 福软头条 C 端登录表单校验
 * 依赖：无（原生 JS，ES5 写法）
 * 用法：<script src="js/auth.js" defer></script>
 *
 * 默认只处理带 data-auth-form 的表单，避免和页面里已有的登录逻辑重复绑定：
 *   <form data-auth-form data-mock-submit="true" data-redirect="index.html">…</form>
 *
 * 也可以手动调用：
 *   FTAuth.validateLogin(account, password)
 *   FTAuth.bindLoginForm(document.getElementById('loginForm'))
 */
(function (window, document) {
  'use strict';

  // 与 SRS NFR-07 一致：普通用户密码至少 8 位且包含字母和数字
  var MIN_LENGTH = 8;
  var MAX_LENGTH = 20;

  /* ------------------------------------------------------------------------
   * 校验规则：账号非空；普通用户密码至少 8 位且包含字母和数字（NFR-07）
   * 返回 { valid, errors: { account, password }, message }
   * ---------------------------------------------------------------------- */
  function validateLogin(account, password) {
    var errors = {};
    var acc = String(account == null ? '' : account).trim();
    var pwd = String(password == null ? '' : password);

    if (!acc) {
      errors.account = '请输入账号';
    }

    if (!pwd) {
      errors.password = '请输入密码';
    } else if (pwd.length < MIN_LENGTH) {
      errors.password = '密码至少 8 位，且包含字母和数字';
    } else if (pwd.length > MAX_LENGTH) {
      errors.password = '密码不能超过 ' + MAX_LENGTH + ' 位';
    } else if (!/(?=.*[A-Za-z])(?=.*\d)/.test(pwd)) {
      errors.password = '密码至少 8 位，且包含字母和数字';
    }

    return {
      valid: !errors.account && !errors.password,
      errors: errors,
      message: errors.account || errors.password || ''
    };
  }

  /* ------------------------------------------------------------------------
   * 错误提示：优先写到 .field-error，没有就自动补一个
   * ---------------------------------------------------------------------- */
  function fieldOf(input) {
    return input && input.closest ? input.closest('.field') : null;
  }

  function errorBoxOf(input) {
    var field = fieldOf(input);
    if (!field) return null;

    var box = field.querySelector('.field-error');
    if (!box) {
      box = document.createElement('div');
      box.className = 'field-error';
      field.appendChild(box);
    }
    return box;
  }

  function showError(input, message) {
    var field = fieldOf(input);
    var box = errorBoxOf(input);
    if (field) field.classList.add('has-error');
    if (box) {
      box.textContent = message;
      box.style.display = '';
    }
  }

  function clearError(input) {
    var field = fieldOf(input);
    var box = errorBoxOf(input);
    if (field) field.classList.remove('has-error');
    if (box) box.textContent = '';
  }

  /* ------------------------------------------------------------------------
   * 绑定登录表单
   * - 校验不通过：阻止提交、定位第一个错误
   * - 校验通过且 data-mock-submit="true"：模拟登录并跳转
   * - 校验通过但没开 mock：交给表单自身的提交逻辑
   * ---------------------------------------------------------------------- */
  function bindLoginForm(form) {
    if (!form || form.dataset.authBound === '1') return;
    form.dataset.authBound = '1';

    var account = form.querySelector('[name="account"], #loginAccount');
    var password = form.querySelector('[name="password"], #loginPassword');
    if (!account || !password) return;

    account.addEventListener('input', function () { clearError(account); });
    password.addEventListener('input', function () { clearError(password); });

    form.addEventListener('submit', function (event) {
      var result = validateLogin(account.value, password.value);

      if (!result.valid) {
        event.preventDefault();
        if (result.errors.account) {
          showError(account, result.errors.account);
          account.focus();
        } else {
          showError(password, result.errors.password);
          password.focus();
        }
        return;
      }

      clearError(account);
      clearError(password);

      // 校验通过后交回页面自身的真实接口登录逻辑处理；
      // 不再写 mock-token / mock ft_user，避免误用假数据。
    });
  }

  function init() {
    var forms = document.querySelectorAll('form[data-auth-form]');
    Array.prototype.forEach.call(forms, function (form) {
      bindLoginForm(form);
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }

  var api = {
    MIN_LENGTH: MIN_LENGTH,
    MAX_LENGTH: MAX_LENGTH,
    validateLogin: validateLogin,
    bindLoginForm: bindLoginForm,
    init: init
  };

  window.FTAuth = api;
  window.FT = window.FT || {};
  window.FT.auth = api;
})(window, document);
