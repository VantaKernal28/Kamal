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

const (
	SupportEmail = "kamalmusic.support@gmail.com"
	LogoURL      = "https://raw.githubusercontent.com/VantaKernal28/Kamal/main/Logo.png"
)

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
	badge := "NEW SIGN-IN"
	heading := "Welcome back to Kamal, " + safeName
	lead := "We noticed a fresh sign-in to your Kamal account. Your sessions and preferences are ready where you left them."
	if isSignUp {
		badge = "NEW ACCOUNT CREATED"
		heading = "Welcome to Kamal, " + safeName
		lead = "Your Kamal profile is ready. Step into an ad-free, lavender-crafted YouTube Music and Spotify listening experience."
	}

	return fmt.Sprintf(`<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
<body style="margin:0;padding:36px 16px;background-color:#090612;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#F5F3FF;">
  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:540px;margin:0 auto;background-color:#120D22;border:1px solid #322656;border-radius:24px;overflow:hidden;">
    <tr>
      <td style="padding:36px 32px 24px;text-align:center;background:radial-gradient(circle at 50%% 20%%,#2D1B59 0%%,#120D22 75%%);border-bottom:1px solid #261D42;">
        <img src="%s" alt="Kamal" width="168" style="display:block;margin:0 auto 14px;max-width:168px;height:auto;" />
        <span style="display:inline-block;padding:5px 14px;border-radius:999px;background-color:#221840;border:1px solid #4A3880;font-size:10.5px;font-weight:700;letter-spacing:1.6px;color:#C4B5FD;">%s</span>
      </td>
    </tr>
    <tr>
      <td style="padding:30px 32px 24px;">
        <h1 style="margin:0 0 12px;font-size:24px;line-height:1.3;font-weight:700;color:#FFFFFF;">%s</h1>
        <p style="margin:0 0 22px;font-size:15px;line-height:1.65;color:#C8C0DF;">%s</p>
        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="margin-bottom:22px;background-color:#19122E;border:1px solid #2E234E;border-radius:16px;">
          <tr>
            <td style="padding:16px 18px;font-size:13px;line-height:1.7;color:#B5ACCF;">
              <div><strong style="color:#EDE9FE;">Account Email:</strong> <span style="color:#FFFFFF;">%s</span></div>
              <div><strong style="color:#EDE9FE;">Kamal Support Email:</strong> <a href="mailto:%s" style="color:#C4B5FD;text-decoration:none;">%s</a></div>
            </td>
          </tr>
        </table>
        <div style="padding:15px 18px;border-radius:14px;background-color:#1A1330;border:1px solid #3A2C63;font-size:12.5px;line-height:1.6;color:#B5ACCF;">
          <div style="font-size:11px;font-weight:700;letter-spacing:1.3px;text-transform:uppercase;color:#C4B5FD;margin-bottom:6px;">Developer Notice &amp; Restrictions</div>
          Kamal is currently under active development. Any attempt to reverse-engineer or modify this application to bypass upstream provider restrictions is strictly prohibited.
        </div>
      </td>
    </tr>
    <tr>
      <td style="padding:20px 32px 28px;background-color:#0E0A1A;border-top:1px solid #261D42;font-size:12px;line-height:1.65;color:#8E84AA;">
        <div>If this sign-in wasn&rsquo;t made by you, please secure your device and contact Kamal Support immediately at <a href="mailto:%s" style="color:#C4B5FD;text-decoration:none;">%s</a>.</div>
        <div style="margin-top:10px;color:#6E648C;">&copy; Kamal &middot; Independent Third-Party Music Client &middot; Not affiliated with Google LLC, YouTube Music, or Spotify AB.</div>
      </td>
    </tr>
  </table>
</body>
</html>`, LogoURL, badge, heading, lead, safeEmail, SupportEmail, SupportEmail, SupportEmail, SupportEmail)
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
