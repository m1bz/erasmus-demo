# Sprint 1 — Proiectarea Domeniului de Business

Acest document reunește artefactele de proiectare cerute pentru **Sprint 1 (`Business Domain Design`)** pentru aplicația demonstrativă **Recomandări Erasmus**.

## 1. User Stories (Business Stories)

1. **US-01 — Selectarea profilului academic în cascadă:**  
   Ca **student**, vreau să selectez progresiv universitatea de origine, facultatea, programul de licență, anul de studiu, anul academic și semestrul, astfel încât să primesc doar opțiuni valide și existente în catalog.
2. **US-02 — Calcularea acoperirii ECTS pe destinații:**  
   Ca **student**, vreau să văd toate parteneriatele Erasmus active pentru programul și perioada mea, ordonate după numărul de credite ECTS acoperite și procentaj (`COMPLETĂ`, `PARȚIALĂ`, `FĂRĂ ECHIVALĂRI`), pentru a compara rapid opțiunile de mobilitate.
3. **US-03 — Compararea cursurilor și justificărilor:**  
   Ca **student**, vreau să compar fiecare materie din curriculumul meu de acasă cu cursul echivalent de la universitatea gazdă și justificarea academică, pentru a vedea exact ce cursuri sunt acoperite și câte credite rămân neacoperite.
4. **US-04 — Administrarea parteneriatelor de schimb:**  
   Ca **coordonator Erasmus**, vreau să pot crea parteneriate noi între un program de origine și un program gazdă de la universități diferite și să le pot activa sau dezactiva prin API, fără a pierde istoricul echivalărilor.
5. **US-05 — Declararea și corectarea echivalărilor 1:1:**  
   Ca **coordonator Erasmus**, vreau să pot adăuga și actualiza echivalări 1:1 între disciplinele din parteneriat cu justificare, iar sistemul să respingă orice mapare cu credite diferite, perioade incompatibile sau cursuri reutilizate.

---

## 2. Diagrame de cerințe (Use Case, Secvență, Activitate)

### 2.1 Diagramă Use Case

```mermaid
flowchart LR
    Student(["Student"])
    Coordinator(["Coordonator Erasmus"])

    subgraph Sistem["Platforma Recomandari Erasmus"]
        UC1["UC-1: Selectare profil in cascada"]
        UC2["UC-2: Vizualizare recomandari ECTS"]
        UC3["UC-3: Comparare cursuri si justificari"]
        UC4["UC-4: Creare si activare/dezactivare parteneriat"]
        UC5["UC-5: Adaugare si actualizare echivalari 1:1"]
        UC6["UC-6: Consultare catalog universitati/programe/cursuri"]
    end

    Student --> UC1
    Student --> UC2
    Student --> UC3
    Coordinator --> UC6
    Coordinator --> UC4
    Coordinator --> UC5
```

### 2.2 Diagramă de Secvență — Calcul recomandări și comparație

```mermaid
sequenceDiagram
    actor Student
    participant UI as Controller (MVC / REST)
    participant Rec as RecommendationService
    participant Val as EquivalenceValidationService
    participant Repo as Repositories (JPA)

    Student->>UI: Trimite profil (universitate, facultate, program, an, semestru)
    UI->>Rec: recommend(profile)
    Rec->>Repo: findById(programId) & findCurriculum(...)
    Repo-->>Rec: StudyProgram + List<Course> (30 ECTS)
    Rec->>Repo: findByHomeProgramIdAndAcademicYearAndSemesterAndActiveTrue(...)
    Repo-->>Rec: List<ExchangeAgreement>
    loop Pentru fiecare parteneriat activ
        Rec->>Repo: findByAgreementId(agreementId)
        Repo-->>Rec: List<CourseEquivalence>
        Rec->>Val: validateEquivalences(agreement, equivalences)
        Val-->>Rec: Echivalari validate
        Rec->>Rec: Calculeaza coveredEcts, percentage, status
    end
    Rec-->>UI: Lista sortata de recomandari
    UI-->>Student: Afiseaza destinatiile si acoperirea ECTS
```

### 2.3 Diagramă de Activitate — Validarea unei echivalări noi

```mermaid
flowchart TD
    Start(["Cerere POST/PUT echivalare"]) --> LoadEntities["Incarca parteneriatul, cursul de origine si cursul gazda"]
    LoadEntities --> CheckExists{"Resursele exista?"}
    CheckExists -- Nu --> Err404["Returneaza 404 Resursa inexistenta"]
    CheckExists -- Da --> CheckPrograms{"Cursurile apartin programelor din parteneriat?"}
    CheckPrograms -- Nu --> Err409P["409 Conflict: program incompatibil"]
    CheckPrograms -- Da --> CheckPeriod{"An academic si semestru identice cu parteneriatul?"}
    CheckPeriod -- Nu --> Err409T["409 Conflict: perioada incompatibila"]
    CheckPeriod -- Da --> CheckEcts{"homeCourse.ects == hostCourse.ects?"}
    CheckEcts -- Nu --> Err409E["409 Conflict: credite diferite"]
    CheckEcts -- Da --> CheckUnique{"Cursurile sunt nefolosite in acest parteneriat?"}
    CheckUnique -- Nu --> Err409U["409 Conflict: curs duplicat in parteneriat"]
    CheckUnique -- Da --> Save["Salveaza CourseEquivalence & inregistreaza audit"]
    Save --> Done(["201 Created / 200 OK"])
```

---

## 3. Modelul Domeniului (Diagramă de Clase și Diagramă SQL)

### 3.1 Diagramă de Clase (Entități, Agregate și Value Objects)

```mermaid
classDiagram
    class University {
        <<Aggregate Root>>
        -Long id
        -String name
        -String city
        -String country
        -Instant createdAt
        -Instant updatedAt
    }
    class Faculty {
        <<Entity>>
        -Long id
        -String name
    }
    class StudyProgram {
        <<Entity>>
        -Long id
        -String name
        -Level level
    }
    class Course {
        <<Entity>>
        -Long id
        -String code
        -String name
        -String description
        -int ects
        -int studyYear
        -AcademicYear academicYear
        -Semester semester
    }
    class ExchangeAgreement {
        <<Aggregate Root>>
        -Long id
        -AcademicYear academicYear
        -Semester semester
        -boolean active
        -Instant createdAt
        -Instant updatedAt
        +activate()
        +deactivate()
    }
    class CourseEquivalence {
        <<Component Entity>>
        -Long id
        -String justification
        -Instant createdAt
        -Instant updatedAt
        +reassign(Course home, Course host, String justification)
    }
    class Semester {
        <<Enumeration>>
        FIRST
        SECOND
    }
    class AcademicYear {
        <<Value Object>>
        -String value
    }

    University "1" *-- "*" Faculty : faculties
    Faculty "1" *-- "*" StudyProgram : programs
    StudyProgram "1" --> "*" Course : curriculum
    ExchangeAgreement "*" --> "1" StudyProgram : homeProgram
    ExchangeAgreement "*" --> "1" StudyProgram : hostProgram
    ExchangeAgreement "1" *-- "*" CourseEquivalence : equivalences
    CourseEquivalence "*" --> "1" Course : homeCourse
    CourseEquivalence "*" --> "1" Course : hostCourse
    Course --> Semester
    Course --> AcademicYear
    ExchangeAgreement --> Semester
    ExchangeAgreement --> AcademicYear
```

### 3.2 Diagramă SQL / ER (Tabele și Chei)

```mermaid
erDiagram
    UNIVERSITY {
        BIGINT id PK
        VARCHAR name UK
        VARCHAR city
        VARCHAR country
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    FACULTY {
        BIGINT id PK
        BIGINT university_id FK
        VARCHAR name
    }
    STUDY_PROGRAM {
        BIGINT id PK
        BIGINT faculty_id FK
        VARCHAR name
        VARCHAR level
    }
    COURSE {
        BIGINT id PK
        BIGINT program_id FK
        VARCHAR code
        VARCHAR name
        VARCHAR description
        INT ects
        INT study_year
        VARCHAR academic_year
        VARCHAR semester
    }
    EXCHANGE_AGREEMENT {
        BIGINT id PK
        BIGINT home_program_id FK
        BIGINT host_program_id FK
        VARCHAR academic_year
        VARCHAR semester
        BOOLEAN active
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    COURSE_EQUIVALENCE {
        BIGINT id PK
        BIGINT agreement_id FK
        BIGINT home_course_id FK
        BIGINT host_course_id FK
        VARCHAR justification
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    UNIVERSITY ||--o{ FACULTY : "university_id"
    FACULTY ||--o{ STUDY_PROGRAM : "faculty_id"
    STUDY_PROGRAM ||--o{ COURSE : "program_id"
    STUDY_PROGRAM ||--o{ EXCHANGE_AGREEMENT : "home_program_id"
    STUDY_PROGRAM ||--o{ EXCHANGE_AGREEMENT : "host_program_id"
    EXCHANGE_AGREEMENT ||--o{ COURSE_EQUIVALENCE : "agreement_id"
    COURSE ||--o{ COURSE_EQUIVALENCE : "home_course_id"
    COURSE ||--o{ COURSE_EQUIVALENCE : "host_course_id"
```

---

## 4. Specificația Regulilor de Business

### 4.1 Reguli de validare (Validation Rules)
- **Validare la nivel de câmp (`Entity` & `DTO`):**
  - `University.name`, `city`, `country`, `Faculty.name`, `StudyProgram.name`, `Course.code`, `Course.name`, `Course.description`, `CourseEquivalence.justification` nu pot fi nule sau goale.
  - `Course.ects > 0` și `Course.studyYear > 0`.
  - `academicYear` respectă formatul `YYYY-YYYY` (ex. `2026-2027`).
  - `CourseEquivalence.justification` are lungime maximă de 700 de caractere.
- **Validare la nivel de agregat și integritate:**
  - Ierarhia profilului (`universityId` → `facultyId` → `programId`) trebuie să fie consistentă și programul să fie de nivel `BACHELOR`.
  - Un `ExchangeAgreement` nu poate lega două programe din aceeași universitate și trebuie să fie unic pe `(homeProgram, hostProgram, academicYear, semester)`.
  - La crearea unui `ExchangeAgreement`, ambele programe trebuie să aibă cursuri definite în anul academic și semestrul selectat.
  - Într-o `CourseEquivalence`, `homeCourse` trebuie să aparțină `agreement.homeProgram`, `hostCourse` trebuie să aparțină `agreement.hostProgram`, ambele cursuri trebuie să aibă aceeași perioadă (`academicYear`, `semester`) cu parteneriatul și exact același număr de credite ECTS (`homeCourse.ects == hostCourse.ects`).
  - Un curs de origine și un curs gazdă pot apărea cel mult o dată în echivalările aceluiași parteneriat (unicitate 1:1).
  - Un curriculum semestrial din datele demonstrative însumează exact 30 ECTS.

### 4.2 Reguli de calcul (Computation Rules)
- **Acoperire ECTS (`coveredEcts`):** suma creditelor `homeCourse.ects` pentru cursurile din curriculumul studentului care au o echivalare validă în parteneriatul evaluat.
- **Procentaj (`percentage`):** `(coveredEcts * 100) / totalEcts`, rotunjit cu o zecimală (`RoundingMode.HALF_UP`).
- **Status acoperire (`status`):**
  - `COMPLETĂ` dacă `coveredEcts == totalEcts` (strict egal, nu prin rotunjirea procentului);
  - `FĂRĂ ECHIVALĂRI` dacă `coveredEcts == 0`;
  - `PARȚIALĂ` în rest.
- **Ordonarea destinațiilor:** descrescător după `coveredEcts`, apoi alfabetic după numele universității gazdă, apoi după numele programului gazdă.
- **Credite neacoperite (`uncoveredEcts`):** `totalEcts - coveredEcts`.

### 4.3 Reguli de flux (Workflow Rules)
- Se iau în considerare doar parteneriatele active (`active == true`).
- Dacă nu există cursuri pentru profilul selectat, se raportează lipsa curriculumului (`MissingCurriculumException` → `404` în API, mesaj în formular în UI).
- Dacă există curriculum, dar nu există parteneriate active pentru program și perioadă, se raportează lipsa destinațiilor (`NoDestinationsException`).
- Modificarea statusului unui parteneriat (`PATCH /api/v1/agreements/{id}/status`) și actualizarea/ștergerea unei echivalări recalculează dinamic recomandările și generează înregistrări de audit.
