# Recomandări Erasmus Demonstrative

> Aplicație web multi-strat în **Java 21** și **Spring Boot 4.1.2** pentru explorarea echivalărilor 1:1 dintre discipline universitare, calcularea acoperirii ECTS pe destinații partenere și administrarea catalogului de mobilități prin API REST.

*Datele sunt fictive și au rol exclusiv demonstrativ; rezultatele nu reprezintă aprobări Erasmus oficiale și nu înlocuiesc o Learning Agreement individuală.*

---

## Autori și context academic

- **Autori:**
  - **Bîrgovan Mihai-Daniel**
  - **Prigoreanu Alin-Gabriel**
- **Disciplină:** *Dezvoltarea Aplicațiilor Multistrat (Multi-tier Software Development)*
- **Instituție:** Universitatea „Alexandru Ioan Cuza” din Iași — Facultatea de Economie și Administrare a Afacerilor (FEAA), Master *Software Development and Business Information Systems*

---

## Cuprins

1. [Ce face aplicația](#ce-face-aplicația)
2. [Arhitectură și structura proiectului](#arhitectură-și-structura-proiectului)
3. [Reguli de business](#reguli-de-business)
4. [Pornire rapidă](#pornire-rapidă)
5. [Mod persistent și HTTPS local](#mod-persistent-și-https-local)
6. [Date demonstrative](#date-demonstrative)
7. [API REST (`/api/v1`) și colecția Postman](#api-rest-apiv1-și-colecția-postman)
8. [Testare și verificare](#testare-și-verificare)
9. [Documentație de curs și artefacte](#documentație-de-curs-și-artefacte)

---

## Ce face aplicația

Aplicația oferă două moduri de interacțiune peste același strat de servicii și persistență:

1. **Interfață Web (Thymeleaf):**
   - Selectarea în cascadă a profilului studentului (**universitate de origine → facultate → program de licență → an de studiu → an academic → semestru**).
   - Afișarea destinațiilor partenere active ordonate după creditele ECTS acoperite, procentaj și status (`COMPLETĂ`, `PARȚIALĂ`, `FĂRĂ ECHIVALĂRI`).
   - Comparație detaliată materie cu materie între curriculumul de acasă și cel de la universitatea gazdă, împreună cu justificările academice și creditele rămase neacoperite.
2. **API REST JSON (`/api/v1`):**
   - Consultarea catalogului (universități, programe, cursuri, parteneriate, echivalări).
   - Crearea și activarea/dezactivarea parteneriatelor, adăugarea, actualizarea și ștergerea echivalărilor cu validare completă a regulilor de domeniu.
   - Calcularea recomandărilor și a comparației în format JSON.

---

## Arhitectură și structura proiectului

Aplicația respectă o arhitectură multi-strat (**Layered / Multi-tier + DDD Tactical Patterns**):

```mermaid
flowchart TB
    Client["Browser (Thymeleaf UI) / Client HTTP (Postman, RestTemplate)"]
    Web["Presentation Layer: RecommendationController, RecommendationApiController, ErrorAdvice, SecurityHeadersFilter"]
    Services["Business Layer (Interfețe + Impl): RecommendationService, FormOptionsService, CatalogReadService, CatalogWriteService, EquivalenceValidationService, ExchangeAggregateFactory, AuditService"]
    Persistence["Data Access Layer: Spring Data JpaRepository + @EntityGraph + @Query"]
    Domain["Domain Model: Entities, Aggregates, AcademicYear VO (@Convert), Semester Enum, @EntityListeners"]
    DB[("H2 Database (in-memory / file)")]

    Client --> Web
    Web --> Services
    Services --> Persistence
    Services --> Domain
    Persistence --> Domain
    Persistence --> DB
```

### Organizarea pachetelor (`src/main/java/ro/universitate/erasmus`)

| Pachet | Rol |
|---|---|
| `controller` | Controllere MVC (`RecommendationController`) și REST (`RecommendationApiController`), tratare uniformă a erorilor HTML/JSON (`PageErrorAdvice`, `ApiErrorAdvice`, `HtmlErrorController`). |
| `dto` & `dto.api` | Obiecte `record` pentru cereri și răspunsuri (`ProfileRequest`, `CatalogDtos`, `AgreementDtos`, `EquivalenceDtos`, `RecommendationDtos`, `CommonApiDtos`), astfel încât entitățile JPA nu sunt expuse direct în JSON. |
| `service` | Interfețe și implementări pentru calcul (`RecommendationService`), opțiuni formular (`FormOptionsService`), interogare/scriere catalog (`CatalogReadService`, `CatalogWriteService`), validare domeniu (`EquivalenceValidationService`), factory de agregate (`ExchangeAggregateFactory`) și audit (`AuditService`). |
| `entity` | Entități JPA încapsulate cu validări JavaBean (`University`, `Faculty`, `StudyProgram`, `Course`, `ExchangeAgreement`, `CourseEquivalence`), Value Object `AcademicYear` cu `AcademicYearConverter`, enum `Semester` și `EntityAuditListener`. |
| `repository` | Interfețe Spring Data `JpaRepository` cu interogări `@Query` și `@EntityGraph` pentru încărcare fără query-uri N+1 (`spring.jpa.open-in-view=false`). |
| `seed` | Încărcarea datelor demonstrative (`DemoDataLoader`) și verificarea integrității la pornire (`DataIntegrityValidator`). |
| `config` | Configurare Spring (`ApplicationConfig`) și antete HTTP de securitate (`SecurityHeadersFilter`). |

---

## Reguli de business

- **Structura curriculumului:** fiecare selecție semestrială de cursuri din datele demonstrative însumează exact **30 ECTS**.
- **Parteneriate valide:** leagă două programe de studiu din **universități diferite**, sunt unice pe `(programOrigine, programGazdă, anAcademic, semestru)` și necesită cursuri definite în perioada respectivă la ambele programe.
- **Echivalări 1:1:** cursul de origine și cursul gazdă trebuie să aparțină programelor și perioadei parteneriatului și să aibă **același număr de credite ECTS**; fiecare curs poate apărea o singură dată într-un parteneriat.
- **Calculul acoperirii:** sunt numărate doar parteneriatele **active**. Statusul este `COMPLETĂ` doar dacă `coveredEcts == totalEcts` (nu prin rotunjire), `FĂRĂ ECHIVALĂRI` la `0` și `PARȚIALĂ` în rest.
- **Ordonarea destinațiilor:** descrescător după `coveredEcts`, apoi alfabetic după numele universității gazdă și numele programului.

---

## Pornire rapidă

### Cerințe prealabile
- **Java 21** (sau mai nou, ex. JDK 21/25)
- Conexiune la internet la prima rulare pentru descărcarea dependențelor Maven (Maven este inclus prin `./mvnw`)

### Pași de rulare

1. Deschide un terminal în directorul rădăcină al proiectului (lângă `pom.xml`).
2. Verifică versiunea de Java:
   ```bash
   java -version
   ```
3. Pornește aplicația (profilul implicit este `demo`, cu H2 în memorie):
   ```bash
   ./mvnw spring-boot:run
   ```
   Pe Windows:
   ```cmd
   mvnw.cmd spring-boot:run
   ```
4. După apariția mesajului `Started ErasmusDemoApplication`, deschide:
   - **Aplicația Web:** [http://localhost:8080/](http://localhost:8080/)
   - **Consola H2:** [http://localhost:8080/h2-console](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:mem:erasmus`, utilizator: `sa`, parolă goală)

Oprește aplicația oricând cu `Ctrl+C`.

### Construire pachet `.jar` executabil

```bash
./mvnw clean verify
java -jar target/erasmus-demo-0.0.1-SNAPSHOT.jar
```

---

## Mod persistent și HTTPS local

### Păstrarea modificărilor în fișier local H2

Implicit (`demo`), datele se resetează la fiecare repornire. Pentru a păstra modificările făcute prin API în `data/erasmus` (director ignorat de Git):

```bash
SPRING_PROFILES_ACTIVE=demo,persistent ./mvnw spring-boot:run
```

La prima pornire se încarcă catalogul demonstrativ; la pornirile următoare datele existente sunt păstrate (`ddl-auto=update`).

### Pornire cu HTTPS local

```bash
./scripts/run-local-https.sh
```

- Aplicația ascultă pe [https://localhost:8443](https://localhost:8443) folosind un certificat autosemnat generat local (browserul va afișa un avertisment de certificat).
- Pentru HTTPS cu bază persistentă:
  ```bash
  EMP_DATA_PROFILE=persistent ./scripts/run-local-https.sh
  ```
- Opțional poți configura propriul keystore prin `EMP_KEYSTORE_PATH` și `EMP_KEYSTORE_PASSWORD`.
- Pentru Postman cu HTTPS local: setează variabila `baseUrl` la `https://localhost:8443` și dezactivează temporar **Settings → General → SSL certificate verification** (repornește opțiunea când revii la servicii publice).

---

## Date demonstrative

Fiecare selecție de curriculum însumează 30 ECTS. Profilurile de anul 2 sunt definite pentru `2026-2027`, iar profilul de Informatică include și anul 3, semestrul 1, pentru `2027-2028`.

| Profil | Selecție | Destinații și acoperire inițială |
|---|---|---|
| **A** | Dunărea Nouă → Informatică, anul 2, semestrul 1 (`2026-2027`) | Alpină `30/30`; Baltică `22/30`; Centrală `0/30`. Iberică este inactivă și nu apare. |
| **B** | Carpaților → Economie, anul 2, semestrul 2 (`2026-2027`) | Alpină `30/30`; Baltică `26/30`; Centrală `26/30`; Iberică `17/30`. |
| **C** | Dunărea Nouă → Informatică, anul 3, semestrul 1 (`2027-2028`) | Alpină `30/30`; Baltică `22/30`; Centrală `0/30`. Iberică este inactivă și nu apare. |

---

## API REST (`/api/v1`) și colecția Postman

Toate rutele API sunt prefixate cu `/api/v1`. Operațiile de creare returnează `201 Created` și header `Location`; datele invalide returnează `400`, resursele inexistente `404`, iar încălcările regulilor de domeniu `409 Conflict` (cu mesaje în limba română).

| Metodă și adresă | Scop |
|---|---|
| `GET /api/v1/health` | Verifică starea aplicației (`UP`). |
| `GET /api/v1/universities` | Listează universitățile și ID-urile lor. |
| `GET /api/v1/programs?universityId=...&facultyId=...` | Listează programele de studiu (filtre opționale). |
| `GET /api/v1/courses?programId=...` | Listează cursurile unui program (`academicYear`, `semester`, `studyYear` opționale). |
| `GET /api/v1/agreements?homeProgramId=...&academicYear=...&semester=...` | Caută parteneriatele de ieșire. |
| `GET /api/v1/agreements/{id}` | Citește un parteneriat. |
| `POST /api/v1/agreements` | Creează un parteneriat (`homeProgramId`, `hostProgramId`, `academicYear`, `semester`, `active`). |
| `PATCH /api/v1/agreements/{id}/status` | Activează sau dezactivează un parteneriat (`{"active": true/false}`). |
| `GET /api/v1/equivalences?agreementId=...` | Listează echivalările unui parteneriat. |
| `GET /api/v1/equivalences/{id}` | Citește o echivalare. |
| `POST /api/v1/equivalences` | Adaugă o echivalare (`agreementId`, `homeCourseId`, `hostCourseId`, `justification`). |
| `PUT /api/v1/equivalences/{id}` | Actualizează o echivalare existentă. |
| `DELETE /api/v1/equivalences/{id}` | Șterge o echivalare existentă (`204 No Content`). |
| `GET /api/v1/options?...` | Returnează opțiunile în cascadă pentru formular. |
| `GET /api/v1/recommendations?...` | Calculează acoperirea ECTS pentru profilul selectat. |
| `GET /api/v1/recommendations/{agreementId}/comparison?...` | Compară disciplinele pentru un parteneriat activ. |

### Flux ghidat în Postman (22 → 27 → 30 ECTS)

1. Importă în Postman colecția [`docs/erasmus-demo.postman_collection.json`](docs/erasmus-demo.postman_collection.json).
2. Rulează toate cele 12 cereri în ordine pe o bază proaspătă:
   - Cererile `1–7` descoperă automat ID-urile pentru **Profilul A** și parteneriatul cu **Universitatea Baltică**.
   - Cererea `8` confirmă acoperirea inițială de **22/30 ECTS**.
   - Cererile `9–12` adaugă echivalările pentru `INF1-4` (5 ECTS) și `INF1-6` (3 ECTS), urcând acoperirea la **27/30**, apoi la **30/30 ECTS**.
3. O a doua rulare peste aceeași bază va primi corect `409 Conflict` la duplicare (folosește profilul `demo` și repornește aplicația pentru reset).

---

## Testare și verificare

Suita conține **31 de teste automate** organizate pe straturi:

- **Teste unitare de domeniu și servicii:** `RecommendationServiceTest`, `FormOptionsServiceTest`, `CatalogWriteServiceTest`, `ValidatorTest`
- **Teste de persistență JPA (`@DataJpaTest`):** `RepositoryIntegrationTest`
- **Teste Web MVC și securitate (`MockMvc`):** `RecommendationControllerTest`, `RecommendationApiTest`
- **Teste HTTP end-to-end (`RestTemplate` pe port aleator):** `RestTemplateIntegrationTest`

Rulează verificarea completă:

```bash
./mvnw clean verify
```

---

## Documentație de curs și artefacte

- [`docs/sprint1-domain-design.md`](docs/sprint1-domain-design.md) — User stories, diagrame Mermaid (Use Case, Secvență, Activitate, Clase, SQL/ER) și specificația regulilor de business (**Sprint 1**).
- [`docs/cerinte-curs.md`](docs/cerinte-curs.md) — Matricea de conformitate cu cerințele **Sprint 1–4**, deciziile de arhitectură și elementele opționale/bonus.
- [`docs/erasmus-demo.postman_collection.json`](docs/erasmus-demo.postman_collection.json) — Colecția Postman cu cele 12 cereri ordonate.
