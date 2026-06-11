(function () {
  var themeForm = document.getElementById("themeForm");
  var prizeForm = document.getElementById("prizeForm");
  var participantForm = document.getElementById("participantForm");
  var prizeList = document.getElementById("prizeList");
  var participantList = document.getElementById("participantList");
  var recordList = document.getElementById("recordList");
  var assignedPrizeId = document.getElementById("assignedPrizeId");
  var clearWinners = document.getElementById("clearWinners");
  var addPrizeBtn = document.getElementById("addPrizeBtn");
  var addUserBtn = document.getElementById("addUserBtn");
  var prizeModal = document.getElementById("prizeModal");
  var userModal = document.getElementById("userModal");
  var prizeModalTitle = document.getElementById("prizeModalTitle");
  var userModalTitle = document.getElementById("userModalTitle");
  var prizes = [];
  var participants = [];

  function requestJson(url, options) {
    return fetch(url, options || {}).then(function (res) {
      return res.json();
    }).then(function (json) {
      if (!json.success) {
        throw new Error(json.message || "操作失败");
      }
      return json.data;
    });
  }

  function requestJsonWithMessage(url, options) {
    return fetch(url, options || {}).then(function (res) {
      return res.json();
    }).then(function (json) {
      if (!json.success) {
        throw new Error(json.message || "操作失败");
      }
      return { data: json.data, message: json.message };
    });
  }

  function toast(message, type) {
    var stack = document.getElementById("toastStack");
    if (!stack) {
      alert(message);
      return;
    }
    var item = document.createElement("div");
    item.className = "toast" + (type ? " " + type : "");
    item.textContent = message;
    stack.appendChild(item);
    window.setTimeout(function () {
      item.classList.add("hide");
      window.setTimeout(function () {
        item.remove();
      }, 280);
    }, 2600);
  }

  function escapeHtml(value) {
    return String(value == null ? "" : value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function openModal(modal) {
    if (!modal) {
      return;
    }
    modal.classList.add("show");
    document.body.classList.add("modal-open");
  }

  function closeModal(modal) {
    if (!modal) {
      return;
    }
    modal.classList.remove("show");
    if (!document.querySelector(".admin-modal-overlay.show")) {
      document.body.classList.remove("modal-open");
    }
  }

  function resetPrizeForm() {
    prizeForm.reset();
    document.getElementById("prizeId").value = "";
    document.getElementById("weight").value = "1";
    document.getElementById("quantity").value = "1";
    document.getElementById("sortOrder").value = "0";
    document.getElementById("enabled").checked = true;
    document.getElementById("imageFile").value = "";
  }

  function openPrizeModal(prize) {
    resetPrizeForm();
    if (prize) {
      prizeModalTitle.textContent = "编辑奖品";
      document.getElementById("prizeId").value = prize.id;
      document.getElementById("rankName").value = prize.rankName;
      document.getElementById("prizeName").value = prize.prizeName;
      document.getElementById("imageUrl").value = prize.imageUrl || "";
      document.getElementById("weight").value = prize.weight;
      document.getElementById("quantity").value = prize.quantity;
      document.getElementById("sortOrder").value = prize.sortOrder;
      document.getElementById("enabled").checked = prize.enabled;
    } else {
      prizeModalTitle.textContent = "新增奖品";
    }
    openModal(prizeModal);
  }

  function resetUserForm() {
    participantForm.reset();
    document.getElementById("participantId").value = "";
    assignedPrizeId.value = "";
  }

  function openUserModal(user) {
    resetUserForm();
    renderPrizeOptions();
    if (user) {
      userModalTitle.textContent = "编辑用户";
      document.getElementById("participantId").value = user.id;
      document.getElementById("participantName").value = user.name;
      assignedPrizeId.value = user.assignedPrizeId || "";
    } else {
      userModalTitle.textContent = "新增用户";
    }
    openModal(userModal);
  }

  function setActiveNav(hash) {
    document.querySelectorAll(".nav-item, .bottom-nav-item[data-nav]").forEach(function (item) {
      var href = item.getAttribute("href");
      var active = href === hash;
      item.classList.toggle("active", active);
    });
  }

  function reloadPrizes() {
    return requestJson("/api/admin/prizes").then(function (data) {
      prizes = data || [];
      renderPrizes();
      renderPrizeOptions();
      return prizes;
    });
  }

  function loadAll() {
    requestJson("/api/admin/theme").then(fillThemeForm);
    requestJson("/api/admin/prizes").then(function (data) {
      prizes = data || [];
      renderPrizes();
      renderPrizeOptions();
      return requestJson("/api/admin/participants");
    }).then(function (data) {
      participants = data || [];
      renderParticipants(participants);
    }).catch(function (err) {
      toast(err.message, "error");
    });
    requestJson("/api/admin/winners").then(renderRecords);
  }

  function fillThemeForm(theme) {
    theme = theme || {};
    document.getElementById("themeTitle").value = theme.title || "";
    document.getElementById("themeSubtitle").value = theme.subtitle || "";
    document.getElementById("themeStartButtonText").value = theme.startButtonText || "";
    document.getElementById("themePrimaryColor").value = theme.primaryColor || "#c91422";
    document.getElementById("themeAccentColor").value = theme.accentColor || "#ffd45c";
    document.getElementById("themeBackgroundImageUrl").value = theme.backgroundImageUrl || "";
  }

  function renderPrizeOptions() {
    assignedPrizeId.innerHTML = '<option value="">不指定，随机抽</option>' + prizes.map(function (prize) {
      var stock = prize.remaining != null ? "（剩 " + prize.remaining + "）" : "";
      return '<option value="' + prize.id + '">' + escapeHtml(prize.rankName) + " · " + escapeHtml(prize.prizeName) + stock + '</option>';
    }).join("");
  }

  function renderPrizes() {
    prizeList.innerHTML = prizes.map(function (prize) {
      var badge = prize.enabled
        ? '<span class="badge success">启用</span>'
        : '<span class="badge muted">停用</span>';
      return '<div class="row"><div><div class="row-title">' + escapeHtml(prize.rankName) + " · " + escapeHtml(prize.prizeName) + badge + '</div>' +
        '<small>数量 ' + (prize.remaining != null ? prize.remaining : "?") + '/' + prize.quantity +
        ' · 权重 ' + prize.weight + ' · 排序 ' + prize.sortOrder + '</small></div>' +
        '<div class="row-actions"><button class="btn-ghost" data-edit-prize="' + prize.id + '">编辑</button><button class="btn-ghost danger" data-delete-prize="' + prize.id + '">删除</button></div></div>';
    }).join("") || '<div class="empty">暂无奖品，点击「新增奖品」添加</div>';
  }

  function renderParticipants(list) {
    participants = list || [];
    participantList.innerHTML = participants.map(function (user) {
      var prize = prizes.filter(function (item) { return String(item.id) === String(user.assignedPrizeId); })[0];
      return '<div class="row"><div><div class="row-title">' + escapeHtml(user.name) + '</div>' +
        '<small>' + (prize ? "指定：" + escapeHtml(prize.rankName) + " · " + escapeHtml(prize.prizeName) : "未指定，随机抽") + '</small></div>' +
        '<div class="row-actions"><button class="btn-ghost" data-edit-user="' + user.id + '">编辑</button><button class="btn-ghost danger" data-delete-user="' + user.id + '">删除</button></div></div>';
    }).join("") || '<div class="empty">暂无用户，点击「新增用户」添加</div>';
  }

  function renderRecords(list) {
    recordList.innerHTML = (list || []).map(function (record) {
      return '<div class="row"><div><div class="row-title">' + escapeHtml(record.participantName) + '</div>' +
        '<small>' + escapeHtml(record.rankName) + " · " + escapeHtml(record.prizeName) + '</small></div>' +
        '<div class="row-actions"><button class="btn-ghost danger" data-delete-record="' + record.id + '">删除</button></div></div>';
    }).join("") || '<div class="empty">暂无中奖记录</div>';
  }

  function uploadImageIfNeeded() {
    var file = document.getElementById("imageFile").files[0];
    if (!file) {
      return Promise.resolve(document.getElementById("imageUrl").value.trim());
    }
    var formData = new FormData();
    formData.append("file", file);
    return requestJson("/api/admin/upload", { method: "POST", body: formData }).then(function (url) {
      document.getElementById("imageUrl").value = url;
      return url;
    });
  }

  function uploadFileInput(inputId, fallbackInputId) {
    var file = document.getElementById(inputId).files[0];
    if (!file) {
      return Promise.resolve(document.getElementById(fallbackInputId).value.trim());
    }
    var formData = new FormData();
    formData.append("file", file);
    return requestJson("/api/admin/upload", { method: "POST", body: formData }).then(function (url) {
      document.getElementById(fallbackInputId).value = url;
      return url;
    });
  }

  themeForm.addEventListener("submit", function (event) {
    event.preventDefault();
    uploadFileInput("themeBackgroundFile", "themeBackgroundImageUrl").then(function (backgroundImageUrl) {
      return requestJson("/api/admin/theme", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          title: document.getElementById("themeTitle").value.trim(),
          subtitle: document.getElementById("themeSubtitle").value.trim(),
          startButtonText: document.getElementById("themeStartButtonText").value.trim(),
          primaryColor: document.getElementById("themePrimaryColor").value,
          accentColor: document.getElementById("themeAccentColor").value,
          backgroundImageUrl: backgroundImageUrl
        })
      });
    }).then(function (theme) {
      fillThemeForm(theme);
      document.getElementById("themeBackgroundFile").value = "";
      toast("主题已保存", "success");
    }).catch(function (err) {
      toast(err.message, "error");
    });
  });

  prizeForm.addEventListener("submit", function (event) {
    event.preventDefault();
    uploadImageIfNeeded().then(function (imageUrl) {
      return requestJson("/api/admin/prizes", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          id: document.getElementById("prizeId").value || null,
          rankName: document.getElementById("rankName").value.trim(),
          prizeName: document.getElementById("prizeName").value.trim(),
          imageUrl: imageUrl,
          weight: Number(document.getElementById("weight").value || 1),
          quantity: Number(document.getElementById("quantity").value || 1),
          sortOrder: Number(document.getElementById("sortOrder").value || 0),
          enabled: document.getElementById("enabled").checked
        })
      });
    }).then(function (data) {
      prizes = data || [];
      closeModal(prizeModal);
      renderPrizes();
      renderPrizeOptions();
      toast("奖品已保存", "success");
    }).catch(function (err) {
      toast(err.message, "error");
    });
  });

  participantForm.addEventListener("submit", function (event) {
    event.preventDefault();
    requestJson("/api/admin/participants", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        id: document.getElementById("participantId").value || null,
        name: document.getElementById("participantName").value.trim(),
        assignedPrizeId: assignedPrizeId.value || null
      })
    }).then(function (data) {
      participants = data || [];
      closeModal(userModal);
      renderParticipants(participants);
      toast("用户已保存", "success");
    }).catch(function (err) {
      toast(err.message, "error");
    });
  });

  addPrizeBtn.addEventListener("click", function () {
    openPrizeModal(null);
  });

  addUserBtn.addEventListener("click", function () {
    openUserModal(null);
  });

  document.getElementById("importUsersForm").addEventListener("submit", function (event) {
    event.preventDefault();
    var names = document.getElementById("importUserNames").value.trim();
    if (!names) {
      toast("请填写要导入的姓名", "error");
      return;
    }
    requestJsonWithMessage("/api/admin/participants/import", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ names: names })
    }).then(function (result) {
      participants = result.data || [];
      renderParticipants(participants);
      document.getElementById("importUserNames").value = "";
      toast(result.message || "导入成功", "success");
    }).catch(function (err) {
      toast(err.message, "error");
    });
  });

  document.addEventListener("click", function (event) {
    var editPrizeId = event.target.getAttribute("data-edit-prize");
    var deletePrizeId = event.target.getAttribute("data-delete-prize");
    var editUserId = event.target.getAttribute("data-edit-user");
    var deleteUserId = event.target.getAttribute("data-delete-user");
    var deleteRecordId = event.target.getAttribute("data-delete-record");
    var closeModalId = event.target.getAttribute("data-close-modal");

    if (closeModalId) {
      closeModal(document.getElementById(closeModalId));
      return;
    }

    if (editPrizeId) {
      var prize = prizes.filter(function (item) {
        return String(item.id) === String(editPrizeId);
      })[0];
      if (prize) {
        openPrizeModal(prize);
      }
    }

    if (editUserId) {
      var user = participants.filter(function (item) {
        return String(item.id) === String(editUserId);
      })[0];
      if (user) {
        openUserModal(user);
      }
    }

    if (deletePrizeId && confirm("确定删除这个奖品？")) {
      requestJson("/api/admin/prizes/" + deletePrizeId, { method: "DELETE" }).then(function (data) {
        prizes = data || [];
        renderPrizes();
        renderPrizeOptions();
        toast("奖品已删除", "success");
      });
    }

    if (deleteUserId && confirm("确定删除这个用户？")) {
      requestJson("/api/admin/participants/" + deleteUserId, { method: "DELETE" }).then(function (data) {
        participants = data || [];
        renderParticipants(participants);
        toast("用户已删除", "success");
      });
    }

    if (deleteRecordId && confirm("确定删除这条中奖记录？删除后对应奖品剩余数量将还原。")) {
      requestJsonWithMessage("/api/admin/winners/" + deleteRecordId, { method: "DELETE" }).then(function (result) {
        renderRecords(result.data);
        return reloadPrizes().then(function () {
          return result.message;
        });
      }).then(function (message) {
        toast(message || "记录已删除", "success");
      }).catch(function (err) {
        toast(err.message, "error");
      });
    }
  });

  document.querySelectorAll(".admin-modal-overlay").forEach(function (overlay) {
    overlay.addEventListener("click", function (event) {
      if (event.target === overlay) {
        closeModal(overlay);
      }
    });
  });

  clearWinners.addEventListener("click", function () {
    if (!confirm("确定清理全部中奖记录？清理后用户可重新抽奖，奖品剩余数量将同步还原。")) {
      return;
    }
    requestJsonWithMessage("/api/admin/winners/clear", { method: "POST" }).then(function (result) {
      renderRecords(result.data);
      return reloadPrizes().then(function () {
        return result.message;
      });
    }).then(function (message) {
      toast(message || "中奖记录已清理", "success");
    }).catch(function (err) {
      toast(err.message, "error");
    });
  });

  function bindNav(items) {
    items.forEach(function (item) {
      item.addEventListener("click", function (event) {
        var href = item.getAttribute("href");
        if (!href || href.charAt(0) !== "#") {
          return;
        }
        event.preventDefault();
        setActiveNav(href);
        var target = document.querySelector(href);
        if (target) {
          target.scrollIntoView({ behavior: "smooth", block: "start" });
        }
      });
    });
  }

  bindNav(document.querySelectorAll(".nav-item"));
  bindNav(document.querySelectorAll(".bottom-nav-item[data-nav]"));

  loadAll();
}());
