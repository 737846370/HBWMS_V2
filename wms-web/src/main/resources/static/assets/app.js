"use strict";
document.addEventListener("DOMContentLoaded",function(){
  document.querySelectorAll("form[data-confirm]").forEach(function(form){form.addEventListener("submit",function(event){if(document.getElementById("access-confirmation"))return;if(!window.confirm(form.dataset.confirm)){event.preventDefault();}});});
  const back=document.getElementById("go-back");if(back)back.addEventListener("click",function(){window.history.back();});
});

// 登录演示：只保存用户名，不保存密码；选择角色仍须正常提交认证。
document.addEventListener("DOMContentLoaded",function(){
  const form=document.getElementById("login-form");if(!form)return;
  const username=document.getElementById("login-username"),password=document.getElementById("login-password"),remember=document.getElementById("remember-username"),toggle=document.getElementById("toggle-password");
  try{const saved=localStorage.getItem("hbwms.rememberedUsername");if(saved){username.value=saved;remember.checked=true;}}catch(e){}
  toggle.addEventListener("click",function(){const visible=password.type==="password";password.type=visible?"text":"password";toggle.textContent=visible?"隐藏":"显示";toggle.setAttribute("aria-pressed",String(visible));});
  document.querySelectorAll("[data-demo-user]").forEach(function(button){button.addEventListener("click",function(){username.value=button.dataset.demoUser;password.value=button.dataset.demoPassword;document.querySelectorAll("[data-demo-user]").forEach(function(item){item.classList.toggle("chosen",item===button);});document.getElementById("demo-account-hint").textContent="演示账号："+username.value+"，密码："+password.value;document.getElementById("login-submit").focus();});});
  form.addEventListener("submit",function(){try{if(remember.checked)localStorage.setItem("hbwms.rememberedUsername",username.value);else localStorage.removeItem("hbwms.rememberedUsername");}catch(e){}document.getElementById("login-submit").disabled=true;document.getElementById("login-submit").textContent="正在登录…";});
  window.addEventListener("pageshow",function(){document.getElementById("login-submit").disabled=false;document.getElementById("login-submit").textContent="登录系统 →";});
});


document.addEventListener("DOMContentLoaded", function () {
  const menu = document.getElementById("menu-node-actions");
  if (!menu) return;
  const nodeId = menu.elements.namedItem("id");
  let trigger;

  function closeMenu(restoreFocus) {
    if (menu.hidden) return;
    menu.hidden = true;
    if (restoreFocus) trigger.querySelector("a").focus();
  }

  function openMenu(node, x, y) {
    trigger = node;
    nodeId.value = node.dataset.menuNode;
    menu.dataset.confirm = "确定删除菜单节点「" + node.dataset.menuName + "」？";
    menu.hidden = false;
    menu.style.left = Math.max(4, Math.min(x, window.innerWidth - menu.offsetWidth - 4)) + "px";
    menu.style.top = Math.max(4, Math.min(y, window.innerHeight - menu.offsetHeight - 4)) + "px";
    menu.querySelector("button").focus();
  }

  document.addEventListener("contextmenu", function (event) {
    const node = event.target.closest("[data-menu-node]");
    if (!node) { closeMenu(false); return; }
    event.preventDefault();
    openMenu(node, event.clientX, event.clientY);
  });

  document.addEventListener("keydown", function (event) {
    if (event.key === "Escape") closeMenu(true);
    if (event.key !== "ContextMenu" && !(event.shiftKey && event.key === "F10")) return;
    const node = event.target.closest("[data-menu-node]");
    if (!node) return;
    event.preventDefault();
    const bounds = node.getBoundingClientRect();
    openMenu(node, bounds.left, bounds.bottom);
  });

  document.addEventListener("pointerdown", function (event) {
    if (!menu.contains(event.target)) closeMenu(false);
  });
  document.addEventListener("scroll", function () { closeMenu(false); }, true);
  window.addEventListener("resize", function () { closeMenu(false); });
});

document.addEventListener("DOMContentLoaded", function () {
  const confirmation = document.getElementById("access-confirmation");
  if (!confirmation) return;

  function showEditor(editor, opener) {
    if (!editor.showModal) return;
    editor.removeAttribute("open");
    editor.showModal();
    editor.addEventListener("cancel", function (event) {
      event.preventDefault();
      closeEditor();
    });
    editor.addEventListener("click", function (event) {
      if (!event.target.closest("[data-close-access-editor]")) return;
      event.preventDefault();
      closeEditor();
    });

    function closeEditor() {
      if (!opener) {
        window.location.assign(editor.querySelector("[data-close-access-editor]").href);
        return;
      }
      editor.close();
      editor.remove();
      opener.focus();
    }
  }

  const initialEditor = document.querySelector(".access-editor");
  if (initialEditor) showEditor(initialEditor, null);

  let loading = false;
  document.addEventListener("click", async function (event) {
    const opener = event.target.closest("[data-open-access-editor]");
    if (!opener || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey
        || !confirmation.showModal) return;
    event.preventDefault();
    if (loading) return;
    loading = true;
    try {
      const response = await fetch(opener.href);
      if (!response.ok || response.redirected) throw new Error("无法打开表单");
      const page = new DOMParser().parseFromString(await response.text(), "text/html");
      const editor = page.querySelector(".access-editor");
      if (!editor) throw new Error("表单不存在");
      document.querySelector(".access-editor")?.remove();
      document.body.appendChild(document.adoptNode(editor));
      showEditor(editor, opener);
    } catch (failure) {
      window.location.assign(opener.href);
    } finally {
      loading = false;
    }
  });

  let pending;
  let confirmedForm;
  const confirmButton = confirmation.querySelector('[value="confirm"]');
  document.addEventListener("submit", function (event) {
    const form = event.target;
    if (form === confirmedForm || !form.dataset.confirm) return;
    if (!confirmation.showModal) {
      if (!window.confirm(form.dataset.confirm)) event.preventDefault();
      return;
    }
    event.preventDefault();
    if (pending) return;
    const destructive = form.hasAttribute("data-confirm-danger");
    pending = { form: form, submitter: event.submitter };
    confirmation.returnValue = "cancel";
    confirmation.querySelector("h2").textContent = destructive ? "确认删除" : "确认保存";
    confirmation.querySelector("p").textContent = form.dataset.confirm;
    confirmButton.textContent = destructive ? "删除" : "确认";
    confirmButton.classList.toggle("danger", destructive);
    confirmButton.classList.toggle("primary", !destructive);
    confirmation.showModal();
  });

  confirmation.addEventListener("close", function () {
    const submission = pending;
    pending = null;
    if (!submission || confirmation.returnValue !== "confirm") return;
    confirmedForm = submission.form;
    try {
      if (submission.submitter) confirmedForm.requestSubmit(submission.submitter);
      else confirmedForm.requestSubmit();
    } finally {
      confirmedForm = null;
    }
  });
});

document.addEventListener("change", function (event) {
  const input = event.target.closest("[data-avatar-input]");
  if (!input) return;
  const preview = input.closest(".access-avatar-field").querySelector("[data-avatar-preview]");
  if (!preview.dataset.original) preview.dataset.original = preview.getAttribute("src");
  preview.src = preview.dataset.original;
  const file = input.files[0];
  if (!file || file.size > 2 * 1024 * 1024 || !["image/png", "image/jpeg"].includes(file.type)) return;
  const reader = new FileReader();
  reader.addEventListener("load", function () {
    if (input.files[0] === file) preview.src = reader.result;
  });
  reader.readAsDataURL(file);
});

document.addEventListener("DOMContentLoaded", function () {
  const form = document.querySelector("[data-theme-form]");
  if (!form) return;
  const shell = document.documentElement;
  const savedTheme = shell.dataset.theme;
  const reset = form.querySelector("[data-theme-reset]");
  reset.hidden = true;
  form.addEventListener("change", function (event) {
    if (event.target.name !== "themeKey") return;
    shell.dataset.theme = event.target.value;
    reset.hidden = event.target.value === savedTheme;
  });
  reset.addEventListener("click", function () {
    shell.dataset.theme = savedTheme;
    form.reset();
    reset.hidden = true;
    form.querySelector("input:checked").focus();
  });
});

document.addEventListener("DOMContentLoaded", function () {
  const account = document.querySelector("[data-header-account]");
  if (!account) return;
  document.addEventListener("click", function (event) {
    if (account.open && !account.contains(event.target)) account.open = false;
  });
  account.addEventListener("keydown", function (event) {
    if (!account.open || event.key !== "Escape") return;
    account.open = false;
    account.querySelector("summary").focus();
  });
});