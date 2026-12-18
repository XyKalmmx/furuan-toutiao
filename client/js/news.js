/*!
 * news.js — 福软头条 C 端新闻收藏（接口驱动）
 * 依赖：js/common.js（FT.common.toast）、js/api.js（FT.api）
 * 用法：<script src="js/news.js"></script>
 *
 * 页面钩子：
 *   <button class="ft-fav" data-fav="<newsId>">收藏</button>
 * 全局事件委托绑定，动态渲染的卡片同样生效。
 */
(function (window, document) {
  'use strict';

  // 收藏状态仅用于前端按钮回显，真实数据以 POST /api/collection/toggle 返回为准
  function favKey() {
    var user = window.FT && window.FT.api ? window.FT.api.getCurrentUser() : null;
    return 'ft_fav_news' + (user && user.userId ? '_' + user.userId : '');
  }

  function getFavorites() {
    try {
      var list = JSON.parse(localStorage.getItem(favKey()) || '[]');
      return Array.isArray(list) ? list.map(String) : [];
    } catch (e) {
      return [];
    }
  }

  function saveFavorites(list) {
    try {
      localStorage.setItem(favKey(), JSON.stringify(list));
    } catch (e) {
      /* 隐私模式下忽略存储失败 */
    }
  }

  function toast(message, type) {
    if (window.FT && window.FT.common && typeof window.FT.common.toast === 'function') {
      window.FT.common.toast(message, type);
      return;
    }
    window.alert(message);
  }

  function errorMessage(error) {
    return window.FT && window.FT.api
      ? window.FT.api.errorMessage(error)
      : '服务暂不可用';
  }

  /* ------------------------------------------------------------------------
   * 收藏按钮样式：模块自带，保证不依赖页面样式也能变色
   * ---------------------------------------------------------------------- */
  function ensureStyle() {
    if (document.getElementById('ft-news-style')) return;

    var style = document.createElement('style');
    style.id = 'ft-news-style';
    style.textContent = [
      '.ft-fav{margin-left:auto;height:26px;padding:0 10px;border:1px solid #e8e4dd;',
      'border-radius:999px;background:#fff;color:#5b606b;font-size:12px;font-weight:600;',
      'line-height:24px;cursor:pointer;transition:color .18s ease,border-color .18s ease,background .18s ease;}',
      '.ft-fav:hover{border-color:#c0192e;color:#c0192e;}',
      '.ft-fav.is-favorite{border-color:#c0192e;background:#fbecee;color:#c0192e;}',
      '.ft-fav:disabled{opacity:.6;cursor:wait;}'
    ].join('');
    document.head.appendChild(style);
  }

  function syncFavorite(button, active) {
    button.classList.toggle('is-favorite', active);
    button.setAttribute('aria-pressed', String(active));
    button.textContent = active ? '已收藏' : '收藏';
  }

  function restoreFavorites(root) {
    var favorites = getFavorites();
    var buttons = (root || document).querySelectorAll('[data-fav]');
    Array.prototype.forEach.call(buttons, function (button) {
      syncFavorite(button, favorites.indexOf(String(button.dataset.fav)) > -1);
    });
  }

  /**
   * 切换收藏：POST /api/collection/toggle  { newsId }
   * 未登录时由 FT.api.requireLogin 提示并跳转登录页，不发起请求。
   */
  function toggleFavorite(button) {
    if (!window.FT || !window.FT.api) return;
    if (!window.FT.api.requireLogin()) return;
    if (button.dataset.loading === '1') return;

    var id = String(button.dataset.fav);
    if (!id) return;

    button.dataset.loading = '1';
    button.disabled = true;

    window.FT.api.http.post('/api/collection/toggle', { newsId: Number(id) })
      .then(function (response) {
        var data = response.data && response.data.data;
        var active = !!(data && data.favorited);

        var favorites = getFavorites();
        var index = favorites.indexOf(id);
        if (active && index === -1) favorites.push(id);
        if (!active && index > -1) favorites.splice(index, 1);
        saveFavorites(favorites);

        syncFavorite(button, active);
        toast(active ? '已加入收藏' : '已取消收藏', 'success');
      }, function (error) {
        toast(errorMessage(error), 'error');
      })
      .then(function () {
        button.dataset.loading = '';
        button.disabled = false;
      });
  }

  function refreshFavorites(root) {
    ensureStyle();
    restoreFavorites(root || document);
  }

  function initGlobalFavorites() {
    if (document.documentElement.getAttribute('data-ft-fav-bound') === '1') return;
    document.documentElement.setAttribute('data-ft-fav-bound', '1');

    // 全局事件委托：首页内联渲染的卡片也能直接使用收藏按钮
    document.addEventListener('click', function (event) {
      var button = event.target.closest('[data-fav]');
      if (!button) return;
      event.preventDefault();
      toggleFavorite(button);
    });
  }

  function init() {
    ensureStyle();
    initGlobalFavorites();
    refreshFavorites(document);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }

  window.FTNews = {
    refreshFavorites: refreshFavorites,
    init: init
  };
  window.FT = window.FT || {};
  window.FT.news = window.FTNews;
})(window, document);
