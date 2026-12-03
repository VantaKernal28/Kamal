/**
 * Kamal Unified Web Backend & Studio (Google Apps Script)
 *
 * Powers on a single free, always-on HTTPS Web App URL:
 *  - GET  ?action=home    -> Live homepage layout JSON fetched by the Android app on every restart
 *  - GET  ?action=login   -> Hosted Kamal Web Sign-In / Sign-Up portal page
 *  - GET  (default)       -> Kamal Web Studio dashboard to edit homepage live from your laptop
 *  - POST action=signup   -> Creates web account, hashes password, sends Welcome email
 *  - POST action=login    -> Verifies credentials, issues session token, sends Welcome Back email
 *  - POST action=session_check -> Validates saved web session token
 *  - POST action=reset_request -> Emails 6-digit reset code to user's inbox
 *  - POST action=reset_confirm -> Verifies reset code & updates password hash
 *  - POST action=home_save -> Publishes updated live homepage JSON config
 *  - POST (legacy mailer) -> Sends branded HTML email when `to` & `html` are supplied
 *
 * Deploy as Web app: Execute as = Me, Who has access = Anyone.
 */

var SUPPORT_EMAIL = "kamalmusic.support@gmail.com";
var LOGO_URL = "https://raw.githubusercontent.com/VantaKernal28/Kamal/devtest/Logo.png";
var KEY_HOME_CONFIG = "KAMAL_HOME_CONFIG_V1";
var KEY_USER_INDEX = "KAMAL_USER_INDEX_V1";
var KEY_STUDIO_PASS = "KAMAL_STUDIO_PASS_V1";

function doGet(e) {
  var params = (e && e.parameter) || {};
  var action = String(params.action || "studio").toLowerCase();

  if (action === "home") {
    var cfg = getHomeConfig_();
    cfg.ok = true;
    return jsonResponse_(cfg);
  }

  if (action === "login") {
    var redirectUri = String(params.redirect || "");
    var tpl = HtmlService.createTemplate(buildWebLoginHtml_());
    tpl.redirectUri = redirectUri;
    return tpl.evaluate()
      .setTitle("Kamal · Sign In")
      .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL)
      .addMetaTag("viewport", "width=device-width, initial-scale=1");
  }

  return HtmlService.createHtmlOutput(buildStudioHtml_())
    .setTitle("Kamal · Live Web Studio")
    .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL)
    .addMetaTag("viewport", "width=device-width, initial-scale=1");
}

function doPost(e) {
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : "{}";
    var payload = JSON.parse(raw);
    var props = PropertiesService.getScriptProperties();
    var expectedToken = props.getProperty("MAIL_TOKEN") || "";
    var providedToken = (e && e.parameter && e.parameter.token) || payload.token || "";
    if (expectedToken && providedToken !== expectedToken) {
      return jsonResponse_({ ok: false, error: "unauthorized" });
    }

    var action = String(payload.action || "").toLowerCase();
    if (action === "signup") return jsonResponse_(apiSignUp_(payload));
    if (action === "login") return jsonResponse_(apiLogIn_(payload));
    if (action === "session_check") return jsonResponse_(apiSessionCheck_(payload));
    if (action === "reset_request") return jsonResponse_(apiResetRequest_(payload));
    if (action === "reset_confirm") return jsonResponse_(apiResetConfirm_(payload));
    if (action === "home_get") return jsonResponse_({ ok: true, config: getHomeConfig_() });
    if (action === "home_save") return jsonResponse_(apiSaveHome_(payload.config || payload, payload.studioKey || ""));
    if (action === "studio_users") return jsonResponse_(apiListUsers_(payload.studioKey || ""));

    // Legacy email webhook fallback
    var to = String(payload.to || "").trim();
    if (!to || to.indexOf("@") === -1) {
      return jsonResponse_({ ok: false, error: "invalid_recipient" });
    }
    var subject = payload.subject || (payload.event === "signup" ? "Welcome to Kamal" : "Welcome back to Kamal");
    var htmlBody = payload.html || ("<p>" + escapeHtml_(subject) + "</p>");
    MailApp.sendEmail({ to: to, subject: subject, htmlBody: htmlBody, name: "Kamal" });
    return jsonResponse_({ ok: true });
  } catch (err) {
    return jsonResponse_({ ok: false, error: String(err) });
  }
}

/* ==================== Web Auth API ==================== */

function apiSignUp_(payload) {
  var lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try {
    var name = String(payload.name || payload.displayName || "").trim();
    var email = normalizeEmail_(payload.email);
    var password = String(payload.password || "");

    if (!name) return { ok: false, error: "Please enter your name." };
    if (!isValidEmail_(email)) return { ok: false, error: "Please enter a valid email address." };
    if (password.length < 6) return { ok: false, error: "Password must be at least 6 characters." };

    var props = PropertiesService.getScriptProperties();
    var userKey = userKey_(email);
    if (props.getProperty(userKey)) {
      return { ok: false, error: "An account with this email already exists. Log in instead." };
    }

    var salt = Utilities.getUuid().replace(/-/g, "");
    var hash = hashPassword_(password, salt);
    var now = Date.now();
    var sessionToken = Utilities.getUuid().replace(/-/g, "") + Utilities.getUuid().replace(/-/g, "").slice(0, 16);

    var record = {
      email: email,
      displayName: name,
      salt: salt,
      passwordHash: hash,
      sessionToken: sessionToken,
      createdAtMs: now,
      lastLoginAtMs: now
    };
    props.setProperty(userKey, JSON.stringify(record));
    addToUserIndex_(props, email);

    try {
      sendBrandedEmail_(email, name, true);
    } catch (mailErr) {
      // Do not fail account creation if mail quota is hit
    }

    return { ok: true, user: publicUser_(record) };
  } finally {
    lock.releaseLock();
  }
}

function apiLogIn_(payload) {
  var lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try {
    var email = normalizeEmail_(payload.email);
    var password = String(payload.password || "");

    if (!isValidEmail_(email)) return { ok: false, error: "Please enter a valid email address." };
    if (!password) return { ok: false, error: "Please enter your password." };

    var props = PropertiesService.getScriptProperties();
    var raw = props.getProperty(userKey_(email));
    if (!raw) {
      return { ok: false, error: "No Kamal account found for " + email + "." };
    }
    var record = JSON.parse(raw);
    var actualHash = hashPassword_(password, record.salt);
    if (!constantTimeEquals_(actualHash, record.passwordHash)) {
      return { ok: false, error: "Incorrect password. Please try again." };
    }

    record.lastLoginAtMs = Date.now();
    record.sessionToken = Utilities.getUuid().replace(/-/g, "") + Utilities.getUuid().replace(/-/g, "").slice(0, 16);
    props.setProperty(userKey_(email), JSON.stringify(record));

    try {
      sendBrandedEmail_(email, record.displayName || "Listener", false);
    } catch (mailErr) {
      // Keep login resilient if mail quota is momentarily unavailable
    }

    return { ok: true, user: publicUser_(record) };
  } finally {
    lock.releaseLock();
  }
}

function apiSessionCheck_(payload) {
  var email = normalizeEmail_(payload.email);
  var token = String(payload.sessionToken || "");
  if (!isValidEmail_(email) || !token) {
    return { ok: false, error: "Missing session credentials." };
  }
  var props = PropertiesService.getScriptProperties();
  var raw = props.getProperty(userKey_(email));
  if (!raw) return { ok: false, error: "Account no longer exists." };
  var record = JSON.parse(raw);
  if (!constantTimeEquals_(token, String(record.sessionToken || ""))) {
    return { ok: false, error: "Session expired. Please log in again." };
  }
  return { ok: true, user: publicUser_(record) };
}

function apiResetRequest_(payload) {
  var email = normalizeEmail_(payload.email);
  if (!isValidEmail_(email)) return { ok: false, error: "Please enter a valid email address." };

  var props = PropertiesService.getScriptProperties();
  var raw = props.getProperty(userKey_(email));
  if (!raw) return { ok: false, error: "No Kamal account found for " + email + "." };
  var record = JSON.parse(raw);

  var code = String(Math.floor(100000 + Math.random() * 900000));
  props.setProperty(resetKey_(email), JSON.stringify({
    code: code,
    expiresAtMs: Date.now() + 15 * 60 * 1000
  }));

  var html = buildResetCodeHtml_(record.displayName || "Listener", email, code);
  MailApp.sendEmail({
    to: email,
    subject: "Your Kamal Password Reset Code: " + code,
    htmlBody: html,
    name: "Kamal"
  });

  return { ok: true, message: "A 6-digit verification code was sent to " + email + "." };
}

function apiResetConfirm_(payload) {
  var lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try {
    var email = normalizeEmail_(payload.email);
    var code = String(payload.code || "").trim();
    var newPassword = String(payload.newPassword || "");

    if (!isValidEmail_(email)) return { ok: false, error: "Please enter a valid email address." };
    if (!code) return { ok: false, error: "Enter the 6-digit code sent to your email." };
    if (newPassword.length < 6) return { ok: false, error: "New password must be at least 6 characters." };

    var props = PropertiesService.getScriptProperties();
    var userRaw = props.getProperty(userKey_(email));
    if (!userRaw) return { ok: false, error: "No Kamal account found for " + email + "." };

    var resetRaw = props.getProperty(resetKey_(email));
    if (!resetRaw) return { ok: false, error: "No active reset request. Request a new code first." };
    var resetData = JSON.parse(resetRaw);
    if (Date.now() > Number(resetData.expiresAtMs || 0)) {
      props.deleteProperty(resetKey_(email));
      return { ok: false, error: "Verification code expired. Please request a new one." };
    }
    if (!constantTimeEquals_(code, String(resetData.code || ""))) {
      return { ok: false, error: "Invalid verification code." };
    }

    var record = JSON.parse(userRaw);
    var newSalt = Utilities.getUuid().replace(/-/g, "");
    record.salt = newSalt;
    record.passwordHash = hashPassword_(newPassword, newSalt);
    record.sessionToken = Utilities.getUuid().replace(/-/g, "") + Utilities.getUuid().replace(/-/g, "").slice(0, 16);
    record.lastLoginAtMs = Date.now();

    props.setProperty(userKey_(email), JSON.stringify(record));
    props.deleteProperty(resetKey_(email));

    return { ok: true, message: "Password updated.", user: publicUser_(record) };
  } finally {
    lock.releaseLock();
  }
}

/* ==================== Studio RPC Endpoints (google.script.run) ==================== */

function studioLoadState() {
  var props = PropertiesService.getScriptProperties();
  var hasPass = Boolean(props.getProperty(KEY_STUDIO_PASS));
  return {
    ok: true,
    hasPasscode: hasPass,
    config: getHomeConfig_(),
    users: listPublicUsers_(props),
    webAppUrl: ScriptApp.getService().getUrl() || ""
  };
}

function studioPublishConfig(newConfig, passcode) {
  return apiSaveHome_(newConfig, passcode);
}

function studioSetPasscode(currentPass, nextPass) {
  var props = PropertiesService.getScriptProperties();
  var saved = props.getProperty(KEY_STUDIO_PASS) || "";
  if (saved && saved !== String(currentPass || "")) {
    return { ok: false, error: "Current studio passcode is incorrect." };
  }
  var clean = String(nextPass || "").trim();
  if (!clean) {
    props.deleteProperty(KEY_STUDIO_PASS);
    return { ok: true, hasPasscode: false, message: "Studio passcode removed." };
  }
  props.setProperty(KEY_STUDIO_PASS, clean);
  return { ok: true, hasPasscode: true, message: "Studio passcode updated." };
}

function studioSignUp(name, email, password) {
  return apiSignUp_({ name: name, email: email, password: password });
}

function studioLogIn(email, password) {
  return apiLogIn_({ email: email, password: password });
}

function apiSaveHome_(rawConfig, studioKey) {
  var lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try {
    var props = PropertiesService.getScriptProperties();
    var savedPass = props.getProperty(KEY_STUDIO_PASS) || "";
    if (savedPass && String(studioKey || "") !== savedPass) {
      return { ok: false, error: "Invalid studio passcode." };
    }

    var current = getHomeConfig_();
    var merged = sanitizeHomeConfig_(rawConfig, Number(current.version || 0) + 1);
    props.setProperty(KEY_HOME_CONFIG, JSON.stringify(merged));
    return { ok: true, config: merged };
  } finally {
    lock.releaseLock();
  }
}

function apiListUsers_(studioKey) {
  var props = PropertiesService.getScriptProperties();
  var savedPass = props.getProperty(KEY_STUDIO_PASS) || "";
  if (savedPass && String(studioKey || "") !== savedPass) {
    return { ok: false, error: "Studio passcode required to view users." };
  }
  return { ok: true, users: listPublicUsers_(props), hasPasscode: Boolean(savedPass) };
}

/* ==================== Config & User Storage Helpers ==================== */

function clampNum_(val, min, max, fallback) {
  var n = Number(val);
  if (isNaN(n)) return fallback;
  return Math.max(min, Math.min(max, n));
}

function str_(val, fallback) {
  return (val !== undefined && val !== null) ? String(val) : fallback;
}

function defaultHomeConfig_() {
  return {
    version: 1,
    updatedAtMs: Date.now(),
    appearance: {
      presetId: "editorial_classic",
      homeBgHex: "#F2CA27",
      homeInkHex: "#110D16",
      newSongsBgHex: "#FAFAFA",
      newSongsInkHex: "#110D16",
      newSongsSpotlightHex: "#8BD400",
      playerBgHex: "#E60C18",
      playerInkHex: "#110D16",
      kamalAccentHex: "#A78BFA",
      miniPlayerBgHex: "#2A2632",
      navBarBgHex: "#121016",
      vinylRpmSpeed: 1.0,
      motionStyle: "fluid"
    },
    event: {
      enabled: true,
      badge: "KAMAL LIVE",
      title: "Kamal Editorial Release",
      subtitle: "Live theme backgrounds & drops controlled from your laptop",
      details: "Switch backgrounds for festivals, moods, or listening sessions anytime in Kamal Studio — every app restart syncs cleanly.",
      bannerHex: "#19122E",
      accentHex: "#C4B5FD",
      ctaLabel: "Open Player",
      ctaTarget: "player"
    },
    editorial: {
      artists: [
        { name: "Kendrick Lamar", subtitle: "Artist", imageUrl: "", accentHex: "#7C3AED", query: "Kendrick Lamar" },
        { name: "Billie Eilish", subtitle: "Artist", imageUrl: "", accentHex: "#A78BFA", query: "Billie Eilish" },
        { name: "The Weeknd", subtitle: "Artist", imageUrl: "", accentHex: "#E60C18", query: "The Weeknd" },
        { name: "Charli xcx", subtitle: "Artist", imageUrl: "", accentHex: "#8BD400", query: "Charli xcx" }
      ],
      genres: [
        { id: "for_you", label: "For you", count: 219 },
        { id: "rock", label: "Rock", count: 240 },
        { id: "hip_hop", label: "Hip-hop", count: 589 },
        { id: "k_pop", label: "K-Pop", count: 719 }
      ],
      tracks: [
        { id: "t_1", title: "Less than Zero", artist: "The Weeknd", genre: "for_you", durationText: "03:31", accentHex: "#38BDF8", thumbnailUrl: "" },
        { id: "t_2", title: "Was ich liebe", artist: "Rammstein", genre: "rock", durationText: "04:20", accentHex: "#E5E7EB", thumbnailUrl: "" },
        { id: "t_3", title: "Save Your Tears", artist: "The Weeknd", genre: "for_you", durationText: "03:17", accentHex: "#E60C18", thumbnailUrl: "" },
        { id: "t_4", title: "Go Ghost", artist: "Jackson Wang", genre: "k_pop", durationText: "02:20", accentHex: "#E60C18", thumbnailUrl: "" },
        { id: "t_5", title: "Homay", artist: "AY YOLA", genre: "hip_hop", durationText: "03:12", accentHex: "#7C3AED", thumbnailUrl: "" },
        { id: "t_6", title: "meant to be", artist: "bbno$", genre: "hip_hop", durationText: "02:46", accentHex: "#A78BFA", thumbnailUrl: "" }
      ],
      newSongsDeck: [
        { title: "360", artist: "Charli xcx", coverLabel: "brat", cardHex: "#8BD400", textHex: "#110D16", thumbnailUrl: "" },
        { title: "Go Ghost", artist: "Jackson Wang", coverLabel: "MAGIC MAN", cardHex: "#E60C18", textHex: "#FFFFFF", thumbnailUrl: "" },
        { title: "Will of the People", artist: "Muse", coverLabel: "MUSE", cardHex: "#312E81", textHex: "#FFFFFF", thumbnailUrl: "" },
        { title: "Save Your Tears", artist: "The Weeknd", coverLabel: "AFTER HOURS", cardHex: "#18181B", textHex: "#F5F3FF", thumbnailUrl: "" }
      ]
    },
    navTabs: [
      { id: "home", label: "Home", icon: "home", visible: true },
      { id: "search", label: "Search", icon: "search", visible: true },
      { id: "library", label: "Your Library", icon: "library", visible: true },
      { id: "kamal", label: "Kamal", icon: "kamal", visible: true },
      { id: "create", label: "Create", icon: "add", visible: true }
    ]
  };
}

function getHomeConfig_() {
  var props = PropertiesService.getScriptProperties();
  var raw = props.getProperty(KEY_HOME_CONFIG);
  if (!raw) return defaultHomeConfig_();
  try {
    var parsed = JSON.parse(raw);
    return sanitizeHomeConfig_(parsed, Number(parsed.version || 1));
  } catch (err) {
    return defaultHomeConfig_();
  }
}

function sanitizeHomeConfig_(input, versionNum) {
  var def = defaultHomeConfig_();
  var cfg = input || {};
  var ap = cfg.appearance || {};
  var ev = cfg.event || {};
  var ed = cfg.editorial || {};

  var artists = (Array.isArray(ed.artists) && ed.artists.length > 0) ? ed.artists.map(function (a) {
    return {
      name: str_(a.name, "Artist"),
      subtitle: str_(a.subtitle, "Artist"),
      imageUrl: str_(a.imageUrl, ""),
      accentHex: str_(a.accentHex, "#A78BFA"),
      query: str_(a.query, str_(a.name, ""))
    };
  }) : def.editorial.artists;

  var genres = (Array.isArray(ed.genres) && ed.genres.length > 0) ? ed.genres.map(function (g, i) {
    return {
      id: str_(g.id, "g_" + i).toLowerCase(),
      label: str_(g.label, "Mix"),
      count: clampNum_(g.count, 0, 9999, 100)
    };
  }) : def.editorial.genres;

  var tracks = (Array.isArray(ed.tracks) && ed.tracks.length > 0) ? ed.tracks.map(function (t, i) {
    return {
      id: str_(t.id, "t_" + i),
      title: str_(t.title, "Track"),
      artist: str_(t.artist, "Artist"),
      genre: str_(t.genre, "for_you").toLowerCase(),
      durationText: str_(t.durationText, "03:00"),
      accentHex: str_(t.accentHex, "#A78BFA"),
      thumbnailUrl: str_(t.thumbnailUrl, "")
    };
  }) : def.editorial.tracks;

  var deck = (Array.isArray(ed.newSongsDeck) && ed.newSongsDeck.length > 0) ? ed.newSongsDeck.map(function (d) {
    return {
      title: str_(d.title, "Song"),
      artist: str_(d.artist, "Artist"),
      coverLabel: str_(d.coverLabel, str_(d.title, "")),
      cardHex: str_(d.cardHex, "#8BD400"),
      textHex: str_(d.textHex, "#110D16"),
      thumbnailUrl: str_(d.thumbnailUrl, "")
    };
  }) : def.editorial.newSongsDeck;

  var navTabs = (Array.isArray(cfg.navTabs) && cfg.navTabs.length > 0) ? cfg.navTabs.map(function (tab, idx) {
    return {
      id: str_(tab.id, "tab_" + idx).toLowerCase(),
      label: str_(tab.label, "Tab"),
      icon: str_(tab.icon, "home").toLowerCase(),
      visible: tab.visible !== false
    };
  }) : def.navTabs;

  return {
    version: versionNum,
    updatedAtMs: Date.now(),
    appearance: {
      presetId: str_(ap.presetId, def.appearance.presetId),
      homeBgHex: str_(ap.homeBgHex, def.appearance.homeBgHex),
      homeInkHex: str_(ap.homeInkHex, def.appearance.homeInkHex),
      newSongsBgHex: str_(ap.newSongsBgHex, def.appearance.newSongsBgHex),
      newSongsInkHex: str_(ap.newSongsInkHex, def.appearance.newSongsInkHex),
      newSongsSpotlightHex: str_(ap.newSongsSpotlightHex, def.appearance.newSongsSpotlightHex),
      playerBgHex: str_(ap.playerBgHex, def.appearance.playerBgHex),
      playerInkHex: str_(ap.playerInkHex, def.appearance.playerInkHex),
      kamalAccentHex: str_(ap.kamalAccentHex, def.appearance.kamalAccentHex),
      miniPlayerBgHex: str_(ap.miniPlayerBgHex, def.appearance.miniPlayerBgHex),
      navBarBgHex: str_(ap.navBarBgHex, def.appearance.navBarBgHex),
      vinylRpmSpeed: clampNum_(ap.vinylRpmSpeed, 0.2, 3.0, def.appearance.vinylRpmSpeed),
      motionStyle: str_(ap.motionStyle, def.appearance.motionStyle).toLowerCase()
    },
    event: {
      enabled: ev.enabled !== false,
      badge: str_(ev.badge, def.event.badge),
      title: str_(ev.title, def.event.title),
      subtitle: str_(ev.subtitle, def.event.subtitle),
      details: str_(ev.details, def.event.details),
      bannerHex: str_(ev.bannerHex, def.event.bannerHex),
      accentHex: str_(ev.accentHex, def.event.accentHex),
      ctaLabel: str_(ev.ctaLabel, def.event.ctaLabel),
      ctaTarget: str_(ev.ctaTarget, def.event.ctaTarget).toLowerCase()
    },
    editorial: {
      artists: artists,
      genres: genres,
      tracks: tracks,
      newSongsDeck: deck
    },
    navTabs: navTabs
  };
}

function addToUserIndex_(props, email) {
  var list = [];
  var raw = props.getProperty(KEY_USER_INDEX);
  if (raw) {
    try { list = JSON.parse(raw); } catch (e) { list = []; }
  }
  if (list.indexOf(email) === -1) {
    list.push(email);
    props.setProperty(KEY_USER_INDEX, JSON.stringify(list));
  }
}

function listPublicUsers_(props) {
  var raw = props.getProperty(KEY_USER_INDEX);
  if (!raw) return [];
  var emails = [];
  try { emails = JSON.parse(raw); } catch (e) { return []; }
  var out = [];
  for (var i = 0; i < emails.length; i++) {
    var uRaw = props.getProperty(userKey_(emails[i]));
    if (uRaw) {
      try {
        var u = JSON.parse(uRaw);
        out.push({
          email: u.email,
          displayName: u.displayName,
          createdAtMs: u.createdAtMs,
          lastLoginAtMs: u.lastLoginAtMs
        });
      } catch (err) {}
    }
  }
  return out;
}

function publicUser_(record) {
  return {
    email: record.email,
    displayName: record.displayName,
    sessionToken: record.sessionToken,
    createdAtMs: record.createdAtMs,
    lastLoginAtMs: record.lastLoginAtMs
  };
}

function normalizeEmail_(raw) {
  return String(raw || "").trim().toLowerCase();
}

function isValidEmail_(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

function sha256Hex_(input) {
  var bytes = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, String(input), Utilities.Charset.UTF_8);
  var hex = [];
  for (var i = 0; i < bytes.length; i++) {
    var b = (bytes[i] < 0 ? bytes[i] + 256 : bytes[i]).toString(16);
    hex.push(b.length === 1 ? "0" + b : b);
  }
  return hex.join("");
}

function hashPassword_(password, salt) {
  var digest = salt + ":" + password;
  for (var i = 0; i < 120; i++) {
    digest = sha256Hex_(salt + ":" + digest);
  }
  return digest;
}

function constantTimeEquals_(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  var diff = 0;
  for (var i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function userKey_(email) {
  return "USER_" + sha256Hex_(email);
}

function resetKey_(email) {
  return "RESET_" + sha256Hex_(email);
}

function jsonResponse_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function escapeHtml_(s) {
  return String(s || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

/* ==================== Branded Kamal Emails ==================== */

function sendBrandedEmail_(to, displayName, isSignUp) {
  var safeName = escapeHtml_(displayName || "Listener");
  var safeEmail = escapeHtml_(to);
  var badge = isSignUp ? "NEW ACCOUNT CREATED" : "NEW SIGN-IN";
  var subject = isSignUp ? "Welcome to Kamal" : "Welcome back to Kamal";
  var heading = isSignUp ? ("Welcome to Kamal, " + safeName) : ("Welcome back to Kamal, " + safeName);
  var lead = isSignUp
    ? "Your Kamal web profile is ready. Step into an ad-free, lavender-crafted YouTube Music and Spotify listening experience."
    : "We noticed a fresh sign-in to your Kamal account. Your profile and preferences are ready where you left them.";

  var html = [
    '<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>',
    '<body style="margin:0;padding:36px 16px;background-color:#090612;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',Roboto,sans-serif;color:#F5F3FF;">',
    '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:540px;margin:0 auto;background-color:#120D22;border:1px solid #322656;border-radius:24px;overflow:hidden;">',
    '<tr><td style="padding:36px 32px 24px;text-align:center;background:radial-gradient(circle at 50% 20%,#2D1B59 0%,#120D22 75%);border-bottom:1px solid #261D42;">',
    '<img src="' + LOGO_URL + '" alt="Kamal" width="168" style="display:block;margin:0 auto 14px;max-width:168px;height:auto;" />',
    '<span style="display:inline-block;padding:5px 14px;border-radius:999px;background-color:#221840;border:1px solid #4A3880;font-size:10.5px;font-weight:700;letter-spacing:1.6px;color:#C4B5FD;">' + badge + '</span>',
    '</td></tr>',
    '<tr><td style="padding:30px 32px 24px;">',
    '<h1 style="margin:0 0 12px;font-size:24px;line-height:1.3;font-weight:700;color:#FFFFFF;">' + heading + '</h1>',
    '<p style="margin:0 0 22px;font-size:15px;line-height:1.65;color:#C8C0DF;">' + lead + '</p>',
    '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="margin-bottom:22px;background-color:#19122E;border:1px solid #2E234E;border-radius:16px;">',
    '<tr><td style="padding:16px 18px;font-size:13px;line-height:1.7;color:#B5ACCF;">',
    '<div><strong style="color:#EDE9FE;">Account Email:</strong> <span style="color:#FFFFFF;">' + safeEmail + '</span></div>',
    '<div><strong style="color:#EDE9FE;">Kamal Support Email:</strong> <a href="mailto:' + SUPPORT_EMAIL + '" style="color:#C4B5FD;text-decoration:none;">' + SUPPORT_EMAIL + '</a></div>',
    '</td></tr></table>',
    '<div style="padding:15px 18px;border-radius:14px;background-color:#1A1330;border:1px solid #3A2C63;font-size:12.5px;line-height:1.6;color:#B5ACCF;">',
    '<div style="font-size:11px;font-weight:700;letter-spacing:1.3px;text-transform:uppercase;color:#C4B5FD;margin-bottom:6px;">Developer Notice &amp; Restrictions</div>',
    'Kamal is currently under active development. Any attempt to reverse-engineer or modify this application to bypass upstream provider restrictions is strictly prohibited.',
    '</div></td></tr>',
    '<tr><td style="padding:20px 32px 28px;background-color:#0E0A1A;border-top:1px solid #261D42;font-size:12px;line-height:1.65;color:#8E84AA;">',
    '<div>If this sign-in wasn&rsquo;t made by you, please secure your device and contact Kamal Support immediately at <a href="mailto:' + SUPPORT_EMAIL + '" style="color:#C4B5FD;text-decoration:none;">' + SUPPORT_EMAIL + '</a>.</div>',
    '<div style="margin-top:10px;color:#6E648C;">&copy; Kamal &middot; Independent Third-Party Music Client</div>',
    '</td></tr></table></body></html>'
  ].join("");

  MailApp.sendEmail({ to: to, subject: subject, htmlBody: html, name: "Kamal" });
}

function buildResetCodeHtml_(displayName, email, code) {
  return [
    '<!doctype html><html><body style="margin:0;padding:36px 16px;background-color:#090612;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',Roboto,sans-serif;color:#F5F3FF;">',
    '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:520px;margin:0 auto;background-color:#120D22;border:1px solid #322656;border-radius:24px;overflow:hidden;">',
    '<tr><td style="padding:32px;text-align:center;">',
    '<img src="' + LOGO_URL + '" alt="Kamal" width="148" style="display:block;margin:0 auto 18px;max-width:148px;height:auto;" />',
    '<h2 style="margin:0 0 10px;color:#FFFFFF;">Password Reset Code</h2>',
    '<p style="margin:0 0 22px;color:#C8C0DF;font-size:14px;">Hi ' + escapeHtml_(displayName) + ', enter this 6-digit code in Kamal to reset the password for ' + escapeHtml_(email) + ':</p>',
    '<div style="display:inline-block;padding:14px 28px;border-radius:16px;background:#1E1636;border:1px solid #4A3880;font-size:28px;font-weight:700;letter-spacing:6px;color:#C4B5FD;">' + escapeHtml_(code) + '</div>',
    '<p style="margin:22px 0 0;color:#8E84AA;font-size:12px;">Expires in 15 minutes. Support: ' + SUPPORT_EMAIL + '</p>',
    '</td></tr></table></body></html>'
  ].join("");
}

/* ==================== Laptop Live Web Studio UI ==================== */

function buildStudioHtml_() {
  return [
'<!doctype html>',
'<html lang="en"><head><meta charset="utf-8">',
'<style>',
':root{--bg:#090612;--panel:#130E23;--card:#1A1330;--border:#2D234D;--lav:#A78BFA;--lavSoft:#C4B5FD;--muted:#9F96B8;--text:#F5F3FF;}',
'*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at 12% 0%,#241547 0%,var(--bg) 52%);color:var(--text);font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;min-height:100vh;}',
'.topbar{display:flex;align-items:center;justify-content:space-between;padding:16px 26px;border-bottom:1px solid var(--border);background:rgba(13,9,24,.92);position:sticky;top:0;z-index:20;backdrop-filter:blur(14px)}',
'.brand{display:flex;align-items:center;gap:14px}.brand img{height:28px}.pill{font-size:12px;padding:5px 12px;border-radius:999px;background:rgba(167,139,250,.15);border:1px solid rgba(167,139,250,.35);color:var(--lavSoft)}',
'.actions{display:flex;gap:10px;align-items:center}',
'button{cursor:pointer;border:0;border-radius:999px;padding:10px 18px;font-weight:600;font-size:13px;transition:.15s ease}',
'.btn-primary{background:var(--lavSoft);color:#120A24}.btn-primary:hover{filter:brightness(1.06)}.btn-ghost{background:var(--card);color:var(--text);border:1px solid var(--border)}',
'.btn-danger{background:rgba(248,113,113,.16);color:#FCA5A5;border:1px solid rgba(248,113,113,.3);padding:6px 12px;font-size:12px}',
'.wrap{max-width:1360px;margin:0 auto;padding:24px;display:grid;grid-template-columns:1.25fr 390px;gap:24px}@media(max-width:980px){.wrap{grid-template-columns:1fr}}',
'.tabs{display:flex;gap:8px;margin-bottom:18px}.tab{background:var(--panel);color:var(--muted);border:1px solid var(--border);padding:8px 16px;border-radius:12px}.tab.active{background:rgba(167,139,250,.18);color:var(--lavSoft);border-color:var(--lav)}',
'.card{background:var(--panel);border:1px solid var(--border);border-radius:20px;padding:20px;margin-bottom:16px}',
'.card h3{margin:0 0 14px;font-size:15px;color:var(--lavSoft);display:flex;justify-content:space-between;align-items:center}',
'.grid2{display:grid;grid-template-columns:1fr 1fr;gap:12px}@media(max-width:640px){.grid2{grid-template-columns:1fr}}',
'label{display:block;font-size:12px;color:var(--muted);margin-bottom:5px}',
'input,select,textarea{width:100%;background:var(--card);border:1px solid var(--border);color:var(--text);border-radius:12px;padding:9px 12px;font-size:13px;outline:none}',
'input:focus,select:focus{border-color:var(--lav)}input[type=checkbox]{width:auto}',
'.row-item{background:rgba(255,255,255,.025);border:1px solid var(--border);border-radius:14px;padding:12px;margin-top:10px}',
'.phone-shell{position:sticky;top:84px;background:#07040F;border:2px solid #2F2452;border-radius:36px;padding:14px;box-shadow:0 24px 60px rgba(0,0,0,.6)}',
'.phone-screen{background:linear-gradient(180deg,#160F29 0%,#090612 65%);border-radius:26px;height:660px;display:flex;flex-direction:column;overflow:hidden}',
'.p-head{display:flex;justify-content:space-between;align-items:center;padding:16px 16px 10px}.p-head img{height:20px}',
'.p-scroll{flex:1;overflow:auto;padding:8px 14px}.p-hero{border-radius:18px;padding:16px;border:1px solid rgba(167,139,250,.28);margin-bottom:14px}',
'.p-sec-title{font-size:13px;font-weight:700;margin:12px 0 8px;color:#fff}.p-cards{display:flex;gap:10px;overflow:auto;padding-bottom:4px}',
'.p-card{min-width:130px;background:#171128;border:1px solid #2C224A;border-radius:14px;padding:10px}',
'.p-player{margin:8px 12px;background:#171128;border:1px solid rgba(167,139,250,.25);border-radius:16px;padding:10px 12px;display:flex;justify-content:space-between;align-items:center}',
'.p-nav{display:flex;justify-content:space-around;padding:10px 8px;background:#0D0818;border-top:1px solid rgba(167,139,250,.16);font-size:11px;color:var(--muted)}',
'.status{font-size:12px;color:#86EFAC;margin-right:8px}table{width:100%;border-collapse:collapse;font-size:13px}th,td{padding:10px;border-bottom:1px solid var(--border);text-align:left}th{color:var(--lavSoft)}',
'</style></head><body>',
'<div class="topbar"><div class="brand"><img src="' + LOGO_URL + '" alt="Kamal"><span class="pill" id="verPill">Live Studio</span></div>',
'<div class="actions"><span class="status" id="statusMsg"></span><input id="studioKeyInput" type="password" placeholder="Studio key (optional)" style="width:165px;padding:8px 12px"><button class="btn-ghost" onclick="reloadAll()">Refresh</button><button class="btn-primary" onclick="publish()">Publish Live to App</button></div></div>',
'<div class="wrap"><div>',
'<div class="tabs"><button class="tab active" onclick="switchView(\'editor\',this)">Homepage Studio</button><button class="tab" onclick="switchView(\'users\',this)">Web Users (<span id="userCount">0</span>)</button><button class="tab" onclick="switchView(\'security\',this)">Passcode &amp; Links</button></div>',
'<div id="view-editor"></div>',
'<div id="view-users" style="display:none"><div class="card"><h3>Registered Web Accounts</h3><table><thead><tr><th>Name</th><th>Email</th><th>Created</th><th>Last Sign-In</th></tr></thead><tbody id="usersBody"></tbody></table></div></div>',
'<div id="view-security" style="display:none"><div class="card"><h3>Studio Passcode &amp; Endpoints</h3><p style="color:var(--muted);font-size:13px;margin-top:0">Optional passcode to protect live homepage edits. Saved automatically in your browser.</p><div class="grid2"><div><label>Current Passcode (if set)</label><input id="curPass" type="password"></div><div><label>New Passcode (blank removes)</label><input id="newPass" type="password"></div></div><div style="margin-top:12px"><button class="btn-primary" onclick="savePasscode()">Save Passcode</button></div><div style="margin-top:18px;font-size:12px;color:var(--muted)">Web Login Portal: <a id="loginLink" style="color:var(--lavSoft)" target="_blank"></a><br>App JSON Feed: <a id="homeLink" style="color:var(--lavSoft)" target="_blank"></a></div></div></div>',
'</div><div><div class="phone-shell"><div class="phone-screen" id="preview"></div></div></div></div>',
'<script>',
'var state = null;',
'document.getElementById("studioKeyInput").value = localStorage.getItem("kamal_studio_key") || "";',
'document.getElementById("studioKeyInput").addEventListener("input", function(e){ localStorage.setItem("kamal_studio_key", e.target.value); });',
'function esc(s){ return String(s||"").replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;").replace(/\'/g,"&#39;"); }',
'function switchView(name, btn){ ["editor","users","security"].forEach(function(v){ document.getElementById("view-"+v).style.display = v===name?"block":"none"; }); document.querySelectorAll(".tab").forEach(function(b){ b.classList.remove("active"); }); btn.classList.add("active"); }',
'function setStatus(msg, isErr){ var el=document.getElementById("statusMsg"); el.style.color = isErr ? "#FCA5A5" : "#86EFAC"; el.textContent = msg; }',
'function reloadAll(){ setStatus("Loading...", false); google.script.run.withSuccessHandler(function(res){ state = res; document.getElementById("verPill").textContent = "Live v" + res.config.version; document.getElementById("userCount").textContent = (res.users||[]).length; var base = res.webAppUrl || location.href.split("?")[0]; document.getElementById("loginLink").href = base + "?action=login"; document.getElementById("loginLink").textContent = base + "?action=login"; document.getElementById("homeLink").href = base + "?action=home"; document.getElementById("homeLink").textContent = base + "?action=home"; renderEditor(); renderUsers(); renderPreview(); setStatus("Synced", false); }).withFailureHandler(function(err){ setStatus(err.message||err, true); }).studioLoadState(); }',
'function renderUsers(){ var rows = (state.users||[]).map(function(u){ return "<tr><td>"+esc(u.displayName)+"</td><td>"+esc(u.email)+"</td><td>"+new Date(u.createdAtMs).toLocaleDateString()+"</td><td>"+new Date(u.lastLoginAtMs).toLocaleString()+"</td></tr>"; }).join(""); document.getElementById("usersBody").innerHTML = rows || "<tr><td colspan=4 style=\'color:var(--muted)\'>No web users registered yet.</td></tr>"; }',
'function renderEditor(){ var c = state.config; var h = [];',
'h.push("<div class=card><h3>Header</h3><div class=grid2><div><label>Greeting Template ({name})</label><input value=\'"+esc(c.header.greetingTemplate)+"\' oninput=\'state.config.header.greetingTemplate=this.value;renderPreview()\'></div><div><label>Header Badge</label><input value=\'"+esc(c.header.badgeText)+"\' oninput=\'state.config.header.badgeText=this.value;renderPreview()\'></div></div><div style=\'margin-top:10px\'><label>Subtitle</label><input value=\'"+esc(c.header.subtitle)+"\' oninput=\'state.config.header.subtitle=this.value;renderPreview()\'></div></div>");',
'h.push("<div class=card><h3>Hero Banner <label style=\'display:inline;margin:0\'><input type=checkbox "+(c.hero.visible?"checked":"")+" onchange=\'state.config.hero.visible=this.checked;renderPreview()\'> Visible</label></h3><div class=grid2><div><label>Eyebrow</label><input value=\'"+esc(c.hero.eyebrow)+"\' oninput=\'state.config.hero.eyebrow=this.value;renderPreview()\'></div><div><label>Title</label><input value=\'"+esc(c.hero.title)+"\' oninput=\'state.config.hero.title=this.value;renderPreview()\'></div><div><label>CTA Label</label><input value=\'"+esc(c.hero.ctaLabel)+"\' oninput=\'state.config.hero.ctaLabel=this.value;renderPreview()\'></div><div><label>Accent Hex</label><input value=\'"+esc(c.hero.accentHex)+"\' oninput=\'state.config.hero.accentHex=this.value;renderPreview()\'></div></div><div style=\'margin-top:10px\'><label>Subtitle</label><input value=\'"+esc(c.hero.subtitle)+"\' oninput=\'state.config.hero.subtitle=this.value;renderPreview()\'></div></div>");',
'h.push("<div class=card><h3>Homepage Sections <button class=btn-ghost onclick=\'addSection()\'>+ Add Section</button></h3>");',
'(c.sections||[]).forEach(function(sec, sIdx){',
'  h.push("<div class=row-item><div class=grid2><div><label>Section Title</label><input value=\'"+esc(sec.title)+"\' oninput=\'state.config.sections["+sIdx+"].title=this.value;renderPreview()\'></div><div><label>Style</label><select onchange=\'state.config.sections["+sIdx+"].style=this.value;renderPreview()\'>"+["CARDS","LIST","CHIPS"].map(function(st){ return "<option "+(sec.style===st?"selected":"")+">"+st+"</option>"; }).join("")+"</select></div></div><div style=\'margin-top:8px;display:flex;gap:8px\'><button class=btn-ghost onclick=\'addItem("+sIdx+")\'>+ Add Item</button><button class=btn-danger onclick=\'delSection("+sIdx+")\'>Remove Section</button></div>");',
'  (sec.items||[]).forEach(function(it, iIdx){ h.push("<div class=row-item style=\'display:grid;grid-template-columns:1fr 1fr 90px auto;gap:8px;align-items:end\'><div><label>Title</label><input value=\'"+esc(it.title)+"\' oninput=\'state.config.sections["+sIdx+"].items["+iIdx+"].title=this.value;renderPreview()\'></div><div><label>Subtitle</label><input value=\'"+esc(it.subtitle)+"\' oninput=\'state.config.sections["+sIdx+"].items["+iIdx+"].subtitle=this.value;renderPreview()\'></div><div><label>Badge</label><input value=\'"+esc(it.badge)+"\' oninput=\'state.config.sections["+sIdx+"].items["+iIdx+"].badge=this.value;renderPreview()\'></div><button class=btn-danger onclick=\'delItem("+sIdx+","+iIdx+")\'>X</button></div>"); });',
'  h.push("</div>");',
'});',
'h.push("</div>");',
'h.push("<div class=card><h3>Mini Player <label style=\'display:inline;margin:0\'><input type=checkbox "+(c.miniPlayer.visible?"checked":"")+" onchange=\'state.config.miniPlayer.visible=this.checked;renderPreview()\'> Visible</label></h3><div class=grid2><div><label>Idle Title</label><input value=\'"+esc(c.miniPlayer.idleTitle)+"\' oninput=\'state.config.miniPlayer.idleTitle=this.value;renderPreview()\'></div><div><label>Idle Subtitle</label><input value=\'"+esc(c.miniPlayer.idleSubtitle)+"\' oninput=\'state.config.miniPlayer.idleSubtitle=this.value;renderPreview()\'></div></div></div>");',
'h.push("<div class=card><h3>Bottom Navigation Tabs <button class=btn-ghost onclick=\'addTab()\'>+ Add Tab</button></h3>");',
'(c.navTabs||[]).forEach(function(t, idx){ h.push("<div class=row-item style=\'display:grid;grid-template-columns:1fr 1fr 1fr auto auto;gap:8px;align-items:center\'><div><label>Label</label><input value=\'"+esc(t.label)+"\' oninput=\'state.config.navTabs["+idx+"].label=this.value;renderPreview()\'></div><div><label>ID</label><input value=\'"+esc(t.id)+"\' oninput=\'state.config.navTabs["+idx+"].id=this.value;renderPreview()\'></div><div><label>Icon</label><select onchange=\'state.config.navTabs["+idx+"].icon=this.value;renderPreview()\'>"+["home","search","library","explore","radio","favorite","person","settings"].map(function(ic){ return "<option "+(t.icon===ic?"selected":"")+">"+ic+"</option>"; }).join("")+"</select></div><label><input type=checkbox "+(t.visible?"checked":"")+" onchange=\'state.config.navTabs["+idx+"].visible=this.checked;renderPreview()\'> On</label><button class=btn-danger onclick=\'delTab("+idx+")\'>X</button></div>"); });',
'h.push("</div>");',
'document.getElementById("view-editor").innerHTML = h.join(""); }',
'function addSection(){ state.config.sections.push({id:"sec_"+Date.now(),title:"New Section",style:"CARDS",items:[{id:"it_"+Date.now(),title:"Track One",subtitle:"Artist Name",badge:"New",accentHex:"#A78BFA"}]}); renderEditor(); renderPreview(); }',
'function delSection(i){ state.config.sections.splice(i,1); renderEditor(); renderPreview(); }',
'function addItem(s){ state.config.sections[s].items.push({id:"it_"+Date.now(),title:"New Card",subtitle:"Description",badge:"",accentHex:"#A78BFA"}); renderEditor(); renderPreview(); }',
'function delItem(s,i){ state.config.sections[s].items.splice(i,1); renderEditor(); renderPreview(); }',
'function addTab(){ state.config.navTabs.push({id:"explore",label:"Explore",icon:"explore",visible:true}); renderEditor(); renderPreview(); }',
'function delTab(i){ state.config.navTabs.splice(i,1); renderEditor(); renderPreview(); }',
'function renderPreview(){ if(!state) return; var c=state.config; var p=[];',
'p.push("<div class=p-head><img src=\'" + LOGO_URL + "\'><span class=pill style=\'font-size:10px;padding:3px 8px\'>"+esc(c.header.badgeText)+"</span></div>");',
'p.push("<div class=p-scroll><div style=\'font-size:17px;font-weight:700\'>"+esc(c.header.greetingTemplate.replace("{name}","Kamal User"))+"</div><div style=\'font-size:11px;color:var(--muted);margin-bottom:12px\'>"+esc(c.header.subtitle)+"</div>");',
'if(c.hero.visible){ p.push("<div class=p-hero style=\'background:linear-gradient(135deg,"+esc(c.hero.accentHex)+"44,#161026)\'><div style=\'font-size:10px;letter-spacing:1.2px;color:var(--lavSoft)\'>"+esc(c.hero.eyebrow)+"</div><div style=\'font-size:15px;font-weight:700;margin:4px 0\'>"+esc(c.hero.title)+"</div><div style=\'font-size:11px;color:#C8C0DF\'>"+esc(c.hero.subtitle)+"</div></div>"); }',
'(c.sections||[]).forEach(function(s){ p.push("<div class=p-sec-title>"+esc(s.title)+"</div><div class=p-cards>"); (s.items||[]).forEach(function(it){ p.push("<div class=p-card><div style=\'font-size:12px;font-weight:600\'>"+esc(it.title)+"</div><div style=\'font-size:10px;color:var(--muted);margin-top:3px\'>"+esc(it.subtitle)+"</div></div>"); }); p.push("</div>"); });',
'p.push("</div>");',
'if(c.miniPlayer.visible){ p.push("<div class=p-player><div><div style=\'font-size:12px;font-weight:600\'>"+esc(c.miniPlayer.idleTitle)+"</div><div style=\'font-size:10px;color:var(--muted)\'>"+esc(c.miniPlayer.idleSubtitle)+"</div></div><div style=\'font-size:12px;color:var(--lavSoft)\'>&#9654;</div></div>"); }',
'p.push("<div class=p-nav>"+(c.navTabs||[]).filter(function(t){return t.visible;}).map(function(t){return "<div>"+esc(t.label)+"</div>";}).join("")+"</div>");',
'document.getElementById("preview").innerHTML = p.join(""); }',
'function publish(){ setStatus("Publishing...", false); var key=document.getElementById("studioKeyInput").value; google.script.run.withSuccessHandler(function(res){ if(!res.ok){ setStatus(res.error||"Failed", true); return; } state.config=res.config; document.getElementById("verPill").textContent="Live v"+res.config.version; setStatus("Published v"+res.config.version+" live!", false); }).withFailureHandler(function(e){ setStatus(e.message||e, true); }).studioPublishConfig(state.config, key); }',
'function savePasscode(){ google.script.run.withSuccessHandler(function(res){ setStatus(res.message||res.error, !res.ok); }).studioSetPasscode(document.getElementById("curPass").value, document.getElementById("newPass").value); }',
'reloadAll();',
'</script></body></html>'
  ].join("");
}

function buildWebLoginHtml_() {
  return [
'<!doctype html><html lang="en"><head><meta charset="utf-8">',
'<style>',
'body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;padding:20px;background:radial-gradient(circle at 20% 0%,#26144D 0%,#090612 60%);color:#F5F3FF;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif}',
'.card{width:100%;max-width:400px;background:#130E23;border:1px solid #2F2452;border-radius:24px;padding:28px;box-shadow:0 20px 50px rgba(0,0,0,.5)}',
'.logo{display:block;height:34px;margin:0 auto 20px}',
'h2{margin:0 0 6px;font-size:22px}.sub{margin:0 0 18px;color:#9F96B8;font-size:13px}',
'input{width:100%;box-sizing:border-box;background:#1A1330;border:1px solid #2F2452;color:#fff;border-radius:14px;padding:12px 14px;font-size:14px;margin-bottom:12px;outline:none}input:focus{border-color:#C4B5FD}',
'button{width:100%;border:0;border-radius:999px;padding:13px;font-size:15px;font-weight:600;background:#C4B5FD;color:#110A22;cursor:pointer}',
'.link{text-align:center;margin-top:16px;font-size:13px;color:#9F96B8}.link a{color:#C4B5FD;cursor:pointer;font-weight:600}.msg{font-size:13px;margin-bottom:12px}',
'</style></head><body>',
'<div class="card"><img class="logo" src="' + LOGO_URL + '" alt="Kamal">',
'<h2 id="title">Welcome Back</h2><p class="sub" id="sub">Sign in with your Kamal web account</p>',
'<div id="nameWrap" style="display:none"><input id="name" placeholder="Your Name"></div>',
'<input id="email" type="email" placeholder="Your Email"><input id="pass" type="password" placeholder="Password">',
'<div class="msg" id="msg"></div><button id="submitBtn" onclick="submitAuth()">Log In</button>',
'<div class="link" id="toggleWrap">Don\'t have an account? <a onclick="toggleMode()">Sign Up</a></div>',
'</div><script>',
'var isSignUp=false; var redirectUri="<?!= redirectUri ?>";',
'function toggleMode(){ isSignUp=!isSignUp; document.getElementById("nameWrap").style.display=isSignUp?"block":"none"; document.getElementById("title").textContent=isSignUp?"Create Your Account":"Welcome Back"; document.getElementById("submitBtn").textContent=isSignUp?"Sign Up":"Log In"; document.getElementById("toggleWrap").innerHTML=isSignUp?"Already have an account? <a onclick=toggleMode()>Log In</a>":"Don\'t have an account? <a onclick=toggleMode()>Sign Up</a>"; }',
'function submitAuth(){ var m=document.getElementById("msg"); m.style.color="#C4B5FD"; m.textContent="Connecting..."; var fn=isSignUp?"studioSignUp":"studioLogIn"; var args=isSignUp?[document.getElementById("name").value,document.getElementById("email").value,document.getElementById("pass").value]:[document.getElementById("email").value,document.getElementById("pass").value];',
'google.script.run.withSuccessHandler(function(res){ if(!res.ok){ m.style.color="#FCA5A5"; m.textContent=res.error||"Failed"; return; } m.style.color="#86EFAC"; m.textContent="Signed in as "+res.user.displayName+" ("+res.user.email+")"; if(redirectUri && redirectUri.indexOf("kamal://")===0){ location.href=redirectUri+"?email="+encodeURIComponent(res.user.email)+"&name="+encodeURIComponent(res.user.displayName)+"&token="+encodeURIComponent(res.user.sessionToken); } }).withFailureHandler(function(e){ m.style.color="#FCA5A5"; m.textContent=e.message||e; })[fn].apply(null,args); }',
'</script></body></html>'
  ].join("");
}
