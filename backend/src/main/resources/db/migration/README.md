# Adatbázis migrációk (`db/migration`)

## Szerepkör

A PostgreSQL séma verziókövetett Flyway migrációs szkriptjei. A sémaállapotot a `flyway_schema_history` tábla tartja nyilván; alkalmazásinduláskor a függőben lévő `V<verzió>__<leírás>.sql` fájlok sorrendben futnak le.

## Komponensek

| Fájl | Tartalom |
| :--- | :--- |
| `V1__identity_schema.sql` | Alap azonosítási, raktár- és jogosultsági séma: `warehouses`, `users`, `user_warehouse_roles`, `refresh_tokens`. |
| `V2__inventory_orders_schema.sql` | Üzleti törzsadat-, készlet-, rendelés- és idempotencia-séma: `partners`, `products`, `stock_levels`, `orders`, `order_items`, `stock_movements`, `idempotency_keys`, valamint az append-only trigger függvény (`prevent_stock_movement_modification`). |

## Invariánsok és korlátozások

- **Migrációk megváltoztathatatlansága:** Lefuttatott migrációs fájl nem módosítható; minden sémaváltozás új verziószámú `V<n>__*.sql` fájlban jelenik meg.
- **Normalizált azonosítók:** A `warehouses.code` és `products.sku` mezők nagybetűsek (`CHECK (... = UPPER(...))`), a `users.email` kisbetűs (`CHECK (email = LOWER(email))`), a devizakódok hárombetűs ISO formátumúak (`^[A-Z]{3}$`).
- **Részleges egyedi indexek:** A `partners.tax_number` (`uq_partners_tax_number`) és a `products.barcode` (`uq_products_barcode`) opcionális mezők, nem `NULL` értékek esetén egyediek.
- **Készletmozgás-invariánsok:**
  - `chk_stock_movements_delta_sign`: `IN`/`TRANSFER_IN` esetén `delta > 0`, `OUT`/`TRANSFER_OUT` esetén `delta < 0`, `ADJUSTMENT` esetén `delta <> 0`.
  - `chk_stock_movements_transfer_group`: `transfer_group_id` kizárólag `TRANSFER_IN` és `TRANSFER_OUT` rekordokon nem `NULL`.
  - `trg_stock_movements_append_only` (`BEFORE UPDATE OR DELETE`): adatbázis-szinten tiltja a `stock_movements` rekordok módosítását és törlését.
- **Referenciális integritás és optimista zárolás:** A `stock_levels`, `orders`, `order_items` és `stock_movements` táblák törzsadat-hivatkozásai `ON DELETE RESTRICT` szabályúak; a `products` és `orders` táblák `version` oszloppal támogatják az optimista zárolást.
- **Idempotencia-kulcs:** Az `idempotency_keys` tábla összetett `(user_id, idempotency_key)` elsődleges kulccsal különíti el a felhasználónkénti kéréseket, és `expires_at` indexszel támogatja a lejárt bejegyzések takarítását.
