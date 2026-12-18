/*!
 * common.js — 福软头条 C 端导航栏通用逻辑
 * 依赖：无（原生 JS，ES5 写法，可直接用 file:// 打开）
 * 用法：<script src="js/common.js" defer></script>
 *
 * 自动识别并生效的 DOM 钩子（页面上没有时自动跳过，不会报错）：
 *   <button data-nav-toggle aria-controls="mainNav">菜单</button>
 *   <nav class="main-nav" id="mainNav">…</nav>
 *   <button data-user-toggle aria-expanded="false">头像</button>
 *   <div data-user-menu>…</div>
 *   <a data-logout data-redirect="index.html" href="#">退出登录</a>
 *   <form data-search-form action="index.html">…<input name="kw">…</form>
 *   <div id="toastRoot" class="toast-root"></div>
 */
(function (window, document) {
  'use strict';

  /* ------------------------------------------------------------------------
   * Toast：优先复用页面已有的 #toastRoot，没有就自动创建一个
   * ---------------------------------------------------------------------- */
  function toast(message, type) {
    if (!message) return;
    var root = document.getElementById('toastRoot');
    if (!root) {
      root = document.createElement('div');
      root.id = 'toastRoot';
      root.className = 'toast-root';
      root.setAttribute('aria-live', 'polite');
      document.body.appendChild(root);
    }

    var tip = document.createElement('div');
    tip.className = 'toast' + (type === 'error' ? ' is-error' : type === 'success' ? ' is-success' : '');
    tip.textContent = message;
    root.appendChild(tip);

    setTimeout(function () {
      tip.classList.add('is-leaving');
      setTimeout(function () {
        if (tip.parentNode) tip.parentNode.removeChild(tip);
      }, 220);
    }, 2400);
  }

  /* ------------------------------------------------------------------------
   * 导航高亮：按当前文件名 + ?cat= 参数匹配 .main-nav 中的链接
   * ---------------------------------------------------------------------- */
  function currentFile() {
    var name = window.location.pathname.split('/').pop();
    return name || 'index.html';
  }

  function navInfo(link) {
    var href = link.getAttribute('href') || '';
    if (!href || href.charAt(0) === '#') return null;

    var url;
    try {
      url = new URL(href, window.location.href);
    } catch (e) {
      return null;
    }
    if (url.origin !== window.location.origin) return null;

    return {
      file: url.pathname.split('/').pop() || 'index.html',
      cat: url.searchParams.get('cat') || ''
    };
  }

  function initNav() {
    var links = document.querySelectorAll('.main-nav a');
    if (!links.length) return;

    var file = currentFile();
    var cat = '';
    try {
      cat = new URLSearchParams(window.location.search).get('cat') || '';
    } catch (e) {
      cat = '';
    }

    var exact = null;
    Array.prototype.forEach.call(links, function (link) {
      var info = navInfo(link);
      if (info && info.file === file && info.cat === cat) exact = link;
    });

    // 搜索页（index.html?kw=…）没有具体栏目时，仍然高亮“首页”
    if (!exact && file === 'index.html') {
      Array.prototype.forEach.call(links, function (link) {
        var info = navInfo(link);
        if (info && info.file === 'index.html' && info.cat === '') exact = link;
      });
    }

    // 当前页面没有对应导航项（如详情页、个人中心）时，保留页面原有的高亮
    if (!exact) return;

    Array.prototype.forEach.call(links, function (link) {
      var active = link === exact;
      link.classList.toggle('is-active', active);
      if (active) link.setAttribute('aria-current', 'page');
      else link.removeAttribute('aria-current');
    });
  }

  /* ------------------------------------------------------------------------
   * 移动端导航开关
   * ---------------------------------------------------------------------- */
  function initMobileNav() {
    var toggle = document.querySelector('[data-nav-toggle]');
    if (!toggle) return;

    var id = toggle.getAttribute('aria-controls') || 'mainNav';
    var nav = document.getElementById(id);
    if (!nav) return;

    toggle.addEventListener('click', function () {
      var open = nav.classList.toggle('is-open');
      toggle.setAttribute('aria-expanded', String(open));
    });
  }

  /* ------------------------------------------------------------------------
   * 头像下拉菜单：点击展开 / 点击外部或 ESC 关闭
   * ---------------------------------------------------------------------- */
  function closeUserMenu(toggle, menu) {
    menu.classList.remove('is-open');
    if (toggle) toggle.setAttribute('aria-expanded', 'false');
  }

  function initUserMenu() {
    var toggle = document.querySelector('[data-user-toggle]');
    var menu = document.querySelector('[data-user-menu]');
    if (!toggle || !menu) return;

    toggle.addEventListener('click', function (event) {
      event.stopPropagation();
      var open = menu.classList.toggle('is-open');
      toggle.setAttribute('aria-expanded', String(open));
    });

    document.addEventListener('click', function (event) {
      if (menu.contains(event.target) || toggle.contains(event.target)) return;
      closeUserMenu(toggle, menu);
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape') closeUserMenu(toggle, menu);
    });
  }

  /* ------------------------------------------------------------------------
   * 退出登录：清空本地登录态后回首页
   * ---------------------------------------------------------------------- */
  function initLogout() {
    var links = document.querySelectorAll('[data-logout]');
    if (!links.length) return;

    Array.prototype.forEach.call(links, function (link) {
      link.addEventListener('click', function (event) {
        event.preventDefault();
        if (!window.confirm('确定要退出登录吗？')) return;

        try {
          localStorage.removeItem('ft_token');
          localStorage.removeItem('ft_user');
        } catch (e) {
          /* 隐私模式下 localStorage 可能不可用，忽略即可 */
        }
        window.location.href = link.getAttribute('data-redirect') || 'index.html';
      });
    });
  }

  /* ------------------------------------------------------------------------
   * 搜索框：空关键词拦截；有 action 时走原生 GET，无 action 时跳首页搜索
   * ---------------------------------------------------------------------- */
  function initSearch() {
    var forms = document.querySelectorAll('[data-search-form]');
    if (!forms.length) return;

    Array.prototype.forEach.call(forms, function (form) {
      form.addEventListener('submit', function (event) {
        var input = form.querySelector('[name="kw"], [data-search-input]');
        var keyword = input ? input.value.trim() : '';

        if (!keyword) {
          event.preventDefault();
          toast('请输入搜索词', 'error');
          if (input) input.focus();
          return;
        }

        // 表单自带 action 时交给浏览器原生提交，避免重复跳转
        if (form.getAttribute('action')) return;

        event.preventDefault();
        window.location.href = 'index.html?kw=' + encodeURIComponent(keyword);
      });
    });
  }

  /* ------------------------------------------------------------------------
   * 移动端搜索入口：窄屏下 .search-form 被隐藏，在导航第二行补一个搜索图标按钮
   * ---------------------------------------------------------------------- */
  function initMobileSearch() {
    var nav = document.querySelector('.main-nav');
    var form = document.querySelector('.search-form');
    var header = document.querySelector('.site-header');
    if (!nav || !form || !header || nav.querySelector('.mobile-search-btn')) return;

    var btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'search-btn mobile-search-btn';
    btn.setAttribute('aria-label', '打开搜索');
    btn.setAttribute('aria-expanded', 'false');
    btn.setAttribute('aria-controls', form.id || 'searchForm');
    btn.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" aria-hidden="true">' +
      '<circle cx="11" cy="11" r="7"></circle><path d="m16.5 16.5 4 4"></path></svg>';
    nav.insertBefore(btn, nav.firstChild);

    var input = form.querySelector('input[type="search"], input[name="kw"]');
    function setOpen(open) {
      header.classList.toggle('search-open', open);
      btn.setAttribute('aria-expanded', String(open));
      btn.setAttribute('aria-label', open ? '关闭搜索' : '打开搜索');
      if (open && input) {
        setTimeout(function () { input.focus(); }, 0);
      }
    }
    btn.addEventListener('click', function () {
      setOpen(!header.classList.contains('search-open'));
    });
    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && header.classList.contains('search-open')) setOpen(false);
    });
  }

  /* ------------------------------------------------------------------------
   * 图片断网兜底：外链图片加载失败时回退到内联 SVG 占位图（不引入任何外部资源）
   * 采用捕获阶段的 error 监听，动态插入的图片同样生效
   * ---------------------------------------------------------------------- */
  var FALLBACK_SVG = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="800" height="450" viewBox="0 0 800 450">' +
      '<rect width="800" height="450" fill="#f2efe9"/>' +
      '<g fill="none" stroke="#c8c2b6" stroke-width="8" stroke-linecap="round" stroke-linejoin="round">' +
        '<rect x="300" y="150" width="200" height="150" rx="12"/>' +
        '<circle cx="355" cy="200" r="20"/>' +
        '<path d="M310 285l60-60 45 45 35-35 40 50"/>' +
      '</g>' +
      '<text x="400" y="345" text-anchor="middle" font-family="sans-serif" font-size="28" fill="#696e78">图片暂不可用</text>' +
    '</svg>'
  );

  function initImageFallback() {
    function handleError(event) {
      var img = event.target;
      if (!img || img.tagName !== 'IMG' || img.dataset.fallbackApplied) return;
      img.dataset.fallbackApplied = '1';
      // 未显式声明尺寸时按占位图比例补上，避免断网后 CLS
      if (!img.getAttribute('width')) img.setAttribute('width', '800');
      if (!img.getAttribute('height')) img.setAttribute('height', '450');
      img.src = FALLBACK_SVG;
    }
    document.addEventListener('error', handleError, true);
  }

  /* ------------------------------------------------------------------------
   * 初始化
   * ---------------------------------------------------------------------- */
  function init() {
    initNav();
    initMobileNav();
    initUserMenu();
    initLogout();
    initSearch();
    initMobileSearch();
    initImageFallback();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }

  var api = {
    init: init,
    toast: toast,
    initNav: initNav
  };

  window.FT = window.FT || {};
  window.FT.common = api;
  window.FTCommon = api;
})(window, document);
