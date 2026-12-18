/*!
 * admin/js/news.js — B 端新闻审核与发布
 * 依赖：admin/js/api.js（AdminApi）
 *
 * 接口：
 *   GET  /api/news/list?status=pending     待审核清单（后端已支持 status 参数）
 *   GET  /api/news/list?status=approved    已通过待发布清单
 *   GET  /api/news/list                    已发布新闻（不传 status，保持前台口径）
 *   GET  /api/category/list                栏目名称映射
 *   POST /api/news/audit/{id}              审核 { auditResult: "APPROVED"|"REJECTED", opinion }
 *   POST /api/news/{id}/publish            管理员发布 { publishMode: "IMMEDIATE" }
 *
 * 说明：审核通过只到 APPROVED，C 端不可见；必须由管理员调用 publish 才落 PUBLISHED。
 *       驳回落 REJECTED（已驳回），退回编辑修改后可重新提交；不支持定时发布。
 */
(function (window, document) {
  'use strict';

  var api = window.AdminApi;

  var state = {
    role: '',
    pending: [],
    approved: [],
    published: [],
    categories: [],
    pendingState: 'loading',
    approvedState: 'loading',
    publishedState: 'loading',
    pendingError: '',
    approvedError: '',
    publishedError: '',
    modal: null,
    modalMode: 'pass',
    modalId: null
  };

  function $(selector) {
    return document.querySelector(selector);
  }

  function categoryName(categoryId) {
    if (categoryId === null || categoryId === undefined) return '未分类';
    var found = null;
    state.categories.forEach(function (item) {
      if (String(item.categoryId) === String(categoryId)) found = item;
    });
    return found ? found.name : '未分类';
  }

  /* ------------------------------------------------------------------------
   * 表格渲染
   * ---------------------------------------------------------------------- */
  function renderPending() {
    var body = $('[data-pending-body]');
    var count = $('[data-pending-count]');
    if (!body) return;

    if (count) count.textContent = state.pendingState === 'loading'
      ? '加载中…'
      : '共 ' + state.pending.length + ' 篇待审核';

    if (state.pendingState === 'loading') {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">加载中…</td></tr>';
      return;
    }
    if (state.pendingState === 'error') {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">加载失败：' +
        api.escapeHtml(state.pendingError) + '</td></tr>';
      return;
    }
    if (!state.pending.length) {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">暂无待审核稿件</td></tr>';
      return;
    }

    var canAudit = state.role === 'AUDITOR' || state.role === 'ADMIN';
    body.innerHTML = state.pending.map(function (item) {
      var actions = canAudit
        ? '<button class="admin-btn admin-btn-primary admin-btn-sm" type="button" ' +
            'data-row-action="pass" data-news-id="' + api.escapeHtml(item.newsId) + '">通过</button> ' +
          '<button class="admin-btn admin-btn-danger admin-btn-sm" type="button" ' +
            'data-row-action="reject" data-news-id="' + api.escapeHtml(item.newsId) + '">驳回</button>'
        : '—';

      return '<tr>' +
        '<td>' + api.escapeHtml(item.newsId) + '</td>' +
        '<td class="col-title">' + api.escapeHtml(api.text(item.title, '无标题')) + '</td>' +
        '<td>' + api.escapeHtml(categoryName(item.categoryId)) + '</td>' +
        '<td>' + api.escapeHtml(api.text(item.author, '—')) + '</td>' +
        '<td><span class="status is-pending">待审核</span></td>' +
        '<td>' + actions + '</td>' +
      '</tr>';
    }).join('');
  }

  function renderApproved() {
    var body = $('[data-approved-body]');
    var count = $('[data-approved-count]');
    if (!body) return;

    if (count) count.textContent = state.approvedState === 'loading'
      ? '加载中…'
      : '共 ' + state.approved.length + ' 篇待发布';

    if (state.approvedState === 'loading') {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">加载中…</td></tr>';
      return;
    }
    if (state.approvedState === 'error') {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">加载失败：' +
        api.escapeHtml(state.approvedError) + '</td></tr>';
      return;
    }
    if (!state.approved.length) {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">暂无已通过待发布的稿件</td></tr>';
      return;
    }

    body.innerHTML = state.approved.map(function (item) {
      // 立即发布入口只对管理员显示
      var actions = state.role === 'ADMIN'
        ? '<button class="admin-btn admin-btn-primary admin-btn-sm" type="button" ' +
            'data-publish-id="' + api.escapeHtml(item.newsId) + '">立即发布</button>'
        : '<span class="muted">等待管理员发布</span>';

      return '<tr>' +
        '<td>' + api.escapeHtml(item.newsId) + '</td>' +
        '<td class="col-title">' + api.escapeHtml(api.text(item.title, '无标题')) + '</td>' +
        '<td>' + api.escapeHtml(categoryName(item.categoryId)) + '</td>' +
        '<td>' + api.escapeHtml(api.text(item.author, '—')) + '</td>' +
        '<td><span class="status is-approved">已通过（待发布）</span></td>' +
        '<td>' + actions + '</td>' +
      '</tr>';
    }).join('');
  }

  function renderPublished() {
    var body = $('[data-published-body]');
    if (!body) return;

    if (state.publishedState === 'loading') {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">加载中…</td></tr>';
      return;
    }
    if (state.publishedState === 'error') {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">加载失败：' +
        api.escapeHtml(state.publishedError) + '</td></tr>';
      return;
    }
    if (!state.published.length) {
      body.innerHTML = '<tr><td colspan="6" class="admin-empty">暂无已发布新闻</td></tr>';
      return;
    }

    body.innerHTML = state.published.map(function (item) {
      return '<tr>' +
        '<td>' + api.escapeHtml(item.newsId) + '</td>' +
        '<td class="col-title">' + api.escapeHtml(api.text(item.title, '无标题')) + '</td>' +
        '<td>' + api.escapeHtml(categoryName(item.categoryId)) + '</td>' +
        '<td>' + api.escapeHtml(api.text(item.author, '—')) + '</td>' +
        '<td>' + api.escapeHtml(api.formatDateTime(item.publishTime)) + '</td>' +
        '<td><span class="status is-approved">已发布</span></td>' +
      '</tr>';
    }).join('');
  }

  function renderAll() {
    renderPending();
    renderApproved();
    renderPublished();
  }

  /* ------------------------------------------------------------------------
   * 数据加载
   * ---------------------------------------------------------------------- */
  function loadCategories() {
    // GET /api/category/list：栏目列表（公开）
    api.http.get('/api/category/list').then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.categories = data.list || [];
      renderAll();
    }).catch(function () {
      state.categories = [];
    });
  }

  function fetchList(status) {
    var params = { page: 1, size: 50, sort: 'publishTime_desc' };
    if (status) params.status = status;
    // 待审/已通过按状态查询；已发布不传 status，保持前台可见性口径
    return api.http.get('/api/news/list', { params: params });
  }

  function loadAll() {
    state.pendingState = 'loading';
    state.approvedState = 'loading';
    state.publishedState = 'loading';
    state.pendingError = '';
    state.approvedError = '';
    state.publishedError = '';
    renderAll();

    fetchList('PENDING').then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.pending = data.list || [];
      state.pendingState = 'ok';
    }).catch(function (error) {
      state.pending = [];
      state.pendingState = 'error';
      state.pendingError = api.errorMessage(error, '待审核清单加载失败');
    }).then(renderPending);

    fetchList('APPROVED').then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.approved = data.list || [];
      state.approvedState = 'ok';
    }).catch(function (error) {
      state.approved = [];
      state.approvedState = 'error';
      state.approvedError = api.errorMessage(error, '待发布清单加载失败');
    }).then(renderApproved);

    fetchList(null).then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.published = data.list || [];
      state.publishedState = 'ok';
    }).catch(function (error) {
      state.published = [];
      state.publishedState = 'error';
      state.publishedError = api.errorMessage(error, '已发布新闻加载失败');
    }).then(renderPublished);
  }

  /* ------------------------------------------------------------------------
   * 审核弹窗（通过 / 驳回）
   * ---------------------------------------------------------------------- */
  function buildModal() {
    if (state.modal) return state.modal;

    var modal = document.createElement('div');
    modal.className = 'admin-modal';
    modal.innerHTML =
      '<div class="admin-modal-card" role="dialog" aria-modal="true" aria-labelledby="auditModalTitle">' +
        '<h3 id="auditModalTitle" data-modal-title>审核通过确认</h3>' +
        '<p data-modal-text></p>' +
        '<label for="auditOpinion" data-modal-label>审核意见（可选）</label>' +
        '<textarea class="admin-textarea" id="auditOpinion" data-modal-opinion maxlength="500"></textarea>' +
        '<div class="admin-modal-error" data-modal-error hidden></div>' +
        '<div class="admin-modal-foot">' +
          '<button class="admin-btn admin-btn-ghost" type="button" data-modal-cancel>取消</button>' +
          '<button class="admin-btn admin-btn-primary" type="button" data-modal-confirm>确认通过</button>' +
        '</div>' +
      '</div>';

    document.body.appendChild(modal);
    state.modal = modal;

    modal.addEventListener('click', function (event) {
      if (event.target === modal || event.target.closest('[data-modal-cancel]')) {
        closeModal();
        return;
      }
      if (event.target.closest('[data-modal-confirm]')) {
        confirmAudit();
      }
    });

    document.addEventListener('keydown', function (event) {
      if (modal.classList.contains('is-open') && event.key === 'Escape') {
        closeModal();
      }
    });

    return modal;
  }

  function openModal(mode, newsId) {
    if (!(state.role === 'AUDITOR' || state.role === 'ADMIN')) {
      api.toast('仅审核员或管理员可审核新闻');
      return;
    }

    var modal = buildModal();
    state.modalMode = mode;
    state.modalId = newsId;

    var title = modal.querySelector('[data-modal-title]');
    var text = modal.querySelector('[data-modal-text]');
    var label = modal.querySelector('[data-modal-label]');
    var opinion = modal.querySelector('[data-modal-opinion]');
    var errorBox = modal.querySelector('[data-modal-error]');
    var confirm = modal.querySelector('[data-modal-confirm]');

    if (mode === 'pass') {
      title.textContent = '审核通过确认';
      text.textContent = '稿件编号 ' + newsId + '：通过后状态变为 APPROVED（已通过），' +
        'C 端仍不可见，需管理员在“已通过待发布”中点击立即发布。';
      label.textContent = '审核意见（可选）';
      opinion.placeholder = '例如：内容属实，同意发布';
      confirm.textContent = '确认通过';
    } else {
      title.textContent = '审核驳回';
      text.textContent = '稿件编号 ' + newsId + '：驳回后状态变为 REJECTED（已驳回），' +
        '稿件退回编辑修改后可重新提交。';
      label.textContent = '驳回原因（必填，不少于 10 字）';
      opinion.placeholder = '例如：缺少活动举办时间与地点';
      confirm.textContent = '确认驳回';
    }

    opinion.value = '';
    errorBox.hidden = true;
    errorBox.textContent = '';
    confirm.disabled = false;
    modal.classList.add('is-open');
    document.body.classList.add('no-scroll');

    setTimeout(function () {
      opinion.focus();
    }, 50);
  }

  function closeModal() {
    if (!state.modal) return;
    state.modal.classList.remove('is-open');
    document.body.classList.remove('no-scroll');
    state.modalId = null;
  }

  function modalError(message) {
    if (!state.modal) return;
    var box = state.modal.querySelector('[data-modal-error]');
    box.textContent = message;
    box.hidden = false;
  }

  function setModalLoading(loading) {
    if (!state.modal) return;
    var button = state.modal.querySelector('[data-modal-confirm]');
    button.disabled = loading;
    if (loading) {
      button.textContent = '处理中…';
    } else {
      button.textContent = state.modalMode === 'pass' ? '确认通过' : '确认驳回';
    }
  }

  /* ------------------------------------------------------------------------
   * 审核提交：POST /api/news/audit/{id}
   * ---------------------------------------------------------------------- */
  function confirmAudit() {
    if (!state.modalId || state.modalMode === '') return;

    var opinionNode = state.modal.querySelector('[data-modal-opinion]');
    var opinion = (opinionNode.value || '').trim();
    var mode = state.modalMode;
    var newsId = state.modalId;

    // 驳回原因前端先校验，后端同样要求不少于 10 字
    if (mode === 'reject' && opinion.length < 10) {
      modalError('驳回原因不能少于 10 字（当前 ' + opinion.length + ' 字）');
      opinionNode.focus();
      return;
    }

    setModalLoading(true);

    api.http.post('/api/news/audit/' + newsId, {
      auditResult: mode === 'pass' ? 'APPROVED' : 'REJECTED',
      opinion: opinion || null
    }).then(function (response) {
      var body = response.data || {};
      closeModal();
      // 409（重复审核）等状态错误由后端 message 原样提示
      api.toast(body.message || (mode === 'pass'
        ? '审核通过，已进入待发布清单，需管理员发布'
        : '已驳回'));
      loadAll();
    }).catch(function (error) {
      // 非 PENDING 重复审核返回 409，原样展示 message
      modalError(api.errorMessage(error));
      setModalLoading(false);
    });
  }

  /* ------------------------------------------------------------------------
   * 发布：POST /api/news/{id}/publish（仅管理员）
   * ---------------------------------------------------------------------- */
  function publishNews(newsId, button) {
    if (state.role !== 'ADMIN') {
      api.toast('仅管理员可发布新闻');
      return;
    }
    if (!window.confirm('确定立即发布稿件 ' + newsId + ' 吗？\n发布后 C 端前台立即可见。')) {
      return;
    }

    if (button) button.disabled = true;

    api.http.post('/api/news/' + newsId + '/publish', { publishMode: 'IMMEDIATE' })
      .then(function (response) {
        var body = response.data || {};
        api.toast(body.message || '发布成功，C 端已可见');
        loadAll();
      }).catch(function (error) {
        // 非 APPROVED 发布返回 409，原样展示 message
        api.toast('发布失败：' + api.errorMessage(error));
        if (button) button.disabled = false;
      });
  }

  /* ------------------------------------------------------------------------
   * 事件绑定
   * ---------------------------------------------------------------------- */
  function bindEvents() {
    var refresh = $('[data-audit-refresh]');
    if (refresh) refresh.addEventListener('click', loadAll);

    var pendingBody = $('[data-pending-body]');
    if (pendingBody) {
      pendingBody.addEventListener('click', function (event) {
        var button = event.target.closest('[data-row-action]');
        if (!button || button.disabled) return;
        openModal(button.getAttribute('data-row-action'), button.getAttribute('data-news-id'));
      });
    }

    var approvedBody = $('[data-approved-body]');
    if (approvedBody) {
      approvedBody.addEventListener('click', function (event) {
        var button = event.target.closest('[data-publish-id]');
        if (!button || button.disabled) return;
        publishNews(button.getAttribute('data-publish-id'), button);
      });
    }
  }

  function init() {
    if (!api.requireAuth()) return;

    var user = api.getCurrentUser() || {};
    state.role = user.role || '';

    if (state.role !== 'AUDITOR' && state.role !== 'ADMIN') {
      api.setNotice($('[data-page-guard]'),
        '当前账号角色为' + api.roleText(state.role) +
        '，仅审核员或管理员可以审核新闻。可查看清单，但不能执行审核与发布。', 'warning');
    }

    bindEvents();
    loadCategories();
    loadAll();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
