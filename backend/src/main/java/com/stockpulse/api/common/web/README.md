# Common Web (`common/web`)

## Szerepkör

A HTTP kérés-válasz életciklus keresztmetszeti (cross-cutting) webes szűrőit tartalmazó csomag. Jelenleg a kéréskorrelációs azonosító (`X-Request-Id`) kezeléséért és az SLF4J naplózási kontextusba (`MDC`) történő publikálásáért felelős.

## Komponensek

| Osztály | Típus | Felelősség |
| :--- | :--- | :--- |
| `RequestIdFilter` | `@Component`, `OncePerRequestFilter` | Bejövő HTTP kérésekhez korrelációs azonosítót rendel, beállítja az `X-Request-Id` válaszfejlécet, valamint az SLF4J `MDC` kontextusban elérhetővé teszi a `requestId` kulcsot a teljes kérésfeldolgozás idejére. |

### Feldolgozási folyamat (`RequestIdFilter`)

1. Beolvassa a kérés `X-Request-Id` fejlécét.
2. Ha a fejléc nem `null` és nem üres (`!isBlank()`), a levágott (`trim()`) értéket használja; ellenkező esetben új véletlen UUID-t generál (`UUID.randomUUID().toString()`).
3. Elhelyezi az azonosítót az SLF4J `MDC`-ben `"requestId"` kulccsal.
4. Beállítja az `X-Request-Id` fejlécet a `HttpServletResponse`-on még a szűrőlánc továbbadása előtt.
5. `try / finally` blokkban továbbadja a kérést a `FilterChain`-nek, majd a feldolgozás végén eltávolítja a `"requestId"` kulcsot az `MDC`-ből.

## Invariánsok és korlátozások

- **Legmagasabb végrehajtási prioritás (`@Order(Ordered.HIGHEST_PRECEDENCE)`):** A szűrő a Servlet filter lánc elején, a Spring Security és az alkalmazásszintű szűrők előtt fut le, így a hitelesítési hibák és a korai naplóbejegyzések is hordozzák a `requestId` kontextust és az `X-Request-Id` válaszfejlécet.
- **Egyszeri végrehajtás (`OncePerRequestFilter`):** Belső Servlet `FORWARD`, `INCLUDE` vagy `ERROR` dispatch esetén sem fut le többször ugyanarra a HTTP kérésre.
- **Szál-takarítás (`finally { MDC.remove("requestId"); }`):** A Tomcat thread pool szál-újrahasznosítása miatt a `"requestId"` kulcs eltávolítása kivétel esetén is garantált, megelőzve az azonosító átszivárgását a következő, ugyanazon a szálon kiszolgált kérésre.
- **Válaszfejléc beállítása commit előtt:** Az `X-Request-Id` válaszfejléc a `filterChain.doFilter(...)` meghívása előtt kerül beállításra, így akkor is megjelenik a válaszban, ha egy későbbi komponens már commitolja a választ.
- **Szálhatárok:** Az SLF4J `MDC` `ThreadLocal` alapú; aszinkron végrehajtás (pl. `@Async`, külön executor thread) esetén a kontextus nem propagálódik automatikusan a szálhatáron túl.
