# Warehouse Repository (`warehouse/repository`)

## Szerepkör

A `warehouse` modul Spring Data JPA adathozzáférési rétege a `warehouses` tábla eléréséhez.

## Komponensek

| Interfész | Alaptípus | Egyedi műveletek |
| :--- | :--- | :--- |
| `WarehouseRepository` | `JpaRepository<Warehouse, Long>` | `findByCode(String)` – raktár keresése egyedi kód alapján (`Optional<Warehouse>`).<br>`existsByCode(String)` – raktárkód foglaltságának ellenőrzése. |

## Invariánsok és korlátozások

- **Kódformátum:** A `findByCode` és `existsByCode` hívóinak nagybetűsített, trimmelt kódot kell átadniuk, mivel a `warehouses.code` oszlop nagybetűs normalizált értékeket tárol.
- **Konkurens egyediség-ellenőrzés:** Az `existsByCode` előszűrésre szolgál; párhuzamos beszúrásoknál a végső egyediséget a `warehouses.code` adatbázis-szintű `UNIQUE` megszorítása garantálja.
- **Hiányzó rekord kezelése:** A `findByCode` `Optional<Warehouse>` visszatérési értékkel kényszeríti a nem létező rekord explicit kezelését a hívó rétegben.
