// Picks a mock's variant from ?v=…: keeps the elements whose data-v names it, and lets a long rest swap the title,
// icon and hours. One file so the u-rested and u-levelup pages render every picture from one source.
(() => {
  const v = new URLSearchParams(location.search).get("v") || document.body.dataset.v || "short";
  document.body.dataset.v = v;
  document.querySelectorAll("[data-v]").forEach((el) => {
    if (!el.dataset.v.split(" ").includes(v)) el.remove();
  });
  if (v === "long") {
    const title = document.getElementById("rested-title");
    if (title) title.textContent = "Long rest";
    const hours = document.getElementById("rest-hours");
    if (hours) hours.textContent = "8 hours";
    const icon = document.querySelector("#rest-icon use");
    if (icon) icon.setAttribute("href", "icons.svg#long-rest");
  }
})();
