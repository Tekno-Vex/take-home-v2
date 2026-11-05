package com.challenge.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class EmployeeControllerTest {

    private static final String BASE = "/api/v1/employee";
    private static final String HIRED = "2024-01-15T09:00:00Z";
    private static final String TERMINATED = "2025-06-01T17:00:00Z";
    private static final String VALID_BODY =
            """
            {
              "firstName": "Ada",
              "lastName": "Quinn",
              "salary": 85000,
              "age": 34,
              "jobTitle": "Analyst",
              "email": "ada.quinn@example.com",
              "contractHireDate": "2024-01-15T09:00:00Z"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private ResultActions postEmployee(String body) throws Exception {
        return mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putTermination(String uuid, String date) throws Exception {
        String body = "{\"contractTerminationDate\": \"%s\"}".formatted(date);
        return mvc.perform(put(BASE + "/" + uuid + "/termination")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String bodyWith(String attribute, Object value) throws Exception {
        Map<String, Object> body = new HashMap<>(objectMapper.readValue(VALID_BODY, Map.class));
        body.put(attribute, value);
        return objectMapper.writeValueAsString(body);
    }

    private String bodyWithout(String attribute) throws Exception {
        Map<String, Object> body = new HashMap<>(objectMapper.readValue(VALID_BODY, Map.class));
        body.remove(attribute);
        return objectMapper.writeValueAsString(body);
    }

    private String createEmployee() throws Exception {
        String response = postEmployee(VALID_BODY).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.uuid");
    }

    @Nested
    class Reading {

        @Test
        void listIncludesEveryAttributeOnTheContract() throws Exception {
            mvc.perform(get(BASE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].uuid", notNullValue()))
                    .andExpect(jsonPath("$[0].firstName", notNullValue()))
                    .andExpect(jsonPath("$[0].lastName", notNullValue()))
                    .andExpect(jsonPath("$[0].fullName", notNullValue()))
                    .andExpect(jsonPath("$[0].salary", notNullValue()))
                    .andExpect(jsonPath("$[0].age", notNullValue()))
                    .andExpect(jsonPath("$[0].jobTitle", notNullValue()))
                    .andExpect(jsonPath("$[0].email", notNullValue()))
                    .andExpect(jsonPath("$[0].contractHireDate", notNullValue()))
                    .andExpect(jsonPath("$[0].contractTerminationDate").hasJsonPath());
        }

        @Test
        void createdEmployeeCanBeReadBack() throws Exception {
            String uuid = createEmployee();
            mvc.perform(get(BASE + "/" + uuid))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.uuid").value(uuid))
                    .andExpect(jsonPath("$.email").value("ada.quinn@example.com"));
        }

        @Test
        void unknownUuidIsNotFound() throws Exception {
            mvc.perform(get(BASE + "/" + UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }

        @ParameterizedTest
        @ValueSource(strings = {"not-a-uuid", "123"})
        void invalidUuidIsBadRequest(String invalid) throws Exception {
            mvc.perform(get(BASE + "/" + invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }

        /** UUID.fromString accepts this short form, so it is a 404 rather than a 400. Either way it is not a success. */
        @Test
        void shortFormUuidIsNotASuccess() throws Exception {
            mvc.perform(get(BASE + "/1-1-1-1-1")).andExpect(status().isNotFound());
        }
    }

    @Nested
    class Creating {

        @Test
        void returnsTheEmployeeWithServerSetFields() throws Exception {
            postEmployee(VALID_BODY)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.uuid", notNullValue()))
                    .andExpect(jsonPath("$.fullName").value("Ada Quinn"))
                    .andExpect(jsonPath("$.salary").value(85000))
                    .andExpect(jsonPath("$.contractHireDate").value(HIRED))
                    .andExpect(jsonPath("$.contractTerminationDate", nullValue()));
        }

        @Test
        void acceptsTheOptionalTerminationDate() throws Exception {
            postEmployee(bodyWith("contractTerminationDate", TERMINATED))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.contractTerminationDate").value(TERMINATED));
        }

        @Test
        void ignoresUuidAndFullNameFromTheCaller() throws Exception {
            String supplied = UUID.randomUUID().toString();
            postEmployee(bodyWith("uuid", supplied))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.uuid", not(supplied)));
            postEmployee(bodyWith("fullName", "Forged Name"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.fullName").value("Ada Quinn"));
        }

        @Test
        void stripsSurroundingSpaces() throws Exception {
            postEmployee(bodyWith("firstName", "  Ada  "))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.fullName").value("Ada Quinn"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"firstName", "lastName", "salary", "age", "jobTitle", "email", "contractHireDate"})
        void rejectsAMissingRequiredAttribute(String attribute) throws Exception {
            postEmployee(bodyWithout(attribute))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.errors." + attribute, notNullValue()));
        }

        static Stream<Arguments> invalidValues() {
            return Stream.of(
                    Arguments.of("firstName", "   "),
                    Arguments.of("email", "not-an-email"),
                    Arguments.of("salary", 0),
                    Arguments.of("salary", -1),
                    Arguments.of("age", 15),
                    Arguments.of("age", 101));
        }

        @ParameterizedTest
        @MethodSource("invalidValues")
        void rejectsAnInvalidValue(String attribute, Object value) throws Exception {
            postEmployee(bodyWith(attribute, value))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors." + attribute, notNullValue()));
        }

        /** With Jackson's default settings a salary of 85000.75 would quietly become 85000. */
        static Stream<Arguments> wrongTypes() {
            return Stream.of(
                    Arguments.of("salary", 85000.75),
                    Arguments.of("salary", "85000"),
                    Arguments.of("salary", 3_000_000_000L),
                    Arguments.of("age", 34.5),
                    Arguments.of("contractHireDate", "2024-01-15"));
        }

        @ParameterizedTest
        @MethodSource("wrongTypes")
        void rejectsAValueOfTheWrongType(String attribute, Object value) throws Exception {
            postEmployee(bodyWith(attribute, value)).andExpect(status().isBadRequest());
        }

        @ParameterizedTest
        @ValueSource(strings = {"2024-01-14T09:00:00Z", HIRED})
        void rejectsATerminationDateNotAfterHire(String date) throws Exception {
            postEmployee(bodyWith("contractTerminationDate", date))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("must be after contractHireDate")));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "{not json"})
        void rejectsAnUnusableBody(String body) throws Exception {
            postEmployee(body).andExpect(status().isBadRequest());
        }
    }

    @Nested
    class Terminating {

        @Test
        void recordsTheDate() throws Exception {
            String uuid = createEmployee();
            putTermination(uuid, TERMINATED).andExpect(status().isOk());
            mvc.perform(get(BASE + "/" + uuid))
                    .andExpect(jsonPath("$.contractTerminationDate").value(TERMINATED));
        }

        @Test
        void sendingTheSameDateTwiceSucceeds() throws Exception {
            String uuid = createEmployee();
            putTermination(uuid, TERMINATED).andExpect(status().isOk());
            putTermination(uuid, TERMINATED).andExpect(status().isOk());
        }

        @Test
        void aDifferentDateIsAConflictAndChangesNothing() throws Exception {
            String uuid = createEmployee();
            putTermination(uuid, TERMINATED).andExpect(status().isOk());
            putTermination(uuid, "2025-07-01T17:00:00Z").andExpect(status().isConflict());
            mvc.perform(get(BASE + "/" + uuid))
                    .andExpect(jsonPath("$.contractTerminationDate").value(TERMINATED));
        }

        @Test
        void aDateBeforeHireIsBadRequestAndChangesNothing() throws Exception {
            String uuid = createEmployee();
            putTermination(uuid, "2020-01-01T00:00:00Z").andExpect(status().isBadRequest());
            mvc.perform(get(BASE + "/" + uuid)).andExpect(jsonPath("$.contractTerminationDate", nullValue()));
        }

        @Test
        void unknownEmployeeIsNotFound() throws Exception {
            putTermination(UUID.randomUUID().toString(), TERMINATED).andExpect(status().isNotFound());
        }

        @Test
        void aMissingDateIsBadRequest() throws Exception {
            mvc.perform(put(BASE + "/" + createEmployee() + "/termination")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.contractTerminationDate", notNullValue()));
        }
    }

    @Nested
    class Searching {

        @Test
        void findsByEmailIgnoringCase() throws Exception {
            mvc.perform(get(BASE + "/search").param("email", "PRIYA.RAMAN@example.com"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].fullName").value("Priya Raman"));
        }

        @Test
        void filtersByStatus() throws Exception {
            mvc.perform(get(BASE + "/search").param("status", "TERMINATED"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].email", hasItem("tomas.rivera@example.com")))
                    .andExpect(jsonPath("$[*].email", not(hasItem("priya.raman@example.com"))));
        }

        @Test
        void combinesFilters() throws Exception {
            mvc.perform(get(BASE + "/search").param("status", "TERMINATED").param("email", "priya.raman@example.com"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        void unknownStatusIsBadRequest() throws Exception {
            mvc.perform(get(BASE + "/search").param("status", "RETIRED")).andExpect(status().isBadRequest());
        }
    }

    @Nested
    class Operating {

        @Test
        void summaryContainsNoPersonalData() throws Exception {
            String response = mvc.perform(get(BASE + "/summary"))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            assertThat(response).doesNotContain("@example.com", "salary");
        }

        @Test
        void logsContainNoPersonalData(CapturedOutput output) throws Exception {
            String uuid = createEmployee();
            postEmployee(bodyWith("age", "Sensitive-Bad-Value")).andExpect(status().isBadRequest());
            mvc.perform(get(BASE + "/search").param("email", "ada.quinn@example.com"))
                    .andExpect(status().isOk());
            assertThat(output.getOut())
                    .contains(uuid)
                    .doesNotContain("ada.quinn@example.com", "85000", "Quinn", "Sensitive");
        }
    }
}
