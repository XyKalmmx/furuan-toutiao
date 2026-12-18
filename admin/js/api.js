/*!
 * admin/js/api.js — 福软头条 B 端统一接口层
 * 依赖：axios（CDN 1.7.9）
 * 用法：<script src="https://cdn.jsdelivr.net/npm/axios@1.7.9/dist/axios.min.js"></script>
 *       <script src="js/api.js"></script>
 *
 * 职责：
 *   1. 创建指向 http://127.0.0.1:8080 的 Axios 实例；
 *   2. 请求拦截器自动从 localStorage 读取 ft_token 并附加 Authorization: Bearer <token>；
 *   3. 401（未登录 / Token 失效）时清除会话并跳转 admin/login.html；
 *      403 表示角色无权限，保留在页面内提示后端 message，不跳登录页；
 *   4. 统一解析后端 { code, message, data } 响应与错误提示；
 *   5. 提供会话读写、角色判断、时间格式化、新闻/账号/栏目状态文案与样式映射。
 */
(function (window, document) {
  'use strict';

  var BASE_URL = 'http://127.0.0.1:8080';
  var TOKEN_KEY = 'ft_token';
  var USER_KEY = 'ft_user';
  var LOGIN_PAGE = 'login.html';
  var REGISTER_PAGE = 'register.html';

  var ROLE_TEXT = {
    USER: '普通用户',
    EDITOR: '内容编辑',
    AUDITOR: '审核员',
    ADMIN: '管理员'
  };

  var NEWS_STATUS_TEXT = {
    DRAFT: '草稿',
    PENDING: '待审核',
    APPROVED: '已通过（待发布）',
    REJECTED: '已驳回',
    PUBLISHED: '已发布',
    TAKEN_DOWN: '已撤下',
    SCHEDULED: '定时待发布'
  };

  var USER_STATUS_TEXT = {
    ENABLED: '启用',
    DISABLED: '停用',
    CANCELED: '已注销'
  };

  var CATEGORY_STATUS_TEXT = {
    ENABLED: '显示中',
    DISABLED: '已隐藏'
  };

  /* ------------------------------------------------------------------------
   * Toast：接口层自带，避免页面漏引 common.js 时没有任何提示
   * ---------------------------------------------------------------------- */
  var STYLE_ID = 'admin-api-style';

  function ensureStyle() {
    if (document.getElementById(STYLE_ID)) return;

    var style = document.createElement('style');
    style.id = STYLE_ID;
    style.textContent = [
      '.admin-toast{position:fixed;left:50%;top:76px;transform:translateX(-50%);z-index:900;',
      'max-width:min(560px,90vw);padding:10px 18px;border-radius:8px;background:rgba(24,25,30,.94);',
      'color:#fff;font-size:13px;line-height:1.6;box-shadow:0 12px 30px rgba(0,0,0,.2);',
      'word-break:break-all;}'
    ].join('');
    document.head.appendChild(style);
  }

  function toast(message) {
    if (!message) return;
    ensureStyle();

    var tip = document.createElement('div');
    tip.className = 'admin-toast';
    tip.setAttribute('role', 'status');
    tip.textContent = message;
    document.body.appendChild(tip);

    setTimeout(function () {
      if (tip.parentNode) tip.parentNode.removeChild(tip);
    }, 2600);
  }

  /* ------------------------------------------------------------------------
   * Axios 统一实例
   * ---------------------------------------------------------------------- */
  function axiosUnavailableError() {
    var error = new Error('Axios 加载失败');
    error.friendlyMessage = 'Axios 加载失败，请检查网络后刷新页面';
    return error;
  }

  var redirecting = false;

  var http;
  if (window.axios && typeof window.axios.create === 'function') {
    http = window.axios.create({
      baseURL: BASE_URL,
      timeout: 10000
    });

    // 请求拦截器：已登录时自动携带 Bearer Token
    http.interceptors.request.use(function (config) {
      try {
        var token = localStorage.getItem(TOKEN_KEY);
        if (token) {
          config.headers = config.headers || {};
          config.headers.Authorization = 'Bearer ' + token;
        }
      } catch (e) {
        /* 隐私模式下 localStorage 不可用时忽略 */
      }
      return config;
    });

    // 响应拦截器：401 统一清会话并回登录页；403 交由页面展示无权限原因
    http.interceptors.response.use(
      function (response) {
        return response;
      },
      function (error) {
        var status = error && error.response && error.response.status;
        // 仅 401（未登录 / Token 失效）清除会话并回登录页；403 保留在页面内由页面展示后端 message
        if (status === 401 && !isAuthPage() && !redirecting) {
          redirecting = true;
          clearSession();
          toast('登录已失效，请重新登录');
          setTimeout(goLogin, 900);
        }
        return Promise.reject(error);
      }
    );
  } else {
    // CDN 不可用时给出可读错误，页面仍能渲染加载/错误状态
    var reject = function () {
      return Promise.reject(axiosUnavailableError());
    };
    http = { get: reject, post: reject, put: reject, delete: reject };
  }

  /* ------------------------------------------------------------------------
   * 错误提示：优先使用后端 message
   * ---------------------------------------------------------------------- */
  function errorMessage(error, fallback) {
    if (error && error.friendlyMessage) return error.friendlyMessage;

    if (error && error.response) {
      var body = error.response.data;
      if (body && body.message) return body.message;

      var status = error.response.status;
      if (status === 401) return '请先登录';
      if (status === 403) return '没有操作权限';
      if (status === 404) return '内容不存在';
      if (status === 409) return '当前状态不允许该操作';
      return '操作失败（' + status + '）';
    }
    if (error && error.code === 'ECONNABORTED') return '请求超时，请稍后再试';
    return fallback || '服务暂不可用，请确认后端已启动';
  }

  /* ------------------------------------------------------------------------
   * 会话：与 C 端共用 ft_token / ft_user
   * ---------------------------------------------------------------------- */
  function getToken() {
    try {
      return localStorage.getItem(TOKEN_KEY) || '';
    } catch (e) {
      return '';
    }
  }

  function getCurrentUser() {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY) || 'null');
    } catch (e) {
      return null;
    }
  }

  function roleText(role) {
    return ROLE_TEXT[role] || '普通用户';
  }

  // 登录成功：写入 ft_token 与 ft_user（与 C 端字段保持一致）
  function saveSession(data) {
    var user = (data && data.user) || {};
    try {
      localStorage.setItem(TOKEN_KEY, data.token || '');
      localStorage.setItem(USER_KEY, JSON.stringify({
        userId: user.userId,
        account: user.username || '',
        username: user.username || '',
        nickname: user.nickname || user.username || '',
        avatar: user.avatar || '',
        role: user.role || 'USER',
        roleText: roleText(user.role)
      }));
    } catch (e) {
      /* 存储失败时不影响跳转 */
    }
  }

  function clearSession() {
    try {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    } catch (e) {
      /* 忽略 */
    }
  }

  function currentFile() {
    return window.location.pathname.split('/').pop() || '';
  }

  function isLoginPage() {
    return currentFile() === LOGIN_PAGE;
  }

  // 登录页与注册页都属于“未登录入口”，接口报错时只做页面提示，不跳转
  function isAuthPage() {
    var file = currentFile();
    return file === LOGIN_PAGE || file === REGISTER_PAGE;
  }

  function goLogin() {
    var redirect = currentFile() + window.location.search;
    window.location.href = LOGIN_PAGE + '?redirect=' + encodeURIComponent(redirect);
  }

  // 页面级登录守卫：无 Token 直接回登录页，返回 false
  function requireAuth() {
    if (getToken()) return true;
    var redirect = currentFile() + window.location.search;
    window.location.replace(LOGIN_PAGE + '?redirect=' + encodeURIComponent(redirect));
    return false;
  }

  // 角色判断：roles 为数组，命中返回 true
  function hasRole(roles) {
    var user = getCurrentUser();
    var role = user && user.role;
    return !!(role && roles && roles.indexOf(role) > -1);
  }

  /* ------------------------------------------------------------------------
   * 展示辅助
   * ---------------------------------------------------------------------- */
  function formatDateTime(value) {
    if (!value) return '';
    var text = String(value);
    var match = text.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/);
    if (!match) return text.length > 10 ? text.slice(0, 10) : text;
    return match[1] + '-' + match[2] + '-' + match[3] + ' ' + match[4] + ':' + match[5];
  }

  function text(value, fallback) {
    if (value === null || value === undefined || value === '') return fallback || '';
    return String(value);
  }

  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function newsStatusText(status) {
    return NEWS_STATUS_TEXT[String(status || '').toUpperCase()] || text(status, '未知');
  }

  function newsStatusClass(status) {
    var value = String(status || '').toUpperCase();
    if (value === 'PENDING') return 'is-pending';
    if (value === 'PUBLISHED' || value === 'APPROVED') return 'is-approved';
    if (value === 'REJECTED' || value === 'TAKEN_DOWN') return 'is-danger';
    return '';
  }

  function userStatusText(status) {
    return USER_STATUS_TEXT[String(status || '').toUpperCase()] || text(status, '未知');
  }

  function userStatusClass(status) {
    return String(status || '').toUpperCase() === 'ENABLED' ? 'is-approved' : 'is-danger';
  }

  function categoryStatusText(status) {
    return CATEGORY_STATUS_TEXT[String(status || '').toUpperCase()] || text(status, '未知');
  }

  /**
   * 渲染页面级提示（角色不足、接口能力缺失等）
   * level: info / warning / error
   */
  function setNotice(element, message, level) {
    if (!element) return;
    if (!message) {
      element.hidden = true;
      element.textContent = '';
      return;
    }
    element.hidden = false;
    element.className = 'admin-notice is-' + (level || 'info');
    element.textContent = message;
  }

  /* ------------------------------------------------------------------------
   * 导出
   * ---------------------------------------------------------------------- */
  window.AdminApi = {
    BASE_URL: BASE_URL,
    http: http,
    toast: toast,
    errorMessage: errorMessage,
    getToken: getToken,
    getCurrentUser: getCurrentUser,
    saveSession: saveSession,
    clearSession: clearSession,
    requireAuth: requireAuth,
    goLogin: goLogin,
    isLoginPage: isLoginPage,
    isAuthPage: isAuthPage,
    hasRole: hasRole,
    roleText: roleText,
    formatDateTime: formatDateTime,
    text: text,
    escapeHtml: escapeHtml,
    newsStatusText: newsStatusText,
    newsStatusClass: newsStatusClass,
    userStatusText: userStatusText,
    userStatusClass: userStatusClass,
    categoryStatusText: categoryStatusText,
    setNotice: setNotice,
    ROLE_TEXT: ROLE_TEXT,
    NEWS_STATUS_TEXT: NEWS_STATUS_TEXT
  };

})(window, document);
