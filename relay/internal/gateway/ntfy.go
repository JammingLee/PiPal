package gateway

import (
	"context"
	"fmt"
	"io"
	"net/http"
	"net/netip"
	"net/url"
	"strings"
)

// NtfySender sends a wake to a phone's UnifiedPush endpoint served by ntfy:
// a plain HTTP POST to the endpoint URL with the message body "wake".
type NtfySender struct {
	// Client is the HTTP client to use; http.DefaultClient when nil.
	Client *http.Client
	// Local, when set (e.g. http://127.0.0.1:2586), is the base URL used to
	// reach the ntfy server instead of the endpoint URL's scheme and host:
	// the gateway and ntfy share a network namespace, and the public
	// Tailscale address may not be reachable from inside it.
	Local string
}

// Send posts the wake to t.Token (the UnifiedPush endpoint URL). A 2xx is
// nil; 404/410 means the endpoint is gone; anything else is an error.
func (n *NtfySender) Send(ctx context.Context, t Target) error {
	client := n.Client
	if client == nil {
		client = http.DefaultClient
	}
	target := t.Token
	if n.Local != "" {
		if u, err := url.Parse(t.Token); err == nil {
			// Only private/local ntfy hosts are rewritten; an external
			// endpoint (e.g. ntfy.sh) is reached as given.
			addr, err := netip.ParseAddr(u.Hostname())
			local := err == nil && (addr.IsPrivate() || addr.IsLoopback() || addr.IsLinkLocalUnicast())
			if local || u.Hostname() == "localhost" {
				if base, err := url.Parse(n.Local); err == nil {
					u.Scheme, u.Host = base.Scheme, base.Host
					target = u.String()
				}
			}
		}
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, target, strings.NewReader("wake"))
	if err != nil {
		return err
	}
	req.Header.Set("Content-Type", "text/plain; charset=utf-8")
	req.Header.Set("User-Agent", "pirc-gateway")
	resp, err := client.Do(req)
	if err != nil {
		return err
	}
	defer resp.Body.Close()
	_, _ = io.Copy(io.Discard, io.LimitReader(resp.Body, 64<<10))
	switch {
	case resp.StatusCode >= 200 && resp.StatusCode < 300:
		return nil
	case resp.StatusCode == http.StatusNotFound || resp.StatusCode == http.StatusGone:
		return errGone
	default:
		return fmt.Errorf("ntfy answered %d", resp.StatusCode)
	}
}

// checkEndpoint says what is wrong with a UnifiedPush endpoint URL, if anything.
func checkEndpoint(token string) string {
	if token == "" || len(token) > 512 {
		return "a UnifiedPush endpoint is needed"
	}
	u, err := url.Parse(token)
	if err != nil || (u.Scheme != "http" && u.Scheme != "https") || u.Host == "" {
		return "a UnifiedPush endpoint must be an http(s) URL"
	}
	return ""
}
