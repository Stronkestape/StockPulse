# Common Security (`common/security`)

## Szerepkör

Az alkalmazás globális Spring Security, JWT-alapú hitelesítési, CORS, jelszó-hash és jogosultságverzió-propagációs konfigurációját biztosítja. Meghatározza a stateless HTTP biztonsági szűrőláncot, a Bearer access tokenek kibocsátását és ellenőrzését, az aktív felhasználói állapot kérésenkénti DB-alapú ellenőrzését, a publikus és védett végpontok határát, valamint az RFC 9457 (`application/problem+json`) formátumú biztonsági hibaválaszokat.

## Komponensek

### `AuthenticatedUser`

Immútábilis Java `record` (`userId`, `email`, `globalAdmin`, `permissionsVersion`), amely sikeres JWT-ellenőrzés után a Spring `SecurityContext` principal objektumaként szolgál.

### `JwtService`

`@Service` komponens a HMAC-SHA aláírt JWT access tokenek előállítására és validálására (`app.jwt.secret`, `app.jwt.access-token-minutes` konfigurációs tulajdonságok alapján):

- `generateAccesToken(User)`: JWT-t állít elő `sub` (`userId`), `email`, `adm` (`globalAdmin`), `pv` (`permissionsVersion`), `iat` és `exp` claim-ekkel.
- `parseAccessToken(String)`: ellenőrzi az aláírást és a lejáratot, majd `Optional<AuthenticatedUser>` értéket ad vissza. Hiányzó kötelező claim (`email`, `pv`), érvénytelen aláírás, lejárt vagy hibás formátumú token esetén `Optional.empty()` a visszatérési érték.

### `JwtAuthenticationFilter`

`OncePerRequestFilter` alapú szűrő (a `SecurityConfig`-ban példányosítva), amely az `Authorization: Bearer <token>` fejlécből kinyert tokent a `JwtService.parseAccessToken` metódussal validálja. Érvényes token esetén üres `SecurityContext`-be állít be `UsernamePasswordAuthenticationToken` példányt (`globalAdmin == true` esetén `ROLE_ADMIN` jogosultsággal, egyébként üres authority listával), majd minden esetben továbbadja a kérést a `FilterChain`-nek.

### `PermissionHeaderFilter`

`OncePerRequestFilter` alapú szűrő, amely közvetlenül a `JwtAuthenticationFilter` után fut. Ha a `SecurityContext` tartalmaz `AuthenticatedUser` principalt, a `UserRepository.findActivePermissionsVersionById(userId)` hívással lekéri az adatbázisból a felhasználó aktuális jogosultságverzióját:

- Aktív felhasználó esetén beállítja az `X-Permissions-Version` válaszfejlécet a kliensoldali drift-detektáláshoz.
- Inaktív vagy törölt felhasználó esetén meghívja a `SecurityContextHolder.clearContext()` metódust, így a kérés hitelesítetlenként fut tovább és védett végponton `401 Unauthorized` válasszal elutasításra kerül.

### `SecurityConfig`

`@Configuration` és `@EnableWebSecurity` osztály, amely a `app.cors.allowed-origin` (alapértelmezett: `http://localhost:5173`) paraméterrel konfigurálva három Spring beant regisztrál:

| Bean | Típus | Felelősség |
| :--- | :--- | :--- |
| `securityFilterChain` | `SecurityFilterChain` | Stateless HTTP szűrőlánc összeállítása (`csrf`, `httpBasic`, `formLogin` tiltva; `cors` engedélyezve; `SessionCreationPolicy.STATELESS`). Beállítja a `401 Unauthorized` és `403 Forbidden` `application/problem+json` válaszkezelőket, a végpont-szintű hozzáférési szabályokat, valamint a `JwtAuthenticationFilter`-t a `UsernamePasswordAuthenticationFilter` elé és a `PermissionHeaderFilter`-t a `JwtAuthenticationFilter` után. |
| `corsConfigurationSource` | `CorsConfigurationSource` | `UrlBasedCorsConfigurationSource` a `/**` útvonalra a konfigurált `allowedOrigin` értékkel; metódusok: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`; kérésfejlécek: `Authorization`, `Content-Type`, `Idempotency-Key`, `X-XSRF-TOKEN`; válaszfejlécek (`exposedHeaders`): `X-Permissions-Version`, `X-Request-Id`; `allowCredentials = true`. |
| `passwordEncoder` | `PasswordEncoder` | `BCryptPasswordEncoder` példányt biztosít a jelszavak egyirányú hash-eléséhez és ellenőrzéséhez. |

## Invariánsok és korlátozások

- **Stateless működés:** A `SessionCreationPolicy.STATELESS` miatt a Spring Security nem hoz létre és nem használ szerveroldali `HttpSession`-t.
- **Alapértelmezett tiltás (deny-by-default):** Kizárólag a `GET /actuator/health`, valamint a `POST /api/v1/auth/login`, `/api/v1/auth/refresh` és `/api/v1/auth/logout` végpontok érhetők el hitelesítés nélkül (`permitAll()`); minden más kérés hitelesített kontextust (`authenticated()`) követel meg.
- **Azonnali kizárás inaktiváláskor:** A `PermissionHeaderFilter` minden hitelesített kérésnél ellenőrzi a felhasználó aktív státuszát az adatbázisban, így deaktivált felhasználó érvényes, még le nem járt JWT-vel sem fér hozzá védett végpontokhoz.
- **Dupla szűrőregisztráció elkerülése:** A `JwtAuthenticationFilter` és a `PermissionHeaderFilter` szándékosan nem `@Component` beanek, hanem a `SecurityConfig`-ban példányosított objektumok, így a Servlet konténer nem regisztrálja őket másodszor a Spring Security láncon kívül.
- **Aláírási kulcs követelménye:** A `Keys.hmacShaKeyFor` miatt az `app.jwt.secret` UTF-8 bájthossza legalább 32 bájt (256 bit) kell legyen, különben az alkalmazás indításkor hibával leáll.
- **CORS és egyedi fejlécek:** Az `allowCredentials = true` beállítás miatt az `allowedOrigins` nem tartalmazhat `*` wildcard értéket. Cross-origin válaszokból a böngésző JavaScript kódja a CORS-safelisted fejléceken túl kizárólag az `X-Permissions-Version` és `X-Request-Id` fejléceket olvashatja ki.
