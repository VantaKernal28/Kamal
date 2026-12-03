/**
 * Free, zero-server-sleep Gmail relay for Kamal welcome emails using Google Apps Script.
 *
 * Setup (takes ~1 minute, completely free with any Gmail account):
 * 1. Visit https://script.google.com -> New project -> paste this file.
 * 2. (Optional) In Project Settings -> Script Properties, add MAIL_TOKEN = <random secret>.
 * 3. Click Deploy -> New deployment -> Type: Web app
 *    - Execute as: Me
 *    - Who has access: Anyone
 * 4. Copy the Web app URL (https://script.google.com/macros/s/.../exec) and set it as
 *    KAMAL_EMAIL_WEBHOOK_URL in local.properties or GitHub Actions Secrets.
 */
function doPost(e) {
  try {
    var payload = JSON.parse(e.postData.contents || "{}");
    var expectedToken = PropertiesService.getScriptProperties().getProperty("MAIL_TOKEN") || "";
    var providedToken = (e.parameter && e.parameter.token) || payload.token || "";
    if (expectedToken && providedToken !== expectedToken) {
      return ContentService
        .createTextOutput(JSON.stringify({ ok: false, error: "unauthorized" }))
        .setMimeType(ContentService.MimeType.JSON);
    }

    var to = (payload.to || "").trim();
    if (!to || to.indexOf("@") === -1) {
      return ContentService
        .createTextOutput(JSON.stringify({ ok: false, error: "invalid_recipient" }))
        .setMimeType(ContentService.MimeType.JSON);
    }

    var subject = payload.subject || (payload.event === "signup" ? "Welcome to Kamal" : "Welcome back to Kamal");
    var htmlBody = payload.html || ("<p>" + subject + "</p>");

    MailApp.sendEmail({
      to: to,
      subject: subject,
      htmlBody: htmlBody,
      name: "Kamal"
    });

    return ContentService
      .createTextOutput(JSON.stringify({ ok: true }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ ok: false, error: String(err) }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}
