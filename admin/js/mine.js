/*!
 * admin/js/mine.js — 我的投稿
 * 依赖：admin/js/api.js（AdminApi）
 *
 * 接口：GET /api/news/mine?status=&page=&size=
 *   后端按登录 Token 取当前用户 ID，只返回本人稿件；
 *   返回字段：newsId / title / status / submitTime / rejectReason / createTime
 *   仅 EDITOR / ADMIN 可用（其他角色后端 403）。
 */
(function (window, document) {
  'use strict';

  var api = window.AdminApi;

  var state = {
    loading: false,
    role: ''
  };

  function $(selector) {
    return document.querySelector(selector);
  }

  function renderLoading() {
    var body = $('[data-mine-body]');
    if (body) body.innerHTML = '<tr><td colspan="5" class="admin-empty">加载中…</td></tr>';
    var count = $('[data-mine-count]');
    if (count) count.textContent = '加载中…';
  }

  function renderError(message) {
    var body = $('[data-mine-body]');
    if (body) {
      body.innerHTML = '<tr><td colspan="5" class="admin-empty">加载失败：' +
        api.escapeHtml(message) + '</td></tr>';
    }
    var count = $('[data-mine-count]');
    if (count) count.textContent = '加载失败';
  }

  function renderList(list, total) {
    var body = $('[data-mine-body]');
    var count = $('[data-mine-count]');
    if (count) count.textContent = '共 ' + total + ' 篇稿件';

    if (!body) return;
    if (!list.length) {
      body.innerHTML = '<tr><td colspan="5" class="admin-empty">暂无符合条件的稿件</td></tr>';
      return;
    }

    body.innerHTML = list.map(function (item) {
      var status = String(item.status || '').toUpperCase();
      var reason = '-';
      if (status === 'REJECTED') {
        reason = api.text(item.rejectReason, '未填写驳回原因');
      }
      return '<tr>' +
        '<td class="col-title">' + api.escapeHtml(api.text(item.title, '无标题')) + '</td>' +
        '<td><span class="status ' + api.newsStatusClass(status) + '">' +
          api.escapeHtml(api.newsStatusText(status)) + '</span></td>' +
        '<td>' + api.escapeHtml(api.formatDateTime(item.submitTime) || '—') + '</td>' +
        '<td class="col-wide" title="' + api.escapeHtml(reason) + '">' + api.escapeHtml(reason) + '</td>' +
        '<td>' + api.escapeHtml(api.formatDateTime(item.createTime) || '—') + '</td>' +
      '</tr>';
    }).join('');
  }

  function loadMine() {
    if (state.loading) return;
    state.loading = true;
    renderLoading();

    var select = $('[data-mine-status]');
    var status = select ? select.value : '';

    var params = { page: 1, size: 50 };
    if (status) params.status = status;

    // GET /api/news/mine：按 Token 取本人稿件，支持 status 筛选
    api.http.get('/api/news/mine', { params: params }).then(function (response) {
      var data = (response.data && response.data.data) || {};
      renderList(data.list || [], data.total || 0);
    }).catch(function (error) {
      renderError(api.errorMessage(error, '我的投稿加载失败'));
    }).then(function () {
      state.loading = false;
    });
  }

  function init() {
    if (!api.requireAuth()) return;

    var user = api.getCurrentUser() || {};
    state.role = user.role || '';

    // 我的投稿仅内容编辑与管理员可见，其他角色隐藏面板
    if (state.role !== 'EDITOR' && state.role !== 'ADMIN') {
      var panel = $('[data-mine-panel]');
      if (panel) panel.hidden = true;
      api.setNotice($('[data-page-guard]'),
        '当前账号角色为' + api.roleText(state.role) +
        '，我的投稿仅内容编辑或管理员可查看。', 'warning');
      return;
    }

    var query = $('[data-mine-query]');
    if (query) query.addEventListener('click', loadMine);

    var refresh = $('[data-mine-refresh]');
    if (refresh) refresh.addEventListener('click', loadMine);

    var select = $('[data-mine-status]');
    if (select) select.addEventListener('change', loadMine);

    loadMine();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
