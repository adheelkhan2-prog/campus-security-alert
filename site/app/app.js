// The SafeCampus DUT screens, rebuilt for the browser from the Android app's Compose screens
// (app/src/main/java/.../ui/screens). Same flows, same wording, same data rules.
(function () {
  "use strict";
  const D = window.SC_DATA, ML = window.SC_ML, S = window.SC_STORE;
  const assistant = new ML.SafetyAssistant();
  const $app = document.getElementById("app");
  const H = S.H;

  // ---------- Labels and colours (Enums.kt, Theme.kt, Components.kt) ----------
  const C = { info: "#3A7BD5", advisory: "#6C7A93", amber: "#F2A93B", red: "#E5383B", safe: "#2BA36B", navy: "#2A4A86", violet: "#7B61FF", grey: "#8A94A6" };
  const SEV = { INFO: ["Info", C.info], ADVISORY: ["Advisory", C.advisory], WARNING: ["Warning", C.amber], CRITICAL: ["Critical", C.red] };
  const SEV_ORDER = ["INFO", "ADVISORY", "WARNING", "CRITICAL"];
  const STATUS = { SUBMITTED: ["Submitted", C.advisory], ACKNOWLEDGED: ["Acknowledged", C.info], INVESTIGATING: ["Investigating", C.amber], RESOLVED: ["Resolved", C.safe], DISMISSED: ["Closed", C.grey] };
  const isOpen = (s) => s === "SUBMITTED" || s === "ACKNOWLEDGED" || s === "INVESTIGATING";
  const ICAT = { THEFT: ["Theft / robbery", "money_off"], ASSAULT: ["Assault / violence", "front_hand"], HARASSMENT: ["Harassment / GBV", "report"], SUSPICIOUS: ["Suspicious activity", "visibility"], VANDALISM: ["Vandalism / damage", "handyman"], MEDICAL: ["Medical emergency", "local_hospital"], FIRE: ["Fire / hazard", "local_fire_department"], ACCIDENT: ["Accident / injury", "car_crash"], SUBSTANCE: ["Drugs / alcohol", "local_bar"], OTHER: ["Other", "info"] };
  const ACAT = { LOCKDOWN: ["Lockdown", "lock"], FIRE: ["Fire / evacuation", "local_fire_department"], MEDICAL: ["Medical", "local_hospital"], CRIME: ["Crime", "warning"], PROTEST: ["Protest / unrest", "groups"], WEATHER: ["Severe weather", "flood"], POWER: ["Power / load-shedding", "bolt"], GENERAL: ["General", "campaign"] };
  const ACAT_GUIDE = { LOCKDOWN: "lockdown", FIRE: "fire", MEDICAL: "medical", CRIME: "theft", PROTEST: "protest", WEATHER: "weather", POWER: "loadshedding" };
  const PANIC = { ACTIVE: ["Active", C.red], ACKNOWLEDGED: ["Security responding", C.info], RESOLVED: ["Resolved", C.safe], CANCELLED: ["Cancelled", C.grey] };
  const GUIDE_ICON = { lock: "lock", fire: "local_fire_department", medical: "local_hospital", night: "nights_stay", theft: "money_off", gbv: "shield", protest: "groups", weather: "flood", power: "bolt", mental: "psychology", walk: "directions_walk" };
  const GUIDE_COLOUR = { lockdown: C.red, fire: C.red, medical: C.red, night: C.info, theft: C.info, gbv: C.info, protest: C.info, weather: C.info, loadshedding: C.amber, mental: C.violet };
  const ROLE = { STUDENT: "Student", STAFF: "Staff", SECURITY: "Security officer" };
  const ZA = ["#007749", "#FFB81C", "#000", "#fff", "#E03C31", "#001489"].map((c) => `<span style="background:${c}"></span>`).join("");
  const SECURITY = D.numbers.find((n) => n.number === "0313732181");
  const MIDLANDS = D.numbers.find((n) => n.number === "0338458979");
  const securityFor = (campus) => ((S.campusByName(campus) || {}).city === "Pietermaritzburg" ? MIDLANDS : SECURITY);

  // ---------- Helpers ----------
  const esc = (s) => String(s == null ? "" : s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const ms = (n, style = "") => `<span class="ms" aria-hidden="true"${style ? ` style="${style}"` : ""}>${n}</span>`;
  const pill = (t, c) => `<span class="pillc" style="--c:${c}">${esc(t)}</span>`;
  const sevPill = (s) => pill(SEV[s][0], SEV[s][1]);
  const statusPill = (s) => pill(STATUS[s][0], STATUS[s][1]);
  const ico = (icon, c, sm) => `<span class="badge-ico${sm ? " sm" : ""}" style="--c:${c}">${ms(icon)}</span>`;
  const fmtNum = ML.fmt;
  const tel = (n) => `tel:${n}`;
  const dShort = new Intl.DateTimeFormat("en-ZA", { day: "numeric", month: "short" });
  const dLong = new Intl.DateTimeFormat("en-ZA", { day: "numeric", month: "short", year: "numeric" });
  const tFmt = new Intl.DateTimeFormat("en-ZA", { hour: "2-digit", minute: "2-digit", hour12: false });
  const time = (t) => tFmt.format(t);
  const dateTime = (t) => `${dShort.format(t)}, ${time(t)}`;
  function rel(t) {
    const m = Math.floor(Math.max(0, Date.now() - t) / 60000);
    if (m < 1) return "just now";
    if (m < 60) return `${m} min ago`;
    if (m < 1440) return `${Math.floor(m / 60)} h ago`;
    if (m < 10080) return `${Math.floor(m / 1440)} d ago`;
    return dLong.format(t);
  }
  function greeting() { const h = new Date().getHours(); return h >= 5 && h <= 11 ? "Good morning" : h >= 12 && h <= 17 ? "Good afternoon" : "Good evening"; }
  const first = (name) => name.split(" ")[0];

  // ---------- Session, location, settings ----------
  const SESSION = "safecampus-web-session";
  const me = () => { const id = Number(sessionStorage.getItem(SESSION) || localStorage.getItem(SESSION)); return id ? S.user(id) || null : null; };
  function signIn(u) { sessionStorage.setItem(SESSION, u.id); localStorage.setItem(SESSION, u.id); go(u.role === "SECURITY" ? "console" : "home", true); updateSwitcher(); }
  function signOut() { sessionStorage.removeItem(SESSION); localStorage.removeItem(SESSION); stopSiren(); go("login", true); updateSwitcher(); }
  let here = null, locating = false, locError = null;
  function locate() {
    return new Promise((resolve) => {
      if (!navigator.geolocation) { locError = "Location isn't available in this browser"; resolve(null); return; }
      locating = true;
      navigator.geolocation.getCurrentPosition(
        (p) => { here = { lat: p.coords.latitude, lng: p.coords.longitude, accuracy: Math.round(p.coords.accuracy) }; locating = false; locError = null; resolve(here); },
        (e) => { locating = false; locError = e.code === 1 ? "Location permission denied" : "Couldn't get your location"; resolve(null); },
        { enableHighAccuracy: true, timeout: 8000, maximumAge: 60000 },
      );
    });
  }
  const settings = () => S.db.settings;
  function applyTheme() {
    const t = settings().theme;
    const dark = t === "dark" || (t === "system" && matchMedia("(prefers-color-scheme: dark)").matches);
    $app.classList.toggle("dark", dark);
  }

  // ---------- Routing ----------
  let route = "", params = [], screenCleanup = null;
  // Each in-app step records its depth in history.state, so Back never leaves the app: opened from a shared
  // link (depth 0), Back goes to the home screen instead of to whatever page the visitor came from.
  function go(path, replace) {
    const h = "#/" + path, d = (history.state && history.state.d) || 0;
    if (replace) history.replaceState({ d }, "", h); else history.pushState({ d: d + 1 }, "", h);
    render();
  }
  const homeRoute = () => (me() && me().role === "SECURITY" ? "console" : "home");
  function back() { if (history.state && history.state.d > 0) history.back(); else go(homeRoute(), true); }
  window.addEventListener("hashchange", () => render());

  const STUDENT_TABS = [["home", "home", "Home"], ["alerts", "notifications", "Alerts"], ["report", "edit_note", "Report"], ["chat", "support_agent", "Security"], ["more", "menu", "More"]];
  const OFFICER_TABS = [["console", "dashboard", "Console"], ["reports", "assignment", "Reports"], ["alerts", "notifications", "Alerts"], ["chat", "forum", "Chats"], ["more", "menu", "More"]];

  const SCREENS = {
    login: Login, register: Register, home: Home, alerts: Alerts, alert: AlertDetail, report: Report, "my-reports": MyReports, incident: IncidentDetail,
    chat: Chat, thread: Thread, sos: Panic, tips: Tips, guide: Guide, assistant: Assistant, contacts: Contacts, walk: SafeWalk, map: MapScreen,
    more: More, settings: Settings, about: About, console: Console, reports: Reports, "sos-list": SosList, broadcast: Broadcast, insights: Insights,
  };

  function render(keepScroll) {
    const user = me();
    let [name, ...rest] = location.hash.replace(/^#\/?/, "").split("/");
    if (!user && name !== "login" && name !== "register") name = "login";
    if (user && (!name || name === "login" || name === "register")) name = user.role === "SECURITY" ? "console" : "home";
    if (!SCREENS[name]) name = user ? (user.role === "SECURITY" ? "console" : "home") : "login";
    const same = name === route && rest.join("/") === params.join("/");
    const sc = $app.querySelector(".screen, .auth");
    const scroll = same && sc ? sc.scrollTop : 0;
    if (screenCleanup) { screenCleanup(); screenCleanup = null; }
    route = name; params = rest;
    applyTheme();
    const out = SCREENS[name](user, ...rest) || {};
    const tabs = user ? (user.role === "SECURITY" ? OFFICER_TABS : STUDENT_TABS) : null;
    const showNav = out.tab && tabs;
    $app.innerHTML = out.html + (showNav ? navBar(tabs, out.tab, user) : "") + `<div id="overlay"></div>`;
    const sc2 = $app.querySelector(".screen, .auth");
    if (sc2 && (same || keepScroll)) sc2.scrollTop = scroll;
    if (out.after) screenCleanup = out.after($app) || null;
    document.title = (out.title ? out.title + " · " : "") + "SafeCampus DUT";
  }

  function navBar(tabs, current, user) {
    const unreadAlerts = S.db.alerts.filter((a) => S.isActive(a) && !a.readBy.includes(user.id)).length;
    const unreadChat = user.role === "SECURITY"
      ? S.db.messages.filter((m) => !m.read && S.user(m.senderId) && S.user(m.senderId).role !== "SECURITY").length
      : S.db.messages.filter((m) => m.threadUserId === user.id && m.senderId !== user.id && !m.read).length;
    const openSos = user.role === "SECURITY" ? S.db.panics.filter((p) => p.status === "ACTIVE").length : 0;
    return `<nav class="nav">${tabs.map(([r, icon, label]) => {
      const n = r === "alerts" ? unreadAlerts : r === "chat" ? unreadChat : r === "console" ? openSos : 0;
      return `<button data-go="${r}" class="${r === current ? "on" : ""}" aria-current="${r === current ? "page" : "false"}"><span class="pill">${ms(icon)}${n ? `<span class="badge">${n > 9 ? "9+" : n}</span>` : ""}</span>${label}</button>`;
    }).join("")}</nav>`;
  }

  const topbar = (title, { backBtn = true, actions = "" } = {}) =>
    `<div class="topbar">${backBtn ? `<button class="icon-btn" data-back aria-label="Back">${ms("arrow_back")}</button>` : `<span style="width:8px"></span>`}<h2>${esc(title)}</h2>${actions}</div>`;
  const page = (title, body, opts) => `<div class="screen">${topbar(title, opts)}<div class="pad">${body}</div></div>`;
  const section = (title, action = "") => `<div class="section"><h3>${esc(title)}</h3>${action}</div>`;
  const empty = (icon, title, body) => `<div class="empty">${ms(icon)}<b>${esc(title)}</b>${esc(body)}</div>`;

  // ---------- Toasts and sheets ----------
  let toastTimer;
  function toast(text, kind) {
    const o = document.getElementById("overlay"); if (!o) return;
    o.querySelectorAll(".toast").forEach((t) => t.remove());
    o.insertAdjacentHTML("beforeend", `<div class="toast ${kind || ""}" role="status">${esc(text)}</div>`);
    clearTimeout(toastTimer); toastTimer = setTimeout(() => o.querySelectorAll(".toast").forEach((t) => t.remove()), 3800);
  }
  function sheet(html, handlers = {}) {
    const o = document.getElementById("overlay"); if (!o) return;
    o.insertAdjacentHTML("beforeend", `<div class="scrim" data-scrim><div class="sheet" role="dialog" aria-modal="true">${html}</div></div>`);
    const el = o.lastElementChild;
    el.addEventListener("click", (e) => {
      if (e.target === el) { el.remove(); return; }
      const b = e.target.closest("[data-sheet]"); if (!b) return;
      const fn = handlers[b.dataset.sheet]; el.remove(); if (fn) fn();
    });
    return el;
  }

  const sheetOpen = () => !!document.querySelector("[data-scrim]");

  // ---------- Global click handling ----------
  document.addEventListener("click", (e) => {
    const g = e.target.closest("[data-go]");
    if (g && $app.contains(g)) { e.preventDefault(); go(g.dataset.go); return; }
    const b = e.target.closest("[data-back]");
    if (b) { e.preventDefault(); back(); return; }
    const a = e.target.closest("[data-act]");
    if (a && ACTIONS[a.dataset.act]) { e.preventDefault(); ACTIONS[a.dataset.act](a, e); }
  });
  const ACTIONS = {};

  // =====================================================================================================
  // Auth (AuthScreens.kt)
  // =====================================================================================================
  function authHeader(title, subtitle) {
    return `<div class="hero" style="border-radius:0 0 32px 32px"><div class="logo">${ms("shield")}</div>
      <h1 style="margin-top:18px">${esc(title)}</h1><div style="color:rgba(255,255,255,.78);font-size:14.5px;line-height:1.5">${esc(subtitle)}</div><div class="za">${ZA}</div></div>`;
  }
  function passwordField(id, label, autocomplete) {
    return `<div class="field">${ms("lock")}<input id="${id}" type="password" placeholder="${label}" aria-label="${label}" autocomplete="${autocomplete}">
      <button type="button" class="icon-btn" data-act="reveal" data-for="${id}" aria-label="Show password" style="margin-right:-8px">${ms("visibility")}</button></div>`;
  }
  ACTIONS.reveal = (b) => { const i = document.getElementById(b.dataset.for); const show = i.type === "password"; i.type = show ? "text" : "password"; b.innerHTML = ms(show ? "visibility_off" : "visibility"); b.setAttribute("aria-label", show ? "Hide password" : "Show password"); };

  function Login() {
    return {
      title: "Sign in",
      html: `<div class="auth">${authHeader("SafeCampus DUT", "Real-time security alerts and help, wherever you are on campus.")}
        <form class="pad" id="login" style="padding:24px 22px" novalidate>
          <h3 style="margin:0 0 4px;font-size:24px;letter-spacing:-.02em">Sign in</h3>
          <div class="field">${ms("mail")}<input id="email" type="email" placeholder="Email" aria-label="Email" autocomplete="username"></div>
          ${passwordField("password", "Password", "current-password")}
          <div class="error" id="err" role="alert"></div>
          <button class="btn primary full" type="submit" id="signin">Sign in</button>
          <button class="btn outline full" type="button" data-go="register">Create an account</button>
          <div class="demo-box" style="margin-top:12px"><b style="font-size:15px">Try the demo accounts</b>
            <div class="row"><button type="button" class="btn" data-act="demo" data-who="student">${ms("school")}Student</button>
            <button type="button" class="btn" data-act="demo" data-who="officer">${ms("local_police")}Officer</button></div></div>
        </form></div>`,
      after(root) {
        root.querySelector("#login").addEventListener("submit", async (e) => {
          e.preventDefault();
          const btn = root.querySelector("#signin"), err = root.querySelector("#err");
          const email = root.querySelector("#email").value, pw = root.querySelector("#password").value;
          const ve = S.Validation.email(email);
          if (ve) { err.textContent = ve; return; }
          if (!pw) { err.textContent = "Enter your password"; return; }
          btn.disabled = true; btn.textContent = "Signing in…";
          const r = await S.login(email, pw);
          if (r.user) signIn(r.user); else { err.textContent = r.error; btn.disabled = false; btn.textContent = "Sign in"; }
        });
      },
    };
  }
  ACTIONS.demo = async (b) => {
    const who = b.dataset.who;
    const r = await S.login(who === "officer" ? "officer@safecampus.demo" : "student@safecampus.demo", who === "officer" ? "Officer@123" : "Student@123");
    if (r.user) signIn(r.user);
  };

  function Register() {
    const campusOpts = D.campuses.map((c) => `<option value="${esc(c.name)}">${esc(c.name)}</option>`).join("");
    return {
      title: "Create account",
      html: `<div class="auth">${authHeader("Create your account", "Join SafeCampus to get alerts and reach Security fast.")}
        <form class="pad" id="reg" style="padding:24px 22px" novalidate>
          <div class="label">I am a</div>
          <div class="chips wrap" id="roles">${Object.entries(ROLE).map(([k, v], i) => `<button type="button" class="chip${i === 0 ? " on" : ""}" data-role="${k}">${v}</button>`).join("")}</div>
          <div class="field">${ms("person")}<input id="fullName" placeholder="Full name" aria-label="Full name" autocomplete="name"></div><div class="error" data-e="fullName"></div>
          <div class="field">${ms("mail")}<input id="email" type="email" placeholder="Email" aria-label="Email" autocomplete="email"></div><div class="error" data-e="email"></div>
          <div class="field">${ms("badge")}<input id="number" inputmode="numeric" placeholder="Student number" aria-label="Student number"></div><div class="error" data-e="number"></div>
          <div class="field">${ms("call")}<input id="phone" type="tel" placeholder="Cell phone number" aria-label="Cell phone number" autocomplete="tel"></div><div class="error" data-e="phone"></div>
          <div class="field">${ms("apartment")}<select id="campus" aria-label="Home campus"><option value="">Home campus</option>${campusOpts}</select>${ms("arrow_drop_down")}</div><div class="error" data-e="campus"></div>
          <div class="field" id="codeRow" hidden>${ms("key")}<input id="code" placeholder="Officer access code" aria-label="Officer access code"></div><div class="error" data-e="code"></div>
          ${passwordField("password", "Password", "new-password")}
          <div class="track" style="height:6px;border-radius:3px;background:var(--line);overflow:hidden"><div id="strength" style="height:100%;width:0;background:${C.red};transition:.2s"></div></div>
          <div class="error" data-e="password"></div>
          ${passwordField("confirm", "Confirm password", "new-password")}<div class="error" data-e="confirm"></div>
          <button class="btn primary full" type="submit" id="create">Create account</button>
          <button class="btn outline full" type="button" data-go="login">I already have an account</button>
        </form></div>`,
      after(root) {
        let role = "STUDENT";
        root.querySelector("#roles").addEventListener("click", (e) => {
          const b = e.target.closest("[data-role]"); if (!b) return;
          role = b.dataset.role;
          root.querySelectorAll("[data-role]").forEach((x) => x.classList.toggle("on", x === b));
          const n = root.querySelector("#number"); const lbl = role === "STUDENT" ? "Student number" : "Staff number";
          n.placeholder = lbl; n.setAttribute("aria-label", lbl);
          root.querySelector("#codeRow").hidden = role !== "SECURITY";
        });
        root.querySelector("#password").addEventListener("input", (e) => {
          const s = S.Validation.strength(e.target.value);
          const bar = root.querySelector("#strength");
          bar.style.width = s * 25 + "%"; bar.style.background = [C.red, C.red, C.amber, C.info, C.safe][s];
        });
        root.querySelector("#reg").addEventListener("submit", async (e) => {
          e.preventDefault();
          const v = (id) => root.querySelector("#" + id).value;
          const btn = root.querySelector("#create"); btn.disabled = true;
          const r = await S.register({ role, fullName: v("fullName"), email: v("email"), number: v("number"), phone: v("phone"), campus: v("campus"), password: v("password"), confirm: v("confirm"), code: v("code") });
          btn.disabled = false;
          root.querySelectorAll("[data-e]").forEach((el) => { el.textContent = (r.errors && r.errors[el.dataset.e]) || ""; });
          if (r.user) signIn(r.user);
          else { const firstErr = root.querySelector("[data-e]:not(:empty)"); if (firstErr) firstErr.scrollIntoView({ block: "center", behavior: "smooth" }); }
        });
      },
    };
  }

  // =====================================================================================================
  // Student home (HomeScreen.kt)
  // =====================================================================================================
  function relevantAlerts(user) {
    return S.db.alerts.filter((a) => S.isActive(a) && S.isRelevant(a, here, user.campus, settings().radius))
      .sort((a, b) => SEV_ORDER.indexOf(b.severity) - SEV_ORDER.indexOf(a.severity) || b.createdAt - a.createdAt);
  }
  function locationLine(user) {
    if (!here) return locating ? "Finding your location…" : `${locError ? locError : "Location off"} · home campus: ${user.campus}`;
    const c = S.containing(here);
    if (c) return `You're on ${c.name}`;
    const [n, d] = S.nearest(here);
    return `${S.formatDistance(d)} from ${n.name}`;
  }
  function alertRow(a, user) {
    const d = S.distanceTo(a, here);
    const where = [a.campus || "All campuses", d == null ? null : d === 0 ? "you're in this area" : S.formatDistance(d) + " away", rel(a.createdAt)].filter(Boolean).join(" · ");
    const unread = user && !a.readBy.includes(user.id);
    return `<button class="card accent" style="--accent:${SEV[a.severity][1]}" data-go="alert/${esc(a.id)}"><div class="row top">${ico(ACAT[a.category][1], SEV[a.severity][1])}
      <div class="grow"><div class="row top" style="gap:6px"><div class="grow title${unread ? " unread" : ""} clamp2">${esc(a.title)}</div>${sevPill(a.severity)}</div>
      <div class="body clamp2">${esc(a.message)}</div><div class="meta">${esc(where)}</div></div></div></button>`;
  }
  function incidentRow(i, showReporter) {
    const reporter = S.user(i.reporterId);
    const sub = showReporter ? `${i.anonymous ? "Anonymous" : esc(reporter ? reporter.fullName : "Unknown")} · ${esc(i.campus)} · ${rel(i.createdAt)}` : `#${i.id} · ${esc(i.campus)} · ${rel(i.createdAt)}`;
    return `<button class="card accent" style="--accent:${STATUS[i.status][1]}" data-go="incident/${i.id}"><div class="row">${ico(i.fromPanic ? "sos" : ICAT[i.category][1], SEV[i.severity][1], true)}
      <div class="grow"><div class="title" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(i.title)}</div><div class="meta" style="margin-top:2px">${sub}</div></div>${statusPill(i.status)}</div></button>`;
  }
  function qa(label, icon, c, attrs) { return `<button class="qa" ${attrs}>${ico(icon, c)}<span>${label}</span></button>`; }

  function Home(user) {
    const relevant = relevantAlerts(user);
    const critical = relevant.find((a) => SEV_ORDER.indexOf(a.severity) >= 2);
    const sos = S.activePanic(user.id);
    const walk = S.walk(user.id);
    const reports = S.db.incidents.filter((i) => i.reporterId === user.id).sort((a, b) => b.createdAt - a.createdAt);
    const tip = D.dailyTips[Math.floor((Date.now() - new Date(new Date().getFullYear(), 0, 0)) / 86400000) % D.dailyTips.length];
    const sec = securityFor(user.campus);
    const banner = critical
      ? `<button class="banner" data-go="alert/${esc(critical.id)}"><span class="sq" style="background:${SEV[critical.severity][1]}">${ms(ACAT[critical.category][1])}</span><span class="grow"><b>${esc(critical.title)}</b><span class="t">${SEV[critical.severity][0]} · ${rel(critical.createdAt)}</span></span>${ms("chevron_right")}</button>`
      : `<div class="banner" style="cursor:default"><span class="sq" style="background:${C.safe}">${ms("check_circle")}</span><span class="grow"><b>All clear</b><span class="t">No warnings for your area right now</span></span></div>`;
    return {
      tab: "home", title: "Home",
      html: `<div class="screen"><div class="hero"><small>${greeting()}</small><h1>${esc(first(user.fullName))}</h1>
        <button class="loc" data-act="locate" style="background:none;border:0;padding:0;cursor:pointer;text-align:left">${ms(here ? "location_on" : "location_off")}<span>${esc(locationLine(user))}</span></button>
        ${banner}<div class="za">${ZA}</div></div>
        <div class="pad">
          ${sos ? `<button class="card" data-go="sos"><div class="row">${ico("sos", C.red)}<div class="grow"><div class="title" style="color:${C.red}">Your SOS is active</div><div class="body">${PANIC[sos.status][0]} · sent ${rel(sos.createdAt)}</div></div>${ms("chevron_right")}</div></button>` : ""}
          ${walk ? `<button class="card" data-go="walk"><div class="row">${ico("directions_walk", C.info)}<div class="grow"><div class="title">Safe Walk to ${esc(walk.destination)}</div><div class="body">Check in by ${time(walk.dueAt)}</div></div>${ms("chevron_right")}</div></button>` : ""}
          <div class="sos-wrap"><button class="sos" id="sos" aria-label="SOS panic button. Press and hold to call for help.">
            <span class="ring"></span><span class="ring b"></span><span class="halo"></span>
            <span class="core"><span><b>SOS</b><span>Hold for help</span></span></span>
            <svg viewBox="0 0 176 176"><circle cx="88" cy="88" r="82"/></svg></button>
            <div class="under">Alerts Security with your location and texts your emergency contacts</div></div>
          <div class="grid3">
            ${qa("Call Security", "call", C.red, `data-act="call" data-number="${sec.number}"`)}
            ${qa("Report", "edit_note", C.amber, `data-go="report"`)}
            ${qa("Safe Walk", "directions_walk", C.info, `data-go="walk"`)}
            ${qa("Campus map", "map", C.safe, `data-go="map"`)}
            ${qa("Ask AI", "smart_toy", C.violet, `data-go="assistant"`)}
            ${qa("Procedures", "menu_book", C.navy, `data-go="tips"`)}
          </div>
          ${section("Alerts for you", `<button class="link" data-go="alerts">See all</button>`)}
          ${relevant.length ? relevant.slice(0, 3).map((a) => alertRow(a, user)).join("") : `<div class="card body">No active alerts near you. Stay alert and look out for each other.</div>`}
          <div class="tip">${ico("lightbulb", C.amber, true)}<div><b>Safety tip of the day</b><p>${esc(tip)}</p></div></div>
          ${reports.length ? section("My reports", `<button class="link" data-go="my-reports">See all</button>`) + reports.slice(0, 2).map((r) => incidentRow(r)).join("") : ""}
        </div></div>`,
      after(root) { return bindSosButton(root.querySelector("#sos")); },
    };
  }
  ACTIONS.locate = async () => { await locate(); render(true); if (locError) toast(locError); };
  ACTIONS.call = (b) => { window.location.href = tel(b.dataset.number); toast(`Calling ${fmtNum(b.dataset.number)}…`); };

  function bindSosButton(btn) {
    if (!btn) return null;
    const circle = btn.querySelector("circle"), LEN = 520, HOLD = 1200;
    let start = 0, raf = 0;
    const reset = () => { cancelAnimationFrame(raf); start = 0; circle.style.transition = "stroke-dashoffset .2s"; circle.style.strokeDashoffset = LEN; };
    const tick = (t) => {
      const p = Math.min(1, (t - start) / HOLD);
      circle.style.strokeDashoffset = LEN * (1 - p);
      if (p >= 1) { if (navigator.vibrate) navigator.vibrate(60); start = 0; go("sos"); return; }
      raf = requestAnimationFrame(tick);
    };
    const down = (e) => { e.preventDefault(); if (navigator.vibrate) navigator.vibrate(20); circle.style.transition = "none"; start = performance.now(); raf = requestAnimationFrame(tick); };
    btn.addEventListener("pointerdown", down);
    ["pointerup", "pointerleave", "pointercancel"].forEach((ev) => btn.addEventListener(ev, () => { if (start) reset(); }));
    btn.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); go("sos"); } });
    btn.addEventListener("contextmenu", (e) => e.preventDefault());
    return () => cancelAnimationFrame(raf);
  }

  // =====================================================================================================
  // Panic (PanicScreen.kt): countdown → sending → active → safe
  // =====================================================================================================
  let panicFlow = null, siren = null;
  function startSiren() {
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const osc = ctx.createOscillator(), gain = ctx.createGain();
      osc.type = "square"; gain.gain.value = 0.06; osc.connect(gain).connect(ctx.destination); osc.start();
      let up = true;
      const iv = setInterval(() => { osc.frequency.setTargetAtTime(up ? 1250 : 700, ctx.currentTime, 0.12); up = !up; }, 450);
      siren = { ctx, osc, iv };
    } catch (e) { siren = null; }
  }
  function stopSiren() { if (siren) { clearInterval(siren.iv); try { siren.osc.stop(); siren.ctx.close(); } catch (e) { /* already stopped */ } siren = null; } }

  function Panic(user) {
    const active = S.activePanic(user.id);
    if (active) panicFlow = { stage: "active" };
    else if (!panicFlow || panicFlow.stage === "active" || panicFlow.stage === "done") panicFlow = { stage: "countdown", n: 3 };
    const sec = securityFor(user.campus);
    const contacts = S.db.contacts.filter((c) => c.userId === user.id);
    let html;
    if (panicFlow.stage === "countdown") {
      html = `<div class="panic"><div class="count" id="count">${panicFlow.n}</div><h2>Sending SOS…</h2>
        <p>Security will get your location and your emergency contacts will be texted.</p>
        <button class="btn white full" data-act="cancelCountdown" style="max-width:300px">Cancel, I'm OK</button></div>`;
    } else if (panicFlow.stage === "sending") {
      html = `<div class="panic"><div class="count" style="font-size:40px">${ms("my_location", "font-size:64px")}</div><h2>Getting your location…</h2><p>Hold on, this takes a few seconds.</p></div>`;
    } else if (panicFlow.stage === "safe") {
      html = `<div class="panic safe">${ms("verified_user", "font-size:96px")}<h2>Glad you're safe</h2><p>Your SOS has been cancelled and Security has been told.</p>
        <button class="btn white full" data-go="home" style="max-width:300px;color:#0f4f32">Back to home</button></div>`;
    } else {
      const p = active || S.activePanic(user.id);
      if (!p) { panicFlow = null; return Home(user); }
      const responding = p.status === "ACKNOWLEDGED";
      const officer = p.officerId ? S.user(p.officerId) : null;
      html = `<div class="panic active" style="justify-content:flex-start;overflow-y:auto">
        ${ms(responding ? "local_police" : "sos", "font-size:84px;margin-top:20px")}
        <h2>${responding ? "Security is on the way" : "Help is on the way"}</h2>
        <p>${responding ? `${esc(officer ? officer.fullName : "An officer")} is responding to your SOS. Stay where you are if it's safe.` : "Your SOS has been sent. Stay where you are if it's safe, and keep your phone with you."}</p>
        <div class="list">
          <div>${ms("check_circle")}<span>Campus Security alerted${p.lat != null ? ` with your location${p.accuracy ? ` (±${p.accuracy} m)` : ""}` : " (location unavailable)"}</span></div>
          <div>${ms(contacts.length ? "sms" : "error")}<span>${contacts.length ? `On the Android app, ${contacts.length} emergency contact${contacts.length > 1 ? "s get" : " gets"} an SMS with a map link: ${esc(contacts.map((c) => c.name).join(", "))}` : "No emergency contacts yet: add them so the panic button can text them"}</span></div>
          <div>${ms("schedule")}<span>Sent ${rel(p.createdAt)} · ${esc(p.campus)}</span></div>
        </div>
        <button class="btn white full" data-act="call" data-number="${sec.number}">${ms("call")}Call Security ${fmtNum(sec.number)}</button>
        <div class="row" style="width:100%"><button class="btn ghost-w" style="flex:1" data-act="siren">${ms(siren ? "volume_off" : "campaign")}${siren ? "Stop siren" : "Sound siren"}</button>
          <button class="btn ghost-w" style="flex:1" data-act="call" data-number="10111">${ms("local_police")}SAPS 10111</button></div>
        <button class="btn ghost-w full" data-act="imSafe">${ms("verified_user")}I'm safe now</button>
        <button class="link" data-go="home" style="color:rgba(255,255,255,.8)">Back to home (SOS stays active)</button></div>`;
    }
    return {
      title: "SOS", html,
      after() {
        if (panicFlow.stage !== "countdown") return null;
        const iv = setInterval(async () => {
          panicFlow.n -= 1;
          const el = document.getElementById("count");
          if (panicFlow.n > 0) { if (el) el.textContent = panicFlow.n; if (navigator.vibrate) navigator.vibrate(80); return; }
          clearInterval(iv);
          panicFlow.stage = "sending"; render();
          const fix = await locate();
          S.trigger(user, fix);
          if (navigator.vibrate) navigator.vibrate([200, 100, 200]);
          panicFlow.stage = "active"; render();
        }, 1000);
        return () => clearInterval(iv);
      },
    };
  }
  ACTIONS.cancelCountdown = () => { panicFlow = null; back(); };
  ACTIONS.siren = () => { if (siren) stopSiren(); else startSiren(); render(true); };
  ACTIONS.imSafe = () => {
    const user = me(), p = S.activePanic(user.id);
    sheet(`<h3>Mark yourself safe?</h3><p>This cancels your SOS and tells Security you're OK.</p>
      <button class="btn primary full" data-sheet="yes">Yes, I'm safe</button><button class="btn outline full" data-sheet="no">Keep SOS active</button>`,
      { yes: () => { if (p) S.cancelPanic(p.id, user); stopSiren(); panicFlow = { stage: "safe" }; render(); } });
  };

  // =====================================================================================================
  // Alerts (AlertsScreens.kt)
  // =====================================================================================================
  let alertFilter = "ACTIVE";
  function Alerts(user) {
    const officer = user.role === "SECURITY";
    const filters = [["ACTIVE", "Active"], ["NEAR", "Near me"], ["CRITICAL", "Critical"], ["ALL", "All, incl. past"]];
    let list = S.db.alerts.slice();
    if (alertFilter === "ACTIVE") list = list.filter((a) => S.isActive(a));
    if (alertFilter === "NEAR") list = list.filter((a) => S.isActive(a) && S.isRelevant(a, here, user.campus, settings().radius || 2));
    if (alertFilter === "CRITICAL") list = list.filter((a) => S.isActive(a) && a.severity === "CRITICAL");
    list.sort((a, b) => b.createdAt - a.createdAt);
    return {
      tab: "alerts", title: "Alerts",
      html: page("Campus alerts", `
        <div class="chips">${filters.map(([k, l]) => `<button class="chip${alertFilter === k ? " on" : ""}" data-act="alertFilter" data-f="${k}">${l}</button>`).join("")}</div>
        ${officer ? `<button class="btn red full" data-go="broadcast">${ms("campaign")}Broadcast an alert</button>` : ""}
        ${list.length ? list.map((a) => alertRow(a, user)).join("") : empty("notifications_off", "No alerts here", alertFilter === "NEAR" ? "Nothing near you right now. Turn on location for alerts around you." : "You're all caught up.")}`,
        { backBtn: false, actions: `<button class="icon-btn" data-act="refresh" aria-label="Refresh">${ms("refresh")}</button><button class="icon-btn" data-act="readAll" aria-label="Mark all as read">${ms("done_all")}</button>` }),
    };
  }
  ACTIONS.alertFilter = async (b) => { alertFilter = b.dataset.f; if (alertFilter === "NEAR" && !here) await locate(); render(true); };
  ACTIONS.refresh = async (b) => {
    b.disabled = true;
    try { const fresh = await S.syncFeed(); render(true); toast(fresh.length ? `${fresh.length} new alert${fresh.length > 1 ? "s" : ""} from the campus feed` : "You're up to date"); }
    catch (e) { b.disabled = false; toast("Couldn't reach the alert feed. Check your connection."); }
  };
  // Check the campus feed when the app opens and every 5 minutes after, like the phone app's background check.
  async function checkFeed() {
    try {
      const fresh = await S.syncFeed(), user = me();
      if (!fresh.length || !user) return;
      if (!sheetOpen()) render(true);
      const a = fresh.filter((x) => S.isActive(x) && S.isRelevant(x, here, user.campus, settings().radius)).sort((x, y) => SEV_ORDER.indexOf(y.severity) - SEV_ORDER.indexOf(x.severity))[0];
      if (a) toast(`${SEV[a.severity][0]} alert: ${a.title}`, a.severity === "CRITICAL" ? "alert" : "");
    } catch (e) { /* offline: try again later */ }
  }
  setInterval(checkFeed, 5 * 60000);
  ACTIONS.readAll = () => { S.markAllRead(me().id); render(true); toast("All alerts marked as read"); };

  function AlertDetail(user, id) {
    const a = S.db.alerts.find((x) => x.id === id);
    if (!a) return page("Alert", empty("search_off", "Alert not found", "It may have been removed."));
    S.markRead(a.id, user.id);
    const guideId = ACAT_GUIDE[a.category];
    const g = guideId && D.guides.find((x) => x.id === guideId);
    const active = S.isActive(a);
    const issuer = S.user(a.issuedBy);
    const sec = securityFor(user.campus);
    return {
      title: a.title,
      html: page("Alert", `
        <div class="card accent" style="--accent:${SEV[a.severity][1]}"><div class="row">${ico(ACAT[a.category][1], SEV[a.severity][1])}<div class="grow"><div class="meta" style="margin:0">${ACAT[a.category][0]}</div></div>${sevPill(a.severity)}</div>
          <h3 style="margin:12px 0 6px;font-size:20px;letter-spacing:-.02em">${esc(a.title)}</h3><div style="font-size:15px;line-height:1.55">${esc(a.message)}</div>
          <div class="kv" style="margin-top:14px"><span>Where</span><b>${esc(a.campus || "All campuses")}</b><span>Issued</span><b>${dateTime(a.createdAt)}${issuer ? " · " + esc(issuer.fullName) : a.fromFeed ? " · Protection Services feed" : ""}</b>
          <span>Status</span><b>${active ? (a.expiresAt ? "Active until " + dateTime(a.expiresAt) : "Active") : "Ended"}</b></div></div>
        ${a.lat != null ? `<div class="map" id="amap" style="height:200px;min-height:200px"></div>` : ""}
        ${g ? `<button class="card" data-go="guide/${g.id}"><div class="row">${ico(GUIDE_ICON[g.icon], GUIDE_COLOUR[g.id] || C.info, true)}<div class="grow"><div class="title">What to do: ${esc(g.title)}</div><div class="body">${esc(g.summary)}</div></div>${ms("chevron_right")}</div></button>` : ""}
        <div class="row"><button class="btn primary" style="flex:1" data-act="call" data-number="${sec.number}">${ms("call")}Call Security</button>
          ${user.role === "SECURITY" ? (active ? `<button class="btn outline" style="flex:1" data-act="endAlert" data-id="${esc(a.id)}">End alert</button>` : "") : `<button class="btn outline" style="flex:1" data-act="share" data-id="${esc(a.id)}">${ms("share")}Share</button>`}</div>`),
      after(root) {
        const el = root.querySelector("#amap");
        if (el) return leafletMap(el, [{ lat: a.lat, lng: a.lng, label: a.title, colour: SEV[a.severity][1], radius: a.radius || 300 }], { zoom: 15 });
        return null;
      },
    };
  }
  ACTIONS.endAlert = (b) => { S.endAlert(b.dataset.id); render(true); toast("Alert ended"); };
  ACTIONS.share = async (b) => {
    const a = S.db.alerts.find((x) => x.id === b.dataset.id);
    const text = `${a.title}: ${a.message} (SafeCampus DUT)`;
    try { if (navigator.share) await navigator.share({ text }); else { await navigator.clipboard.writeText(text); toast("Copied to clipboard"); } } catch (e) { /* cancelled */ }
  };

  // =====================================================================================================
  // Report (ReportScreens.kt)
  // =====================================================================================================
  let draft = null;
  function newDraft(user) { return { title: "", description: "", category: null, severity: "ADVISORY", campus: user.campus, place: "", gps: false, anonymous: false, photo: null, catTouched: false, sevTouched: false }; }
  function Report(user) {
    if (!draft) draft = newDraft(user);
    const d = draft;
    const catOpts = Object.entries(ICAT).map(([k, [l]]) => `<option value="${k}"${d.category === k ? " selected" : ""}>${l}</option>`).join("");
    const campusOpts = D.campuses.map((c) => `<option${d.campus === c.name ? " selected" : ""}>${esc(c.name)}</option>`).join("");
    return {
      tab: user.role === "SECURITY" ? null : "report", title: "Report",
      html: page("Report an incident", `
        <div class="dangerbox"><span class="grow">In danger right now? Don't type, use SOS.</span><button class="btn red sm" data-go="sos">SOS</button></div>
        <div class="field"><input id="title" maxlength="80" placeholder="What happened? (short title)" aria-label="Short title" value="${esc(d.title)}"></div>
        <div class="field" style="align-items:flex-start"><textarea id="desc" maxlength="1500" placeholder="Describe it: what, who, when" aria-label="Describe it">${esc(d.description)}</textarea></div>
        <div class="meta" id="count" style="margin:-6px 4px 0">${d.description.length}/1500</div>
        <div id="suggest"></div>
        <div class="label">Category</div>
        <div class="field"><select id="category" aria-label="Category"><option value="">Choose a category</option>${catOpts}</select>${ms("arrow_drop_down")}</div>
        <div class="label">How serious is it?</div>
        <div class="chips" id="sev">${SEV_ORDER.map((s) => `<button class="chip${d.severity === s ? " on" : ""}" data-s="${s}"><span class="dot" style="--c:${SEV[s][1]}"></span>${SEV[s][0]}</button>`).join("")}</div>
        <div class="label">Campus</div>
        <div class="field"><select id="campus" aria-label="Campus">${campusOpts}</select>${ms("arrow_drop_down")}</div>
        <div class="field">${ms("location_on")}<input id="place" placeholder="Exact place (building, room, landmark)" aria-label="Exact place" value="${esc(d.place)}"></div>
        <div class="card"><label class="switchrow">${ms("my_location")}<span class="grow"><span class="title">Attach my GPS location</span><div class="body" id="gpsState">${d.gps ? (here ? (here.accuracy ? `±${here.accuracy} m` : "Location attached") : locating ? "Looking for your location…" : locError || "Location unavailable") : "Helps Security find the exact spot"}</div></span>
          <span class="toggle"><input type="checkbox" id="gps"${d.gps ? " checked" : ""}><span></span></span></label></div>
        <div class="card"><div class="row">${ms("photo_camera")}<span class="grow"><span class="title">Photo (optional)</span><div class="body">From your camera or gallery</div></span>
          <label class="btn tonal sm" style="cursor:pointer">${d.photo ? "Change" : "Add photo"}<input type="file" id="photo" accept="image/*" capture="environment" hidden></label></div>
          ${d.photo ? `<img class="photo" src="${d.photo}" alt="Attached photo" style="margin-top:12px"><button class="link" data-act="removePhoto">Remove photo</button>` : ""}</div>
        <div class="card"><label class="switchrow">${ms("visibility_off")}<span class="grow"><span class="title">Report anonymously</span><div class="body">Security won't see your name or number</div></span>
          <span class="toggle"><input type="checkbox" id="anon"${d.anonymous ? " checked" : ""}><span></span></span></label></div>
        <div class="error" id="err" role="alert"></div>
        <button class="btn primary full" data-act="submitReport">${ms("send")}Send report to Security</button>`,
        { backBtn: user.role === "SECURITY", actions: `<button class="icon-btn" data-go="my-reports" aria-label="My reports">${ms("history")}</button>` }),
      after(root) {
        const $ = (s) => root.querySelector(s);
        let timer;
        const showSuggest = () => {
          const text = (d.title + ". " + d.description).trim();
          const box = $("#suggest");
          if (d.description.trim().length < 6 && d.title.trim().length < 6) { box.innerHTML = ""; return; }
          const p = S.suggest(text);
          if (!p) { box.innerHTML = ""; return; }
          if (!d.catTouched) d.category = p.category;
          const sev = S.suggestSeverity(text, d.category || p.category);
          if (!d.sevTouched) d.severity = sev;
          $("#category").value = d.category || "";
          root.querySelectorAll("#sev [data-s]").forEach((c) => c.classList.toggle("on", c.dataset.s === d.severity));
          box.innerHTML = `<div class="suggest"><b>${ms("auto_awesome")}AI suggestion</b><p>Looks like ${ICAT[p.category][0].toLowerCase()} (${Math.round(p.confidence * 100)}% sure), severity ${SEV[sev][0].toLowerCase()}. ${d.catTouched || d.sevTouched ? "You've changed some of these; your choice is what is sent." : "We've filled these in: change them if they're wrong."}</p></div>`;
        };
        const onText = () => { d.title = $("#title").value; d.description = $("#desc").value; $("#count").textContent = d.description.length + "/1500"; clearTimeout(timer); timer = setTimeout(showSuggest, 350); };
        $("#title").addEventListener("input", onText); $("#desc").addEventListener("input", onText);
        $("#category").addEventListener("change", (e) => { d.category = e.target.value || null; d.catTouched = true; showSuggest(); });
        $("#sev").addEventListener("click", (e) => { const c = e.target.closest("[data-s]"); if (!c) return; d.severity = c.dataset.s; d.sevTouched = true; root.querySelectorAll("#sev [data-s]").forEach((x) => x.classList.toggle("on", x === c)); });
        $("#campus").addEventListener("change", (e) => { d.campus = e.target.value; });
        $("#place").addEventListener("input", (e) => { d.place = e.target.value; });
        $("#anon").addEventListener("change", (e) => { d.anonymous = e.target.checked; });
        $("#gps").addEventListener("change", async (e) => {
          d.gps = e.target.checked;
          if (d.gps) {
            $("#gpsState").textContent = "Looking for your location…";
            const fix = await locate();
            if (fix) { const c = S.containing(fix); if (c) { d.campus = c.name; $("#campus").value = c.name; } $("#gpsState").textContent = (fix.accuracy ? `±${fix.accuracy} m` : "Location attached") + (c ? " · on " + c.name : ""); }
            else $("#gpsState").textContent = locError || "Location unavailable";
          } else $("#gpsState").textContent = "Helps Security find the exact spot";
        });
        $("#photo").addEventListener("change", (e) => { const f = e.target.files[0]; if (f) shrinkImage(f).then((url) => { d.photo = url; render(true); }); });
        if (d.title || d.description) showSuggest();
        return () => clearTimeout(timer);
      },
    };
  }
  function shrinkImage(file) {
    return new Promise((resolve) => {
      const img = new Image(), url = URL.createObjectURL(file);
      img.onload = () => {
        const max = 720, k = Math.min(1, max / Math.max(img.width, img.height));
        const cv = document.createElement("canvas"); cv.width = Math.round(img.width * k); cv.height = Math.round(img.height * k);
        cv.getContext("2d").drawImage(img, 0, 0, cv.width, cv.height); URL.revokeObjectURL(url);
        resolve(cv.toDataURL("image/jpeg", 0.72));
      };
      img.src = url;
    });
  }
  ACTIONS.removePhoto = () => { draft.photo = null; render(true); };
  ACTIONS.submitReport = () => {
    const user = me(), d = draft;
    const err = document.getElementById("err");
    const r = { title: d.title, description: d.description, category: d.category || "OTHER", severity: d.severity, campus: d.campus, place: d.place, anonymous: d.anonymous, photo: d.photo, here: d.gps ? here : null };
    const e = S.validate(r);
    if (e) { err.textContent = e; err.scrollIntoView({ block: "center", behavior: "smooth" }); return; }
    try {
      const id = S.submit(user, r);
      draft = null;
      go("incident/" + id, true);
      setTimeout(() => toast("Report sent. Security has been notified."), 50);
    } catch (ex) { err.textContent = ex.message; }
  };

  function MyReports(user) {
    const list = S.db.incidents.filter((i) => i.reporterId === user.id).sort((a, b) => b.createdAt - a.createdAt);
    return { title: "My reports", html: page("My reports", list.length ? list.map((i) => incidentRow(i)).join("") : empty("assignment", "No reports yet", "Reports you send to Security will show here with their status.")) };
  }

  function IncidentDetail(user, idStr) {
    const i = S.db.incidents.find((x) => x.id === Number(idStr));
    const officer = user.role === "SECURITY";
    if (!i || (!officer && i.reporterId !== user.id)) return page("Report", empty("search_off", "Report not found", "It may have been removed."));
    const reporter = S.user(i.reporterId);
    const updates = S.db.updates.filter((u) => u.incidentId === i.id).sort((a, b) => a.createdAt - b.createdAt);
    const assigned = i.assignedOfficerId ? S.user(i.assignedOfficerId) : null;
    return {
      title: i.title,
      html: page(`Report #${i.id}`, `
        <div class="card accent" style="--accent:${STATUS[i.status][1]}"><div class="row">${ico(i.fromPanic ? "sos" : ICAT[i.category][1], SEV[i.severity][1])}<div class="grow"><div class="meta" style="margin:0">${i.fromPanic ? "SOS" : ICAT[i.category][0]}</div></div>${statusPill(i.status)}</div>
          <h3 style="margin:12px 0 6px;font-size:20px;letter-spacing:-.02em">${esc(i.title)}</h3><div style="font-size:15px;line-height:1.55">${esc(i.description)}</div>
          <div class="kv" style="margin-top:14px"><span>Severity</span><b>${SEV[i.severity][0]}</b><span>Where</span><b>${esc(i.campus)}${i.place ? " · " + esc(i.place) : ""}</b>
          <span>Reported</span><b>${dateTime(i.createdAt)}</b>${officer ? `<span>Reporter</span><b>${i.anonymous ? "Anonymous" : esc(reporter ? reporter.fullName : "Unknown")}</b>` : i.anonymous ? `<span>Identity</span><b>Sent anonymously</b>` : ""}
          ${assigned ? `<span>Officer</span><b>${esc(assigned.fullName)}</b>` : ""}${i.aiCategory ? `<span>AI suggested</span><b>${ICAT[i.aiCategory][0]} (${Math.round(i.aiConfidence * 100)}%)</b>` : ""}</div></div>
        ${i.photo ? `<img class="photo" src="${i.photo}" alt="Photo attached to the report">` : ""}
        ${i.lat != null ? `<div class="map" id="imap" style="height:190px;min-height:190px"></div>` : ""}
        ${officer ? `<div class="label">Update status</div><div class="chips">${Object.keys(STATUS).map((s) => `<button class="chip${i.status === s ? " on" : ""}" data-act="setStatus" data-id="${i.id}" data-s="${s}"><span class="dot" style="--c:${STATUS[s][1]}"></span>${STATUS[s][0]}</button>`).join("")}</div>
          <div class="field"><input id="note" placeholder="Add a note for the reporter" aria-label="Note"></div><button class="btn primary full" data-act="addNote" data-id="${i.id}">Add note</button>
          ${!i.anonymous && reporter ? `<div class="row"><button class="btn outline" style="flex:1" data-act="call" data-number="${reporter.phone}">${ms("call")}Call reporter</button><button class="btn outline" style="flex:1" data-go="thread/${reporter.id}">${ms("chat")}Message</button></div>` : ""}`
        : !i.anonymous ? `<button class="btn outline full" data-go="chat">${ms("chat")}Message Security about this</button>` : ""}
        ${section("Timeline")}
        <div class="card"><div class="timeline">${updates.map((u, k) => { const a = S.user(u.authorId); return `<div class="ev"><div class="line"><span class="dot" style="--c:${STATUS[u.status][1]}"></span>${k < updates.length - 1 ? "<i></i>" : ""}</div>
          <div class="c"><b>${STATUS[u.status][0]}</b> · <span class="meta">${dateTime(u.createdAt)}</span>${u.note ? `<div class="body">${esc(u.note)}</div>` : ""}${a && a.role === "SECURITY" ? `<div class="meta">${esc(a.fullName)}</div>` : ""}</div></div>`; }).join("")}</div></div>`),
      after(root) { const el = root.querySelector("#imap"); return el ? leafletMap(el, [{ lat: i.lat, lng: i.lng, label: i.title, colour: SEV[i.severity][1] }], { zoom: 16 }) : null; },
    };
  }
  ACTIONS.setStatus = (b) => { S.changeStatus(Number(b.dataset.id), b.dataset.s, null, me().id); render(true); toast(`Status: ${STATUS[b.dataset.s][0]}`); };
  ACTIONS.addNote = (b) => { const n = document.getElementById("note").value; if (!n.trim()) return; S.addNote(Number(b.dataset.id), n, me().id); render(true); toast("Note added"); };

  // =====================================================================================================
  // Chat (ChatScreens.kt)
  // =====================================================================================================
  function chatBody(threadUserId, user) {
    const msgs = S.db.messages.filter((m) => m.threadUserId === threadUserId).sort((a, b) => a.createdAt - b.createdAt);
    return msgs.length ? msgs.map((m) => {
      const mine = m.senderId === user.id, from = S.user(m.senderId);
      return `<div class="msg${mine ? " me" : ""}">${esc(m.body)}<small>${!mine && from ? esc(from.role === "SECURITY" ? "Security · " + from.fullName : from.fullName) + " · " : ""}${dateTime(m.createdAt)}</small></div>`;
    }).join("") : empty("forum", "No messages yet", "Send a message and the control room will reply here.");
  }
  function chatScreen(user, threadUserId, title, actions, tab, quick, hint) {
    S.markThreadRead(threadUserId, user.id);
    return {
      tab, title,
      html: `<div class="screen">${topbar(title, { backBtn: !tab, actions })}${hint ? `<div class="body" style="padding:0 18px">${hint}</div>` : ""}<div class="chat" id="chat">${chatBody(threadUserId, user)}</div></div>
        <div class="quick">${quick.map((q) => `<button class="chip" data-act="quickMsg" data-t="${esc(q)}">${esc(q)}</button>`).join("")}</div>
        <form class="composer" id="composer"><input id="msg" placeholder="Message" aria-label="Message" autocomplete="off" maxlength="1000"><button class="btn primary" aria-label="Send">${ms("send")}</button></form>`,
      after(root) {
        const sc = root.querySelector(".screen"); sc.scrollTop = sc.scrollHeight;
        root.querySelector("#composer").addEventListener("submit", (e) => { e.preventDefault(); const i = root.querySelector("#msg"); if (!i.value.trim()) return; S.send(threadUserId, user.id, i.value); render(); setTimeout(() => { const s = $app.querySelector(".screen"); if (s) s.scrollTop = s.scrollHeight; const m = $app.querySelector("#msg"); if (m) m.focus(); }, 0); });
        return null;
      },
    };
  }
  ACTIONS.quickMsg = (b) => { const i = document.getElementById("msg"); i.value = b.dataset.t; i.focus(); };
  function Chat(user) {
    if (user.role !== "SECURITY") {
      const sec = securityFor(user.campus);
      return chatScreen(user, user.id, "Campus Security", `<button class="icon-btn" data-act="call" data-number="${sec.number}" aria-label="Call Security">${ms("call")}</button>`, "chat", S.quickMessages,
        "Messages go to the Protection Services control room. In this demo, sign in as the officer (in another tab, or from More) to reply.");
    }
    const threads = [...new Set(S.db.messages.map((m) => m.threadUserId))].map((uid) => {
      const msgs = S.db.messages.filter((m) => m.threadUserId === uid).sort((a, b) => b.createdAt - a.createdAt);
      return { u: S.user(uid), last: msgs[0], unread: msgs.filter((m) => m.senderId === uid && !m.read).length };
    }).filter((t) => t.u).sort((a, b) => b.last.createdAt - a.last.createdAt);
    return {
      tab: "chat", title: "Chats",
      html: page("Chats", threads.length ? threads.map((t) => `<button class="card" data-go="thread/${t.u.id}"><div class="row">${ico("person", C.navy, true)}<div class="grow"><div class="row" style="gap:6px"><div class="grow title">${esc(t.u.fullName)}</div><span class="meta" style="margin:0">${rel(t.last.createdAt)}</span></div>
        <div class="body" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(t.last.body)}</div><div class="meta">${esc(t.u.campus)}</div></div>${t.unread ? `<span class="badge" style="position:static">${t.unread}</span>` : ""}</div></button>`).join("") : empty("forum", "No conversations", "Messages from students and staff will show here."), { backBtn: false }),
    };
  }
  function Thread(user, uid) {
    const u = S.user(Number(uid));
    if (!u || user.role !== "SECURITY") return Chat(user);
    return chatScreen(user, u.id, u.fullName, `<button class="icon-btn" data-act="call" data-number="${u.phone}" aria-label="Call ${esc(u.fullName)}">${ms("call")}</button>`, null,
      ["We're on our way", "Please stay where you are", "Can you share your exact location?", `Call us on ${fmtNum(SECURITY.number)}`]);
  }

  // =====================================================================================================
  // Safety tips, guides and assistant (SafetyScreens.kt)
  // =====================================================================================================
  function guideCard(g) {
    return `<button class="card" data-go="guide/${g.id}"><div class="row">${ico(GUIDE_ICON[g.icon] || "health_and_safety", GUIDE_COLOUR[g.id] || C.info)}<div class="grow"><div class="title">${esc(g.title)}</div><div class="body">${esc(g.summary)}</div></div>${ms("chevron_right")}</div></button>`;
  }
  function Tips() {
    return {
      title: "Safety & procedures",
      html: page("Safety & procedures", `<div class="field">${ms("search")}<input id="q" placeholder="Search, e.g. fire, robbed, night" aria-label="Search guides"></div>
        <button class="card" data-go="assistant"><div class="row">${ico("smart_toy", C.violet)}<div class="grow"><div class="title">Not sure what to do?</div><div class="body">Ask the AI safety assistant in your own words.</div></div>${ms("chevron_right")}</div></button>
        <div id="guides" style="display:flex;flex-direction:column;gap:12px">${D.guides.map(guideCard).join("")}</div>`),
      after(root) {
        root.querySelector("#q").addEventListener("input", (e) => {
          const q = e.target.value.trim().toLowerCase();
          const best = q ? assistant.bestGuide(q) : null;
          const list = !q ? D.guides : D.guides.filter((g) => (g.title + " " + g.summary + " " + g.keywords.join(" ")).toLowerCase().includes(q) || g === best);
          root.querySelector("#guides").innerHTML = list.length ? list.map(guideCard).join("") : empty("search_off", "No guide found", "Try the assistant instead.");
        });
      },
    };
  }
  function Guide(user, id) {
    const g = D.guides.find((x) => x.id === id);
    if (!g) return page("Guide", empty("search_off", "Guide not found", ""));
    const sec = securityFor(user.campus);
    return {
      title: g.title,
      html: page(g.title, `<div class="card"><div class="row">${ico(GUIDE_ICON[g.icon] || "health_and_safety", GUIDE_COLOUR[g.id] || C.info)}<div class="grow body" style="font-size:15px">${esc(g.summary)}</div></div></div>
        ${section("What to do")}<div class="card"><ol style="margin:0;padding-left:20px;display:grid;gap:10px;font-size:15px;line-height:1.5">${g.steps.map((s) => `<li>${esc(s)}</li>`).join("")}</ol></div>
        ${g.doNot.length ? section("Don't") + `<div class="card" style="background:color-mix(in srgb, ${C.red} 8%, var(--card))"><ul style="margin:0;padding-left:20px;display:grid;gap:8px;font-size:15px;line-height:1.5">${g.doNot.map((s) => `<li>${esc(s)}</li>`).join("")}</ul></div>` : ""}
        <div class="row"><button class="btn primary" style="flex:1" data-act="call" data-number="${sec.number}">${ms("call")}Call Security</button><button class="btn outline" style="flex:1" data-go="assistant">${ms("smart_toy")}Ask assistant</button></div>`),
    };
  }

  let convo = [];
  const ACTION_MAP = { PANIC: ["Open panic button", "sos"], CALL_SECURITY: ["Call Security", null], REPORT: ["Report an incident", "report"], SAFE_WALK: ["Start Safe Walk", "walk"], CHAT: ["Message Security", "chat"], CONTACTS: ["Emergency contacts", "contacts"], MAP: ["Open map", "map"] };
  function Assistant(user) {
    if (!convo.length) convo.push({ bot: true, reply: assistant.reply("") });
    const sec = securityFor(user.campus);
    const bubble = (c) => {
      if (!c.bot) return `<div class="msg me">${esc(c.text)}</div>`;
      const r = c.reply;
      return `<div class="msg" style="${r.urgent ? `border-color:${C.red};background:color-mix(in srgb, ${C.red} 10%, var(--card))` : ""}">${esc(r.text)}
        ${r.guide ? `<div style="margin-top:8px"><button class="chip" data-go="guide/${r.guide.id}">${ms("menu_book")}${esc(r.guide.title)}</button></div>` : ""}
        ${r.actions && r.actions.length ? `<div class="chips wrap" style="margin-top:8px">${r.actions.map((a) => ACTION_MAP[a][1] ? `<button class="chip${a === "PANIC" ? " on" : ""}" data-go="${ACTION_MAP[a][1]}">${ACTION_MAP[a][0]}</button>` : `<button class="chip" data-act="call" data-number="${sec.number}">${ACTION_MAP[a][0]}</button>`).join("")}</div>` : ""}</div>`;
    };
    const suggestions = ["What do I do in a lockdown?", "Someone stole my laptop", "I'm walking home late", "There's smoke in the building", "Load-shedding tonight"];
    return {
      title: "Safety assistant",
      html: `<div class="screen">${topbar("Safety assistant", { actions: `<button class="icon-btn" data-act="clearConvo" aria-label="Start over">${ms("restart_alt")}</button>` })}
        <div class="chat" id="chat">${convo.map(bubble).join("")}</div>
        <div class="body" style="text-align:center;padding:6px 24px 14px;font-size:12px">Runs on your device. Answers come from the safety guides in this app; it can't contact Security for you.</div></div>
        <div class="quick">${suggestions.map((q) => `<button class="chip" data-act="ask" data-t="${esc(q)}">${esc(q)}</button>`).join("")}</div>
        <form class="composer" id="composer"><input id="msg" placeholder="Ask a safety question" aria-label="Ask a safety question" autocomplete="off"><button class="btn primary" aria-label="Send">${ms("send")}</button></form>`,
      after(root) {
        const sc = root.querySelector(".screen"); sc.scrollTop = sc.scrollHeight;
        root.querySelector("#composer").addEventListener("submit", (e) => { e.preventDefault(); ask(root.querySelector("#msg").value); });
      },
    };
  }
  function ask(text) { if (!text.trim()) return; convo.push({ bot: false, text }, { bot: true, reply: assistant.reply(text) }); render(); setTimeout(() => { const s = $app.querySelector(".screen"); if (s) s.scrollTop = s.scrollHeight; }, 0); }
  ACTIONS.ask = (b) => ask(b.dataset.t);
  ACTIONS.clearConvo = () => { convo = []; render(); };

  // =====================================================================================================
  // Emergency contacts (ContactsScreen.kt)
  // =====================================================================================================
  function Contacts(user) {
    const mine = S.db.contacts.filter((c) => c.userId === user.id);
    return {
      title: "Emergency contacts",
      html: page("Emergency contacts", `${section("Call for help")}
        ${D.numbers.map((n) => `<div class="card"><div class="row">${ico("call", n.primary ? C.red : C.info, true)}<div class="grow"><div class="title">${esc(n.name)}</div><div class="body">${fmtNum(n.number)} · ${esc(n.description)}</div></div>
          <a class="icon-btn" href="${tel(n.number)}" aria-label="Call ${esc(n.name)}" style="background:var(--tint)">${ms("call")}</a></div></div>`).join("")}
        ${section("My emergency contacts")}
        <div class="body" style="margin-top:-6px">When you press SOS, the Android app texts them your location.</div>
        ${mine.map((c) => `<div class="card"><div class="row">${ico("person", C.safe, true)}<div class="grow"><div class="title">${esc(c.name)}</div><div class="body">${fmtNum(c.phone)}${c.relationship ? " · " + esc(c.relationship) : ""}</div></div>
          <button class="icon-btn" data-act="delContact" data-id="${c.id}" aria-label="Remove ${esc(c.name)}">${ms("delete")}</button></div></div>`).join("") || `<div class="card body">No contacts yet. Add someone who should know if you're in danger.</div>`}
        ${mine.length < 5 ? `<div class="card" style="display:grid;gap:10px"><b>Add a contact</b>
          <div class="field">${ms("person")}<input id="cname" placeholder="Name" aria-label="Name"></div>
          <div class="field">${ms("call")}<input id="cphone" type="tel" placeholder="Cell phone number" aria-label="Phone"></div>
          <div class="field">${ms("diversity_3")}<input id="crel" placeholder="Relationship (e.g. Mother, Friend)" aria-label="Relationship"></div>
          <div class="error" id="cerr"></div><button class="btn primary full" data-act="addContact">${ms("person_add")}Add contact</button></div>` : ""}`),
    };
  }
  ACTIONS.addContact = () => {
    const v = (id) => document.getElementById(id).value;
    const e = S.addContact(me().id, v("cname"), v("cphone"), v("crel"));
    if (e) document.getElementById("cerr").textContent = e; else { render(true); toast("Contact added"); }
  };
  ACTIONS.delContact = (b) => { S.removeContact(Number(b.dataset.id)); render(true); toast("Contact removed"); };

  // =====================================================================================================
  // Safe Walk (SafeWalkScreen.kt + SafeWalkScheduler)
  // =====================================================================================================
  let walkMinutes = 10;
  function SafeWalk(user) {
    const w = S.walk(user.id);
    if (w) {
      return {
        title: "Safe Walk",
        html: page("Safe Walk", `<div class="card" style="text-align:center;padding:26px 16px">${ico("directions_walk", C.info)}
          <div class="meta" style="margin-top:12px">Walking to</div><div style="font-size:22px;font-weight:800;letter-spacing:-.02em">${esc(w.destination)}</div>
          <div id="left" style="font-size:44px;font-weight:800;margin:14px 0 4px;letter-spacing:-.02em">--:--</div><div class="body">Check in by ${time(w.dueAt)}. If you don't, we'll ask if you're OK, then alert your contacts and Security.</div></div>
          <button class="btn primary full" data-act="walkDone">${ms("check_circle")}I've arrived safely</button>
          <div class="row"><button class="btn outline" style="flex:1" data-act="walkExtend">${ms("more_time")}Add 5 min</button><button class="btn red" style="flex:1" data-go="sos">${ms("sos")}I need help</button></div>`),
        after(root) {
          const el = root.querySelector("#left");
          const tickW = () => { const left = w.dueAt - Date.now(); const s = Math.max(0, Math.floor(Math.abs(left) / 1000)); el.textContent = (left < 0 ? "+" : "") + `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`; el.style.color = left < 0 ? C.red : ""; };
          tickW(); const iv = setInterval(tickW, 1000); return () => clearInterval(iv);
        },
      };
    }
    return {
      title: "Safe Walk",
      html: page("Safe Walk", `<div class="card"><div class="row top">${ico("directions_walk", C.info)}<div class="grow body" style="font-size:14.5px">Tell us where you're going and how long it should take. If you don't check in on time, we'll ask if you're OK and then alert your emergency contacts and Campus Security.</div></div></div>
        <div class="field">${ms("place")}<input id="dest" placeholder="Where are you going? (e.g. Res B, taxi rank)" aria-label="Destination"></div>
        <div class="label">How long should it take?</div>
        <div class="chips wrap" id="mins">${[1, 5, 10, 15, 20, 30, 45, 60].map((m) => `<button class="chip${walkMinutes === m ? " on" : ""}" data-m="${m}">${m} min</button>`).join("")}</div>
        <div class="body" style="font-size:12.5px">Tip: choose 1 min to see what happens when you don't check in.</div>
        <button class="btn primary full" data-act="walkStart">${ms("play_arrow")}Start Safe Walk</button>`),
      after(root) { root.querySelector("#mins").addEventListener("click", (e) => { const c = e.target.closest("[data-m]"); if (!c) return; walkMinutes = Number(c.dataset.m); root.querySelectorAll("#mins [data-m]").forEach((x) => x.classList.toggle("on", x === c)); }); },
    };
  }
  ACTIONS.walkStart = () => { S.startWalk(me().id, document.getElementById("dest").value, walkMinutes); render(); toast("Safe Walk started. Stay safe!"); };
  ACTIONS.walkDone = () => { S.finishWalk(me().id); go("home"); setTimeout(() => toast("Glad you made it. Safe Walk ended."), 50); };
  ACTIONS.walkExtend = () => { S.extendWalk(me().id, 5); render(true); toast("Added 5 minutes"); };
  // Background check, like SafeWalkDueWorker / EscalateWorker: ask when due, escalate after a 2-minute grace.
  setInterval(() => {
    const user = me(); if (!user) return;
    const w = S.walk(user.id); if (!w) return;
    const now = Date.now();
    if (now >= w.dueAt && !w.prompted) {
      w.prompted = true; S.save();
      if (navigator.vibrate) navigator.vibrate([300, 150, 300]);
      sheet(`<h3>Are you OK?</h3><p>Your Safe Walk to ${esc(w.destination)} was due at ${time(w.dueAt)}. If we don't hear from you in 2 minutes, we'll alert your emergency contacts and Security.</p>
        <button class="btn primary full" data-sheet="ok">I'm OK, I've arrived</button><button class="btn outline full" data-sheet="more">Add 5 minutes</button><button class="btn red full" data-sheet="help">I need help</button>`,
        { ok: () => ACTIONS.walkDone(), more: () => ACTIONS.walkExtend(), help: () => { S.finishWalk(user.id); go("sos"); } });
    } else if (now >= w.dueAt + 2 * 60000) {
      S.finishWalk(user.id);
      if (!S.activePanic(user.id)) S.trigger(user, here);
      document.querySelectorAll("[data-scrim]").forEach((s) => s.remove());
      panicFlow = { stage: "active" }; go("sos");
    }
  }, 1000);

  // =====================================================================================================
  // Map (MapScreen.kt) with Leaflet and OpenStreetMap
  // =====================================================================================================
  function leafletMap(el, pins, { zoom = 14, fit = false } = {}) {
    if (!window.L) { el.innerHTML = `<div class="empty">${ms("map")}<b>Map unavailable</b>The map couldn't load.</div>`; return null; }
    const map = L.map(el, { zoomControl: true, attributionControl: true });
    L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", { maxZoom: 19, attribution: "© OpenStreetMap contributors" }).addTo(map);
    const pts = [];
    pins.forEach((p) => {
      const m = L.circleMarker([p.lat, p.lng], { radius: p.me ? 9 : 8, color: "#fff", weight: 2, fillColor: p.colour, fillOpacity: 1 }).addTo(map);
      if (p.label) m.bindPopup(`<b>${esc(p.label)}</b>${p.sub ? "<br>" + esc(p.sub) : ""}`);
      if (p.radius) L.circle([p.lat, p.lng], { radius: p.radius, color: p.colour, weight: 1, fillOpacity: 0.12 }).addTo(map);
      pts.push([p.lat, p.lng]);
    });
    if (fit && pts.length > 1) map.fitBounds(pts, { padding: [30, 30], maxZoom: 15 }); else if (pts.length) map.setView(pts[0], zoom);
    setTimeout(() => map.invalidateSize(), 50);
    return () => map.remove();
  }
  let mapOpts = { alerts: true, reports: true, campuses: true, focus: null };
  function MapScreen(user) {
    const officer = user.role === "SECURITY";
    return {
      title: "Campus map",
      html: `<div class="screen" style="display:flex;flex-direction:column">${topbar("Campus map", { actions: `<button class="icon-btn" data-act="locate" aria-label="My location">${ms("my_location")}</button>` })}
        <div class="chips" style="padding:0 16px 10px">${[["alerts", "Alerts"], ["reports", officer ? "Open reports" : "My reports"], ["campuses", "Campuses"]].map(([k, l]) => `<button class="chip${mapOpts[k] ? " on" : ""}" data-act="mapToggle" data-k="${k}">${l}</button>`).join("")}
          ${D.campuses.map((c) => `<button class="chip${mapOpts.focus === c.name ? " on" : ""}" data-act="mapFocus" data-c="${esc(c.name)}">${esc(c.name.replace(" Campus", ""))}</button>`).join("")}</div>
        <div class="mapwrap"><div class="map" id="map"></div>
        <div class="row" style="gap:14px;font-size:12px;color:var(--muted);flex-wrap:wrap"><span class="row" style="gap:6px"><span class="dot" style="--c:${C.navy}"></span>Campus</span><span class="row" style="gap:6px"><span class="dot" style="--c:${C.red}"></span>Alert</span><span class="row" style="gap:6px"><span class="dot" style="--c:${C.amber}"></span>Report</span><span class="row" style="gap:6px"><span class="dot" style="--c:${C.safe}"></span>You</span></div></div></div>`,
      after(root) {
        const pins = [];
        if (mapOpts.campuses) D.campuses.forEach((c) => pins.push({ lat: c.lat, lng: c.lng, label: c.name, sub: c.city, colour: C.navy }));
        if (mapOpts.alerts) S.db.alerts.filter((a) => S.isActive(a) && a.lat != null).forEach((a) => pins.push({ lat: a.lat, lng: a.lng, label: a.title, sub: SEV[a.severity][0], colour: SEV[a.severity][1], radius: a.radius }));
        if (mapOpts.reports) S.db.incidents.filter((i) => i.lat != null && (officer ? isOpen(i.status) : i.reporterId === user.id)).forEach((i) => pins.push({ lat: i.lat, lng: i.lng, label: i.title, sub: STATUS[i.status][0], colour: C.amber }));
        if (here) pins.push({ lat: here.lat, lng: here.lng, label: "You are here", colour: C.safe, me: true });
        const focus = mapOpts.focus && S.campusByName(mapOpts.focus);
        if (focus) { const i = pins.findIndex((p) => p.label === focus.name); const f = i >= 0 ? pins.splice(i, 1)[0] : { lat: focus.lat, lng: focus.lng, label: focus.name, colour: C.navy }; pins.unshift(f); }
        return leafletMap(root.querySelector("#map"), pins, focus ? { zoom: 16 } : { fit: true });
      },
    };
  }
  ACTIONS.mapToggle = (b) => { mapOpts[b.dataset.k] = !mapOpts[b.dataset.k]; render(); };
  ACTIONS.mapFocus = (b) => { mapOpts.focus = mapOpts.focus === b.dataset.c ? null : b.dataset.c; render(); };

  // =====================================================================================================
  // More, settings, about (ProfileScreens.kt)
  // =====================================================================================================
  function menuItem(title, sub, icon, c, attrs) { return `<button class="card" ${attrs}><div class="row">${ico(icon, c, true)}<div class="grow"><div class="title">${title}</div><div class="body">${sub}</div></div>${ms("chevron_right")}</div></button>`; }
  function More(user) {
    const officer = user.role === "SECURITY";
    return {
      tab: "more", title: "More",
      html: page("More", `<div class="card"><div class="row">${ico(officer ? "local_police" : "person", C.navy)}<div class="grow"><div class="title" style="font-size:17px">${esc(user.fullName)}</div><div class="body">${esc(user.email)}</div><div class="meta">${ROLE[user.role]} · ${esc(user.campus)}</div></div></div></div>
        ${officer ? menuItem("Insights", "Incidents by type, campus and time", "insights", C.info, `data-go="insights"`) + menuItem("SOS requests", "Active and past SOS calls", "sos", C.red, `data-go="sos-list"`) + menuItem("Broadcast an alert", "Warn everyone on a campus", "campaign", C.red, `data-go="broadcast"`) + menuItem("Report an incident", "Log something you've seen", "edit_note", C.amber, `data-go="report"`) : ""}
        ${!officer ? menuItem("Emergency contacts", "Who gets your SOS text, and helplines", "contacts", C.red, `data-go="contacts"`) + menuItem("Safe Walk", "Let someone know you got there", "directions_walk", C.info, `data-go="walk"`) + menuItem("My reports", "Follow the status of your reports", "assignment", C.amber, `data-go="my-reports"`) : ""}
        ${menuItem("Campus map", "Campuses, alerts and reports", "map", C.safe, `data-go="map"`)}
        ${menuItem("Safety tips & procedures", "Lockdown, fire, medical and more", "menu_book", C.navy, `data-go="tips"`)}
        ${menuItem("Safety assistant", "Ask what to do in your own words", "smart_toy", C.violet, `data-go="assistant"`)}
        ${menuItem("Profile & settings", "Your details, theme and alert distance", "settings", C.advisory, `data-go="settings"`)}
        ${menuItem("About SafeCampus", "Version, privacy and credits", "info", C.navy, `data-go="about"`)}
        <button class="btn outline full" data-act="switchRole">${ms("swap_horiz")}${officer ? "Switch to the student demo" : "Switch to the officer demo"}</button>
        <button class="btn outline full" data-act="signOut" style="color:${C.red}">${ms("logout")}Sign out</button>`, { backBtn: false }),
    };
  }
  ACTIONS.signOut = () => signOut();
  ACTIONS.switchRole = () => { const officer = me().role === "SECURITY"; ACTIONS.demo({ dataset: { who: officer ? "student" : "officer" } }); };

  function Settings(user) {
    const st = settings();
    const campusOpts = D.campuses.map((c) => `<option${user.campus === c.name ? " selected" : ""}>${esc(c.name)}</option>`).join("");
    return {
      title: "Profile & settings",
      html: page("Profile & settings", `${section("Profile")}
        <div class="field">${ms("person")}<input id="pname" value="${esc(user.fullName)}" aria-label="Full name"></div>
        <div class="field">${ms("call")}<input id="pphone" type="tel" value="${esc(user.phone)}" aria-label="Phone"></div>
        <div class="field">${ms("apartment")}<select id="pcampus" aria-label="Home campus">${campusOpts}</select>${ms("arrow_drop_down")}</div>
        <div class="error" id="perr"></div><button class="btn primary full" data-act="saveProfile">Save profile</button>
        ${section("Alerts near me")}<div class="body" style="margin-top:-6px">Show alerts within this distance of where you are (plus your home campus).</div>
        <div class="chips">${[1, 2, 5, 10, 0].map((k) => `<button class="chip${st.radius === k ? " on" : ""}" data-act="radius" data-k="${k}">${k === 0 ? "All campuses" : k + " km"}</button>`).join("")}</div>
        ${section("Theme")}<div class="chips">${[["system", "System"], ["light", "Light"], ["dark", "Dark"]].map(([k, l]) => `<button class="chip${st.theme === k ? " on" : ""}" data-act="theme" data-k="${k}">${l}</button>`).join("")}</div>
        ${section("Demo data")}<div class="body" style="margin-top:-6px">Everything you do here is saved in this browser only. Reset to start again with the sample data.</div>
        <button class="btn outline full" data-act="resetDemo">${ms("restart_alt")}Reset demo data</button>`),
    };
  }
  ACTIONS.saveProfile = () => { const v = (id) => document.getElementById(id).value; const e = S.updateProfile(me().id, v("pname"), v("pphone"), v("pcampus")); if (e) document.getElementById("perr").textContent = e; else { render(true); toast("Profile saved"); } };
  ACTIONS.radius = (b) => { settings().radius = Number(b.dataset.k); S.save(); render(true); };
  ACTIONS.theme = (b) => { settings().theme = b.dataset.k; S.save(); render(true); };
  ACTIONS.resetDemo = () => sheet(`<h3>Reset demo data?</h3><p>Your reports, messages, SOS calls and accounts made in this browser will be cleared.</p><button class="btn red full" data-sheet="yes">Reset</button><button class="btn outline full" data-sheet="no">Cancel</button>`,
    { yes: async () => { await S.reset(); draft = null; convo = []; panicFlow = null; signOut(); setTimeout(() => toast("Demo data reset"), 50); } });

  function About() {
    return {
      title: "About",
      html: page("About SafeCampus", `<div class="card" style="text-align:center;padding:24px"><div class="logo" style="margin:0 auto">${ms("shield")}</div><h3 style="margin:14px 0 2px;font-size:22px">SafeCampus DUT</h3><div class="body">Web version 1.0 of the Android app</div></div>
        <div class="card"><div class="title">About this web version</div><div class="body" style="font-size:14px">This is the SafeCampus DUT Android app rebuilt for the browser, so anyone can try it from a link. It has the same screens, demo accounts and on-device AI (the same classifier, severity scorer and safety assistant, ported from the app's Kotlin code). On a phone, the Android app also sends SMS to your contacts, runs Safe Walk in the background and gives push notifications.</div></div>
        <div class="card"><div class="title">Privacy</div><div class="body" style="font-size:14px">Everything you enter here stays in this browser's storage on your device. Nothing is sent to a server; the map loads tiles from OpenStreetMap.</div></div>
        <div class="card"><div class="title">Emergency numbers</div><div class="body" style="font-size:14px">DUT numbers are from the Protection Services page on dut.ac.za. National lines: SAPS 10111, ambulance and fire 10177, 112 from any cell phone, GBV Command Centre 0800 428 428.</div></div>
        <div class="card"><div class="title">Credits</div><div class="body" style="font-size:14px">Maps © OpenStreetMap contributors, via Leaflet. Font: Plus Jakarta Sans (SIL OFL). Icons: Material Symbols (Apache 2.0). A student project; not an official DUT app.</div></div>
        <a class="btn outline full" href="https://github.com/adheelkhan2-prog/campus-security-alert/releases/latest">${ms("android")}Get the Android app</a>`),
    };
  }

  // =====================================================================================================
  // Officer console (ConsoleScreens.kt)
  // =====================================================================================================
  function sosCard(p) {
    const u = S.user(p.userId), active = p.status === "ACTIVE", live = active || p.status === "ACKNOWLEDGED";
    return `<div class="soscard"><div class="row top">${ico("sos", C.red, true)}<div class="grow"><div class="title">${esc(u ? u.fullName : "Unknown")}</div><div class="body">${esc(p.campus)} · ${rel(p.createdAt)}</div></div>${pill(PANIC[p.status][0], PANIC[p.status][1])}</div>
      <div class="meta" style="color:var(--ink)">${p.lat != null ? `GPS ${p.lat.toFixed(5)}, ${p.lng.toFixed(5)}${p.accuracy ? ` (±${p.accuracy} m)` : ""}` : "Location unavailable"}</div>
      ${live ? `<div class="btns">${active ? `<button class="btn red" data-act="respond" data-id="${p.id}">Respond</button>` : `<button class="btn primary" data-act="resolveSos" data-id="${p.id}">Resolve</button>`}
        ${u ? `<button class="btn outline" data-act="call" data-number="${u.phone}">${ms("call")}Call</button>` : ""}
        ${p.lat != null ? `<a class="btn outline" href="${S.mapsLink(p)}" target="_blank" rel="noopener">${ms("map")}Map</a>` : ""}</div>` : ""}</div>`;
  }
  ACTIONS.respond = (b) => { S.acknowledgePanic(Number(b.dataset.id), me()); render(true); toast("Responding: the student can see you're on the way"); };
  ACTIONS.resolveSos = (b) => { S.resolvePanic(Number(b.dataset.id), me()); render(true); toast("SOS resolved"); };

  function stat(v, l, c, icon) { return `<div class="stat">${ico(icon, c, true)}<div class="v" style="--c:${c}">${v}</div><div class="l">${l}</div></div>`; }
  function Console(user) {
    const s = S.summarize();
    const activeSos = S.db.panics.filter((p) => p.status === "ACTIVE" || p.status === "ACKNOWLEDGED").sort((a, b) => b.createdAt - a.createdAt);
    const queue = S.db.incidents.filter((i) => isOpen(i.status)).sort((a, b) => SEV_ORDER.indexOf(b.severity) - SEV_ORDER.indexOf(a.severity) || b.createdAt - a.createdAt).slice(0, 4);
    const avg = s.avgResponseHours == null ? "—" : s.avgResponseHours < 1 ? `${Math.round(s.avgResponseHours * 60)} min` : `${s.avgResponseHours.toFixed(1)} h`;
    return {
      tab: "console", title: "Security console",
      html: `<div class="screen"><div class="hero"><small>Protection Services</small><h1>Security console</h1><div class="loc">${esc(user.fullName)} · ${esc(user.campus)}</div>
        <div class="hero-actions"><button class="btn red" style="flex:1" data-go="broadcast">${ms("campaign")}Broadcast</button><button class="btn ghost-w" style="flex:1" data-go="map">${ms("map")}Live map</button></div><div class="za">${ZA}</div></div>
        <div class="pad">
          ${activeSos.length ? section(`Active SOS (${activeSos.length})`, `<button class="link" data-go="sos-list">All</button>`) + activeSos.map(sosCard).join("")
            : `<div class="card" style="background:color-mix(in srgb, ${C.safe} 12%, var(--card))"><div class="row">${ms("check_circle", `color:${C.safe}`)}<b class="grow">No active SOS requests</b><button class="link" data-go="sos-list">History</button></div></div>`}
          <div class="grid3">${stat(s.open, "Open reports", C.amber, "inbox")}${stat(s.critical, "Critical open", C.red, "priority_high")}${stat(Math.round(s.resolvedRate * 100) + "%", "Closed", C.safe, "task_alt")}
            ${stat(avg, "Avg. response", C.info, "timer")}${stat(s.sosTotal, "SOS (all time)", C.red, "sos")}${stat(s.total, "Reports total", C.navy, "bar_chart")}</div>
          ${section("Priority queue", `<button class="link" data-go="reports">All reports</button>`)}
          ${queue.length ? queue.map((i) => incidentRow(i, true)).join("") : `<div class="card body">No open reports. Nice work.</div>`}
          <button class="card" data-go="insights"><div class="row">${ico("insights", C.info)}<div class="grow"><div class="title">Insights</div><div class="body">${s.hotspot ? `Hotspot: ${esc(s.hotspot)}` : "No data yet"}${s.peakHour != null ? ` · busiest around ${String(s.peakHour).padStart(2, "0")}:00` : ""}</div></div>${ms("chevron_right")}</div></button>
        </div></div>`,
    };
  }

  let reportFilter = "OPEN";
  function Reports(user) {
    let list = S.db.incidents.slice();
    if (reportFilter === "OPEN") list = list.filter((i) => isOpen(i.status)); else if (reportFilter !== "ALL") list = list.filter((i) => i.status === reportFilter);
    list.sort((a, b) => (isOpen(b.status) - isOpen(a.status)) || SEV_ORDER.indexOf(b.severity) - SEV_ORDER.indexOf(a.severity) || b.createdAt - a.createdAt);
    return {
      tab: "reports", title: "Reports",
      html: page("Incident reports", `<div class="chips"><button class="chip${reportFilter === "OPEN" ? " on" : ""}" data-act="repFilter" data-f="OPEN">Open</button><button class="chip${reportFilter === "ALL" ? " on" : ""}" data-act="repFilter" data-f="ALL">All</button>
        ${Object.keys(STATUS).map((s) => `<button class="chip${reportFilter === s ? " on" : ""}" data-act="repFilter" data-f="${s}"><span class="dot" style="--c:${STATUS[s][1]}"></span>${STATUS[s][0]}</button>`).join("")}</div>
        ${list.length ? list.map((i) => incidentRow(i, true)).join("") : empty("inbox", "Nothing here", "No reports match this filter.")}`, { backBtn: false }),
    };
  }
  ACTIONS.repFilter = (b) => { reportFilter = b.dataset.f; render(true); };

  function SosList() {
    const list = S.db.panics.slice().sort((a, b) => b.createdAt - a.createdAt);
    return { title: "SOS requests", html: page("SOS requests", list.length ? list.map(sosCard).join("") : empty("sos", "No SOS requests", "SOS calls from students and staff will show here.")) };
  }

  let bcast = null;
  function Broadcast() {
    if (!bcast) bcast = { title: "", message: "", category: "GENERAL", severity: "ADVISORY", campus: "", hours: 6, touched: false };
    const b = bcast;
    const templates = [
      ["Lockdown", "LOCKDOWN: stay where you are", "There is a security threat on campus. Lock doors, stay away from windows, silence your phone and wait for the all-clear in this app."],
      ["Evacuate", "Evacuate the building now", "Leave by the nearest exit, use the stairs and go to your assembly point. Do not go back inside until told it is safe."],
      ["Avoid area", "Avoid the area", "Please avoid the area while Security deals with an incident. Use another route."],
      ["Protest", "Protest at the main gate", "A protest is under way at the main gate. Avoid the area, don't film or engage, and use another entrance."],
      ["All clear", "All clear", "The situation has been resolved. Normal campus activities can resume. Thank you for your patience."],
    ];
    return {
      title: "Broadcast alert",
      html: page("Broadcast alert", `<div class="label">Templates</div>
        <div class="chips">${templates.map(([l, t, m], k) => `<button class="chip" data-act="template" data-k="${k}">${l}</button>`).join("")}</div>
        <div class="field"><input id="btitle" maxlength="80" placeholder="Headline" aria-label="Headline" value="${esc(b.title)}"></div>
        <div class="field" style="align-items:flex-start"><textarea id="bmsg" maxlength="500" placeholder="Message: what should people do?" aria-label="Message">${esc(b.message)}</textarea></div>
        <div id="bsuggest"></div>
        <div class="label">Category</div><div class="field"><select id="bcat" aria-label="Category">${Object.entries(ACAT).map(([k, [l]]) => `<option value="${k}"${b.category === k ? " selected" : ""}>${l}</option>`).join("")}</select>${ms("arrow_drop_down")}</div>
        <div class="label">Severity</div><div class="chips" id="bsev">${SEV_ORDER.map((s) => `<button class="chip${b.severity === s ? " on" : ""}" data-s="${s}"><span class="dot" style="--c:${SEV[s][1]}"></span>${SEV[s][0]}</button>`).join("")}</div>
        <div class="label">Who should get it</div><div class="field"><select id="bcampus" aria-label="Campus"><option value="">All campuses</option>${D.campuses.map((c) => `<option${b.campus === c.name ? " selected" : ""}>${esc(c.name)}</option>`).join("")}</select>${ms("arrow_drop_down")}</div>
        <div class="label">Valid for</div><div class="chips" id="bhours">${[1, 3, 6, 12, 24, 72, 0].map((h) => `<button class="chip${b.hours === h ? " on" : ""}" data-h="${h}">${h === 0 ? "Until ended" : h + " h"}</button>`).join("")}</div>
        <div class="error" id="berr"></div>
        <button class="btn red full" data-act="sendAlert">${ms("campaign")}Send alert</button>
        <div class="body" style="font-size:12.5px;text-align:center">Critical alerts sound an alarm on phones, even on silent where the phone allows it. Students in other tabs see it straight away.</div>`),
      after(root) {
        const $ = (s) => root.querySelector(s);
        const suggest = () => {
          const text = b.title + " " + b.message;
          if (text.trim().length < 6) { $("#bsuggest").innerHTML = ""; return; }
          const cat = ML.AlertCategorizer.categorize(text), sev = ML.AlertCategorizer.severity(text);
          if (!b.touched) { if (cat) b.category = cat; b.severity = sev; $("#bcat").value = b.category; root.querySelectorAll("#bsev [data-s]").forEach((c) => c.classList.toggle("on", c.dataset.s === b.severity)); }
          $("#bsuggest").innerHTML = `<div class="suggest"><b>${ms("auto_awesome")}AI suggestion</b><p>${cat ? ACAT[cat][0] : "General"}, ${SEV[sev][0].toLowerCase()}.${b.touched ? " You've set these yourself." : " Filled in for you."}</p></div>`;
        };
        $("#btitle").addEventListener("input", (e) => { b.title = e.target.value; suggest(); });
        $("#bmsg").addEventListener("input", (e) => { b.message = e.target.value; suggest(); });
        $("#bcat").addEventListener("change", (e) => { b.category = e.target.value; b.touched = true; });
        $("#bcampus").addEventListener("change", (e) => { b.campus = e.target.value; });
        $("#bsev").addEventListener("click", (e) => { const c = e.target.closest("[data-s]"); if (!c) return; b.severity = c.dataset.s; b.touched = true; root.querySelectorAll("#bsev [data-s]").forEach((x) => x.classList.toggle("on", x === c)); });
        $("#bhours").addEventListener("click", (e) => { const c = e.target.closest("[data-h]"); if (!c) return; b.hours = Number(c.dataset.h); root.querySelectorAll("#bhours [data-h]").forEach((x) => x.classList.toggle("on", x === c)); });
        if (b.title || b.message) suggest();
        ACTIONS.template = (el) => { const t = templates[Number(el.dataset.k)]; b.title = t[1]; b.message = t[2]; b.touched = false; $("#btitle").value = b.title; $("#bmsg").value = b.message; suggest(); };
      },
    };
  }
  ACTIONS.sendAlert = () => {
    const b = bcast, err = document.getElementById("berr");
    if (b.title.trim().length < 4) { err.textContent = "Write a short headline"; return; }
    if (b.message.trim().length < 10) { err.textContent = "Tell people what to do (at least 10 characters)"; return; }
    const a = S.broadcast(me(), b);
    bcast = null;
    go("alert/" + a.id, true);
    setTimeout(() => toast(`Alert sent to ${a.campus || "all campuses"}`), 50);
  };

  function Insights() {
    const s = S.summarize();
    const bars = (items, c, label) => `<div class="bars">${items.map(([k, v]) => { const max = Math.max(1, ...items.map((x) => x[1])); return `<div><div class="l"><span>${esc(label(k))}</span><b>${v}</b></div><div class="track"><div class="fill" style="--c:${c};width:${(v / max) * 100}%"></div></div></div>`; }).join("")}</div>`;
    const cols = (vals, labels, c, hi) => { const max = Math.max(1, ...vals); return `<div class="cols">${vals.map((v, i) => `<div title="${v}"><i style="height:${(v / max) * 100}%;--c:${i === hi ? C.red : c}"></i></div>`).join("")}</div><div class="colabels">${labels.map((l) => `<span>${l}</span>`).join("")}</div>`; };
    const days = [...Array(7)].map((_, k) => new Intl.DateTimeFormat("en-ZA", { weekday: "short" }).format(Date.now() - (6 - k) * 86400000).slice(0, 2));
    const hours = [...Array(24)].map((_, h) => (h % 6 === 0 ? String(h).padStart(2, "0") : ""));
    return {
      title: "Insights",
      html: page("Insights", `<div class="grid3">${stat(s.total, "Reports", C.navy, "bar_chart")}${stat(s.trendPercent == null ? "—" : (s.trendPercent > 0 ? "+" : "") + s.trendPercent + "%", "vs last week", s.trendPercent > 0 ? C.red : C.safe, "trending_up")}${stat(s.peakHour == null ? "—" : String(s.peakHour).padStart(2, "0") + ":00", "Busiest hour", C.amber, "schedule")}</div>
        <div class="card"><div class="title">Hotspot</div><div class="body">${s.hotspot ? `${esc(s.hotspot)} has the most reports. Consider extra patrols there.` : "No reports yet."}</div></div>
        <div class="card"><div class="title" style="margin-bottom:12px">Last 7 days</div>${cols(s.last7Days, days, C.info)}</div>
        <div class="card"><div class="title" style="margin-bottom:12px">By hour of day</div>${cols(s.byHour, hours, C.navy, s.peakHour)}</div>
        <div class="card"><div class="title" style="margin-bottom:12px">By category</div>${bars(s.byCategory, C.amber, (k) => ICAT[k][0])}</div>
        <div class="card"><div class="title" style="margin-bottom:12px">By campus</div>${bars(s.byCampus, C.info, (k) => k)}</div>`),
    };
  }

  // ---------- Live updates between tabs ----------
  let seen = null;
  function snapshot() { const db = S.db; return { alerts: new Set(db.alerts.map((a) => a.id)), panics: new Set(db.panics.map((p) => p.id)), msgs: new Set(db.messages.map((m) => m.id)), status: Object.fromEntries(db.panics.map((p) => [p.id, p.status])) }; }
  S.onChange((source) => {
    const user = me(), before = seen; seen = snapshot();
    if (source !== "remote" || !user || !before) return;
    const db = S.db;
    const typing = document.activeElement && /INPUT|TEXTAREA|SELECT/.test(document.activeElement.tagName) && route !== "chat" && route !== "thread";
    if (!typing && !sheetOpen()) render(true);
    if (user.role === "SECURITY") {
      const sos = db.panics.find((p) => !before.panics.has(p.id) && p.status === "ACTIVE");
      if (sos) { toast(`SOS from ${(S.user(sos.userId) || {}).fullName || "a student"} at ${sos.campus}`, "alert"); if (navigator.vibrate) navigator.vibrate([200, 100, 200]); return; }
      const msg = db.messages.find((m) => !before.msgs.has(m.id) && m.senderId !== user.id);
      if (msg) toast(`New message from ${(S.user(msg.senderId) || {}).fullName}`);
    } else {
      const a = db.alerts.find((x) => !before.alerts.has(x.id) && S.isActive(x) && S.isRelevant(x, here, user.campus, settings().radius));
      if (a) { toast(`${SEV[a.severity][0]} alert: ${a.title}`, a.severity === "CRITICAL" ? "alert" : ""); if (navigator.vibrate) navigator.vibrate(a.severity === "CRITICAL" ? [400, 200, 400] : 150); return; }
      const mine = db.panics.find((p) => p.userId === user.id && before.status[p.id] === "ACTIVE" && p.status === "ACKNOWLEDGED");
      if (mine) { toast("Security is responding to your SOS"); return; }
      const msg = db.messages.find((m) => !before.msgs.has(m.id) && m.threadUserId === user.id && m.senderId !== user.id);
      if (msg) toast("New message from Campus Security");
    }
  });

  // ---------- Side panel account switcher (desktop) ----------
  function updateSwitcher() {
    const u = me();
    document.querySelectorAll("[data-switch]").forEach((b) => b.classList.toggle("on", !!u && ((b.dataset.switch === "officer") === (u.role === "SECURITY"))));
  }
  document.querySelectorAll("[data-switch]").forEach((b) => b.addEventListener("click", () => ACTIONS.demo({ dataset: { who: b.dataset.switch } })));
  const resetBtn = document.getElementById("reset");
  if (resetBtn) resetBtn.addEventListener("click", () => { if (!me()) { S.reset().then(() => { render(); }); } else ACTIONS.resetDemo(); });
  matchMedia("(prefers-color-scheme: dark)").addEventListener("change", () => applyTheme());
  setInterval(() => { if (["home", "alerts", "console", "sos-list", "reports", "chat", "thread"].includes(route) && !(document.activeElement && /INPUT|TEXTAREA/.test(document.activeElement.tagName))) if (!sheetOpen()) render(true); }, 60000);

  S.init().then(() => {
    seen = snapshot(); render(); updateSwitcher(); checkFeed();
    // Like the app, use location straight away when the visitor has already allowed it; otherwise wait for a tap.
    if (navigator.permissions) navigator.permissions.query({ name: "geolocation" }).then((st) => { if (st.state === "granted") locate().then(() => render(true)); }).catch(() => {});
  });
})();
