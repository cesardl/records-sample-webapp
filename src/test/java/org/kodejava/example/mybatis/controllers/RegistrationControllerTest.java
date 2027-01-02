package org.kodejava.example.mybatis.controllers;

import org.junit.Before;
import org.junit.Test;
import org.kodejava.example.mybatis.domain.Record;
import org.kodejava.example.mybatis.persistence.RecordMapper;
import org.kodejava.example.mybatis.validator.RegistrationValidator;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class RegistrationControllerTest {

    private final FakeMapper mapper = new FakeMapper();
    private MockMvc mvc;

    @Before
    public void setUp() {
        RegistrationController controller = new RegistrationController();
        controller.setRecordMapper(mapper);
        controller.setValidator(new RegistrationValidator());
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/jsp/", ".jsp"))
                .build();
    }

    private static MockHttpServletRequestBuilder form(String action, String releaseDate) {
        return post("/registration/" + action)
                .param("title", "Abbey Road").param("releaseDate", releaseDate)
                .param("artistId", "1").param("labelId", "1")
                .param("created", "01/01/2027").param("modified", "01/01/2027");
    }

    @Test
    public void addRedirectsSoRefreshDoesNotRepeatIt() throws Exception {
        mvc.perform(form("add", "26/09/1969")).andExpect(redirectedUrl("/app/registration"));
        assertEquals(1, mapper.saved.size());
        assertEquals(LocalDate.of(1969, 9, 26), mapper.saved.get(0).getReleaseDate());
    }

    @Test
    public void updateRedirects() throws Exception {
        mvc.perform(form("update", "26/09/1969").param("id", "231")).andExpect(redirectedUrl("/app/registration"));
        assertEquals(Integer.valueOf(231), mapper.updated.get(0).getId());
    }

    @Test
    public void rejectedEditKeepsItsIdAndChangesNothing() throws Exception {
        mvc.perform(form("update", "").param("id", "231"))
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrors("record", "releaseDate"))
                .andExpect(model().attributeExists("records"))
                .andExpect(result -> assertEquals(Integer.valueOf(231),
                        ((Record) result.getModelAndView().getModel().get("record")).getId()));
        assertTrue(mapper.updated.isEmpty());
    }

    @Test
    public void impossibleAndTwoDigitYearDatesAreRejected() throws Exception {
        for (String bad : new String[]{"31/04/2026", "25/12/26"}) {
            mvc.perform(form("add", bad))
                    .andExpect(model().attributeHasFieldErrorCode("record", "releaseDate", "typeMismatch"));
        }
        assertTrue(mapper.saved.isEmpty());
    }

    @Test
    public void deleteNeedsOnlyTheId() throws Exception {
        mvc.perform(post("/registration/delete").param("id", "231")).andExpect(redirectedUrl("/app/registration"));
        assertEquals(List.of(231), mapper.deleted);

        mvc.perform(post("/registration/delete").param("id", "")).andExpect(status().isBadRequest());
        assertEquals(1, mapper.deleted.size());
    }

    private static class FakeMapper implements RecordMapper {
        final List<Record> saved = new ArrayList<>();
        final List<Record> updated = new ArrayList<>();
        final List<Integer> deleted = new ArrayList<>();

        public Record getRecord(int id) {
            return null;
        }

        public void saveRecord(Record entity) {
            saved.add(entity);
        }

        public void updateRecord(Record entity) {
            updated.add(entity);
        }

        public void deleteRecord(int id) {
            deleted.add(id);
        }

        public List<Record> getAllRecords() {
            return List.of();
        }
    }
}
