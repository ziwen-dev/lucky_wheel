(function () {
  document.addEventListener("contextmenu", function (event) {
    event.preventDefault();
  });

  document.addEventListener("keydown", function (event) {
    var key = event.key || event.keyCode;
    var isF12 = key === "F12" || key === 123;
    var isDevTools =
      event.ctrlKey && event.shiftKey &&
      (key === "I" || key === "J" || key === "C" || key === 73 || key === 74 || key === 67);
    var isViewSource = event.ctrlKey && (key === "U" || key === "u" || key === 85);

    if (isF12 || isDevTools || isViewSource) {
      event.preventDefault();
      event.stopPropagation();
      return false;
    }
  });
}());
