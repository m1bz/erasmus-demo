package ro.universitate.erasmus;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ro.universitate.erasmus.entity.Semester;
import ro.universitate.erasmus.repository.ExchangeAgreementRepository;
import ro.universitate.erasmus.repository.StudyProgramRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class RecommendationControllerTest {
    @Autowired MockMvc mvc;
    @Autowired StudyProgramRepository programs;
    @Autowired ExchangeAgreementRepository agreements;

    @Test
    void webPagesRenderFormRecommendationsComparisonAndErrors() throws Exception {
        mvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().exists("Content-Security-Policy"))
            .andExpect(content().string(containsString("Profilul studentului")))
            .andExpect(content().string(containsString("/app.js")));

        var homeProgram = programs.findCatalogPrograms(null, null).stream()
            .filter(p -> "Universitatea Dunărea Nouă".equals(p.getFaculty().getUniversity().getName())
                && "Informatică".equals(p.getName()))
            .findFirst().orElseThrow();
        long universityId = homeProgram.getFaculty().getUniversity().getId();
        long facultyId = homeProgram.getFaculty().getId();
        long programId = homeProgram.getId();

        mvc.perform(get("/recomandari")
                .param("universityId", Long.toString(universityId))
                .param("facultyId", Long.toString(facultyId))
                .param("programId", Long.toString(programId))
                .param("studyYear", "2")
                .param("academicYear", "2026-2027")
                .param("semester", "FIRST"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Universitatea Alpină")))
            .andExpect(content().string(containsString("30/30 ECTS")));

        long agreementId = agreements.findCatalogAgreements(programId, null, Semester.FIRST).stream()
            .filter(a -> "Universitatea Baltică".equals(a.getHostProgram().getFaculty().getUniversity().getName()))
            .findFirst().orElseThrow().getId();

        mvc.perform(get("/comparatie")
                .param("universityId", Long.toString(universityId))
                .param("facultyId", Long.toString(facultyId))
                .param("programId", Long.toString(programId))
                .param("studyYear", "2")
                .param("academicYear", "2026-2027")
                .param("semester", "FIRST")
                .param("agreementId", Long.toString(agreementId)))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("22/30 ECTS acoperite")));

        mvc.perform(get("/recomandari")
                .param("universityId", Long.toString(universityId))
                .param("facultyId", Long.toString(facultyId))
                .param("programId", Long.toString(programId))
                .param("studyYear", "0")
                .param("academicYear", "2026-2027")
                .param("semester", "FIRST"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Profil invalid")));
    }
}
