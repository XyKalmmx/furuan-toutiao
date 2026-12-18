/*!
 * admin/js/system.js — B 端系统管理（用户 / 栏目 / 评论）
 * 依赖：admin/js/api.js（AdminApi）
 *
 * 接口：
 *   GET    /api/user/list?page=&pageSize=                       用户列表（仅 ADMIN）
 *   PUT    /api/user/status/{id}  { status: ENABLED|DISABLED }  启用/停用（仅 ADMIN，不能操作自己）
 *   PUT    /api/user/role/{id}    { role: USER|EDITOR|AUDITOR|ADMIN } 角色分配（仅 ADMIN）
 *   GET    /api/category/list?includeDisabled=true              栏目列表（含隐藏栏目，仅 ADMIN）
 *   POST   /api/category/add                                    新增栏目
 *   PUT    /api/category/update/{id}                            修改栏目
 *   DELETE /api/category/delete/{id}                            删除栏目（栏目下有新闻返回 409）
 *   GET    /api/admin/comments?newsId=&userId=&status=&page=&pageSize=  后台评论列表（全部状态）
 *   DELETE /api/admin/comments/{id}                                    删除评论（逻辑删除）
 *   PUT    /api/admin/comments/{id}/block                              屏蔽评论（status 改 DELETED）
 */
(function (window, document) {
  'use strict';

  var api = window.AdminApi;

  var ROLE_ORDER = ['USER', 'EDITOR', 'AUDITOR', 'ADMIN'];

  var state = {
    currentUserId: null,
    users: [],
    categories: [],
    userModal: null,
    categoryModal: null,
    editingCategoryId: null
  };

  var USERNAME_RE = /^[A-Za-z0-9_]{4,20}$/;
  var PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d)\S{8,20}$/;

  function $(selector) {
    return document.querySelector(selector);
  }

  /* ------------------------------------------------------------------------
   * 用户管理
   * ---------------------------------------------------------------------- */
  function roleOptions(selected) {
    return ROLE_ORDER.map(function (role) {
      return '<option value="' + role + '"' + (role === selected ? ' selected' : '') + '>' +
        api.escapeHtml(api.ROLE_TEXT[role]) + '</option>';
    }).join('');
  }

  function renderUsers(total) {
    var root = $('[data-user-list]');
    var count = $('[data-user-count]');
    if (!root) return;

    if (count) count.textContent = '共 ' + total + ' 个账号';

    if (!state.users.length) {
      root.innerHTML = '<div class="admin-state">暂无账号数据</div>';
      return;
    }

    var rows = state.users.map(function (user) {
      var isSelf = String(user.userId) === String(state.currentUserId);
      var enabled = String(user.status).toUpperCase() === 'ENABLED';
      var nextStatus = enabled ? 'DISABLED' : 'ENABLED';
      var toggleText = enabled ? '停用' : '启用';
      // 当前登录账号本人的启停与角色按钮禁用，避免误操作（后端同样返回 403）
      var selfTitle = isSelf ? ' title="不能操作当前登录账号"' : '';
      var disabledAttr = isSelf ? ' disabled' : '';

      return '<tr>' +
        '<td class="col-title">' + api.escapeHtml(user.username) + '</td>' +
        '<td>' + api.escapeHtml(api.text(user.nickname, '—')) + '</td>' +
        '<td>' + api.escapeHtml(api.text(user.phoneMasked, '—')) + '</td>' +
        '<td>' + api.escapeHtml(api.text(user.emailMasked, '—')) + '</td>' +
        '<td>' +
          '<div class="admin-inline">' +
            '<select class="admin-select admin-select-sm" data-role-select data-id="' + user.userId + '"' +
              disabledAttr + selfTitle + '>' + roleOptions(user.role) + '</select>' +
            '<button class="admin-btn admin-btn-sm admin-btn-ghost" type="button" data-role-save ' +
              'data-id="' + user.userId + '"' + disabledAttr + selfTitle + '>保存</button>' +
          '</div>' +
        '</td>' +
        '<td><span class="status ' + api.userStatusClass(user.status) + '">' +
          api.escapeHtml(api.userStatusText(user.status)) + '</span></td>' +
        '<td>' + api.escapeHtml(api.formatDateTime(user.createTime) || '—') + '</td>' +
        '<td>' +
          '<button class="admin-btn admin-btn-sm ' + (enabled ? 'admin-btn-danger' : 'admin-btn-primary') + '" ' +
            'type="button" data-toggle-status data-id="' + user.userId + '" data-next="' + nextStatus + '"' +
            ' data-username="' + api.escapeHtml(user.username) + '"' + disabledAttr + selfTitle + '>' +
            toggleText + '</button>' +
        '</td>' +
      '</tr>';
    }).join('');

    root.innerHTML = '<table class="admin-table">' +
      '<thead><tr>' +
        '<th>账号</th><th>昵称</th><th>手机号</th><th>邮箱</th><th>角色</th><th>状态</th><th>注册时间</th><th>操作</th>' +
      '</tr></thead><tbody>' + rows + '</tbody></table>';
  }

  function loadUsers() {
    var root = $('[data-user-list]');
    if (root) root.innerHTML = '<div class="admin-state">加载中…</div>';

    // GET /api/user/list：仅管理员，返回脱敏手机号与邮箱
    api.http.get('/api/user/list', {
      params: { page: 1, pageSize: 50 }
    }).then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.users = data.list || [];
      renderUsers(data.total || state.users.length);
    }).catch(function (error) {
      var count = $('[data-user-count]');
      if (count) count.textContent = '加载失败';
      if (root) {
        root.innerHTML = '<div class="admin-state is-error">用户列表加载失败：' +
          api.escapeHtml(api.errorMessage(error)) +
          '<br><button class="admin-btn admin-btn-sm admin-btn-ghost" type="button" data-user-retry ' +
          'style="margin-top:10px;">重新加载</button></div>';
      }
    });
  }

  function findUser(userId) {
    var found = null;
    state.users.forEach(function (user) {
      if (String(user.userId) === String(userId)) found = user;
    });
    return found;
  }

  function toggleUserStatus(button) {
    var userId = button.getAttribute('data-id');
    var nextStatus = button.getAttribute('data-next');
    var username = button.getAttribute('data-username');
    var actionText = nextStatus === 'DISABLED' ? '停用' : '启用';

    if (!window.confirm('确定' + actionText + '账号“' + username + '”吗？')) return;

    button.disabled = true;

    // PUT /api/user/status/{id}：ENABLED / DISABLED
    api.http.put('/api/user/status/' + userId, { status: nextStatus }).then(function (response) {
      var body = response.data || {};
      api.toast(body.message || ('账号已' + actionText));
      loadUsers();
    }).catch(function (error) {
      button.disabled = false;
      api.toast(actionText + '失败：' + api.errorMessage(error));
    });
  }

  function saveUserRole(button) {
    var userId = button.getAttribute('data-id');
    var row = button.closest('tr');
    var select = row && row.querySelector('[data-role-select]');
    if (!select) return;

    var user = findUser(userId);
    var role = select.value;
    if (user && user.role === role) {
      api.toast('角色未发生变化');
      return;
    }

    button.disabled = true;

    // PUT /api/user/role/{id}：USER / EDITOR / AUDITOR / ADMIN
    api.http.put('/api/user/role/' + userId, { role: role }).then(function (response) {
      var body = response.data || {};
      api.toast(body.message || '角色已调整');
      loadUsers();
    }).catch(function (error) {
      button.disabled = false;
      api.toast('角色调整失败：' + api.errorMessage(error));
    });
  }

  function bindUserEvents() {
    var root = $('[data-user-list]');
    if (!root) return;

    root.addEventListener('click', function (event) {
      var toggle = event.target.closest('[data-toggle-status]');
      if (toggle && !toggle.disabled) {
        toggleUserStatus(toggle);
        return;
      }

      var save = event.target.closest('[data-role-save]');
      if (save && !save.disabled) {
        saveUserRole(save);
        return;
      }

      if (event.target.closest('[data-user-retry]')) {
        loadUsers();
      }
    });

    // 新建账号：后台自助注册关闭后，由管理员统一创建
    var create = $('[data-user-create]');
    if (create) create.addEventListener('click', openUserModal);

    var refresh = $('[data-user-refresh]');
    if (refresh) refresh.addEventListener('click', loadUsers);
  }

  function buildUserModal() {
    if (state.userModal) return state.userModal;

    var modal = document.createElement('div');
    modal.className = 'admin-modal';
    modal.innerHTML =
      '<div class="admin-modal-card" role="dialog" aria-modal="true" aria-labelledby="userModalTitle">' +
        '<h3 id="userModalTitle">新建账号</h3>' +
        '<p>账号 4–20 位字母、数字或下划线；密码 8–20 位且同时包含字母和数字。</p>' +
        '<label for="newUsername">账号</label>' +
        '<input class="admin-input" id="newUsername" type="text" maxlength="20" data-user-username>' +
        '<label for="newNickname" style="margin-top:12px;">昵称</label>' +
        '<input class="admin-input" id="newNickname" type="text" maxlength="50" placeholder="可留空" data-user-nickname>' +
        '<label for="newPassword" style="margin-top:12px;">密码</label>' +
        '<input class="admin-input" id="newPassword" type="password" maxlength="20" data-user-password>' +
        '<label for="newConfirm" style="margin-top:12px;">确认密码</label>' +
        '<input class="admin-input" id="newConfirm" type="password" maxlength="20" data-user-confirm>' +
        '<label for="newRole" style="margin-top:12px;">角色</label>' +
        '<select class="admin-select" id="newRole" data-user-role>' + roleOptions('EDITOR') + '</select>' +
        '<div class="admin-modal-error" data-user-error hidden></div>' +
        '<div class="admin-modal-foot">' +
          '<button class="admin-btn admin-btn-ghost" type="button" data-user-cancel>取消</button>' +
          '<button class="admin-btn admin-btn-primary" type="button" data-user-save>创建</button>' +
        '</div>' +
      '</div>';

    document.body.appendChild(modal);
    state.userModal = modal;

    modal.addEventListener('click', function (event) {
      if (event.target === modal || event.target.closest('[data-user-cancel]')) {
        closeUserModal();
        return;
      }
      if (event.target.closest('[data-user-save]')) {
        saveUser();
      }
    });

    document.addEventListener('keydown', function (event) {
      if (modal.classList.contains('is-open') && event.key === 'Escape') {
        closeUserModal();
      }
    });

    return modal;
  }

  function openUserModal() {
    var modal = buildUserModal();
    modal.querySelector('[data-user-username]').value = '';
    modal.querySelector('[data-user-nickname]').value = '';
    modal.querySelector('[data-user-password]').value = '';
    modal.querySelector('[data-user-confirm]').value = '';
    modal.querySelector('[data-user-role]').value = 'EDITOR';

    var errorBox = modal.querySelector('[data-user-error]');
    errorBox.hidden = true;
    errorBox.textContent = '';

    var save = modal.querySelector('[data-user-save]');
    save.disabled = false;
    save.textContent = '创建';

    modal.classList.add('is-open');
    document.body.classList.add('no-scroll');
    setTimeout(function () {
      modal.querySelector('[data-user-username]').focus();
    }, 50);
  }

  function closeUserModal() {
    if (!state.userModal) return;
    state.userModal.classList.remove('is-open');
    document.body.classList.remove('no-scroll');
  }

  function userModalError(message) {
    var box = state.userModal.querySelector('[data-user-error]');
    box.textContent = message;
    box.hidden = false;
  }

  function saveUser() {
    var modal = state.userModal;
    if (!modal) return;

    var username = (modal.querySelector('[data-user-username]').value || '').trim();
    var nickname = (modal.querySelector('[data-user-nickname]').value || '').trim();
    var password = modal.querySelector('[data-user-password]').value || '';
    var confirm = modal.querySelector('[data-user-confirm]').value || '';
    var role = modal.querySelector('[data-user-role]').value;

    if (!USERNAME_RE.test(username)) {
      userModalError('账号需为 4–20 位字母、数字或下划线');
      return;
    }
    if (!PASSWORD_RE.test(password)) {
      userModalError('密码需为 8–20 位，且同时包含字母和数字');
      return;
    }
    if (password !== confirm) {
      userModalError('两次输入的密码不一致');
      return;
    }
    if (ROLE_ORDER.indexOf(role) === -1) {
      userModalError('请选择正确的角色');
      return;
    }

    var save = modal.querySelector('[data-user-save]');
    save.disabled = true;
    save.textContent = '创建中…';

    // POST /api/user/create：仅管理员，创建账号并分配角色
    api.http.post('/api/user/create', {
      username: username,
      nickname: nickname || null,
      password: password,
      role: role
    }).then(function (response) {
      var body = response.data || {};
      closeUserModal();
      api.toast(body.message || '账号已创建');
      loadUsers();
    }).catch(function (error) {
      // 409 用户名已存在等错误原样展示
      userModalError(api.errorMessage(error));
      save.disabled = false;
      save.textContent = '创建';
    });
  }

  /* ------------------------------------------------------------------------
   * 栏目管理
   * ---------------------------------------------------------------------- */
  function renderCategories() {
    var root = $('[data-category-list]');
    var count = $('[data-category-count]');
    if (!root) return;

    if (count) count.textContent = '共 ' + state.categories.length + ' 个栏目';

    if (!state.categories.length) {
      root.innerHTML = '<div class="admin-state">暂无栏目，请点击“新增栏目”创建</div>';
      return;
    }

    var rows = state.categories.map(function (category) {
      var enabled = String(category.status).toUpperCase() === 'ENABLED';
      return '<tr>' +
        '<td class="col-title">' + api.escapeHtml(category.name) + '</td>' +
        '<td>' + api.escapeHtml(category.sortNo) + '</td>' +
        '<td><span class="status ' + (enabled ? 'is-approved' : 'is-danger') + '">' +
          api.escapeHtml(api.categoryStatusText(category.status)) + '</span></td>' +
        '<td>' + api.escapeHtml(api.formatDateTime(category.createTime) || '—') + '</td>' +
        '<td>' +
          '<div class="admin-inline">' +
            '<button class="admin-btn admin-btn-sm admin-btn-ghost" type="button" ' +
              'data-category-edit data-id="' + category.categoryId + '">编辑</button>' +
            '<button class="admin-btn admin-btn-sm admin-btn-danger" type="button" ' +
              'data-category-delete data-id="' + category.categoryId + '" ' +
              'data-name="' + api.escapeHtml(category.name) + '">删除</button>' +
          '</div>' +
        '</td>' +
      '</tr>';
    }).join('');

    root.innerHTML = '<table class="admin-table">' +
      '<thead><tr><th>栏目名称</th><th>排序</th><th>状态</th><th>创建时间</th><th>操作</th></tr></thead>' +
      '<tbody>' + rows + '</tbody></table>';
  }

  function loadCategories() {
    var root = $('[data-category-list]');
    if (root) root.innerHTML = '<div class="admin-state">加载中…</div>';

    // GET /api/category/list?includeDisabled=true：管理员可见隐藏栏目
    api.http.get('/api/category/list', {
      params: { includeDisabled: true }
    }).then(function (response) {
      var data = (response.data && response.data.data) || {};
      state.categories = data.list || [];
      renderCategories();
    }).catch(function (error) {
      var count = $('[data-category-count]');
      if (count) count.textContent = '加载失败';
      if (root) {
        root.innerHTML = '<div class="admin-state is-error">栏目列表加载失败：' +
          api.escapeHtml(api.errorMessage(error)) + '</div>';
      }
    });
  }

  function findCategory(categoryId) {
    var found = null;
    state.categories.forEach(function (category) {
      if (String(category.categoryId) === String(categoryId)) found = category;
    });
    return found;
  }

  function buildCategoryModal() {
    if (state.categoryModal) return state.categoryModal;

    var modal = document.createElement('div');
    modal.className = 'admin-modal';
    modal.innerHTML =
      '<div class="admin-modal-card" role="dialog" aria-modal="true" aria-labelledby="categoryModalTitle">' +
        '<h3 id="categoryModalTitle" data-cat-title>新增栏目</h3>' +
        '<p>栏目名称 2–50 字；排序值越小越靠前。</p>' +
        '<label for="categoryName">栏目名称</label>' +
        '<input class="admin-input" id="categoryName" type="text" maxlength="50" data-cat-name>' +
        '<label for="categorySort" style="margin-top:14px;">排序值</label>' +
        '<input class="admin-input" id="categorySort" type="number" min="0" step="1" value="0" data-cat-sort>' +
        '<label for="categoryStatus" style="margin-top:14px;">状态</label>' +
        '<select class="admin-select" id="categoryStatus" data-cat-status>' +
          '<option value="ENABLED">显示中</option>' +
          '<option value="DISABLED">已隐藏</option>' +
        '</select>' +
        '<div class="admin-modal-error" data-cat-error hidden></div>' +
        '<div class="admin-modal-foot">' +
          '<button class="admin-btn admin-btn-ghost" type="button" data-cat-cancel>取消</button>' +
          '<button class="admin-btn admin-btn-primary" type="button" data-cat-save>创建</button>' +
        '</div>' +
      '</div>';

    document.body.appendChild(modal);
    state.categoryModal = modal;

    modal.addEventListener('click', function (event) {
      if (event.target === modal || event.target.closest('[data-cat-cancel]')) {
        closeCategoryModal();
        return;
      }
      if (event.target.closest('[data-cat-save]')) {
        saveCategory();
      }
    });

    document.addEventListener('keydown', function (event) {
      if (modal.classList.contains('is-open') && event.key === 'Escape') {
        closeCategoryModal();
      }
    });

    return modal;
  }

  function openCategoryModal(categoryId) {
    var modal = buildCategoryModal();
    var category = categoryId ? findCategory(categoryId) : null;
    state.editingCategoryId = category ? category.categoryId : null;

    modal.querySelector('[data-cat-title]').textContent = category ? '编辑栏目' : '新增栏目';
    modal.querySelector('[data-cat-name]').value = category ? category.name : '';
    modal.querySelector('[data-cat-sort]').value = category ? (category.sortNo || 0) : 0;
    modal.querySelector('[data-cat-status]').value = category ? category.status : 'ENABLED';

    var errorBox = modal.querySelector('[data-cat-error]');
    errorBox.hidden = true;
    errorBox.textContent = '';

    var save = modal.querySelector('[data-cat-save]');
    save.disabled = false;
    save.textContent = category ? '保存' : '创建';

    modal.classList.add('is-open');
    document.body.classList.add('no-scroll');
    setTimeout(function () {
      modal.querySelector('[data-cat-name]').focus();
    }, 50);
  }

  function closeCategoryModal() {
    if (!state.categoryModal) return;
    state.categoryModal.classList.remove('is-open');
    document.body.classList.remove('no-scroll');
    state.editingCategoryId = null;
  }

  function categoryModalError(message) {
    var box = state.categoryModal.querySelector('[data-cat-error]');
    box.textContent = message;
    box.hidden = false;
  }

  function saveCategory() {
    var modal = state.categoryModal;
    if (!modal) return;

    var nameInput = modal.querySelector('[data-cat-name]');
    var sortInput = modal.querySelector('[data-cat-sort]');
    var statusInput = modal.querySelector('[data-cat-status]');

    var name = (nameInput.value || '').trim();
    var sortText = (sortInput.value || '0').trim();
    var sortNo = sortText === '' ? 0 : Number(sortText);
    var status = statusInput.value;

    if (name.length < 2 || name.length > 50) {
      categoryModalError('栏目名称需为 2–50 字');
      nameInput.focus();
      return;
    }
    if (!/^\d+$/.test(String(sortNo)) || sortNo < 0) {
      categoryModalError('排序值必须为不小于 0 的整数');
      sortInput.focus();
      return;
    }

    var save = modal.querySelector('[data-cat-save]');
    save.disabled = true;
    save.textContent = '保存中…';

    var editingId = state.editingCategoryId;
    var request = editingId
      ? api.http.put('/api/category/update/' + editingId, { name: name, sortNo: sortNo, status: status })
      : api.http.post('/api/category/add', { name: name, sortNo: sortNo, status: status });

    request.then(function (response) {
      var body = response.data || {};
      closeCategoryModal();
      api.toast(body.message || (editingId ? '栏目已更新' : '栏目创建成功'));
      loadCategories();
    }).catch(function (error) {
      save.disabled = false;
      save.textContent = editingId ? '保存' : '创建';
      categoryModalError(api.errorMessage(error));
    });
  }

  function deleteCategory(button) {
    var categoryId = button.getAttribute('data-id');
    var name = button.getAttribute('data-name') || '';
    if (!window.confirm('确定删除栏目“' + name + '”吗？\n栏目下还有新闻时后端会拒绝删除。')) return;

    button.disabled = true;

    // DELETE /api/category/delete/{id}：栏目下有新闻返回 409 与具体篇数
    api.http.delete('/api/category/delete/' + categoryId).then(function (response) {
      var body = response.data || {};
      api.toast(body.message || '栏目已删除');
      loadCategories();
    }).catch(function (error) {
      button.disabled = false;
      api.toast('删除失败：' + api.errorMessage(error));
    });
  }

  function bindCategoryEvents() {
    var add = $('[data-category-add]');
    if (add) {
      add.addEventListener('click', function () {
        openCategoryModal(null);
      });
    }

    var refresh = $('[data-category-refresh]');
    if (refresh) refresh.addEventListener('click', loadCategories);

    var root = $('[data-category-list]');
    if (!root) return;

    root.addEventListener('click', function (event) {
      var edit = event.target.closest('[data-category-edit]');
      if (edit) {
        openCategoryModal(edit.getAttribute('data-id'));
        return;
      }
      var remove = event.target.closest('[data-category-delete]');
      if (remove && !remove.disabled) {
        deleteCategory(remove);
      }
    });
  }

  /* ------------------------------------------------------------------------
   * 评论管理（后台全量列表 + 删除 / 屏蔽）
   * 接口：GET /api/admin/comments、DELETE /api/admin/comments/{id}、
   *       PUT /api/admin/comments/{id}/block
   * ---------------------------------------------------------------------- */
  function renderComments(data) {
    var root = $('[data-comment-list]');
    var count = $('[data-comment-count]');
    if (!root) return;

    var list = data.list || [];
    var total = data.total || 0;
    if (count) count.textContent = '共 ' + total + ' 条评论';

    if (!list.length) {
      root.innerHTML = '<div class="admin-state">暂无符合条件的评论</div>';
      return;
    }

    var rows = list.map(function (comment) {
      var deleted = String(comment.status).toUpperCase() === 'DELETED';
      var actions = deleted
        ? '<span class="muted">已处理</span>'
        : '<div class="admin-inline">' +
            '<button class="admin-btn admin-btn-sm admin-btn-danger" type="button" ' +
              'data-comment-delete data-id="' + comment.commentId + '">删除</button>' +
            '<button class="admin-btn admin-btn-sm admin-btn-ghost" type="button" ' +
              'data-comment-block data-id="' + comment.commentId + '">屏蔽</button>' +
          '</div>';

      return '<tr>' +
        '<td>' + api.escapeHtml(comment.commentId) + '</td>' +
        '<td>' + api.escapeHtml(comment.newsId) + '</td>' +
        '<td class="col-title">' + api.escapeHtml(api.text(comment.nickname, '用户 ' + comment.userId)) + '</td>' +
        '<td class="col-wide" title="' + api.escapeHtml(comment.content || '') + '">' +
          api.escapeHtml(api.text(comment.content, '—')) + '</td>' +
        '<td>' + api.escapeHtml(api.formatDateTime(comment.createTime) || '—') + '</td>' +
        '<td><span class="status ' + (deleted ? 'is-danger' : 'is-approved') + '">' +
          (deleted ? '已删除/已屏蔽' : '正常') + '</span></td>' +
        '<td>' + actions + '</td>' +
      '</tr>';
    }).join('');

    root.innerHTML = '<table class="admin-table">' +
      '<thead><tr>' +
        '<th>评论ID</th><th>新闻ID</th><th>评论人</th><th>评论内容</th><th>评论时间</th><th>状态</th><th>操作</th>' +
      '</tr></thead><tbody>' + rows + '</tbody></table>';
  }

  /**
   * 读取可选的正整数筛选参数：空返回 null，非法返回 undefined
   */
  function readOptionalId(selector, label) {
    var input = $(selector);
    if (!input) return null;
    var value = (input.value || '').trim();
    if (!value) return null;
    if (!/^\d+$/.test(value) || Number(value) <= 0) {
      api.toast('请输入正确的' + label + '（正整数）');
      input.focus();
      return undefined;
    }
    return Number(value);
  }

  function loadComments() {
    var root = $('[data-comment-list]');
    if (!root) return;

    var newsId = readOptionalId('[data-comment-news-id]', '新闻编号');
    if (newsId === undefined) return;
    var userId = readOptionalId('[data-comment-user-id]', '用户编号');
    if (userId === undefined) return;

    var statusSelect = $('[data-comment-status]');
    var status = statusSelect ? statusSelect.value : '';

    var params = { page: 1, pageSize: 50 };
    if (newsId) params.newsId = newsId;
    if (userId) params.userId = userId;
    if (status) params.status = status;

    root.innerHTML = '<div class="admin-state">加载中…</div>';
    var count = $('[data-comment-count]');
    if (count) count.textContent = '加载中…';

    // GET /api/admin/comments：分页查全部状态评论，支持 newsId / userId / status 筛选
    api.http.get('/api/admin/comments', { params: params }).then(function (response) {
      var data = (response.data && response.data.data) || {};
      renderComments(data);
    }).catch(function (error) {
      if (count) count.textContent = '加载失败';
      root.innerHTML = '<div class="admin-state is-error">评论加载失败：' +
        api.escapeHtml(api.errorMessage(error)) + '</div>';
    });
  }

  /**
   * 删除 / 屏蔽评论：两者都是逻辑删除（status=DELETED），接口不同
   */
  function commentAction(button, action) {
    var commentId = button.getAttribute('data-id');
    var isBlock = action === 'block';
    var actionText = isBlock ? '屏蔽' : '删除';

    if (!window.confirm('确定' + actionText + '评论 ' + commentId + ' 吗？\n' +
        '操作后 C 端将不再展示该评论，记录仍保留。')) {
      return;
    }

    button.disabled = true;

    var request = isBlock
      ? api.http.put('/api/admin/comments/' + commentId + '/block')
      : api.http.delete('/api/admin/comments/' + commentId);

    request.then(function (response) {
      var body = response.data || {};
      api.toast(body.message || ('评论已' + actionText));
      loadComments();
    }).catch(function (error) {
      // 重复删除/屏蔽返回 409，原样展示后端 message
      button.disabled = false;
      api.toast(actionText + '失败：' + api.errorMessage(error));
    });
  }

  function bindCommentEvents() {
    var query = $('[data-comment-query]');
    if (query) query.addEventListener('click', loadComments);

    Array.prototype.forEach.call(
      document.querySelectorAll('[data-comment-news-id], [data-comment-user-id]'),
      function (input) {
        input.addEventListener('keydown', function (event) {
          if (event.key === 'Enter') {
            event.preventDefault();
            loadComments();
          }
        });
      });

    var statusSelect = $('[data-comment-status]');
    if (statusSelect) statusSelect.addEventListener('change', loadComments);

    var root = $('[data-comment-list]');
    if (!root) return;

    root.addEventListener('click', function (event) {
      var del = event.target.closest('[data-comment-delete]');
      if (del && !del.disabled) {
        commentAction(del, 'delete');
        return;
      }
      var block = event.target.closest('[data-comment-block]');
      if (block && !block.disabled) {
        commentAction(block, 'block');
      }
    });
  }

  /* ------------------------------------------------------------------------
   * 初始化
   * ---------------------------------------------------------------------- */
  function init() {
    if (!api.requireAuth()) return;

    var user = api.getCurrentUser() || {};
    state.currentUserId = user.userId;

    // 用户/栏目管理仅管理员可用；审核员仅允许评论治理（删除/屏蔽评论）
    if (user.role !== 'ADMIN' && user.role !== 'AUDITOR') {
      Array.prototype.forEach.call(document.querySelectorAll('[data-system-panel]'), function (panel) {
        panel.hidden = true;
      });
      api.setNotice($('[data-page-guard]'),
        '当前账号角色为' + api.roleText(user.role) +
        '，系统管理（用户、栏目、评论）仅管理员与审核员（评论治理）可访问。', 'warning');
      return;
    }

    if (user.role === 'AUDITOR') {
      // 审核员仅展示评论管理面板，用户管理与栏目管理保持隐藏且不发起对应接口请求
      Array.prototype.forEach.call(document.querySelectorAll('[data-system-panel]'), function (panel) {
        var heading = panel.querySelector('h2');
        var title = heading ? heading.textContent.trim() : '';
        panel.hidden = title !== '评论管理';
      });
      var headerTitle = $('.admin-header h1');
      if (headerTitle) headerTitle.textContent = '评论管理';
      document.title = '评论管理 · 福软头条管理后台';
      api.setNotice($('[data-page-guard]'),
        '当前账号为审核员，可对评论执行删除/屏蔽等治理操作；用户管理与栏目管理仅管理员可操作。', 'info');
      bindCommentEvents();
      loadComments();
      return;
    }

    bindUserEvents();
    bindCategoryEvents();
    bindCommentEvents();
    loadUsers();
    loadCategories();
    loadComments();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})(window, document);
