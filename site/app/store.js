// Data layer for the browser version: the same tables and rules as the Android app's Room database and
// repositories (AuthRepository, AlertRepository, IncidentRepository, ChatRepository, PanicRepository,
// ContactRepository, SeedData). Data is kept in this browser's localStorage, shared between tabs, so a
// student in one tab and an officer in another see each other's SOS calls, reports and messages.
(function (global) {
  "use strict";
  const D = global.SC_DATA, ML = global.SC_ML;
  const KEY = "safecampus-web-v1";
  const H = 3_600_000, DAY = 24 * H;
  const OFFICER_CODE = "DUT-SECURE-2025";
  const FEED_URL = "https://raw.githubusercontent.com/adheelkhan2-prog/campus-security-alert/main/feed/alerts.json";
  const classifier = new ML.IncidentClassifier();

  const campusByName = (n) => D.campuses.find((c) => c.name === n);
  function distance(a, b) {
    const R = 6371000, rad = (x) => (x * Math.PI) / 180;
    const dLat = rad(b.lat - a.lat), dLng = rad(b.lng - a.lng);
    const h = Math.sin(dLat / 2) ** 2 + Math.cos(rad(a.lat)) * Math.cos(rad(b.lat)) * Math.sin(dLng / 2) ** 2;
    return 2 * R * Math.asin(Math.sqrt(h));
  }
  const containing = (p) => D.campuses.filter((c) => distance(p, c) <= c.radius).sort((x, y) => distance(p, x) - distance(p, y))[0] || null;
  const nearest = (p) => D.campuses.map((c) => [c, distance(p, c)]).sort((x, y) => x[1] - y[1])[0];
  const formatDistance = (m) => (m < 1000 ? `${Math.round(m)} m` : m < 10000 ? `${(m / 1000).toFixed(1)} km` : `${Math.round(m / 1000)} km`);
  const mapsLink = (p) => `https://maps.google.com/?q=${p.lat.toFixed(6)},${p.lng.toFixed(6)}`;

  // ---- Validation.kt ----
  const Validation = {
    email: (v) => (!v.trim() ? "Enter your email address" : !/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(v.trim()) ? "Enter a valid email address" : null),
    password: (v) => (v.length < 8 ? "Use at least 8 characters" : !/[A-Z]/.test(v) ? "Add an uppercase letter" : !/[a-z]/.test(v) ? "Add a lowercase letter" : !/\d/.test(v) ? "Add a number" : null),
    strength(v) {
      if (!v) return 0;
      let s = 0;
      if (v.length >= 8) s++;
      if (v.length >= 12) s++;
      if (/[A-Z]/.test(v) && /[a-z]/.test(v)) s++;
      if (/\d/.test(v)) s++;
      if (/[^A-Za-z0-9]/.test(v)) s++;
      return Math.min(s, 4);
    },
    normalisePhone: (v) => v.replace(/[^\d+]/g, ""),
    phone: (v) => (!v.trim() ? "Enter a phone number" : !/^(\+27|0)[1-9][0-9]{8}$/.test(v.replace(/[^\d+]/g, "")) ? "Enter a South African number, e.g. 0821234567" : null),
    name: (v) => (v.trim().length < 2 ? "Enter your full name" : null),
    number(v, staff) {
      v = v.trim();
      if (!v) return staff ? "Enter your staff number" : "Enter your student number";
      if (!/^\d+$/.test(v)) return "Use digits only";
      if (!staff && v.length !== 8) return "Student numbers have 8 digits";
      if (staff && (v.length < 5 || v.length > 10)) return "Staff numbers have 5 to 10 digits";
      return null;
    },
  };

  // ---- PasswordHasher.kt: PBKDF2-HMAC-SHA256, 16-byte salt, 120 000 iterations ----
  const b64 = (buf) => btoa(String.fromCharCode(...new Uint8Array(buf)));
  const unb64 = (s) => Uint8Array.from(atob(s), (c) => c.charCodeAt(0));
  async function hash(password, salt) {
    const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(password), "PBKDF2", false, ["deriveBits"]);
    const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", salt: unb64(salt), iterations: 120000, hash: "SHA-256" }, key, 256);
    return b64(bits);
  }
  const newSalt = () => b64(crypto.getRandomValues(new Uint8Array(16)));
  function sameHash(a, b) { // constant-time compare
    if (a.length !== b.length) return false;
    let r = 0;
    for (let i = 0; i < a.length; i++) r |= a.charCodeAt(i) ^ b.charCodeAt(i);
    return r === 0;
  }

  // ---- Storage ----
  let db = null;
  const listeners = new Set();
  function load() { try { return JSON.parse(localStorage.getItem(KEY)); } catch (e) { return null; } }
  function save() { localStorage.setItem(KEY, JSON.stringify(db)); listeners.forEach((f) => f("local")); }
  function nextId() { db.seq += 1; return db.seq; }
  global.addEventListener("storage", (e) => { if (e.key === KEY) { db = load() || db; listeners.forEach((f) => f("remote")); } });

  // ---- SeedData.kt ----
  async function seed() {
    const now = Date.now();
    db = { version: 1, seq: 100, users: [], alerts: [], incidents: [], updates: [], messages: [], panics: [], contacts: [], walks: {}, settings: { theme: "light", radius: 2 }, lockouts: {} };
    async function user(id, fullName, email, number, phone, role, campus, pw) {
      const salt = newSalt();
      db.users.push({ id, fullName, email, number, phone, role, campus, salt, passwordHash: await hash(pw, salt), createdAt: now - 30 * DAY });
    }
    await user(1, "Thandi Mkhize", "student@safecampus.demo", "22012345", "0821234567", "STUDENT", "Steve Biko Campus", "Student@123");
    await user(2, "Sipho Ndlovu", "sipho@safecampus.demo", "21098765", "0837654321", "STUDENT", "ML Sultan Campus", "Student@123");
    await user(3, "Officer N. Pillay", "officer@safecampus.demo", "40123", "0313732181", "SECURITY", "Steve Biko Campus", "Officer@123");
    const biko = campusByName("Steve Biko Campus"), sultan = campusByName("ML Sultan Campus"), city = campusByName("City Campus");
    const alert = (id, title, message, category, severity, c, radius, ago, expiresIn, read) => db.alerts.push({
      id, title, message, category, severity, campus: c ? c.name : null, lat: c ? c.lat : null, lng: c ? c.lng : null, radius: radius || 0,
      createdAt: now - ago, expiresAt: expiresIn == null ? null : now + expiresIn, issuedBy: 3, readBy: read ? [1, 2] : [],
    });
    alert("seed-welcome", "Welcome to SafeCampus", "You'll get campus security alerts here. Add your emergency contacts and turn on notifications so the panic button can reach people fast.", "GENERAL", "INFO", null, 0, 2 * H, null, false);
    alert("seed-drill", "Drill: evacuation practice on Thursday", "Fire evacuation drill at Steve Biko Campus, S-Block, Thursday 10:00. Follow the marshals to the assembly point.", "FIRE", "ADVISORY", biko, biko.radius, 20 * H, 3 * DAY, true);
    alert("seed-power", "Load-shedding tonight 18:00–20:30", "Walkways near the library will be dark. Walk in groups, use Safe Walk and keep a torch with you.", "POWER", "ADVISORY", null, 0, 5 * H, DAY, false);
    alert("seed-theft", "Phone snatching reported near the gate", "Two phone snatchings were reported at the ML Sultan Campus main gate this week. Keep phones out of sight when walking to the taxi rank.", "CRIME", "WARNING", sultan, 600, 2 * DAY, 5 * DAY, true);
    alert("seed-flood", "Heavy rain warning (resolved)", "Flooding on Mansfield Road has cleared. Normal access to City Campus has resumed.", "WEATHER", "WARNING", city, city.radius, 6 * DAY, -5 * DAY, true);

    const ex = [
      [1, "THEFT", "WARNING", "Laptop stolen in library", "My laptop was stolen from the second floor of the library while I went to the bathroom.", biko, "Library, 2nd floor", "INVESTIGATING", 3 * DAY, false],
      [1, "SUSPICIOUS", "ADVISORY", "Man checking car doors", "A man is walking around the car park trying car doors.", biko, "Parking area B", "RESOLVED", 9 * DAY, false],
      [2, "HARASSMENT", "WARNING", "Followed from res", "A man followed me from the residence and made comments.", sultan, "Path to residence", "ACKNOWLEDGED", 20 * H, true],
      [2, "VANDALISM", "INFO", "Broken street lights", "Street lights on the walkway are broken and it's dark at night.", sultan, "Walkway behind B-block", "SUBMITTED", 5 * H, false],
      [2, "MEDICAL", "CRITICAL", "Student collapsed", "A student collapsed in class and is not breathing properly.", city, "Room 3.12", "RESOLVED", 12 * DAY, false],
      [1, "SUBSTANCE", "ADVISORY", "Drinking in the lecture hall", "People drinking alcohol in the lecture hall after hours.", biko, "Lecture hall 2", "RESOLVED", 16 * DAY, false],
    ];
    ex.forEach(([reporter, cat, sev, title, desc, c, where, status, ago, anon]) => {
      const created = now - ago, id = nextId();
      db.incidents.push({ id, reporterId: reporter, anonymous: anon, category: cat, severity: sev, title, description: desc, campus: c.name, place: where,
        lat: c.lat, lng: c.lng, photo: null, status, aiCategory: cat, aiConfidence: 0.82, assignedOfficerId: status !== "SUBMITTED" ? 3 : null,
        fromPanic: false, createdAt: created, updatedAt: status !== "SUBMITTED" ? created + H : created });
      db.updates.push({ id: nextId(), incidentId: id, authorId: reporter, status: "SUBMITTED", note: "Report submitted", createdAt: created });
      if (status !== "SUBMITTED") {
        const note = status === "ACKNOWLEDGED" ? "We've received your report. An officer will patrol the route tonight." : status === "INVESTIGATING" ? "CCTV footage is being reviewed. We'll update you." : "Resolved. Thank you for reporting.";
        db.updates.push({ id: nextId(), incidentId: id, authorId: 3, status, note, createdAt: created + H });
      }
    });
    // An SOS from Sipho a few minutes ago, so the officer console has something to respond to.
    const sosAt = now - 4 * 60000, sosId = nextId();
    const p = { lat: -29.8577, lng: 31.0119 };
    db.incidents.push({ id: sosId, reporterId: 2, anonymous: false, category: "OTHER", severity: "CRITICAL", title: "SOS: panic button pressed",
      description: "Sipho Ndlovu pressed the panic button and needs immediate help. Phone: 0837654321.", campus: "ML Sultan Campus",
      place: `GPS ${p.lat.toFixed(5)}, ${p.lng.toFixed(5)}`, lat: p.lat, lng: p.lng, photo: null, status: "SUBMITTED", aiCategory: null, aiConfidence: null,
      assignedOfficerId: null, fromPanic: true, createdAt: sosAt, updatedAt: sosAt });
    db.updates.push({ id: nextId(), incidentId: sosId, authorId: 2, status: "SUBMITTED", note: "Report submitted", createdAt: sosAt });
    db.panics.push({ id: nextId(), userId: 2, lat: p.lat, lng: p.lng, accuracy: 9, campus: "ML Sultan Campus", status: "ACTIVE", contactsNotified: 1, incidentId: sosId, officerId: null, createdAt: sosAt, updatedAt: sosAt });

    db.messages.push({ id: nextId(), threadUserId: 1, senderId: 1, body: "Hi, is it safe to walk to the taxi rank after 8pm?", createdAt: now - 26 * H, read: true });
    db.messages.push({ id: nextId(), threadUserId: 1, senderId: 3, body: "Hi Thandi, rather walk in a group or ask us for an escort from the main gate. Message us here when you're ready.", createdAt: now - 25 * H, read: false });
    db.messages.push({ id: nextId(), threadUserId: 2, senderId: 2, body: "Please send an escort to Res B, there are people outside I don't know.", createdAt: now - 40 * 60000, read: false });
    db.contacts.push({ id: nextId(), userId: 1, name: "Mama", phone: "0829876543", relationship: "Mother" });
    save();
  }

  // ---- Repositories ----
  const S = {
    H, DAY, OFFICER_CODE, Validation, classifier, campusByName, distance, containing, nearest, formatDistance, mapsLink,
    get db() { return db; },
    onChange(f) { listeners.add(f); },
    async init() { db = load(); if (!db || db.version !== 1) await seed(); },
    async reset() { localStorage.removeItem(KEY); await seed(); },
    save,
    user: (id) => db.users.find((u) => u.id === id),
    officers: () => db.users.filter((u) => u.role === "SECURITY"),

    // AuthRepository
    async login(email, password) {
      email = email.trim().toLowerCase();
      const lock = db.lockouts[email] || { fails: 0, until: 0 };
      if (lock.until > Date.now()) return { error: `Too many attempts. Try again in ${Math.ceil((lock.until - Date.now()) / 1000)} s.` };
      const u = db.users.find((x) => x.email === email);
      const ok = u && sameHash(await hash(password, u.salt), u.passwordHash);
      if (ok) { delete db.lockouts[email]; save(); return { user: u }; }
      lock.fails += 1;
      if (lock.fails >= 5) { lock.until = Date.now() + 60000; lock.fails = 0; db.lockouts[email] = lock; save(); return { error: "Too many attempts. Try again in 60 s." }; }
      db.lockouts[email] = lock; save();
      return { error: `Email or password is incorrect (${5 - lock.fails} attempts left)` };
    },
    async register(f) {
      const staff = f.role !== "STUDENT";
      const errors = {
        fullName: Validation.name(f.fullName), email: Validation.email(f.email), number: Validation.number(f.number, staff),
        phone: Validation.phone(f.phone), campus: f.campus ? null : "Choose your campus", password: Validation.password(f.password),
        confirm: f.password !== f.confirm ? "Passwords don't match" : null,
        code: f.role === "SECURITY" && f.code.trim() !== OFFICER_CODE ? "Wrong access code. Ask Protection Services for the officer code." : null,
      };
      if (!errors.email && db.users.some((u) => u.email === f.email.trim().toLowerCase())) errors.email = "An account with this email already exists";
      if (Object.values(errors).some(Boolean)) return { errors };
      const salt = newSalt();
      const u = { id: nextId(), fullName: f.fullName.trim(), email: f.email.trim().toLowerCase(), number: f.number.trim(), phone: Validation.normalisePhone(f.phone),
        role: f.role, campus: f.campus, salt, passwordHash: await hash(f.password, salt), createdAt: Date.now() };
      db.users.push(u); save();
      return { user: u };
    },
    updateProfile(id, fullName, phone, campus) {
      const e = Validation.name(fullName) || Validation.phone(phone);
      if (e) return e;
      Object.assign(S.user(id), { fullName: fullName.trim(), phone: Validation.normalisePhone(phone), campus });
      save(); return null;
    },

    // AlertRepository + AlertRelevance
    isActive: (a, now = Date.now()) => a.expiresAt == null || a.expiresAt > now,
    distanceTo(a, here) { if (!here || a.lat == null) return null; return Math.max(0, distance(here, a) - a.radius); },
    isRelevant(a, here, home, radiusKm) {
      if (radiusKm <= 0) return true;
      if (a.campus == null && a.lat == null) return true;
      if (home && a.campus === home) return true;
      const d = S.distanceTo(a, here);
      if (d == null) return a.severity === "CRITICAL";
      return d <= radiusKm * 1000;
    },
    broadcast(officer, f) {
      const c = f.campus ? campusByName(f.campus) : null, now = Date.now();
      const a = { id: "a" + nextId(), title: f.title.trim(), message: f.message.trim(), category: f.category, severity: f.severity, campus: c ? c.name : null,
        lat: c ? c.lat : null, lng: c ? c.lng : null, radius: c ? c.radius : 0, createdAt: now, expiresAt: f.hours > 0 ? now + f.hours * H : null, issuedBy: officer.id, readBy: [officer.id] };
      db.alerts.push(a); save(); return a;
    },
    // The public campus alert feed (feed/alerts.json), the same one the Android app checks every 15 minutes.
    // Alerts published with the "Publish campus alert" workflow show up here too. Returns the new alerts.
    async syncFeed() {
      const res = await fetch(FEED_URL + "?t=" + Math.floor(Date.now() / 60000), { cache: "no-store" });
      if (!res.ok) throw new Error("Feed returned HTTP " + res.status);
      const feed = await res.json();
      const known = new Set(db.alerts.map((a) => a.id)), fresh = [];
      const pick = (v, list, d) => (list.includes(String(v || "").toUpperCase()) ? String(v).toUpperCase() : d);
      for (const f of feed.alerts || []) {
        if (!f.id || !f.title || known.has("feed-" + f.id)) continue;
        const c = campusByName(f.campus);
        fresh.push({ id: "feed-" + f.id, title: String(f.title).trim(), message: String(f.message || "").trim(),
          category: pick(f.category, ["LOCKDOWN", "FIRE", "MEDICAL", "CRIME", "PROTEST", "WEATHER", "POWER", "GENERAL"], "GENERAL"),
          severity: pick(f.severity, ["INFO", "ADVISORY", "WARNING", "CRITICAL"], "INFO"), campus: c ? c.name : null,
          lat: f.latitude != null ? f.latitude : c ? c.lat : null, lng: f.longitude != null ? f.longitude : c ? c.lng : null,
          radius: f.radiusMeters > 0 ? f.radiusMeters : c ? c.radius : 0, createdAt: f.issuedAt || Date.now(), expiresAt: f.expiresAt || null,
          issuedBy: null, readBy: [], fromFeed: true });
      }
      if (fresh.length) { db.alerts.push(...fresh); save(); }
      return fresh;
    },
    endAlert(id) { const a = db.alerts.find((x) => x.id === id); if (a) { a.expiresAt = Date.now(); save(); } },
    markRead(id, userId) { const a = db.alerts.find((x) => x.id === id); if (a && !a.readBy.includes(userId)) { a.readBy.push(userId); save(); } },
    markAllRead(userId) { db.alerts.forEach((a) => { if (!a.readBy.includes(userId)) a.readBy.push(userId); }); save(); },

    // IncidentRepository
    suggest: (text) => classifier.predict(text),
    suggestSeverity: (text, category) => ML.severity(text, category),
    validate: (r) => (r.title.trim().length < 4 ? "Give the report a short title" : r.description.trim().length < 10 ? "Describe what happened (at least 10 characters)" : !r.campus ? "Choose the campus" : null),
    submit(reporter, r) {
      const e = S.validate(r);
      if (e) throw new Error(e);
      const p = classifier.predict(r.title + ". " + r.description), now = Date.now(), id = nextId();
      db.incidents.push({ id, reporterId: reporter.id, anonymous: r.anonymous, category: r.category, severity: r.severity, title: r.title.trim(),
        description: r.description.trim(), campus: r.campus, place: r.place.trim() || null, lat: r.here ? r.here.lat : null, lng: r.here ? r.here.lng : null,
        photo: r.photo || null, status: "SUBMITTED", aiCategory: p ? p.category : null, aiConfidence: p ? p.confidence : null, assignedOfficerId: null,
        fromPanic: false, createdAt: now, updatedAt: now });
      db.updates.push({ id: nextId(), incidentId: id, authorId: reporter.id, status: "SUBMITTED", note: "Report submitted", createdAt: now });
      save(); return id;
    },
    changeStatus(incidentId, status, note, officerId) {
      const i = db.incidents.find((x) => x.id === incidentId);
      if (!i) return;
      i.status = status; i.updatedAt = Date.now(); if (officerId) i.assignedOfficerId = officerId;
      db.updates.push({ id: nextId(), incidentId, authorId: officerId, status, note: note || null, createdAt: Date.now() });
      save();
    },
    addNote(incidentId, note, authorId) {
      const i = db.incidents.find((x) => x.id === incidentId);
      if (!i || !note.trim()) return;
      db.updates.push({ id: nextId(), incidentId, authorId, status: i.status, note: note.trim(), createdAt: Date.now() });
      save();
    },

    // ChatRepository
    quickMessages: ["I feel unsafe and need help", "Please send an escort", "There's a suspicious person near me", "I need a security officer to call me"],
    send(threadUserId, senderId, body) {
      if (!body.trim()) return;
      db.messages.push({ id: nextId(), threadUserId, senderId, body: body.trim().slice(0, 1000), createdAt: Date.now(), read: false });
      save();
    },
    markThreadRead(threadUserId, readerId) {
      let changed = false;
      db.messages.forEach((m) => { if (m.threadUserId === threadUserId && m.senderId !== readerId && !m.read) { m.read = true; changed = true; } });
      if (changed) save();
    },

    // PanicRepository
    activePanic: (userId) => db.panics.find((p) => p.userId === userId && (p.status === "ACTIVE" || p.status === "ACKNOWLEDGED")) || null,
    trigger(user, fix) {
      const now = Date.now();
      const point = fix ? { lat: fix.lat, lng: fix.lng } : null;
      const campus = (point && containing(point) && containing(point).name) || user.campus;
      const where = point ? `GPS ${point.lat.toFixed(5)}, ${point.lng.toFixed(5)}` : "Location unavailable";
      const incidentId = nextId();
      db.incidents.push({ id: incidentId, reporterId: user.id, anonymous: false, category: "OTHER", severity: "CRITICAL", title: "SOS: panic button pressed",
        description: `${user.fullName} pressed the panic button and needs immediate help. Phone: ${user.phone}.`, campus, place: where,
        lat: point ? point.lat : null, lng: point ? point.lng : null, photo: null, status: "SUBMITTED", aiCategory: null, aiConfidence: null,
        assignedOfficerId: null, fromPanic: true, createdAt: now, updatedAt: now });
      db.updates.push({ id: nextId(), incidentId, authorId: user.id, status: "SUBMITTED", note: "Report submitted", createdAt: now });
      const contacts = db.contacts.filter((c) => c.userId === user.id);
      const sms = `SOS from ${user.fullName} (SafeCampus DUT): I need help at ${campus}.` + (point ? ` My location: ${mapsLink(point)}` : "") + " Campus Security has been alerted.";
      const p = { id: nextId(), userId: user.id, lat: point ? point.lat : null, lng: point ? point.lng : null, accuracy: fix ? fix.accuracy : null, campus,
        status: "ACTIVE", contactsNotified: contacts.length, incidentId, officerId: null, createdAt: now, updatedAt: now, sms };
      db.panics.push(p); save();
      return p;
    },
    cancelPanic(id, user) {
      const p = db.panics.find((x) => x.id === id); if (!p) return;
      p.status = "CANCELLED"; p.updatedAt = Date.now();
      if (p.incidentId) S.changeStatus(p.incidentId, "DISMISSED", "User marked themselves safe", user.id);
      save();
    },
    acknowledgePanic(id, officer) {
      const p = db.panics.find((x) => x.id === id); if (!p) return;
      p.status = "ACKNOWLEDGED"; p.officerId = officer.id; p.updatedAt = Date.now();
      if (p.incidentId) S.changeStatus(p.incidentId, "ACKNOWLEDGED", `${officer.fullName} is responding`, officer.id);
      save();
    },
    resolvePanic(id, officer) {
      const p = db.panics.find((x) => x.id === id); if (!p) return;
      p.status = "RESOLVED"; p.updatedAt = Date.now();
      if (p.incidentId) S.changeStatus(p.incidentId, "RESOLVED", "SOS resolved by Security", officer.id);
      save();
    },

    // ContactRepository
    addContact(userId, name, phone, relationship) {
      const e = Validation.name(name) || Validation.phone(phone);
      if (e) return e;
      if (db.contacts.filter((c) => c.userId === userId).length >= 5) return "You can add up to 5 emergency contacts";
      db.contacts.push({ id: nextId(), userId, name: name.trim(), phone: Validation.normalisePhone(phone), relationship: relationship.trim() });
      save(); return null;
    },
    removeContact(id) { db.contacts = db.contacts.filter((c) => c.id !== id); save(); },

    // Safe Walk (SafeWalkScheduler)
    walk: (userId) => db.walks[userId] || null,
    startWalk(userId, destination, minutes) { db.walks[userId] = { destination: destination.trim() || "my destination", dueAt: Date.now() + minutes * 60000, startedAt: Date.now(), prompted: false }; save(); },
    extendWalk(userId, minutes) { const w = db.walks[userId]; if (w) { w.dueAt = Math.max(w.dueAt, Date.now()) + minutes * 60000; w.prompted = false; save(); } },
    finishWalk(userId) { delete db.walks[userId]; save(); },

    // IncidentAnalytics.kt
    summarize(now = Date.now()) {
      const inc = db.incidents, panics = db.panics;
      const byHour = new Array(24).fill(0);
      inc.forEach((i) => { byHour[new Date(i.createdAt).getHours()]++; });
      const start = new Date(now); start.setHours(0, 0, 0, 0);
      const startToday = start.getTime(), last7 = new Array(7).fill(0);
      inc.forEach((i) => {
        const daysAgo = i.createdAt >= startToday ? 0 : Math.floor((startToday - i.createdAt - 1) / DAY) + 1;
        const idx = 6 - daysAgo;
        if (idx >= 0 && idx <= 6 && i.createdAt <= now) last7[idx]++;
      });
      const thisWeek = inc.filter((i) => now - i.createdAt >= 0 && now - i.createdAt < 7 * DAY).length;
      const lastWeek = inc.filter((i) => now - i.createdAt >= 7 * DAY && now - i.createdAt < 14 * DAY).length;
      const isOpen = (s) => ["SUBMITTED", "ACKNOWLEDGED", "INVESTIGATING"].includes(s);
      const responded = inc.filter((i) => i.status !== "SUBMITTED" && i.updatedAt > i.createdAt);
      const avg = responded.length ? responded.reduce((s, i) => s + (i.updatedAt - i.createdAt) / H, 0) / responded.length : null;
      const count = (key) => Object.entries(inc.reduce((m, i) => ((m[i[key]] = (m[i[key]] || 0) + 1), m), {})).sort((a, b) => b[1] - a[1]);
      const byCampus = count("campus");
      const peak = byHour.indexOf(Math.max(...byHour));
      return {
        total: inc.length, open: inc.filter((i) => isOpen(i.status)).length,
        critical: inc.filter((i) => i.severity === "CRITICAL" && isOpen(i.status)).length,
        resolvedRate: inc.length ? inc.filter((i) => !isOpen(i.status)).length / inc.length : 0,
        avgResponseHours: avg, byCategory: count("category"), byCampus, byHour, last7Days: last7,
        sosTotal: panics.length, sosActive: panics.filter((p) => p.status === "ACTIVE").length,
        peakHour: byHour[peak] > 0 ? peak : null, hotspot: byCampus.length ? byCampus[0][0] : null,
        trendPercent: lastWeek === 0 ? null : Math.trunc(((thisWeek - lastWeek) * 100) / lastWeek),
      };
    },
  };
  global.SC_STORE = S;
})(window);
