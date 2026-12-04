# Krav — rimfrost-framework-folkbokford-adapter

## Funktionella krav

### FR-01 — Inga personnummer i loggen

- **FR-01.1** `FolkbokfordAdapter` ska inte logga personnummer. Felmeddelandet ska bara säga att folkbokföringsinformation saknas eller att anropet misslyckades. (DBG-FR-11.1, FKPOC-1581)
- **FR-01.2** Undantaget som kastas vidare (`FolkbokfordException`) ska inte heller innehålla personnumret. (DBG-FR-11.2, FKPOC-1581)

Verifieras av `FolkbokfordAdapterLoggingTest` för alla felvägar: 400, 404, 500, 503, deserialiseringsfel, mappningsfel och anslutningsfel.

Personnumret ligger i URL:en (`GET /folkbokforing/{persnr}`). Apache HttpClient (`org.apache.hc`) och Jersey loggar request-raden på DEBUG, så de kategorierna får inte köras på DEBUG i produktion.
