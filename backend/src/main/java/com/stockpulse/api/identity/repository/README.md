# Identity Repository (`identity/repository`)

## Szerepkör

Az `identity` modul Spring Data JPA adathozzáférési rétege. A `users`, `refresh_tokens` és `user_warehouse_roles` táblák perzisztencia- és lekérdezési műveleteit biztosítja.

## Komponensek

| Interfész | Alaptípus | Egyedi műveletek |
| :--- | :--- | :--- |
| `UserRepository` | `JpaRepository<User, Long>` | `findByEmail(String)` – felhasználó keresése normalizált e-mail alapján (`Optional<User>`).<br>`existsByEmail(String)` – e-mail foglaltság ellenőrzése. |
| `RefreshTokenRepository` | `JpaRepository<RefreshToken, Long>` | `findByTokenHash(String)` – token keresése hash alapján (`Optional<RefreshToken>`).<br>`revokeFamily(UUID, Instant, String)` – adott `familyId` összes még nem visszavont (`revokedAt IS NULL`) tokenjének tömeges visszavonása JPQL `UPDATE` művelettel. |
| `UserWarehouseRoleRepository` | `JpaRepository<UserWarehouseRole, UserWarehouseRoleId>` | `findAllByUserId(Long)` – felhasználó összes raktárszerepkörének lekérése.<br>`findByUserIdAndWarehouseId(Long, Long)` – adott felhasználó és raktár szerepkör-hozzárendelésének lekérése. |

## Invariánsok és korlátozások

- **Tranzakciós követelmény:** A `RefreshTokenRepository.revokeFamily(...)` `@Modifying` JPQL lekérdezés, ezért kizárólag aktív `@Transactional` kontextusban hívható.
- **Persistence Context konzisztencia:** A `revokeFamily(...)` a `@Modifying(clearAutomatically = true, flushAutomatically = true)` beállítással fut, így a tömeges `UPDATE` előtt kiírja a függőben lévő változásokat, utána pedig üríti az első szintű cache-t az elavult entitásállapotok elkerülésére.
- **Normalizált keresési kulcsok:** A `UserRepository.findByEmail` és `existsByEmail` hívóinak kisbetűsített, trimmelt e-mail címet kell átadniuk a `users.email` tárolási formátumával összhangban.
- **Összetett kulcs kezelése:** A `UserWarehouseRoleRepository` elsődleges kulcs típusa `UserWarehouseRoleId`, amely megegyezik a `UserWarehouseRole` `@IdClass` definíciójával.
