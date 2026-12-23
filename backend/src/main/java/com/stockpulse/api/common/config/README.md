# Common Config (`common/config`)

## Szerepkör

Alkalmazásszintű Spring konfigurációs és indítási komponenseket tartalmaz. Jelenleg a fejlesztői és lokális tesztkörnyezetek alapadat-feltöltéséért (seeding) felelős `ApplicationRunner` komponenst foglalja magában.

## Komponensek

### `DevDataSeeder`

`ApplicationRunner` implementáció (`@Component`, `@Profile("!prod")`, `@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")`), amely az alkalmazás elindulásakor egyetlen `@Transactional` kontextusban biztosítja a fejlesztői alapadatok meglétét:

- **Raktárak:** `WH-BP` (*Budapest Központi Raktár*) és `WH-SZF` (*Székesfehérvár Logisztikai Központ*).
- **Demo felhasználók:** `admin@stockpulse.hu` (`globalAdmin = true`, elsődleges raktár: `WH-BP`) és `operator@stockpulse.hu` (`globalAdmin = false`, elsődleges raktár: `WH-SZF`), a konfigurált `PasswordEncoder` segítségével hash-elt jelszóval.
- **Raktár-szerepkörök:** `operator@stockpulse.hu` részére `OPERATOR` szerepkör a `WH-SZF`, illetve `VIEWER` szerepkör a `WH-BP` raktárban.

## Invariánsok és korlátozások

- **Éles környezet kizárása (kettős védelem):** A bean kizárólag akkor regisztrálódik, ha a `prod` profil **nincs** aktív (`@Profile("!prod")`) **és** az `app.seed.enabled=true` tulajdonság explicit módon be van állítva. Alapértelmezett vagy éles konfigurációban a seeder nem fut le.
- **Idempotens végrehajtás:** Minden entitást természetes kulcs alapján keres meg (`findByCode`, `findByEmail`, `findByUserIdAndWarehouseId`), és csak hiány esetén szúr be új rekordot (`orElseGet`). Ismételt újraindítások nem okoznak unique constraint hibát, és nem írják felül a meglévő rekordokat.
- **Atomi futás:** A `run(ApplicationArguments)` metódus `@Transactional` alatt fut, így részleges hiba esetén a teljes seed művelet visszagörgetődik.
