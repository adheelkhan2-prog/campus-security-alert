// The app's on-device intelligence, ported line for line from the Kotlin sources in app/src/main/java/.../ml:
// TextProcessing, IncidentClassifier (multinomial naive Bayes), SeverityScorer, SafetyAssistant (TF-IDF
// retrieval) and AlertCategorizer. Everything runs in the browser; nothing typed is sent anywhere.
(function (global) {
  "use strict";
  const D = global.SC_DATA;

  // ---- TextProcessing.kt ----
  const STOP = new Set(("a an the and or but is are was were be been am i me my we our you your he she it they them his her their this that these " +
    "those to of in on at by for with from as into about there here has have had do does did so just very can could would should will " +
    "near next some someone somebody what when where who how which please also then than too up out its im ive dont get got").split(" "));

  function stem(word) {
    let w = word;
    for (const suffix of ["ings", "ing", "edly", "ed", "ies", "es", "s", "ly"]) {
      if (w.length > suffix.length + 2 && w.endsWith(suffix)) {
        w = w.slice(0, -suffix.length);
        if (suffix === "ies") w += "y";
        break;
      }
    }
    return w;
  }

  function tokens(text) {
    return text.toLowerCase().replace(/'/g, "").split(/[^a-z0-9]+/).filter((t) => t.length > 1 && !STOP.has(t)).map(stem);
  }

  // ---- IncidentClassifier.kt ----
  function IncidentClassifier(examples = D.examples, lexicon = D.lexicon, lexiconWeight = 3) {
    const byClass = new Map();
    for (const [text, cat] of examples) {
      if (!byClass.has(cat)) byClass.set(cat, []);
      byClass.get(cat).push(tokens(text));
    }
    const classes = [...byClass.keys()];
    const logPrior = {}, wordCounts = {}, totalWords = {};
    const vocabulary = new Set();
    for (const c of classes) {
      const docs = byClass.get(c);
      logPrior[c] = Math.log(docs.length / examples.length);
      const counts = new Map();
      docs.flat().forEach((t) => counts.set(t, (counts.get(t) || 0) + 1));
      tokens(lexicon[c] || "").forEach((t) => counts.set(t, (counts.get(t) || 0) + lexiconWeight));
      wordCounts[c] = counts;
      totalWords[c] = [...counts.values()].reduce((a, b) => a + b, 0);
      counts.forEach((_, t) => vocabulary.add(t));
    }
    this.predict = function (text) {
      const toks = tokens(text).filter((t) => vocabulary.has(t));
      if (!toks.length) return null;
      const v = vocabulary.size;
      const scores = classes.map((c) => {
        const counts = wordCounts[c], total = totalWords[c];
        return [c, logPrior[c] + toks.reduce((s, t) => s + Math.log(((counts.get(t) || 0) + 1) / (total + v)), 0)];
      });
      const max = Math.max(...scores.map((s) => s[1]));
      const exps = scores.map(([c, s]) => [c, Math.exp(s - max)]);
      const sum = exps.reduce((a, e) => a + e[1], 0);
      const ranked = exps.map(([c, e]) => [c, e / sum]).sort((a, b) => b[1] - a[1]);
      return { category: ranked[0][0], confidence: ranked[0][1], ranked };
    };
  }

  // ---- SeverityScorer.kt ----
  const SEVERITIES = ["INFO", "ADVISORY", "WARNING", "CRITICAL"];
  const CRITICAL = ["gun", "knife", "stab", "shoot", "shot", "weapon", "bleed", "blood", "unconscious", "breath", "fire", "burn", "smoke", "rape",
    "kill", "dead", "die", "dying", "overdose", "seizure", "kidnap", "hostage", "explos", "bomb", "gas", "collaps"].map(stem);
  const WARNING = ["assault", "attack", "punch", "hit", "beat", "fight", "threat", "follow", "stalk", "rob", "mug", "injur", "hurt", "harass",
    "touch", "drunk", "drug", "spark", "chemical", "spike", "break", "snatch", "grab", "steal", "stole"].map(stem);
  const NOW = new Set(["now", "currently", "happening", "urgent", "help", "emergency", "still", "right"]);

  function severity(text, category) {
    const toks = tokens(text);
    const raw = new Set(text.toLowerCase().split(/[^a-z]+/));
    const hasCritical = toks.some((t) => CRITICAL.some((c) => t.startsWith(c)));
    const hasWarning = toks.some((t) => WARNING.some((w) => t.startsWith(w)));
    const ongoing = [...raw].some((w) => NOW.has(w));
    let level;
    if (hasCritical) level = 3;
    else if (hasWarning) level = 2;
    else if (["MEDICAL", "FIRE", "ASSAULT"].includes(category)) level = 2;
    else if (["VANDALISM", "OTHER"].includes(category)) level = 0;
    else level = 1;
    if (ongoing && level < 3) level += 1;
    return SEVERITIES[level];
  }

  // ---- SafetyAssistant.kt ----
  const fmt = (n) => (n.length === 10 ? `${n.slice(0, 3)} ${n.slice(3, 6)} ${n.slice(6)}` : n);
  const SECURITY = D.numbers.find((n) => n.number === "0313732181");
  const MIDLANDS = D.numbers.find((n) => n.number === "0338458979");

  function SafetyAssistant(guides = D.guides) {
    const docTokens = guides.map((g) => tokens(g.title + " " + g.summary + " " + g.keywords.map((k) => k + " " + k).join(" ") + " " + g.steps.join(" ")));
    const df = new Map();
    docTokens.forEach((doc) => new Set(doc).forEach((t) => df.set(t, (df.get(t) || 0) + 1)));
    const idf = new Map();
    df.forEach((n, t) => idf.set(t, Math.log((1 + guides.length) / (1 + n)) + 1));

    function vector(toks) {
      if (!toks.length) return new Map();
      const tf = new Map();
      toks.forEach((t) => tf.set(t, (tf.get(t) || 0) + 1));
      const v = new Map();
      tf.forEach((c, t) => { const w = c * (idf.get(t) || 0); if (w > 0) v.set(t, w); });
      const norm = Math.sqrt([...v.values()].reduce((s, x) => s + x * x, 0));
      if (norm === 0) return new Map();
      v.forEach((x, t) => v.set(t, x / norm));
      return v;
    }
    const docVectors = docTokens.map(vector);
    const cosine = (a, b) => { let s = 0; a.forEach((x, k) => { s += x * (b.get(k) || 0); }); return s; };

    const emergencyPhrases = ["help me", "being attacked", "attacking me", "following me", "has a gun", "has a knife", "i am in danger",
      "im in danger", "i'm in danger", "someone is chasing", "chasing me", "kidnap", "raped", "bleeding", "not breathing",
      "on fire", "shooting", "stabbed", "trapped", "emergency", "sos"];

    function bestGuide(text) {
      const q = vector(tokens(text));
      if (!q.size) return null;
      let best = 0, bestScore = -1;
      docVectors.forEach((d, i) => { const s = cosine(q, d); if (s > bestScore) { bestScore = s; best = i; } });
      return bestScore >= 0.08 ? guides[best] : null;
    }
    function actionsFor(g) {
      if (["lockdown", "medical", "fire"].includes(g.id)) return ["CALL_SECURITY", "PANIC"];
      if (g.id === "night") return ["SAFE_WALK", "CHAT"];
      if (["theft", "gbv"].includes(g.id)) return ["REPORT", "CHAT"];
      return ["CHAT"];
    }
    const greeting = () => ({ text: "Hi! I'm the SafeCampus assistant. Ask me what to do in an emergency, e.g. \"what do I do in a lockdown?\", \"someone stole my laptop\" or \"I'm walking home late\".", actions: [] });

    this.bestGuide = bestGuide;
    this.reply = function (input) {
      const text = input.trim(), lower = text.toLowerCase();
      if (!text) return greeting();
      if (emergencyPhrases.some((p) => lower.includes(p))) {
        return {
          text: `This sounds like an emergency. If you are in danger, use the panic button now: it alerts Campus Security with your location and texts your emergency contacts. You can also call Security on ${fmt(SECURITY.number)} or SAPS on 10111.`,
          guide: bestGuide(text), actions: ["PANIC", "CALL_SECURITY"], urgent: true,
        };
      }
      if (/\b(hi|hello|hey|howzit|sawubona|good (morning|afternoon|evening))\b/.test(lower) && text.length < 25) return greeting();
      if (/\b(thank|thanks|cool|ok|okay)\b/.test(lower) && text.length < 20) return { text: "You're welcome. Stay safe! Ask me anything else about safety on campus.", actions: [] };
      if (lower.includes("number") || lower.includes("call") || lower.includes("contact security") || lower.includes("phone security")) {
        return {
          text: `Campus Security (24h): ${fmt(SECURITY.number)}\nPietermaritzburg campuses: ${fmt(MIDLANDS.number)}\nSAPS: 10111\nAmbulance & fire: 10177\nFrom any cell phone: 112\nGBV Command Centre: 0800 428 428`,
          actions: ["CALL_SECURITY", "CHAT"],
        };
      }
      if (lower.includes("report")) return { text: "Tap Report to send Security a report. Describe what happened and I will suggest the category for you. You can add a photo, your location, and report anonymously.", actions: ["REPORT"] };
      if (lower.includes("escort") || (lower.includes("walk") && (lower.includes("alone") || lower.includes("night") || lower.includes("home")))) {
        return {
          text: "Start a Safe Walk: tell the app where you are going and how long it should take. If you don't check in on time, it asks if you're OK and then alerts your emergency contacts. You can also ask Security for an escort in the chat.",
          guide: guides.find((g) => g.id === "night"), actions: ["SAFE_WALK", "CHAT"],
        };
      }
      if (lower.includes("panic") || lower.includes("sos")) {
        return { text: "Hold the red SOS button on the Home screen for a moment. After a 3-second countdown (you can cancel) it alerts Security with your GPS location, texts your emergency contacts, and can sound a siren and flash your torch.", actions: ["PANIC", "CONTACTS"] };
      }
      const g = bestGuide(text);
      if (g) return { text: `Here's what to do — ${g.title.toLowerCase()}:\n` + g.steps.slice(0, 4).map((s) => "• " + s).join("\n"), guide: g, actions: actionsFor(g) };
      return { text: "I'm not sure about that one. I can help with lockdowns, fire, medical emergencies, theft, harassment, protests, floods, power outages and walking safely at night. For anything urgent, message or call Security.", actions: ["CHAT", "CALL_SECURITY"] };
    };
  }

  // ---- AlertCategorizer.kt ----
  const ALERT_WORDS = {
    LOCKDOWN: ["lockdown", "shooter", "gun", "armed", "hostage", "shelter", "lock"],
    FIRE: ["fire", "smoke", "evacuat", "gas", "leak", "chemical", "burn", "alarm"],
    MEDICAL: ["medical", "ambulance", "injur", "outbreak", "virus", "covid", "health"],
    CRIME: ["robbery", "rob", "theft", "steal", "mug", "snatch", "suspect", "attack", "crime", "hijack"],
    PROTEST: ["protest", "march", "strike", "shutdown", "unrest", "teargas", "crowd"],
    WEATHER: ["flood", "rain", "storm", "wind", "weather", "lightning", "hail"],
    POWER: ["power", "loadshedding", "load-shedding", "outage", "electric", "water"],
  };
  const A_CRIT = ["lockdown", "shooter", "gun", "armed", "evacuate", "evacuation", "fire", "hostage", "immediately", "now"];
  const A_WARN = ["avoid", "warning", "suspect", "robbery", "protest", "flood", "caution", "attack"];
  const AlertCategorizer = {
    categorize(text) {
      const t = text.toLowerCase();
      let best = null, bestN = 0;
      for (const [cat, ws] of Object.entries(ALERT_WORDS)) { const n = ws.filter((w) => t.includes(w)).length; if (n > bestN) { bestN = n; best = cat; } }
      return best;
    },
    severity(text) {
      const t = text.toLowerCase();
      if (A_CRIT.some((w) => t.includes(w))) return "CRITICAL";
      if (A_WARN.some((w) => t.includes(w))) return "WARNING";
      if (t.includes("drill") || t.includes("reminder") || t.includes("resolved") || t.includes("all clear")) return "INFO";
      return "ADVISORY";
    },
  };

  global.SC_ML = { tokens, stem, IncidentClassifier, severity, SafetyAssistant, AlertCategorizer, SEVERITIES, fmt };
})(typeof window !== "undefined" ? window : globalThis);
