# Common Security (`common/security`)

## Szerepkör

Az alkalmazás globális Spring Security, CORS és jelszó-hash konfigurációját biztosítja. Meghatározza a stateless HTTP biztonsági szűrőláncot, a publikus és hitelesített végpontok határát, valamint a frontend klienssel való cross-origin kommunikáció szabályait.

## Komponensek

### `SecurityConfig`

`@Configuration` és `@EnableWebSecurity` annotációval ellátott konfigurációs osztály, amely három Spring beant regisztrál:

| Bean | Típus | Felelősség |
| :--- | :--- | :--- |
| `securityFilterChain` | `SecurityFilterChain` | HTTP biztonsági lánc összeállítása: `csrf`, `httpBasic` és `formLogin` letiltása, `cors` engedélyezése alapértelmezett `CorsConfigurationSource` bean alapján, `SessionCreationPolicy.STATELESS` beállítása és végpont-szintű hozzáférési szabályok alkalmazása. |
| `corsConfigurationSource` | `CorsConfigurationSource` | `UrlBasedCorsConfigurationSource` létrehozása a `/**` útvonalra. Engedélyezett origin: `http://localhost:5173`; metódusok: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`; kérésfejlécek: `Authorization`, `Content-Type`, `Idempotency-Key`, `X-XSRF-TOKEN`; válaszfejlécek (`exposedHeaders`): `X-Permissions-Version`, `X-Request-Id`; `allowCredentials = true`. |
| `passwordEncoder` | `PasswordEncoder` | `BCryptPasswordEncoder` példányt biztosít a jelszavak egyirányú hash-eléséhez és ellenőrzéséhez. |

## Invariánsok és korlátozások

- **Stateless működés:** A `SessionCreationPolicy.STATELESS` miatt a Spring Security nem hoz létre és nem használ szerveroldali `HttpSession`-t.
- **Alapértelmezett tiltás (deny-by-default):** Kizárólag a `/api/v1/auth/**` és `/actuator/health` útvonalak érhetők el hitelesítés nélkül (`permitAll()`); minden más végpont hitelesített kontextust (`authenticated()`) követel meg.
- **CORS és hitelesítő adatok:** Az `allowCredentials = true` beállítás miatt az `allowedOrigins` nem tartalmazhat `*` wildcard értéket; minden engedélyezett origin explicit felsorolást igényel.
- **Kliensoldalon olvasható egyedi fejlécek:** A böngésző JavaScript kódja cross-origin válaszokból kizárólag a szabványos CORS-safelisted fejléceken túl az `exposedHeaders` listában szereplő (`X-Permissions-Version`, `X-Request-Id`) fejléceket olvashatja ki.
- **CSRF konfiguráció:** A CSRF védelem jelenleg le van tiltva; cookie-alapú állapotmódosító végpontok bevezetése esetén a CSRF védelem és az `X-XSRF-TOKEN` kezelésének megfelelő felülvizsgálata szükséges.
