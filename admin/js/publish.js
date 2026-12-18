/*!
 * admin/js/publish.js — B 端发布新闻（写稿 → 提交审核）
 * 依赖：admin/js/api.js（AdminApi）
 *
 * 接口：
 *   GET  /api/category/list          栏目下拉数据（公开）
 *   POST /api/news/add               创建草稿（需登录，稿件状态 DRAFT）
 *   POST /api/news/submit/{id}       提交审核（仅 EDITOR / ADMIN，DRAFT/REJECTED → PENDING）
 */
(function (window, document) {
  'use strict';

  var state = {
    submitting: false,
    draftId: null
  };

  function $(selector) {
    return document.querySelector(selector);
  }

  function setFormError(message) {
    var box = $('[data-form-error]');
    if (box) box.textContent = message || '';
  }

  function showResult(message, canRetry) {
    var box = $('[data-publish-result]');
    var label = $('[data-publish-result-text]');
    var retry = $('[data-retry-submit]');
    if (!box || !label) return;

    box.hidden = !message;
    label.textContent = message || '';
    if (retry) retry.hidden = !canRetry;
  }

  function setLoading(loading) {
    state.submitting = loading;
    var button = $('[data-publish-submit]');
    if (!button) return;
    button.disabled = loading;
    button.textContent = loading ? '提交中…' : '提交审核';
  }

  /* ------------------------------------------------------------------------
   * 栏目下拉：GET /api/category/list
   * ---------------------------------------------------------------------- */
  function loadCategories() {
    var select = $('[data-category-select]');
    if (!select) return;

    window.AdminApi.http.get('/api/category/list').then(function (response) {
      var data = (response.data && response.data.data) || {};
      var list = data.list || [];

      if (!list.length) {
        select.innerHTML = '<option value="">暂无可用栏目</option>';
        setFormError('栏目列表为空，请先在系统管理中新增栏目');
        return;
      }

      var html = ['<option value="">请选择栏目</option>'];
      list.forEach(function (item) {
        html.push('<option value="' + window.AdminApi.escapeHtml(item.categoryId) + '">' +
          window.AdminApi.escapeHtml(item.name) + '</option>');
      });
      select.innerHTML = html.join('');
    }).catch(function (error) {
      select.innerHTML = '<option value="">栏目加载失败</option>';
      setFormError('栏目加载失败：' + window.AdminApi.errorMessage(error));
    });
  }

  /* ------------------------------------------------------------------------
   * 校验：与后端 NewsAddRequest 的约束保持一致
   * ---------------------------------------------------------------------- */
  function collectForm(form) {
    return {
      title: (form.title.value || '').trim(),
      categoryId: form.categoryId.value,
      author: (form.author.value || '').trim(),
      summary: (form.summary.value || '').trim(),
      coverUrl: (form.coverUrl.value || '').trim(),
      content: (form.content.value || '').trim()
    };
  }

  function validate(form, payload) {
    if (!payload.title) {
      setFormError('请填写新闻标题');
      form.title.focus();
      return false;
    }
    if (payload.title.length > 100) {
      setFormError('标题不能超过 100 个字符');
      form.title.focus();
      return false;
    }
    if (!payload.categoryId) {
      setFormError('请选择所属栏目');
      form.categoryId.focus();
      return false;
    }
    if (payload.summary.length > 255) {
      setFormError('摘要不能超过 255 个字符');
      form.summary.focus();
      return false;
    }
    if (payload.coverUrl.length > 500) {
      setFormError('封面地址不能超过 500 个字符');
      form.coverUrl.focus();
      return false;
    }
    if (payload.author.length > 50) {
      setFormError('作者不能超过 50 个字符');
      form.author.focus();
      return false;
    }
    if (!payload.content) {
      setFormError('请填写新闻正文');
      form.content.focus();
      return false;
    }
    return true;
  }

  /* ------------------------------------------------------------------------
   * 提交审核：POST /api/news/submit/{id}
   * ---------------------------------------------------------------------- */
  function submitForReview(newsId) {
    return window.AdminApi.http.post('/api/news/submit/' + newsId).then(function (response) {
      var body = response.data || {};

      // 先清空表单（reset 事件会清空结果区），再展示提交结果
      var form = $('[data-publish-form]');
      if (form) form.reset();

      showResult('已提交审核，C 端暂不可见（编号 ' + newsId + '，状态：待审核）。' +
        '审核通过后仍需管理员发布，才会在 C 端前台可见。', false);
      window.AdminApi.toast(body.message || '已提交审核');
      state.draftId = null;
    }).catch(function (error) {
      showResult('草稿已创建（编号 ' + newsId + '），但提交审核失败：' +
        window.AdminApi.errorMessage(error), true);
      window.AdminApi.toast('提交审核失败');
      throw error;
    });
  }

  /* ------------------------------------------------------------------------
   * 表单提交：先建草稿，再提交审核
   * ---------------------------------------------------------------------- */
  function handleSubmit(event) {
    event.preventDefault();
    if (state.submitting) return;

    setFormError('');
    showResult('');
    state.draftId = null;

    var form = event.target;
    var payload = collectForm(form);
    if (!validate(form, payload)) return;

    setLoading(true);

    // 第一步：POST /api/news/add 创建草稿（后端固定写入 DRAFT）
    window.AdminApi.http.post('/api/news/add', {
      title: payload.title,
      summary: payload.summary || null,
      content: payload.content,
      coverUrl: payload.coverUrl || null,
      categoryId: Number(payload.categoryId),
      author: payload.author || null
    }).then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.draftId = data.newsId;
      showResult('草稿已创建（编号 ' + state.draftId + '），正在提交审核…', false);
      // 第二步：POST /api/news/submit/{id} 进入待审核
      return submitForReview(state.draftId);
    }).catch(function (error) {
      // 草稿创建失败（校验、权限、网络）与提交审核失败分开提示
      if (!state.draftId) {
        setFormError(window.AdminApi.errorMessage(error, '发布失败，请稍后重试'));
        window.AdminApi.toast('发布失败');
      }
    }).then(function () {
      setLoading(false);
    });
  }

  function handleRetry() {
    if (state.submitting || !state.draftId) return;
    setLoading(true);
    setFormError('');
    submitForReview(state.draftId).catch(function () {
      /* 错误信息已在 submitForReview 内展示 */
    }).then(function () {
      setLoading(false);
    });
  }

  function init() {
    if (!window.AdminApi.requireAuth()) return;

    var guardBox = $('[data-page-guard]');
    var panel = $('[data-publish-panel]');

    // 写稿与提交审核仅内容编辑、管理员可操作
    if (!window.AdminApi.hasRole(['EDITOR', 'ADMIN'])) {
      if (panel) panel.hidden = true;
      window.AdminApi.setNotice(guardBox,
        '当前账号角色为' + window.AdminApi.roleText((window.AdminApi.getCurrentUser() || {}).role) +
        '，仅内容编辑或管理员可以写稿并提交审核。', 'warning');
      return;
    }

    var form = $('[data-publish-form]');
    var retry = $('[data-retry-submit]');

    if (form) {
      form.addEventListener('submit', handleSubmit);
      form.addEventListener('reset', function () {
        setFormError('');
        showResult('');
        state.draftId = null;
      });
    }
    if (retry) retry.addEventListener('click', handleRetry);

    loadCategories();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
