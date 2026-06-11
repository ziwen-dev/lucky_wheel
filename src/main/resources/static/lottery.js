(function () {
  var wheel = document.getElementById("wheel");
  var form = document.getElementById("entryForm");
  var nameInput = document.getElementById("nameInput");
  var submitBtn = document.getElementById("submitBtn");
  var spinBtn = document.getElementById("spinBtn");
  var statusText = document.getElementById("statusText");
  var winnerList = document.getElementById("winnerList");
  var overlay = document.getElementById("overlay");
  var closeBtn = document.getElementById("closeBtn");
  var modalTitle = document.getElementById("modalTitle");
  var modalPrize = document.getElementById("modalPrize");
  var modalImage = document.getElementById("modalImage");
  var themeTitle = document.getElementById("themeTitle");
  var themeSubtitle = document.getElementById("themeSubtitle");
  var canvas = document.getElementById("confetti");
  var ctx = canvas.getContext("2d");

  var prizes = [];
  var currentRotation = 0;
  var spinning = false;
  var pendingName = "";
  var confetti = [];
  var confettiFrame = 0;
  var POINTER_ANGLE = -90;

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

  function setStep(activeStep) {
    ["step1", "step2", "step3"].forEach(function (id, index) {
      var el = document.getElementById(id);
      if (!el) {
        return;
      }
      el.classList.toggle("active", index + 1 === activeStep);
      el.classList.toggle("done", index + 1 < activeStep);
    });
  }

  function cssEscape(value) {
    return String(value).replace(/"/g, '\\"');
  }

  function buildWheel() {
    if (!prizes.length) {
      wheel.style.setProperty("--wheel-bg", "conic-gradient(#c91422, #ffd45c, #c91422)");
      wheel.innerHTML = "";
      return;
    }

    var colors = ["#c91422", "#ffd45c", "#df2130", "#fff0a1", "#ad0d1a", "#ffc13c"];
    var segment = 360 / prizes.length;
    var gradient = prizes.map(function (_, index) {
      return colors[index % colors.length] + " " + (index * segment) + "deg " + ((index + 1) * segment) + "deg";
    }).join(", ");

    wheel.style.setProperty("--wheel-bg", "conic-gradient(" + gradient + ")");
    wheel.innerHTML = "";

    prizes.forEach(function (prize, index) {
      var label = document.createElement("div");
      var middle = sliceCenterAngle(index, segment);
      var radius = 31;
      var x = 50 + Math.cos(middle * Math.PI / 180) * radius;
      var y = 50 + Math.sin(middle * Math.PI / 180) * radius;
      label.className = "slice-label" + (index % 2 ? " light" : "");
      label.style.left = x + "%";
      label.style.top = y + "%";
      label.style.transform = "translate(-50%, -50%) rotate(" + (middle + 90) + "deg)";
      label.textContent = prize.rankName;
      label.setAttribute("data-prize-id", prize.id);
      wheel.appendChild(label);
    });
  }

  function renderWinners(records) {
    if (!records || !records.length) {
      winnerList.innerHTML = '<div class="empty">暂无中奖记录</div>';
      return;
    }

    winnerList.innerHTML = records.map(function (record) {
      var img = record.imageUrl
        ? '<img src="' + cssEscape(record.imageUrl) + '" alt="">'
        : '<img alt="">';
      return '<div class="winner-item">' +
        img +
        '<div><div class="winner-name">' + record.participantName + '</div>' +
        '<div class="winner-prize">' + record.rankName + " · " + record.prizeName + '</div></div>' +
        '</div>';
    }).join("");
  }

  function loadInitialData() {
    loadTheme();
    loadPrizes().catch(function (err) {
      statusText.textContent = err.message;
    });

    refreshWinners();
  }

  function loadTheme() {
    requestJson("/api/theme").then(function (theme) {
      theme = theme || {};
      document.title = theme.title || document.title;
      themeTitle.textContent = theme.title || themeTitle.textContent;
      themeSubtitle.textContent = theme.subtitle || themeSubtitle.textContent;
      submitBtn.textContent = theme.startButtonText || submitBtn.textContent;
      document.documentElement.style.setProperty("--theme-primary", theme.primaryColor || "#c91422");
      document.documentElement.style.setProperty("--theme-accent", theme.accentColor || "#ffd45c");
      if (theme.backgroundImageUrl) {
        document.documentElement.style.setProperty("--theme-bg-image", 'url("' + cssEscape(theme.backgroundImageUrl) + '")');
      } else {
        document.documentElement.style.setProperty("--theme-bg-image", "none");
      }
    }).catch(function () {
      // Keep default static theme when the theme API is temporarily unavailable.
    });
  }

  function loadPrizes() {
    return requestJson("/api/prizes").then(function (data) {
      prizes = data || [];
      buildWheel();
      return prizes;
    });
  }

  function refreshWinners() {
    requestJson("/api/winners").then(renderWinners).catch(function () {
      renderWinners([]);
    });
  }

  function easeOutCubic(t) {
    return 1 - Math.pow(1 - t, 3);
  }

  function animateWheel(targetRotation, done) {
    var start = currentRotation;
    var distance = targetRotation - start;
    var duration = 4600;
    var startTime = performance.now();

    function frame(now) {
      var t = Math.min(1, (now - startTime) / duration);
      var value = start + distance * easeOutCubic(t);
      wheel.style.transform = "rotate(" + value + "deg) translateZ(0)";

      if (t < 1) {
        requestAnimationFrame(frame);
      } else {
        currentRotation = targetRotation;
        done();
      }
    }

    requestAnimationFrame(frame);
  }

  function prizeIndex(record) {
    for (var i = 0; i < prizes.length; i += 1) {
      if (String(prizes[i].id) === String(record.prizeId)) {
        return i;
      }
    }
    return -1;
  }

  function normalizeAngle(angle) {
    return ((angle % 360) + 360) % 360;
  }

  function sliceCenterAngle(index, segment) {
    return POINTER_ANGLE + index * segment + segment / 2;
  }

  function targetRotationForIndex(index) {
    var segment = 360 / prizes.length;
    var center = sliceCenterAngle(index, segment);
    var safeOffset = (Math.random() - 0.5) * segment * 0.28;
    var stopAngle = normalizeAngle(center + safeOffset);
    var stopModulo = normalizeAngle(POINTER_ANGLE - stopAngle);
    var currentModulo = normalizeAngle(currentRotation);
    var rounds = 6 + Math.floor(Math.random() * 2);
    var delta = normalizeAngle(stopModulo - currentModulo) + rounds * 360;

    return currentRotation + delta;
  }

  function submitDraw() {
    if (spinning) {
      return;
    }

    pendingName = nameInput.value.trim();
    if (!pendingName) {
      statusText.textContent = "请先输入姓名";
      nameInput.focus();
      return;
    }
    if (!prizes.length) {
      statusText.textContent = "后台还没有启用奖品";
      return;
    }

    spinning = true;
    submitBtn.disabled = true;
    spinBtn.disabled = true;
    setStep(2);
    statusText.innerHTML = '<span class="status-dot spinning"></span>正在抽奖...';
    overlay.classList.remove("show");

    loadPrizes().then(function () {
      if (!prizes.length) {
        throw new Error("奖品已全部抽完");
      }
      return requestJson("/api/draw", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: pendingName })
      });
    }).then(function (record) {
      var index = prizeIndex(record);
      if (index < 0) {
        throw new Error("抽奖结果异常，请刷新后重试");
      }
      var target = targetRotationForIndex(index);

      animateWheel(target, function () {
        showResult(record);
        refreshWinners();
        loadPrizes();
        spinning = false;
        submitBtn.disabled = false;
        spinBtn.disabled = false;
      });
    }).catch(function (err) {
      statusText.innerHTML = '<span class="status-dot"></span>' + err.message;
      setStep(1);
      spinning = false;
      submitBtn.disabled = false;
      spinBtn.disabled = false;
    });
  }

  function showResult(record) {
    setStep(3);
    statusText.innerHTML = '<span class="status-dot success"></span>' + record.participantName + " 抽中 " + record.rankName;
    modalTitle.textContent = "恭喜 " + record.participantName;
    modalPrize.textContent = record.rankName + " · " + record.prizeName;
    if (record.imageUrl) {
      modalImage.src = record.imageUrl;
      modalImage.classList.add("show");
    } else {
      modalImage.removeAttribute("src");
      modalImage.classList.remove("show");
    }
    launchConfetti();
    overlay.classList.add("show");
  }

  function resizeCanvas() {
    var dpr = window.devicePixelRatio || 1;
    canvas.width = window.innerWidth * dpr;
    canvas.height = window.innerHeight * dpr;
    canvas.style.width = window.innerWidth + "px";
    canvas.style.height = window.innerHeight + "px";
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function stopConfetti() {
    confetti = [];
    if (confettiFrame) {
      cancelAnimationFrame(confettiFrame);
      confettiFrame = 0;
    }
    ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
  }

  function launchConfetti() {
    var colors = ["#fff0a4", "#ffd45c", "#ff5b4f", "#ffffff", "#f8a91f"];
    var count = window.innerWidth < 520 ? 80 : 150;
    confetti = [];
    for (var i = 0; i < count; i += 1) {
      confetti.push({
        x: Math.random() * window.innerWidth,
        y: -20 - Math.random() * window.innerHeight * 0.3,
        size: 5 + Math.random() * 8,
        speed: 2 + Math.random() * 4,
        drift: -1.4 + Math.random() * 2.8,
        spin: Math.random() * Math.PI,
        spinSpeed: -0.15 + Math.random() * 0.3,
        color: colors[Math.floor(Math.random() * colors.length)],
        life: 120 + Math.random() * 80
      });
    }
    if (!confettiFrame) {
      drawConfetti();
    }
  }

  function drawConfetti() {
    ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
    confetti.forEach(function (piece) {
      piece.x += piece.drift;
      piece.y += piece.speed;
      piece.spin += piece.spinSpeed;
      piece.life -= 1;
      ctx.save();
      ctx.translate(piece.x, piece.y);
      ctx.rotate(piece.spin);
      ctx.fillStyle = piece.color;
      ctx.fillRect(-piece.size / 2, -piece.size / 3, piece.size, piece.size * 0.62);
      ctx.restore();
    });
    confetti = confetti.filter(function (piece) {
      return piece.life > 0 && piece.y < window.innerHeight + 40;
    });
    if (confetti.length) {
      confettiFrame = requestAnimationFrame(drawConfetti);
    } else {
      confettiFrame = 0;
      ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
    }
  }

  form.addEventListener("submit", function (event) {
    event.preventDefault();
    submitDraw();
  });
  spinBtn.addEventListener("click", submitDraw);
  closeBtn.addEventListener("click", function () {
    overlay.classList.remove("show");
    stopConfetti();
    setStep(1);
    statusText.innerHTML = '<span class="status-dot"></span>准备就绪，祝您好运';
  });
  overlay.addEventListener("click", function (event) {
    if (event.target === overlay) {
      overlay.classList.remove("show");
      stopConfetti();
      setStep(1);
      statusText.innerHTML = '<span class="status-dot"></span>准备就绪，祝您好运';
    }
  });
  window.addEventListener("resize", resizeCanvas);

  resizeCanvas();
  loadInitialData();
  window.setInterval(refreshWinners, 8000);
}());
