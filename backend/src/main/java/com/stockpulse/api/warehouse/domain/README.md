# Warehouse Domain (`warehouse/domain`)

## Szerepkör

A `warehouse` modul domain rétege. A raktárak törzsadat-modelljét és állapotmódosító műveleteit biztosítja önálló bounded contextként.

## Komponensek

| Osztály | Leképezés / Szerep |
| :--- | :--- |
| `Warehouse` | A `warehouses` tábla JPA entitása (`id`, `code`, `name`, `address`, `isActive`, `createdAt`, `updatedAt`). Az `updateDetails(String, String, boolean)` metódus frissíti a módosítható törzsadatokat és az `updatedAt` időbélyeget. |

## Invariánsok és korlátozások

- **Kódnormalizáció és megváltoztathatatlanság:** A `Warehouse` konstruktor a `code` mezőt `trim().toUpperCase(Locale.ROOT)` formátumra normalizálja, összhangban a `warehouses.code` adatbázis `CHECK (code = UPPER(code))` szabályával. A `code` utólagos módosítására nincs setter vagy domain metódus.
- **Azonosító-generálás:** Az elsődleges kulcs `GenerationType.IDENTITY` stratégiával a PostgreSQL `GENERATED ALWAYS AS IDENTITY` oszlopára támaszkodik.
- **Időbélyegek:** A `createdAt` (`updatable = false`) és `updatedAt` mezők `java.time.Instant` (UTC) típusúak, a `TIMESTAMPTZ` oszlopokra leképezve.
- **Konstruktor-láthatóság:** A JPA által igényelt paraméter nélküli konstruktor `protected`; új entitás létrehozása a kötelező mezőket váró publikus konstruktoron keresztül történik.
