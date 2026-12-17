# Identity Domain (`identity/domain`)

## Szerepkör

Az `identity` modul domain rétege. Tartalmazza a felhasználók, raktárszintű szerepkörök és refresh tokenek JPA entitásait, valamint a jogosultsági modell enum típusait.

## Komponensek

| Osztály / Enum | Leképezés / Szerep |
| :--- | :--- |
| `Permission` | Finomszemcsés jogosultság-enum stabil string azonosítóval (`code()`), pl. `inventory:read`, `inventory:move`, `orders:approve`. |
| `WarehouseRole` | Raktárszintű szerepkörök (`VIEWER`, `OPERATOR`, `MANAGER`), amelyek kód-szinten rendelik hozzá a jogosultságok (`Set<Permission>`) halmazát. |
| `User` | A `users` tábla entitása. Tárolja a normalizált e-mail címet, jelszó-hasht, aktív státuszt, globális admin jelzőt, elsődleges raktár azonosítót és a `permissionsVersion` számlálót. Domain műveletek: `bumpPermissionsVersion()`, `setActive(boolean)`. |
| `UserWarehouseRole` | A `user_warehouse_roles` tábla entitása összetett `(user_id, warehouse_id)` kulccsal (`@IdClass(UserWarehouseRoleId.class)`) és `WarehouseRole` mezővel (`changeRole(WarehouseRole)`). |
| `UserWarehouseRoleId` | A `UserWarehouseRole` entitás `Serializable` összetett elsődleges kulcs osztálya (`userId`, `warehouseId`, `equals`/`hashCode`). |
| `RefreshToken` | A `refresh_tokens` tábla entitása token-család (`familyId`) és rotációs lánc (`replacedById`) támogatással. Domain műveletek: `isRevoked()`, `isExpired(Instant)`, `markRotated(Long, Instant)`, `revoke(String, Instant)`. |

## Invariánsok és korlátozások

- **E-mail normalizáció:** A `User` konstruktor `trim().toLowerCase(Locale.ROOT)` normalizálást alkalmaz, összhangban a `users.email` adatbázis `CHECK` megszorításával.
- **Jogosultság-verziózás:** Jogosultság- vagy szerepkörváltáskor a `User.bumpPermissionsVersion()` növeli a `permissionsVersion` értékét és frissíti az `updatedAt` időbélyeget.
- **Token-rotáció és visszavonás:** A `RefreshToken.markRotated(replacementId, now)` egyszerre állítja be a `revokedAt`, `revokedReason = "ROTATED"`, `replacedById` és `lastUsedAt` mezőket. Az `isExpired(now)` a token (`expiresAt`) és a teljes család (`familyExpiresAt`) lejáratát is ellenőrzi.
- **Modulhatár és perzisztencia-konvenciók:** Más modulok entitásaira azonosítóval (`Long primaryWarehouseId`, `Long warehouseId`) hivatkozik közvetlen JPA-kapcsolat helyett. Az enum mezők `EnumType.STRING` leképezésűek, az időbélyegek `java.time.Instant` (UTC) típusúak, a JPA által igényelt paraméter nélküli konstruktorok `protected` láthatóságúak.
