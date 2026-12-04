# Krav — rimfrost-framework-folkbokford-adapter

## Funktionella krav

### DBG-FR-11 — Inga personnummer i loggen

- **DBG-FR-11.1** `FolkbokfordAdapter` ska inte logga personnummer. Felmeddelandet ska bara säga att folkbokföringsinformation saknas eller att anropet misslyckades.
- **DBG-FR-11.2** Undantaget som kastas vidare (`FolkbokfordException`) ska inte heller innehålla personnumret.

Verifieras av `FolkbokfordAdapterLoggingTest` (alla felvägar: 400, 404, 500, 503, mappningsfel och anslutningsfel).
