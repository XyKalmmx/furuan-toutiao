/*!
 * api.js — 福软头条 C 端统一接口层
 * 依赖：axios（CDN）、js/common.js（FT.common.toast）
 * 用法：在 common.js 之后引入 <script src="js/api.js"></script>
 *
 * 职责：
 *   1. 创建指向 http://127.0.0.1:8080 的 Axios 实例；
 *   2. 请求拦截器自动从 localStorage 读取 ft_token 并附加 Authorization: Bearer <token>；
 *   3. 统一解析后端 { code, message, data } 响应与错误提示；
 *   4. 统一处理登录态、时间格式化、字段占位与栏目映射。
 */
(function (window, document) {
  'use strict';

  var BASE_URL = 'http://127.0.0.1:8080';

  /* ------------------------------------------------------------------------
   * Axios 统一实例
   * ---------------------------------------------------------------------- */
  var http = window.axios.create({
    baseURL: BASE_URL,
    timeout: 10000
  });

  // 设备标识：游客阅读量按自然日去重使用，本地生成并持久化
  function getDeviceId() {
    try {
      var id = localStorage.getItem('ft_device_id');
      if (!id) {
        id = 'web-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10);
        localStorage.setItem('ft_device_id', id);
      }
      return id;
    } catch (e) {
      return '';
    }
  }

  // 请求拦截器：已登录时自动携带 Bearer Token，并附加设备标识
  http.interceptors.request.use(function (config) {
    config.headers = config.headers || {};
    try {
      var token = localStorage.getItem('ft_token');
      if (token) {
        config.headers.Authorization = 'Bearer ' + token;
      }
    } catch (e) {
      /* 隐私模式下 localStorage 不可用时忽略 */
    }
    var deviceId = getDeviceId();
    if (deviceId) {
      config.headers['X-Device-Id'] = deviceId;
    }
    return config;
  });

  // 响应拦截器：直接返回完整响应，页面按 res.data.data 取业务数据
  http.interceptors.response.use(
    function (response) {
      return response;
    },
    function (error) {
      return Promise.reject(error);
    }
  );

  /* ------------------------------------------------------------------------
   * 错误提示：优先使用后端 message，网络异常统一“服务暂不可用”
   * ---------------------------------------------------------------------- */
  function errorMessage(error, fallback) {
    if (error && error.response) {
      var body = error.response.data;
      if (body && body.message) return body.message;
      if (error.response.status === 401) return '请先登录';
      if (error.response.status === 403) return '没有操作权限';
      if (error.response.status === 404) return '内容不存在或已下线';
      return '操作失败（' + error.response.status + '）';
    }
    if (error && error.code === 'ECONNABORTED') return '请求超时，请稍后再试';
    return fallback || '服务暂不可用';
  }

  function isUnauthorized(error) {
    return !!(error && error.response && error.response.status === 401);
  }

  /* ------------------------------------------------------------------------
   * 会话：ft_token 保存 Token 原文；ft_user 保存用户信息 JSON
   * ---------------------------------------------------------------------- */
  function getToken() {
    try {
      return localStorage.getItem('ft_token') || '';
    } catch (e) {
      return '';
    }
  }

  function getCurrentUser() {
    try {
      return JSON.parse(localStorage.getItem('ft_user') || 'null');
    } catch (e) {
      return null;
    }
  }

  function roleText(role) {
    var map = {
      USER: '普通用户',
      EDITOR: '内容编辑',
      AUDITOR: '审核员',
      ADMIN: '管理员'
    };
    return map[role] || '普通用户';
  }

  // 登录成功：写入 ft_token 与 ft_user
  function saveSession(data) {
    var user = (data && data.user) || {};
    try {
      localStorage.setItem('ft_token', data.token || '');
      localStorage.setItem('ft_user', JSON.stringify({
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
      localStorage.removeItem('ft_token');
      localStorage.removeItem('ft_user');
    } catch (e) {
      /* 忽略 */
    }
  }

  // 当前页面地址（用于登录后回跳）
  function currentUrl() {
    var file = window.location.pathname.split('/').pop() || 'index.html';
    return file + window.location.search;
  }

  function loginUrl() {
    return 'login.html?redirect=' + encodeURIComponent(currentUrl());
  }

  /**
   * 未登录拦截：提示并跳转登录页，不发起请求。
   * 返回 true 表示已登录，可以继续；false 表示已触发跳转。
   */
  function requireLogin() {
    if (getToken()) return true;
    if (window.FT && window.FT.common && typeof window.FT.common.toast === 'function') {
      window.FT.common.toast('请先登录后再操作', 'error');
    }
    setTimeout(function () {
      window.location.href = loginUrl();
    }, 700);
    return false;
  }

  /* ------------------------------------------------------------------------
   * 时间格式化：兼容 ISO 8601（2026-11-20T09:30:00+08:00）与普通日期
   * ---------------------------------------------------------------------- */
  function formatDateTime(value, withTime) {
    if (!value) return '';
    var text = String(value);
    var match = text.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/);
    if (!match) {
      return text.length > 10 ? text.slice(0, 10) : text;
    }
    var date = match[1] + '-' + match[2] + '-' + match[3];
    if (withTime === false) return date;
    return date + ' ' + match[4] + ':' + match[5];
  }

  /* ------------------------------------------------------------------------
   * 字段占位：避免页面上出现 undefined / null
   * ---------------------------------------------------------------------- */
  function text(value, fallback) {
    if (value === null || value === undefined || value === '') return fallback || '';
    return String(value);
  }

  // 无封面时使用内联 SVG 占位图，不依赖外部资源
  var PLACEHOLDER_IMAGE = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="800" height="450" viewBox="0 0 800 450">' +
      '<rect width="800" height="450" fill="#f2efe9"/>' +
      '<g fill="none" stroke="#c8c2b6" stroke-width="8" stroke-linecap="round" stroke-linejoin="round">' +
        '<rect x="300" y="150" width="200" height="150" rx="12"/>' +
        '<circle cx="355" cy="200" r="20"/>' +
        '<path d="M310 285l60-60 45 45 35-35 40 50"/>' +
      '</g>' +
      '<text x="400" y="345" text-anchor="middle" font-family="sans-serif" font-size="28" fill="#696e78">暂无图片</text>' +
    '</svg>'
  );

  function cover(value) {
    return value ? String(value) : PLACEHOLDER_IMAGE;
  }

  /* ------------------------------------------------------------------------
   * 栏目：接口只返回 categoryId 与名称，前端导航仍使用 ?cat= 英文标识
   * ---------------------------------------------------------------------- */
  var CATEGORY_NAMES = {
    campus: '校园动态',
    notice: '通知公告',
    research: '教学科研',
    activity: '学生活动',
    career: '招生就业',
    logistics: '后勤服务'
  };

  // 兼容不同初始化数据下栏目名称的差异，按候选名称依次匹配
  var CATEGORY_ALIASES = {
    campus: ['校园动态', '学院新闻', '校园新闻', '校园要闻'],
    notice: ['通知公告', '通知'],
    research: ['教学科研', '科研动态', '学术科研'],
    activity: ['学生活动', '校园活动', '社团活动'],
    career: ['招生就业', '就业创业', '招生'],
    logistics: ['后勤服务']
  };

  /**
   * 拉取栏目列表：GET /api/category/list（前台公开）
   * 返回 Promise<Array<{categoryId,name}>>
   */
  function loadCategories() {
    return http.get('/api/category/list').then(function (response) {
      var data = response.data && response.data.data;
      var list = (data && data.list) || [];
      return list;
    });
  }

  // 按 id 查栏目名称，缺失返回“未分类”
  function categoryName(list, categoryId) {
    if (categoryId === null || categoryId === undefined) return '未分类';
    var found = null;
    (list || []).forEach(function (item) {
      if (String(item.categoryId) === String(categoryId)) found = item;
    });
    return found ? found.name : '未分类';
  }

  // 按英文标识（campus/notice…）解析栏目 ID，解析失败返回 null
  function categoryIdBySlug(list, slug) {
    if (!slug) return null;
    var aliases = CATEGORY_ALIASES[slug] || [];
    var fallbackName = CATEGORY_NAMES[slug];
    var matched = null;
    (list || []).forEach(function (item) {
      if (matched) return;
      if (aliases.indexOf(item.name) > -1) matched = item;
    });
    if (!matched && fallbackName) {
      (list || []).forEach(function (item) {
        if (!matched && item.name === fallbackName) matched = item;
      });
    }
    return matched ? matched.categoryId : null;
  }

  // 按栏目 ID 反查英文标识，未知返回空串
  function slugByCategoryId(list, categoryId) {
    var name = categoryName(list, categoryId);
    var slug = '';
    Object.keys(CATEGORY_ALIASES).forEach(function (key) {
      if (slug) return;
      if (CATEGORY_ALIASES[key].indexOf(name) > -1) slug = key;
    });
    return slug;
  }

  /* ------------------------------------------------------------------------
   * 导出
   * ---------------------------------------------------------------------- */
  window.FT = window.FT || {};
  window.FT.api = {
    BASE_URL: BASE_URL,
    http: http,
    errorMessage: errorMessage,
    isUnauthorized: isUnauthorized,
    getToken: getToken,
    getDeviceId: getDeviceId,
    getCurrentUser: getCurrentUser,
    saveSession: saveSession,
    clearSession: clearSession,
    currentUrl: currentUrl,
    loginUrl: loginUrl,
    requireLogin: requireLogin,
    formatDateTime: formatDateTime,
    text: text,
    cover: cover,
    placeholderImage: PLACEHOLDER_IMAGE,
    loadCategories: loadCategories,
    categoryName: categoryName,
    categoryIdBySlug: categoryIdBySlug,
    slugByCategoryId: slugByCategoryId,
    CATEGORY_NAMES: CATEGORY_NAMES
  };
})(window, document);
