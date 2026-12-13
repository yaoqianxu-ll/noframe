;(function () {
  try {
    var theme = localStorage.getItem('noframe_theme') === 'light' ? 'light' : 'dark'
    document.documentElement.dataset.theme = theme
    document.documentElement.style.colorScheme = theme
  } catch (e) {}
})()
