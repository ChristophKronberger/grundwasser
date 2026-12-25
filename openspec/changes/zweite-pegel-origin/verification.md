## Umgesetzt
- OR-01 – Typecheck und zehn Infrastrukturtests bestanden. Der CloudFormation-Plan ändert ausschließlich CorsConfiguration am bestehenden API Gateway. OPTIONS auf /measurements mit angefragtem GET und PUT sowie authorization und content-type liefert für beide konfigurierten Origins die jeweilige Origin und GET,PUT.
- OR-02 – Derselbe Preflight mit https://untrusted.invalid liefert keine Origin-Freigabe. Unauthentifizierte GET auf /measurements, /well und /stations ergeben HTTP 401.
- Externe Voraussetzung – Der TLS-Handshake der Proxy-Domain scheiterte beim Test. Caddy-Konfiguration und Zertifikat liegen außerhalb des AWS-Stacks.
