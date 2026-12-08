package ro.universitate.erasmus.seed;

import jakarta.persistence.EntityManager;
import java.util.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import ro.universitate.erasmus.entity.*;

@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {
    public static final String YEAR = "2026-2027";
    private final EntityManager entityManager;
    private final TransactionTemplate transaction;
    private final DataIntegrityValidator validator;

    public DemoDataLoader(EntityManager entityManager, TransactionTemplate transaction, DataIntegrityValidator validator) {
        this.entityManager = entityManager; this.transaction = transaction; this.validator = validator;
    }

    @Override public void run(ApplicationArguments args) {
        transaction.executeWithoutResult(status -> {
            if (entityManager.createQuery("select count(u) from University u", Long.class).getSingleResult() != 0) return;
            seed();
            entityManager.flush();
            validator.validate();
        });
    }

    private void seed() {
        String[][] places = {
            {"Universitatea Dunărea Nouă", "Galați", "România"},
            {"Universitatea Carpaților", "Brașov", "România"},
            {"Universitatea Alpină", "Graz", "Austria"},
            {"Universitatea Baltică", "Riga", "Letonia"},
            {"Universitatea Centrală", "Praga", "Cehia"},
            {"Universitatea Iberică", "Porto", "Portugalia"}
        };
        StudyProgram[][] programs = new StudyProgram[6][2];
        Course[][][][] curricula = new Course[6][2][2][];
        for (int u = 0; u < places.length; u++) {
            University university = save(new University(places[u][0], places[u][1], places[u][2]));
            for (int p = 0; p < 2; p++) {
                String facultyName = p == 0 ? "Informatică" : "Economie";
                Faculty faculty = save(new Faculty(university, facultyName));
                StudyProgram program = save(new StudyProgram(faculty, p == 0 ? "Informatică" : "Economie"));
                programs[u][p] = program;
                for (int s = 0; s < 2; s++) {
                    Semester semester = s == 0 ? Semester.FIRST : Semester.SECOND;
                    String[] names = names(p, s, u >= 2);
                    int[] credits = credits(p);
                    Course[] list = new Course[names.length];
                    for (int i = 0; i < names.length; i++) {
                        String description = "Studiază " + names[i].toLowerCase(Locale.ROOT) + " prin seminare și proiecte aplicate.";
                        list[i] = save(new Course(program, (p == 0 ? "INF" : "ECO") + (s + 1) + "-" + (i + 1),
                                                  names[i], description, credits[i], 2, YEAR, semester));
                    }
                    curricula[u][p][s] = list;
                }
            }
        }
        for (int home = 0; home < 2; home++) for (int program = 0; program < 2; program++)
            for (int semester = 0; semester < 2; semester++) {
                Course[] origin = curricula[home][program][semester];
                Semester term = semester == 0 ? Semester.FIRST : Semester.SECOND;
                addAgreement(programs[home][program], programs[2][program], term, true,
                             origin, curricula[2][program][semester], all(origin.length));
                int[] partial = home == 1 && program == 1 && semester == 1
                    ? new int[]{0, 1, 2, 3, 4}
                    : program == 0 ? new int[]{0, 1, 2, 4} : new int[]{0, 1, 2, 3};
                addAgreement(programs[home][program], programs[3][program], term, true,
                             origin, curricula[3][program][semester], partial);
                if (home == 0 && program == 0 && semester == 0) {
                    addAgreement(programs[home][program], programs[4][program], term, true,
                                 origin, curricula[4][program][semester], new int[]{});
                    addAgreement(programs[home][program], programs[5][program], term, false,
                                 origin, curricula[5][program][semester], all(origin.length));
                }
                if (home == 1 && program == 1 && semester == 1) {
                    addAgreement(programs[home][program], programs[4][program], term, true,
                                 origin, curricula[4][program][semester], new int[]{0, 1, 2, 3, 4});
                    addAgreement(programs[home][program], programs[5][program], term, true,
                                 origin, curricula[5][program][semester], new int[]{0, 1, 3});
                }
                if (home == 0 && program == 0 && semester == 1)
                    addAgreement(programs[home][program], programs[5][program], term, true,
                                 origin, curricula[5][program][semester], new int[]{0, 1});
            }

        // Keep the original year-two records first so their IDs and published examples remain stable.
        // Add one later curriculum to make the demo useful beyond a single student profile.
        Course[][] yearThree = new Course[places.length][];
        for (int u : new int[]{0, 2, 3, 4, 5}) {
            String[] names = yearThreeNames(u >= 2);
            yearThree[u] = new Course[names.length];
            for (int i = 0; i < names.length; i++) {
                String description = "Studiază " + names[i].toLowerCase(Locale.ROOT)
                    + " prin laboratoare și un proiect de semestru.";
                yearThree[u][i] = save(new Course(programs[u][0], "INF3-" + (i + 1), names[i], description,
                    credits(0)[i], 3, "2027-2028", Semester.FIRST));
            }
        }
        addAgreement(programs[0][0], programs[2][0], Semester.FIRST, true,
            yearThree[0], yearThree[2], all(6));
        addAgreement(programs[0][0], programs[3][0], Semester.FIRST, true,
            yearThree[0], yearThree[3], new int[]{0, 1, 2, 4});
        addAgreement(programs[0][0], programs[4][0], Semester.FIRST, true,
            yearThree[0], yearThree[4], new int[]{});
        addAgreement(programs[0][0], programs[5][0], Semester.FIRST, false,
            yearThree[0], yearThree[5], all(6));
    }

    private void addAgreement(StudyProgram home, StudyProgram host, Semester semester, boolean active,
                              Course[] homeCourses, Course[] hostCourses, int[] indices) {
        AcademicYear academicYear = homeCourses[0].getAcademicYear();
        ExchangeAgreement agreement = save(new ExchangeAgreement(home, host, academicYear, semester, active));
        for (int index : indices) {
            Course origin = homeCourses[index], destination = hostCourses[index];
            String reason = "Ambele discipline evaluează " +
                topic(origin, semester, index) +
                " prin aplicații comparabile de " + origin.getEcts() + " ECTS.";
            save(new CourseEquivalence(agreement, origin, destination, reason));
        }
    }

    private static String topic(Course course, Semester semester, int index) {
        if (course.getStudyYear() == 3) {
            String[] topics = {
                "serviciile distribuite și comunicarea între componente",
                "organizarea și analiza volumelor mari de date",
                "identificarea și reducerea riscurilor de securitate",
                "antrenarea și evaluarea modelelor de învățare automată",
                "planificarea etapelor și livrabilelor unui proiect software",
                "responsabilitatea și conformitatea în dezvoltarea tehnologiei"
            };
            return topics[index];
        }
        return topic(course.getCode().startsWith("INF"), semester, index);
    }

    private static String topic(boolean informatics, Semester semester, int index) {
        String[] topics;
        if (informatics && semester == Semester.FIRST) topics = new String[]{
            "analiza complexității și implementarea arborilor", "modelarea relațională și interogările SQL",
            "protocoalele TCP/IP și configurarea rețelelor", "testarea și arhitectura aplicațiilor",
            "estimarea statistică și intervalele de încredere", "construcția interfețelor web accesibile"};
        else if (informatics) topics = new String[]{
            "gestionarea proceselor și a memoriei", "sincronizarea firelor de execuție",
            "criptografia și controlul accesului", "prelucrarea seturilor de date",
            "aproximarea numerică și analiza erorilor", "evaluarea utilizabilității interfețelor"};
        else if (semester == Semester.FIRST) topics = new String[]{
            "cererea, oferta și echilibrul pieței", "costurile și bugetarea managerială",
            "regresia și testarea ipotezelor economice", "segmentarea pieței și strategia de produs",
            "evaluarea investițiilor și costul capitalului", "contractele și obligațiile comerciale"};
        else topics = new String[]{
            "modelele creșterii și politicile monetare", "indicatorii de lichiditate și rentabilitate",
            "evaluarea impactului politicilor publice", "planificarea capacității și fluxurilor operaționale",
            "balanța comercială și cursul de schimb", "modelarea unui plan de afaceri"};
        return topics[index];
    }

    private static int[] all(int n) {
        int[] values = new int[n];
        for (int i = 0; i < n; i++) values[i] = i;
        return values;
    }
    private static int[] credits(int program) {
        return program == 0 ? new int[]{7, 6, 6, 5, 3, 3} : new int[]{7, 6, 5, 4, 4, 4};
    }
    private static String[] yearThreeNames(boolean host) {
        return host
            ? new String[]{"Arhitectura sistemelor distribuite", "Ingineria datelor", "Securitatea aplicațiilor",
                           "Inteligența artificială", "Managementul proiectelor software", "Etica tehnologiei"}
            : new String[]{"Sisteme distribuite", "Depozite de date", "Securitate aplicată",
                           "Învățare automată", "Ingineria proiectelor software", "Etică și legislație IT"};
    }
    private static String[] names(int program, int semester, boolean host) {
        if (program == 0 && semester == 0) return host
            ? new String[]{"Algoritmi avansați", "Sisteme de date", "Rețele de calculatoare", "Proiectare de software",
                           "Probabilități aplicate", "Dezvoltare de aplicații web"}
            : new String[]{"Algoritmi și structuri de date", "Baze de date", "Rețele informatice", "Proiectare software",
                           "Statistică aplicată", "Dezvoltare web"};
        if (program == 0) return host
            ? new String[]{"Sisteme de operare", "Programare concurentă", "Securitate digitală", "Analiza datelor",
                           "Metode numerice", "Interacțiune om-calculator"}
            : new String[]{"Sisteme de operare", "Programare paralelă", "Securitatea informației", "Analiza datelor",
                           "Calcul numeric", "Interfețe utilizator"};
        if (semester == 0) return host
            ? new String[]{"Microeconomie", "Contabilitate managerială", "Econometrie", "Marketing strategic",
                           "Finanțe corporative", "Drept comercial"}
            : new String[]{"Teorie microeconomică", "Contabilitate de gestiune", "Metode econometrice", "Marketing",
                           "Finanțele întreprinderii", "Dreptul afacerilor"};
        return host
            ? new String[]{"Macroeconomie", "Analiză financiară", "Politici economice", "Management operațional",
                           "Comerț internațional", "Antreprenoriat"}
            : new String[]{"Teorie macroeconomică", "Analiză financiară", "Politici publice", "Managementul operațiunilor",
                           "Economie internațională", "Inițiativa antreprenorială"};
    }
    private <T> T save(T entity) { entityManager.persist(entity); return entity; }
}
