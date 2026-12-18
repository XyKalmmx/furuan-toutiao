/*!
 * admin/js/common.js — 福软头条 B 端公共逻辑
 * 依赖：无（原生 JS，ES5 写法）
 * 用法：<script src="js/common.js"></script>（建议放在页面底部、api.js 之前）
 *
 * 职责：
 *   1. 左侧菜单高亮（原逻辑保留）；
 *   2. 登录守卫：除登录页（body[data-public]）外，无 ft_token 直接跳登录页；
 *   3. 顶部展示当前登录人昵称/角色，退出登录时清除 ft_token / ft_user；
 *   4. 按 data-roles 隐藏当前角色无权访问的菜单（接口仍会二次校验）。
 *
 * 页面钩子：
 *   <body data-menu="audit">
 *   <span data-admin-user-name></span>
 *   <span data-admin-user-role></span>
 *   <span class="avatar" data-admin-avatar></span>
 *   <button data-admin-logout>退出</button>
 *   <a class="menu-item" data-menu-key="system" data-roles="ADMIN" href="system-manage.html">系统管理</a>
 */
(function (window, document) {
  'use strict';

  var STYLE_ID = 'admin-common-style';
  var TOKEN_KEY = 'ft_token';
  var USER_KEY = 'ft_user';
  var LOGIN_PAGE = 'login.html';

  var ROLE_TEXT = {
    USER: '普通用户',
    EDITOR: '内容编辑',
    AUDITOR: '审核员',
    ADMIN: '管理员'
  };

  function ensureStyle() {
    if (document.getElementById(STYLE_ID)) return;

    var style = document.createElement('style');
    style.id = STYLE_ID;
    style.textContent = [
      '[data-admin-menu] .is-active{color:#c0192e;background:#fbecee;font-weight:700;}',
      '[data-admin-menu] .is-active::before{background:#c0192e;}',
      '.admin-link-btn{border:0;background:none;padding:0;color:#696e78;font-size:13px;cursor:pointer;}',
      '.admin-link-btn:hover{color:#c0192e;}',
      '.admin-toast{position:fixed;left:50%;top:76px;transform:translateX(-50%);z-index:900;',
      'max-width:min(560px,90vw);padding:10px 18px;border-radius:8px;background:rgba(24,25,30,.94);',
      'color:#fff;font-size:13px;line-height:1.6;box-shadow:0 12px 30px rgba(0,0,0,.2);word-break:break-all;}'
    ].join('');
    document.head.appendChild(style);
  }

  function toast(message) {
    if (!message) return;

    // api.js 已加载时复用其 Toast，保持提示位置与样式一致
    if (window.AdminApi && typeof window.AdminApi.toast === 'function') {
      window.AdminApi.toast(message);
      return;
    }

    ensureStyle();
    var tip = document.createElement('div');
    tip.className = 'admin-toast';
    tip.setAttribute('role', 'status');
    tip.textContent = message;
    document.body.appendChild(tip);

    setTimeout(function () {
      if (tip.parentNode) tip.parentNode.removeChild(tip);
    }, 2400);
  }

  /* ------------------------------------------------------------------------
   * 会话与登录守卫
   * ---------------------------------------------------------------------- */
  function getToken() {
    try {
      return localStorage.getItem(TOKEN_KEY) || '';
    } catch (e) {
      return '';
    }
  }

  function getUser() {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY) || 'null');
    } catch (e) {
      return null;
    }
  }

  function currentFile() {
    return window.location.pathname.split('/').pop() || '';
  }

  function guard() {
    // 登录页通过 body[data-public] 跳过守卫，避免重定向循环
    if (document.body.hasAttribute('data-public')) return;
    if (getToken()) return;

    var redirect = currentFile() + window.location.search;
    window.location.replace(LOGIN_PAGE + '?redirect=' + encodeURIComponent(redirect));
  }

  /* ------------------------------------------------------------------------
   * 顶部当前用户与退出
   * ---------------------------------------------------------------------- */
  function fillUser() {
    var user = getUser();
    if (!user) return;

    var name = user.nickname || user.username || '后台用户';
    var roleName = ROLE_TEXT[user.role] || '';

    Array.prototype.forEach.call(document.querySelectorAll('[data-admin-user-name]'), function (node) {
      node.textContent = name;
    });
    Array.prototype.forEach.call(document.querySelectorAll('[data-admin-user-role]'), function (node) {
      node.textContent = roleName;
    });
    Array.prototype.forEach.call(document.querySelectorAll('[data-admin-avatar]'), function (node) {
      node.textContent = name.charAt(0);
    });
  }

  function initLogout() {
    Array.prototype.forEach.call(document.querySelectorAll('[data-admin-logout]'), function (button) {
      button.addEventListener('click', function (event) {
        event.preventDefault();
        if (window.AdminApi && typeof window.AdminApi.clearSession === 'function') {
          window.AdminApi.clearSession();
        } else {
          try {
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(USER_KEY);
          } catch (e) {
            /* 忽略 */
          }
        }
        window.location.href = LOGIN_PAGE;
      });
    });
  }

  /* ------------------------------------------------------------------------
   * 按角色隐藏菜单（仅展示层，接口仍会校验）
   * ---------------------------------------------------------------------- */
  function filterMenuByRole() {
    var user = getUser();
    var role = user && user.role;

    Array.prototype.forEach.call(document.querySelectorAll('[data-roles]'), function (item) {
      var roles = (item.getAttribute('data-roles') || '').split(',');
      var allowed = false;
      roles.forEach(function (value) {
        if (value.trim() === role) allowed = true;
      });
      if (!allowed) item.hidden = true;
      if (allowed && role === 'AUDITOR' && item.getAttribute('data-menu-key') === 'system') {
        item.textContent = '评论管理';
      }
    });
  }

  /* ------------------------------------------------------------------------
   * 左侧菜单高亮（保留原逻辑）
   * ---------------------------------------------------------------------- */
  function menuRoot() {
    return document.querySelector('[data-admin-menu]') ||
      document.querySelector('.admin-menu') ||
      document.querySelector('.side-menu');
  }

  function menuItems(root) {
    if (!root) return [];
    return root.querySelectorAll('a, button, [data-menu-item]');
  }

  function setActive(item, root) {
    if (!item) return;
    Array.prototype.forEach.call(menuItems(root), function (node) {
      node.classList.remove('is-active');
      node.removeAttribute('aria-current');
    });
    item.classList.add('is-active');
    item.setAttribute('aria-current', 'page');
  }

  function fileOf(href) {
    if (!href || href.charAt(0) === '#') return '';
    var clean = href.split('?')[0].split('#')[0];
    return clean.split('/').pop();
  }

  function initMenu() {
    var root = menuRoot();
    if (!root) return;

    var currentName = currentFile();
    var configured = document.body.getAttribute('data-menu') || '';
    var matched = null;

    Array.prototype.forEach.call(menuItems(root), function (item) {
      if (item.classList.contains('is-active')) matched = item;
      if (matched) return;

      var key = item.getAttribute('data-menu-key');
      if (configured && key === configured) {
        matched = item;
        return;
      }
      if (currentName && fileOf(item.getAttribute('href')) === currentName) {
        matched = item;
      }
    });

    if (matched) setActive(matched, root);

    root.addEventListener('click', function (event) {
      var item = event.target.closest('a, button, [data-menu-item]');
      if (!item || !root.contains(item)) return;

      var href = item.getAttribute('href');
      if (href && (href.charAt(0) === '#' || href.indexOf('javascript:') === 0)) {
        event.preventDefault();
      }

      setActive(item, root);
    });
  }

  function init() {
    ensureStyle();
    guard();
    fillUser();
    filterMenuByRole();
    initLogout();
    initMenu();
  }

  window.AdminCommon = {
    init: init,
    toast: toast,
    setActive: function (item) {
      setActive(item, menuRoot());
    },
    getUser: getUser,
    getToken: getToken,
    roleText: function (role) {
      return ROLE_TEXT[role] || '';
    }
  };

  // 脚本位于页面底部，body 已存在，可立即执行守卫
  if (document.body) {
    init();
  } else if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
