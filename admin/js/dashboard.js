/*!
 * admin/js/dashboard.js — 数据看板
 * 依赖：admin/js/api.js（AdminApi）
 *
 * 接口：GET /api/admin/dashboard（仅 ADMIN）
 * 返回六个字段（与后端 DashboardVO 一致）：
 *   todayPublishedCount 今日发布量
 *   pendingAuditCount   待审数
 *   publishedNewsTotal  已发布新闻数（status = PUBLISHED 总量）
 *   userTotal           总用户数（启用账号）
 *   commentTotal        总评论数（正常评论）
 *   totalViewCount      总阅读量（news.view_count 求和）
 */
(function (window, document) {
  'use strict';

  var FIELDS = [
    'todayPublishedCount',
    'pendingAuditCount',
    'publishedNewsTotal',
    'userTotal',
    'commentTotal',
    'totalViewCount'
  ];

  function $(selector) {
    return document.querySelector(selector);
  }

  function setStat(name, value) {
    var node = document.querySelector('[data-stat="' + name + '"]');
    if (!node) return;
    node.textContent = (value === null || value === undefined) ? '—' : String(value);
  }

  function setState(message, isError) {
    var state = $('[data-dashboard-state]');
    if (!state) return;

    if (!message) {
      state.hidden = true;
      state.textContent = '';
      return;
    }
    state.hidden = false;
    state.className = 'admin-state' + (isError ? ' is-error' : '');
    state.textContent = message;
  }

  function setLoading() {
    FIELDS.forEach(function (name) {
      setStat(name, '…');
    });
  }

  function loadDashboard() {
    setLoading();
    setState('');

    // 看板聚合数据：GET /api/admin/dashboard
    window.AdminApi.http.get('/api/admin/dashboard').then(function (response) {
      var data = (response.data && response.data.data) || {};
      FIELDS.forEach(function (name) {
        setStat(name, data[name]);
      });
    }).catch(function (error) {
      FIELDS.forEach(function (name) {
        setStat(name, '—');
      });
      setState('看板数据加载失败：' + window.AdminApi.errorMessage(error, '请确认后端服务已启动'), true);
    });
  }

  function init() {
    if (!window.AdminApi.requireAuth()) return;

    var guardBox = $('[data-page-guard]');
    var panel = $('[data-dashboard-panel]');

    // 看板接口仅管理员可访问，其他角色只给出提示，不发请求
    if (!window.AdminApi.hasRole(['ADMIN'])) {
      if (panel) panel.hidden = true;
      window.AdminApi.setNotice(guardBox,
        '当前账号角色为' + window.AdminApi.roleText((window.AdminApi.getCurrentUser() || {}).role) +
        '，数据看板仅管理员可查看。可使用左侧菜单进入有权限的页面。', 'warning');
      return;
    }

    var refresh = $('[data-dashboard-refresh]');
    if (refresh) refresh.addEventListener('click', loadDashboard);

    loadDashboard();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
