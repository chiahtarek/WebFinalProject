# Stayfield

Stayfield is a local rental marketplace built with React, Spring Boot, and MySQL. Guests and hosts can book and review eligible stays. Hosts can also publish listings and see incoming reservations.

## Run locally

Requirements are Docker and Docker Compose. Run from the repository root.

```sh
cp .env.example .env
docker compose up --build backend frontend
```

Open [Stayfield](http://localhost:3000). Register as an **Owner** to publish properties. Register a second account or use a separate browser profile to book one of those properties. The database starts empty. Compose stores its data in the existing `mysql-data` volume.

### Address lookup and maps

Set `APP_GEOCODING_URL` to an approved Nominatim service and `APP_GEOCODING_USER_AGENT` to an identifier for your application in `.env`. Address-based listing creation, address changes, and manual preferred locations require this configuration. Browser geolocation and search of previously saved listings work with saved coordinates. For manually entered property addresses, use the full street name and house number. Include city and region when entering an ambiguous preferred location.

If you deliberately opt into the public OSMF endpoint for low-volume local use, review its policy first and use the sample settings in `.env.example` with your own contact information. The app sends user-triggered lookups with a process-wide limit of one request per second, keeps a persistent cache, and omits unit numbers from requests. Use a provider appropriate for confidential locations or higher volume. [Public Nominatim usage policy](https://operations.osmfoundation.org/policies/nominatim/)

Interactive maps use OpenStreetMap tiles by default. When using a different tile provider, set both `VITE_MAP_TILE_URL` and `VITE_MAP_ATTRIBUTION` in `.env`, then rebuild the frontend. [OpenStreetMap tile usage policy](https://operations.osmfoundation.org/policies/tiles/)

### Google sign-in

Create a Google OAuth web application and register the exact redirect URI for the browser URL you use.

```text
http://localhost:3000/login/oauth2/code/google
```

Set `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_ID` and `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_SECRET` in `.env` and recreate the backend. The Google button appears after client configuration. The first sign-in prompts the user for their account type. If that email is already registered, use the original sign-in method. [Google OpenID Connect setup](https://developers.google.com/identity/openid-connect/openid-connect)

## Development checks

```sh
mvn -f backend/pom.xml test
npm ci --prefix frontend
npm run --prefix frontend build
npm run --prefix frontend lint
```

The backend API tests use isolated H2 with the Flyway schema by default, a fixed clock, and a test geocoder. To develop the frontend against the Compose backend, run `npm run --prefix frontend dev`. If testing Google through Vite, register `http://localhost:5173/login/oauth2/code/google` as an additional redirect URI.

The local stack uses loopback ports and development MySQL credentials. Photo links use HTTPS, prices default to BRL, and check-in, cancellation, and review eligibility use the listing’s time zone.
