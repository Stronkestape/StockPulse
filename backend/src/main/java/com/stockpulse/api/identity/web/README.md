# Identity Web (`identity/web`)

## Szerepkör

Az `identity` modul HTTP REST rétege. A hitelesítési végpontok (`/api/v1/auth/**`), a bejelentkezett felhasználó profil- és jogosultság-lekérdezése (`/api/v1/me/**`), a cookie- és double-submit CSRF-kezelés, valamint a kérés/válasz DTO-k tartoznak ide.

## Komponensek

### Kontrollerek

| Osztály | Útvonal | Végpontok és felelősség |
| :--- | :--- | :--- |
| `AuthController` | `/api/v1/auth` | `POST /login` (`AuthResponse`), `POST /refresh` (`AuthResponse`), `POST /logout` (`204 No Content`). Delegálja a munkafolyamatot az `AuthService`-nek, kezeli a `sp_refresh_token` és `XSRF-TOKEN` cookie-kat, valamint a double-submit CSRF ellenőrzést. |
| `MeController` | `/api/v1/me` | `GET /api/v1/me` (`UserSummary`) és `GET /api/v1/me/permissions` (`PermissionResponse`). Az `@AuthenticationPrincipal AuthenticatedUser` azonosítója alapján a `PermissionService`-ből szolgálja ki az aktuális felhasználó adatait és raktárszintű jogosultságait. |

### DTO-k (`identity/web/dto`)

| Record | Mezők / Validáció | Szerep |
| :--- | :--- | :--- |
| `LoginRequest` | `email` (`@NotBlank`, `@Email`, `@Size(max = 255)`), `password` (`@NotBlank`, `@Size(max = 128)`) | Bejelentkezési kérés payload (`@Valid` ellenőrzéssel). |
| `AuthResponse` | `accessToken`, `user` (`UserSummary`) | A `/login` és `/refresh` végpontok JSON válaszmodellje. |
| `UserSummary` | `id`, `email`, `fullName`, `globalAdmin`, `primaryWarehouseId` | Felhasználói összefoglaló DTO; a `UserSummary.from(User)` factory metódussal képezhető le a domain entitásból. |
| `PermissionResponse` | `permissionsVersion`, `globalAdmin`, `warehousePermissions` (`Map<Long, List<String>>`) | A kliensoldali jogosultság-állapot és verziószám válaszmodellje. |

## Invariánsok és korlátozások

- **Cookie-attribútumok és hatókör:** A `sp_refresh_token` cookie `HttpOnly`, `SameSite=Lax`, `Path=/api/v1/auth` beállítással, az `XSRF-TOKEN` cookie `HttpOnly=false`, `SameSite=Lax`, `Path=/` beállítással jön létre. Mindkettő `Secure` jelzőjét az `app.jwt.cookie-secure`, élettartamát az `app.jwt.refresh-token-days` konfiguráció határozza meg.
- **Double-submit CSRF védelem:** A `POST /refresh` minden esetben, a `POST /logout` pedig nem üres `sp_refresh_token` cookie jelenlétében megköveteli, hogy az `XSRF-TOKEN` cookie és az `X-XSRF-TOKEN` kérésfejléc jelen legyen és konstans idejű összehasonlítással (`MessageDigest.isEqual`) egyezzen; eltérés esetén `403 Forbidden` (`CSRF_INVALID`) választ ad.
- **Gyorsítótárazás tiltása:** A `/login` és `/refresh` válaszok `Cache-Control: no-store` fejlécet kapnak, hogy access token ne kerülhessen köztes vagy böngésző cache-be.
- **Automatikus cookie-törlés hiba és kijelentkezés esetén:** Sikertelen `/refresh` esetén, ha az `ApiException` státusza `401 Unauthorized`, a kontroller `maxAge=0` értékkel törli mindkét auth cookie-t a kivétel továbbdobása előtt; a `/logout` minden esetben törli a cookie-kat.
- **Rétegelválasztás:** A kontrollerek nem tartalmaznak adatbázis- vagy domain-logikát, kizárólag HTTP-specifikus feladatokat (validáció, cookie, fejlécek, principal átadás) látnak el.
