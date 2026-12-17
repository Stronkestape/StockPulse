# Common Error (`common/error`)

## Szerepkör

Az alkalmazás egységes, központi hibakezelési rétege. Minden üzleti, validációs, konkurencia- és váratlan kivételt szabványos RFC 9457 `ProblemDetail` (`application/problem+json`) HTTP válasszá alakít.

## Komponensek

| Osztály | Típus | Felelősség |
| :--- | :--- | :--- |
| `ApiException` | `RuntimeException` alosztály | Üzleti és alkalmazásszintű hibák egységes kivételtípusa. Hordozza a válasz HTTP státuszkódját (`HttpStatus`), a géppel feldolgozható hibakódot (`errorCode`) és az emberi olvasásra szánt hibaüzenetet (`message`). |
| `GlobalExceptionHandler` | `@RestControllerAdvice` | Központi kivételkezelő, amely a kontrollerekből és a szolgáltatásrétegből kikerülő kivételeket `ProblemDetail` válasszá képezi le. |

### Kivétel-leképezési táblázat (`GlobalExceptionHandler`)

| Kivétel | HTTP státusz | `code` tulajdonság | További mezők / viselkedés |
| :--- | :--- | :--- | :--- |
| `ApiException` | `ex.getHttpStatus()` | `ex.getErrorCode()` | `detail` = `ex.getMessage()`. |
| `MethodArgumentNotValidException` | `422 Unprocessable Content` (`HttpStatus.UNPROCESSABLE_CONTENT`) | `VALIDATION_ERROR` | `detail` = `"Validation failed"`; `errors` = `Map<String, String>` mezőnév → első validációs hibaüzenet. |
| `ObjectOptimisticLockingFailureException` | `409 Conflict` (`HttpStatus.CONFLICT`) | `OPTIMISTIC_LOCK_CONFLICT` | `detail` = `"The resource was modified by another request. Please reload and retry."`. |
| `Exception` (fallback) | `500 Internal Server Error` (`HttpStatus.INTERNAL_SERVER_ERROR`) | `INTERNAL_ERROR` | Teljes kivétel naplózása SLF4J `ERROR` szinten; a kliens csak generikus üzenetet kap (`"An unexpected error occurred."`). |

## Invariánsok és korlátozások

- **Unchecked kivétel és tranzakció-visszagörgetés:** Az `ApiException` a `RuntimeException` osztályból származik, így a Spring `@Transactional` alapértelmezett szabálya szerint kiváltáskor automatikusan rollbacket indít.
- **Belső hibainformációk elrejtése:** A catch-all `handleUnexpected(Exception)` soha nem adja vissza a kivétel üzenetét vagy stack trace-ét a HTTP válaszban; a diagnosztikai adatok kizárólag a szerveroldali naplóba kerülnek.
- **Determinisztikus validációs hibalista:** A `handleValidation` `LinkedHashMap` struktúrát és `putIfAbsent` műveletet használ, így megőrzi a mezőhibák sorrendjét, és mezőnként legfeljebb egy hibaüzenetet (az elsőt) ad vissza.
- **Egységes hibaszerződés:** Minden `ProblemDetail` válasz tartalmazza a géppel feldolgozható `code` extension property-t, amelyre a kliensek stabilan támaszkodhatnak a lokalizálható vagy szöveges `detail` mező helyett.
