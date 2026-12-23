# Identity Service (`identity/service`)

## Szerepkör

Az `identity` modul üzleti logikai, jogosultság-ellenőrzési és kriptográfiai rétege. A hitelesítési munkafolyamatokat (bejelentkezés, refresh token rotáció, kijelentkezés), a token-család alapú session-életciklus kezelést, a refresh tokenek kriptográfiai generálását és hashelését, valamint az adatbázis-alapú jogosultság-feloldást és hozzáférés-ellenőrzést valósítja meg.

## Komponensek

| Osztály / Record | Típus | Felelősség |
| :--- | :--- | :--- |
| `AuthService` | `@Service` | A `login`, `refresh` és `logout` műveletek koordinálása: jelszó-ellenőrzés, JWT access token kibocsátás, refresh token rotáció, újrafelhasználás-detektálás (`REUSE_DETECTED`) és token-család szintű visszavonás. |
| `PermissionService` | `@Service` | Adatbázis-alapú felhasználói profil- és jogosultság-lekérdezés (`getCurrentUserSummary`, `getPermissionForUser`), valamint raktárszintű (`requirePermission`) és globális admin (`requireGlobalAdmin`) hozzáférés-ellenőrzés. |
| `RefreshTokenCrypto` | `@Component` | Kriptográfiailag biztonságos (`SecureRandom`, 32 bájt) nyers refresh tokenek generálása padding nélküli Base64URL formátumban, valamint determinisztikus SHA-256 hexadecimális hash számítása. |
| `AuthResult` | `record` | Belső eredményobjektum, amely szétválasztja a kliensnek visszaadott JSON payloadot (`AuthResponse`) és a HTTP-only cookie-ban átadandó nyers refresh tokent (`rawRefreshToken`). |

## Invariánsok és korlátozások

- **TTL konfiguráció validáció:** Az `AuthService` konstruktora indításkor ellenőrzi, hogy `refreshTokenDays > 0`, `familyMaxDays > 0` és `refreshTokenDays <= familyMaxDays`; érvénytelen konfiguráció esetén `IllegalArgumentException` kivételt dob.
- **Tranzakciókezelés visszavonáskor:** A `refresh` metódus `@Transactional(noRollbackFor = ApiException.class)` annotációval fut, így a `TOKEN_REUSE_DETECTED`, `REFRESH_TOKEN_EXPIRED` és `USER_INACTIVE` ágakon elvégzett visszavonások (`revokeFamily`, `revoke`) a `401 Unauthorized` kivétel dobása ellenére is commitálódnak.
- **Konkurens rotáció elleni védelem:** A `refresh` a `RefreshTokenRepository.findByTokenHashForUpdate(...)` hívással (`PESSIMISTIC_WRITE` sorzárral) kéri le a tokent, megakadályozva a párhuzamos refresh kérések közötti versenyhelyzetet.
- **Token-család élettartam korlát (`expiresAt <= familyExpiresAt`):** Rotációkor az új token lejárata `min(now + refreshTokenDays, existing.familyExpiresAt)`, így a session abszolút élettartama ismételt frissítésekkel sem hosszabbítható a család eredeti lejáratán túlra.
- **Nyers tokenek nem kerülnek adatbázisba:** A `refresh_tokens.token_hash` mező kizárólag a `RefreshTokenCrypto.sha256Hex(...)` kimenetét tárolja; a nyers token csak az `AuthResult` visszatérési értékében jelenik meg.
- **Adatbázis mint egyetlen jogosultsági igazságforrás:** A `PermissionService` minden művelete `@Transactional(readOnly = true)` alatt közvetlenül a `UserRepository`-ból és a `UserWarehouseRoleRepository`-ból ellenőrzi az aktív státuszt, a `globalAdmin` jelzőt és a raktár-szerepköröket; JWT claim-ekre nem támaszkodik.
- **Fail-closed jogosultság-ellenőrzés:** Hiányzó principal, nem létező vagy inaktív felhasználó esetén `401 Unauthorized`, hiányzó `warehouseId`, nem admin státusz vagy hiányzó `Permission` esetén `403 Forbidden` (`ApiException`) dobódik. A `getPermissionForUser` raktáranként ábécésorrendbe rendezett (`sorted()`) jogosultságkód-listát ad vissza.
- **Bemeneti adatok normalizálása és idempotens kijelentkezés:** A bejelentkezési e-mail `trim().toLowerCase(Locale.ROOT)` normalizáláson esik át; a `userAgent` (max. 512) és `ipAddress` (max. 45) metaadatok csonkolódnak; a `logout` üres vagy ismeretlen token esetén hiba nélkül tér vissza.
