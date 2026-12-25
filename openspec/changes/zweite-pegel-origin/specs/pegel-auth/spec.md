## ADDED Requirements
### Requirement: Zwei vertrauenswürdige Browser-Origins (Q-04, Q-07)
Die private API MUST ausschließlich die beiden konfigurierten Origins für Browserzugriffe freigeben.
#### Scenario: OR-01 Zulässige Origins
- **WHEN** Apps auf der Hosting- oder Proxy-Origin einen Preflight mit Authorization senden
- **THEN** gibt API Gateway die jeweilige Origin zurück und unterstützt weiterhin GET und PUT.
#### Scenario: OR-02 Schutz
- **WHEN** eine fremde Origin anfragt oder ein GET ohne Token erfolgt
- **THEN** fehlt der fremden Origin die Browserfreigabe und der nicht angemeldete Datenabruf bleibt gesperrt.
