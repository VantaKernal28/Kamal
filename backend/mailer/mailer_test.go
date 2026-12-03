package mailer

import (
	"strings"
	"testing"
)

func TestValidateRecipientRejectsHeaderInjection(t *testing.T) {
	if _, err := ValidateRecipient("user@example.com\r\nBcc:evil@example.com"); err == nil {
		t.Fatal("expected header injection to be rejected")
	}
	if _, err := ValidateRecipient("not-an-email"); err == nil {
		t.Fatal("expected invalid email to be rejected")
	}
	got, err := ValidateRecipient("  Listener@Example.com ")
	if err != nil {
		t.Fatalf("unexpected error: %v", err)
	}
	if got != "Listener@Example.com" {
		t.Fatalf("unexpected address %q", got)
	}
}

func TestBuildMessageEscapesAndSelectsSubject(t *testing.T) {
	subj, raw, err := BuildMessage("noreply@example.com", "alice@example.com", "<Alice>", "signup")
	if err != nil {
		t.Fatalf("BuildMessage failed: %v", err)
	}
	if subj != "Welcome to Kamal" {
		t.Fatalf("expected signup subject, got %q", subj)
	}
	body := string(raw)
	if strings.Contains(body, "<Alice>") {
		t.Fatal("expected HTML escaping on display name")
	}
	if !strings.Contains(body, "Welcome to Kamal, &lt;Alice&gt;") {
		t.Fatal("expected escaped welcome heading")
	}
	if !strings.Contains(body, SupportEmail) {
		t.Fatal("expected support email in body")
	}

	loginSubj, loginRaw, err := BuildMessage("noreply@example.com", "alice@example.com", "Alice", "login")
	if err != nil {
		t.Fatalf("BuildMessage login failed: %v", err)
	}
	if loginSubj != "Welcome back to Kamal" {
		t.Fatalf("expected login subject, got %q", loginSubj)
	}
	if !strings.Contains(string(loginRaw), "Welcome back to Kamal, Alice") {
		t.Fatal("expected welcome back heading")
	}
}

func TestAuthorizeToken(t *testing.T) {
	cfg := Config{Token: "secret-123"}
	if cfg.Authorize("wrong") {
		t.Fatal("wrong token should fail")
	}
	if !cfg.Authorize("secret-123") {
		t.Fatal("matching token should pass")
	}
}
