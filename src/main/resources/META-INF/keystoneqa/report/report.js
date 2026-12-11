(function () {
  "use strict";
  document.documentElement.classList.add("js");

  var THEME_KEY = "keystoneqa-guard-theme";
  var toggle = document.getElementById("theme-toggle");

  function setTheme(theme, persist) {
    document.documentElement.setAttribute("data-theme", theme);
    if (toggle) {
      var next = theme === "dark" ? "light" : "dark";
      toggle.setAttribute("aria-label", "Switch to " + next + " theme");
      toggle.querySelector(".label").textContent = next === "light" ? "Light theme" : "Dark theme";
    }
    if (persist) {
      try {
        localStorage.setItem(THEME_KEY, theme);
      } catch (ignored) {
        // Storage can be unavailable for file:// pages; the choice then lasts for this view only.
      }
    }
  }

  setTheme(document.documentElement.getAttribute("data-theme") === "light" ? "light" : "dark", false);
  if (toggle) {
    toggle.addEventListener("click", function () {
      setTheme(document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark", true);
    });
  }

  var buttons = Array.prototype.slice.call(document.querySelectorAll("[data-filter]"));
  var search = document.getElementById("search");
  var empty = document.getElementById("empty");
  var guards = Array.prototype.slice.call(document.querySelectorAll("section.guard"));
  var links = Array.prototype.slice.call(document.querySelectorAll(".toc a"));
  var filter = "all";

  function apply() {
    var term = search ? search.value.trim().toLowerCase() : "";
    var shown = 0;
    guards.forEach(function (guard) {
      var visible = 0;
      guard.querySelectorAll("details.check").forEach(function (check) {
        var match = (filter === "all" || check.getAttribute("data-status") === filter) &&
          (!term || check.textContent.toLowerCase().indexOf(term) >= 0);
        check.hidden = !match;
        if (match) {
          visible++;
          if (term && !check.open) {
            check.open = true;
            check.setAttribute("data-opened", "");
          }
        } else if (check.hasAttribute("data-opened")) {
          check.open = false;
          check.removeAttribute("data-opened");
        }
      });
      if (!term) {
        guard.querySelectorAll("details[data-opened]").forEach(function (check) {
          check.open = false;
          check.removeAttribute("data-opened");
        });
      }
      guard.hidden = visible === 0;
      var link = document.querySelector('.toc a[href="#' + guard.id + '"]');
      if (link) {
        link.parentNode.hidden = visible === 0;
      }
      shown += visible;
    });
    if (empty) {
      empty.hidden = shown > 0 || guards.length === 0;
    }
  }

  buttons.forEach(function (button) {
    button.addEventListener("click", function () {
      filter = button.getAttribute("data-filter");
      buttons.forEach(function (other) {
        other.setAttribute("aria-pressed", String(other === button));
      });
      apply();
    });
  });

  if (search) {
    search.addEventListener("input", apply);
    search.addEventListener("keydown", function (event) {
      if (event.key === "Escape") {
        search.value = "";
        apply();
      }
    });
  }

  function reveal() {
    var id = decodeURIComponent(location.hash.slice(1));
    var target = id && document.getElementById(id);
    if (!target) {
      return;
    }
    if (target.hidden || (target.closest && target.closest("[hidden]"))) {
      filter = "all";
      buttons.forEach(function (button) {
        button.setAttribute("aria-pressed", String(button.getAttribute("data-filter") === "all"));
      });
      if (search) {
        search.value = "";
      }
      apply();
    }
    if (target.matches("details.check")) {
      target.open = true;
    }
    target.scrollIntoView();
  }

  window.addEventListener("hashchange", reveal);
  if (location.hash) {
    reveal();
  }

  if ("IntersectionObserver" in window && links.length) {
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          links.forEach(function (link) {
            link.classList.toggle("current", link.getAttribute("href") === "#" + entry.target.id);
          });
        }
      });
    }, { rootMargin: "-20% 0px -70% 0px" });
    guards.forEach(function (guard) {
      observer.observe(guard);
    });
  }
})();
