package mailer

import (
	"crypto/subtle"
	"crypto/tls"
	"errors"
	"fmt"
	"html"
	"net"
	"net/mail"
	"net/smtp"
	"strconv"
	"strings"
	"time"
)

const SupportEmail = "kamalmusic.support@gmail.com"

type Config struct {
	Host  string
	Port  int
	User  string
	Pass  string
	From  string
	Token string
}

func (c Config) Enabled() bool {
	return strings.TrimSpace(c.Host) != "" && c.Port > 0 && strings.TrimSpace(c.From) != ""
}

func (c Config) Authorize(offeredToken string) bool {
	expected := strings.TrimSpace(c.Token)
	if expected == "" {
		return true
	}
	return subtle.ConstantTimeCompare([]byte(expected), []byte(strings.TrimSpace(offeredToken))) == 1
}

func ValidateRecipient(raw string) (string, error) {
	trimmed := strings.TrimSpace(raw)
	if trimmed == "" || len(trimmed) > 254 || strings.ContainsAny(trimmed, "\r\n") {
		return "", errors.New("invalid email address")
	}
	addr, err := mail.ParseAddress(trimmed)
	if err != nil || addr.Address == "" || strings.ContainsAny(addr.Address, "\r\n") {
		return "", errors.New("invalid email address")
	}
	return addr.Address, nil
}

func BuildMessage(fromAddr, toAddr, displayName, event string) (subject string, body []byte, err error) {
	cleanFrom, err := ValidateRecipient(fromAddr)
	if err != nil {
		return "", nil, fmt.Errorf("invalid sender address: %w", err)
	}
	cleanTo, err := ValidateRecipient(toAddr)
	if err != nil {
		return "", nil, err
	}

	isSignUp := strings.EqualFold(strings.TrimSpace(event), "signup")
	if isSignUp {
		subject = "Welcome to Kamal"
	} else {
		subject = "Welcome back to Kamal"
	}

	safeName := strings.TrimSpace(displayName)
	if safeName == "" {
		safeName = "Listener"
	}

	htmlBody := BuildEmailHTML(cleanTo, safeName, isSignUp)
	var sb strings.Builder
	sb.WriteString(fmt.Sprintf("From: Kamal <%s>\r\n", cleanFrom))
	sb.WriteString(fmt.Sprintf("To: <%s>\r\n", cleanTo))
	sb.WriteString(fmt.Sprintf("Subject: %s\r\n", subject))
	sb.WriteString(fmt.Sprintf("Date: %s\r\n", time.Now().UTC().Format(time.RFC1123Z)))
	sb.WriteString("MIME-Version: 1.0\r\n")
	sb.WriteString("Content-Type: text/html; charset=\"UTF-8\"\r\n")
	sb.WriteString("\r\n")
	sb.WriteString(htmlBody)

	return subject, []byte(sb.String()), nil
}

func BuildEmailHTML(recipientEmail, displayName string, isSignUp bool) string {
	safeName := html.EscapeString(displayName)
	safeEmail := html.EscapeString(recipientEmail)
	heading := "Welcome back to Kamal, " + safeName
	lead := fmt.Sprintf("We noticed a new sign-in to your Kamal profile (%s). Jump right back into your rotation.", safeEmail)
	if isSignUp {
		heading = "Welcome to Kamal, " + safeName
		lead = fmt.Sprintf("Your Kamal profile (%s) is now active. Thank you for joining an ad-free, lavender-crafted music listening experience.", safeEmail)
	}

	return fmt.Sprintf(`<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
<body style="margin:0;padding:32px 16px;background-color:#090612;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#F5F3FF;">
  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:520px;margin:0 auto;background-color:#130E24;border:1px solid #2E244D;border-radius:20px;overflow:hidden;">
    <tr>
      <td style="padding:32px 28px 18px;text-align:center;background:linear-gradient(135deg,#1D1438 0%%,#0E091B 100%%);">
        <div style="font-size:32px;font-weight:800;letter-spacing:-0.6px;color:#A78BFA;">Kamal</div>
        <div style="margin-top:6px;font-size:11px;letter-spacing:1.8px;text-transform:uppercase;color:#9F96B8;">Audio Client</div>
      </td>
    </tr>
    <tr>
      <td style="padding:26px 28px;">
        <h1 style="margin:0 0 12px;font-size:22px;line-height:1.3;color:#FFFFFF;">%s</h1>
        <p style="margin:0 0 18px;font-size:15px;line-height:1.6;color:#C9C1E0;">%s</p>
        <div style="padding:14px 16px;border-radius:12px;background-color:#1B1433;border:1px solid #35295B;font-size:13px;line-height:1.55;color:#B5ACCF;">
          <strong style="color:#EDE9FE;">Notice &amp; Restrictions:</strong> Kamal is currently under active development. Any attempt to reverse-engineer or modify this application to bypass upstream provider restrictions is strictly prohibited.
        </div>
      </td>
    </tr>
    <tr>
      <td style="padding:18px 28px 26px;border-top:1px solid #282040;font-size:12px;line-height:1.6;color:#8E84AA;">
        <div>If this activity wasn&rsquo;t you, contact support immediately at <a href="mailto:%s" style="color:#C4B5FD;text-decoration:none;">%s</a>.</div>
        <div style="margin-top:8px;">&copy; Kamal &middot; Independent Third-Party Music Client</div>
      </td>
    </tr>
  </table>
</body>
</html>`, heading, lead, SupportEmail, SupportEmail)
}

func SendWelcomeEmail(cfg Config, toEmail, displayName, event string) error {
	if !cfg.Enabled() {
		return errors.New("smtp mailer is not configured")
	}

	cleanFrom, err := ValidateRecipient(cfg.From)
	if err != nil {
		return err
	}
	cleanTo, err := ValidateRecipient(toEmail)
	if err != nil {
		return err
	}
	_, msg, err := BuildMessage(cleanFrom, cleanTo, displayName, event)
	if err != nil {
		return err
	}

	host := strings.TrimSpace(cfg.Host)
	addr := net.JoinHostPort(host, strconv.Itoa(cfg.Port))
	tlsCfg := &tls.Config{ServerName: host, MinVersion: tls.VersionTLS12}

	var client *smtp.Client
	if cfg.Port == 465 {
		conn, err := tls.DialWithDialer(&net.Dialer{Timeout: 12 * time.Second}, "tcp", addr, tlsCfg)
		if err != nil {
			return fmt.Errorf("smtp tls dial: %w", err)
		}
		client, err = smtp.NewClient(conn, host)
		if err != nil {
			_ = conn.Close()
			return fmt.Errorf("smtp client: %w", err)
		}
	} else {
		conn, err := net.DialTimeout("tcp", addr, 12*time.Second)
		if err != nil {
			return fmt.Errorf("smtp dial: %w", err)
		}
		client, err = smtp.NewClient(conn, host)
		if err != nil {
			_ = conn.Close()
			return fmt.Errorf("smtp client: %w", err)
		}
		if ok, _ := client.Extension("STARTTLS"); ok {
			if err := client.StartTLS(tlsCfg); err != nil {
				_ = client.Close()
				return fmt.Errorf("smtp starttls: %w", err)
			}
		}
	}
	defer client.Close()

	if user := strings.TrimSpace(cfg.User); user != "" && cfg.Pass != "" {
		if err := client.Auth(smtp.PlainAuth("", user, cfg.Pass, host)); err != nil {
			return fmt.Errorf("smtp auth: %w", err)
		}
	}
	if err := client.Mail(cleanFrom); err != nil {
		return fmt.Errorf("smtp mail from: %w", err)
	}
	if err := client.Rcpt(cleanTo); err != nil {
		return fmt.Errorf("smtp rcpt to: %w", err)
	}
	wc, err := client.Data()
	if err != nil {
		return fmt.Errorf("smtp data: %w", err)
	}
	if _, err := wc.Write(msg); err != nil {
		_ = wc.Close()
		return fmt.Errorf("smtp write: %w", err)
	}
	if err := wc.Close(); err != nil {
		return fmt.Errorf("smtp close data: %w", err)
	}
	return client.Quit()
}
