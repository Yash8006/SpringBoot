package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.ProjectMemberRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevConnectApiTests {

    private static final String DEVELOPERS = "/api/v1/developers";
    private static final String PROJECTS = "/api/v1/projects";
    private static final long MISSING_ID = 999_999L;

    @Autowired
    private MockMvc api;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate database;

    private long javaSkill;
    private long sqlSkill;

    @BeforeEach
    void seedSkills() {
        database.execute("truncate table developers, projects, skills restart identity cascade");
        javaSkill = insertSkill("Java");
        sqlSkill = insertSkill("SQL");
    }

    @Test
    void createsRetrievesAndListsDevelopers() throws Exception {
        JsonNode developer = createDeveloper("Ava Rao", "Ava@Example.com", "+919876543210", javaSkill, sqlSkill, javaSkill);
        long id = developer.get("id").asLong();
        assertThat(developer.get("email").asText()).isEqualTo("ava@example.com");
        assertThat(developer.get("phoneNumber").asText()).isEqualTo("+919876543210");
        assertThat(developer.get("yearsOfExperience").asDouble()).isEqualTo(3.5);
        assertThat(developer.get("activeProjectCount").asInt()).isZero();
        assertThat(developer.get("createdAt").asText()).isNotBlank();
        assertThat(developer.get("skills").toString()).isEqualTo("[\"Java\",\"SQL\"]");

        api.perform(get(DEVELOPERS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(content().json(developer.toString()));
        api.perform(get(DEVELOPERS)).andExpect(status().isOk())
                .andExpect(content().json("[" + developer + "]"));
    }

    @Test
    void filtersDeveloperSkillSearchByNameAndCount() throws Exception {
        long ava = createDeveloper("Ava Rao", "ava@example.com", "+919876543211", javaSkill, sqlSkill).get("id").asLong();
        long ravi = createDeveloper("Ravi Roy", "ravi@example.com", "+919876543212", javaSkill).get("id").asLong();
        createDeveloper("Mina Lee", "mina@example.com", "+919876543213", sqlSkill);

        api.perform(get(DEVELOPERS + "/search").param("skill", " jAvA "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(ava))
                .andExpect(jsonPath("$[0].skills.length()").value(2));
        api.perform(get(DEVELOPERS + "/search").param("skill", "Java").param("name", "rOY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ravi));
        api.perform(get(DEVELOPERS + "/search").param("skill", "Java").param("count", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        api.perform(get(DEVELOPERS + "/search").param("skill", "Java").param("count", "0"))
                .andExpect(status().isBadRequest());
        api.perform(get(DEVELOPERS + "/search")).andExpect(status().isBadRequest());
    }

    @Test
    void replacesDeveloperFieldsAndKeepsGeneratedFieldsAndRelationships() throws Exception {
        JsonNode original = createDeveloper("Ava Rao", "ava@example.com", "+919876543214", javaSkill);
        long id = original.get("id").asLong();
        createProject("DevConnect", id, javaSkill);

        Map<String, Object> replacement = Map.of("name", "Ava Lee", "email", "ava@example.com",
                "phoneNumber", "+919876543214", "bio", "New bio", "yearsOfExperience", 4.5,
                "id", 12345, "createdAt", "2000-01-01T00:00:00", "updatedAt", "2000-01-01T00:00:00");
        api.perform(body(put(DEVELOPERS + "/{id}", id), replacement))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Ava Lee"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.5))
                .andExpect(jsonPath("$.createdAt").value(original.get("createdAt").asText()))
                .andExpect(jsonPath("$.githubUrl").isEmpty())
                .andExpect(jsonPath("$.linkedinUrl").isEmpty())
                .andExpect(jsonPath("$.skills").isEmpty())
                .andExpect(jsonPath("$.activeProjectCount").value(1));
    }

    @Test
    void patchesOnlyRequestedDeveloperFields() throws Exception {
        JsonNode original = createDeveloper("Ava Rao", "ava@example.com", "+919876543215", javaSkill);
        long id = original.get("id").asLong();
        JsonNode patched = json.readTree(api.perform(body(patch(DEVELOPERS + "/{id}", id), Map.of("bio", "New bio")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        assertThat(patched.get("bio").asText()).isEqualTo("New bio");
        assertThat(patched.get("updatedAt").asText()).isNotEqualTo(original.get("updatedAt").asText());
        assertThat(patched).isEqualTo(original.deepCopy().asObject()
                .put("bio", "New bio").put("updatedAt", patched.get("updatedAt").asText()));
        api.perform(get(DEVELOPERS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(content().json(patched.toString()));
        api.perform(body(patch(DEVELOPERS + "/{id}", id), Map.of())).andExpect(status().isOk())
                .andExpect(content().json(patched.toString()));
        api.perform(patch(DEVELOPERS + "/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"githubUrl\":null,\"linkedInUrl\":null,\"skillIds\":[]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.githubUrl").isEmpty())
                .andExpect(jsonPath("$.linkedinUrl").isEmpty()).andExpect(jsonPath("$.skills").isEmpty());
    }

    @Test
    void rejectsDeveloperDuplicatesOnCreateAndUpdate() throws Exception {
        createDeveloper("Ava Rao", "ava@example.com", "+919876543216");
        long ravi = createDeveloper("Ravi Roy", "ravi@example.com", "+919876543217").get("id").asLong();

        api.perform(body(post(DEVELOPERS), developerRequest("Duplicate", "AVA@example.com", "+919876543218")))
                .andExpect(status().isConflict());
        api.perform(body(post(DEVELOPERS), developerRequest("Duplicate", "new@example.com", "+919876543216")))
                .andExpect(status().isConflict());
        api.perform(body(put(DEVELOPERS + "/{id}", ravi),
                        developerRequest("Ravi Roy", "ava@example.com", "+919876543217")))
                .andExpect(status().isConflict());
        api.perform(body(patch(DEVELOPERS + "/{id}", ravi), Map.of("phoneNumber", "+919876543216")))
                .andExpect(status().isConflict());
        api.perform(get(DEVELOPERS + "/{id}", ravi)).andExpect(jsonPath("$.phoneNumber").value("+919876543217"));
    }

    @Test
    void rejectsMissingDevelopersAndInvalidDeveloperWrites() throws Exception {
        long id = createDeveloper("Ava Rao", "ava@example.com", "+919876543219", javaSkill).get("id").asLong();
        api.perform(get(DEVELOPERS + "/{id}", MISSING_ID)).andExpect(status().isNotFound());
        api.perform(body(put(DEVELOPERS + "/{id}", MISSING_ID),
                        developerRequest("Ava Rao", "ava@example.com", "+919876543219")))
                .andExpect(status().isNotFound());
        api.perform(body(patch(DEVELOPERS + "/{id}", MISSING_ID), Map.of("bio", "Updated")))
                .andExpect(status().isNotFound());
        api.perform(body(put(DEVELOPERS + "/{id}", id), Map.of("bio", "Incomplete")))
                .andExpect(status().isBadRequest());
        api.perform(body(post(DEVELOPERS), developerRequest("Ava Rao", "not-an-email", "123")))
                .andExpect(status().isBadRequest());
        api.perform(body(post(DEVELOPERS), developerRequest("New User", "new@example.com", "+919876543220", MISSING_ID)))
                .andExpect(status().isBadRequest());
        api.perform(body(patch(DEVELOPERS + "/{id}", id), Map.of("bio", "Do not save", "skillIds", List.of(MISSING_ID))))
                .andExpect(status().isBadRequest());
        api.perform(body(patch(DEVELOPERS + "/{id}", id), Map.of("yearsOfExperience", 60.5)))
                .andExpect(status().isBadRequest());
        api.perform(patch(DEVELOPERS + "/{id}", id).contentType(APPLICATION_JSON).content("{\"name\":null}"))
                .andExpect(status().isBadRequest());
        api.perform(patch(DEVELOPERS + "/{id}", id).contentType(APPLICATION_JSON).content("{\"skillIds\":[null]}"))
                .andExpect(status().isBadRequest());
        api.perform(get(DEVELOPERS + "/{id}", id)).andExpect(jsonPath("$.bio").value("Backend developer"))
                .andExpect(jsonPath("$.skills[0]").value("Java"));
    }

    @Test
    void createsRetrievesListsAndSearchesProjects() throws Exception {
        long owner = createDeveloper("Ava Rao", "ava@example.com", "+919876543221").get("id").asLong();
        JsonNode project = createProject("DevConnect", owner, javaSkill, sqlSkill, javaSkill);
        long id = project.get("projectId").asLong();
        assertThat(project.get("ownerId").asLong()).isEqualTo(owner);
        assertThat(project.get("techStack").toString()).isEqualTo("[\"Java\",\"SQL\"]");
        assertThat(project.has("owner")).isFalse();
        api.perform(get(PROJECTS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(content().json(project.toString()));
        api.perform(get(PROJECTS)).andExpect(status().isOk())
                .andExpect(content().json("[" + project + "]"));
        api.perform(get(PROJECTS + "/search").param("skill", " jAvA ")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].projectId").value(id))
                .andExpect(jsonPath("$[0].techStack.length()").value(2));
        api.perform(get(PROJECTS + "/search").param("skill", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void looksUpOwnedAndJoinedProjectsWithoutDuplicates() throws Exception {
        long ava = createDeveloper("Ava Rao", "ava@example.com", "+919876543222").get("id").asLong();
        long ravi = createDeveloper("Ravi Roy", "ravi@example.com", "+919876543223").get("id").asLong();
        long mina = createDeveloper("Mina Lee", "mina@example.com", "+919876543224").get("id").asLong();
        long owned = createProject("Owned Project", ava).get("projectId").asLong();
        long joined = createProject("Joined Project", ravi).get("projectId").asLong();
        createProject("Unrelated Project", ravi);
        addMembership(owned, ava, ProjectMemberRole.OWNER);
        addMembership(joined, ava, ProjectMemberRole.CONTRIBUTOR);

        api.perform(get(PROJECTS + "/developers/{id}", ava)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].projectId").value(owned))
                .andExpect(jsonPath("$[1].projectId").value(joined));
        api.perform(get(DEVELOPERS + "/{id}", ava)).andExpect(jsonPath("$.activeProjectCount").value(1));
        api.perform(get(PROJECTS + "/developers/{id}", mina)).andExpect(status().isOk())
                .andExpect(content().json("[]"));
        api.perform(get(PROJECTS + "/developers/{id}", MISSING_ID)).andExpect(status().isNotFound());
    }

    @Test
    void replacesProjectAndKeepsIdCreationTimeAndMembers() throws Exception {
        long ava = createDeveloper("Ava Rao", "ava@example.com", "+919876543225").get("id").asLong();
        long ravi = createDeveloper("Ravi Roy", "ravi@example.com", "+919876543226").get("id").asLong();
        JsonNode original = createProject("DevConnect", ava, javaSkill);
        long id = original.get("projectId").asLong();
        addMembership(id, ava, ProjectMemberRole.CONTRIBUTOR);

        api.perform(body(put(PROJECTS + "/{id}", id), Map.of("projectTitle", "New Project", "description", "New description",
                        "ownerId", ravi, "projectId", 12345, "createdAt", "2000-01-01T00:00:00", "members", List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(id))
                .andExpect(jsonPath("$.projectTitle").value("New Project"))
                .andExpect(jsonPath("$.description").value("New description"))
                .andExpect(jsonPath("$.ownerId").value(ravi))
                .andExpect(jsonPath("$.createdAt").value(original.get("createdAt").asText()))
                .andExpect(jsonPath("$.githubUrl").isEmpty())
                .andExpect(jsonPath("$.techStack").isEmpty());
        api.perform(get(PROJECTS + "/developers/{id}", ava)).andExpect(jsonPath("$[0].projectId").value(id));
    }

    @Test
    void patchesOnlyRequestedProjectFields() throws Exception {
        long owner = createDeveloper("Ava Rao", "ava@example.com", "+919876543227").get("id").asLong();
        JsonNode original = createProject("DevConnect", owner, javaSkill);
        long id = original.get("projectId").asLong();
        String updatedProject = original.deepCopy().asObject().put("description", "Changed").toString();

        api.perform(body(patch(PROJECTS + "/{id}", id), Map.of("description", "Changed")))
                .andExpect(status().isOk()).andExpect(content().json(updatedProject));
        api.perform(get(PROJECTS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(content().json(updatedProject));
        api.perform(body(patch(PROJECTS + "/{id}", id), Map.of("techStackIds", List.of(sqlSkill))))
                .andExpect(status().isOk()).andExpect(content().json(
                        original.deepCopy().asObject().put("description", "Changed")
                                .set("techStack", json.valueToTree(List.of("SQL"))).toString()));
        api.perform(patch(PROJECTS + "/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"githubUrl\":null,\"techStackIds\":[]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.githubUrl").isEmpty())
                .andExpect(jsonPath("$.techStack").isEmpty());
    }

    @Test
    void rejectsDuplicateProjectTitlesForTheSameOwner() throws Exception {
        long ava = createDeveloper("Ava Rao", "ava@example.com", "+919876543228").get("id").asLong();
        long ravi = createDeveloper("Ravi Roy", "ravi@example.com", "+919876543229").get("id").asLong();
        createProject("DevConnect", ava);
        long other = createProject("DevConnect", ravi).get("projectId").asLong();
        api.perform(body(post(PROJECTS), projectRequest(" DevConnect ", ava))).andExpect(status().isConflict());
        api.perform(body(put(PROJECTS + "/{id}", other), projectRequest("DevConnect", ava)))
                .andExpect(status().isConflict());
        api.perform(body(patch(PROJECTS + "/{id}", other), Map.of("ownerId", ava)))
                .andExpect(status().isConflict());
        api.perform(get(PROJECTS + "/{id}", other)).andExpect(jsonPath("$.ownerId").value(ravi));
    }

    @Test
    void rejectsMissingProjectsAndInvalidProjectWrites() throws Exception {
        long owner = createDeveloper("Ava Rao", "ava@example.com", "+919876543230").get("id").asLong();
        long id = createProject("DevConnect", owner, javaSkill).get("projectId").asLong();
        api.perform(get(PROJECTS + "/{id}", MISSING_ID)).andExpect(status().isNotFound());
        api.perform(body(put(PROJECTS + "/{id}", MISSING_ID), projectRequest("DevConnect", owner)))
                .andExpect(status().isNotFound());
        api.perform(body(patch(PROJECTS + "/{id}", MISSING_ID), Map.of("description", "Changed")))
                .andExpect(status().isNotFound());
        api.perform(body(post(PROJECTS), projectRequest("DevConnect", MISSING_ID)))
                .andExpect(status().isBadRequest());
        api.perform(body(put(PROJECTS + "/{id}", id), Map.of("description", "Incomplete")))
                .andExpect(status().isBadRequest());
        api.perform(body(put(PROJECTS + "/{id}", id), projectRequest("DevConnect", owner, MISSING_ID)))
                .andExpect(status().isBadRequest());
        api.perform(body(patch(PROJECTS + "/{id}", id), Map.of("ownerId", MISSING_ID)))
                .andExpect(status().isBadRequest());
        api.perform(patch(PROJECTS + "/{id}", id).contentType(APPLICATION_JSON).content("{\"techStackIds\":null}"))
                .andExpect(status().isBadRequest());
        api.perform(patch(PROJECTS + "/{id}", id).contentType(APPLICATION_JSON).content("[\"not an object\"]"))
                .andExpect(status().isBadRequest());
        api.perform(get(PROJECTS + "/{id}", id)).andExpect(jsonPath("$.techStack[0]").value("Java"));
    }

    @Test
    void rejectsFractionalRelationshipIds() throws Exception {
        long owner = createDeveloper("Ava Rao", "ava@example.com", "+919876543231", javaSkill).get("id").asLong();
        long project = createProject("DevConnect", owner, javaSkill).get("projectId").asLong();

        api.perform(body(post(PROJECTS), Map.of("projectTitle", "Another project",
                        "description", "A community project", "ownerId", owner + 0.5)))
                .andExpect(status().isBadRequest());
        api.perform(body(patch(PROJECTS + "/{id}", project), Map.of("techStackIds", List.of(sqlSkill + 0.5))))
                .andExpect(status().isBadRequest());
        api.perform(body(patch(DEVELOPERS + "/{id}", owner), Map.of("skillIds", List.of(sqlSkill + 0.5))))
                .andExpect(status().isBadRequest());
        api.perform(get(PROJECTS + "/{id}", project)).andExpect(jsonPath("$.techStack[0]").value("Java"));
        api.perform(get(DEVELOPERS + "/{id}", owner)).andExpect(jsonPath("$.skills[0]").value("Java"));
    }

    @Test
    void rejectsWhitespaceOnlyPatchFields() throws Exception {
        long owner = createDeveloper("Ava Rao", "ava@example.com", "+919876543232").get("id").asLong();
        long project = createProject("DevConnect", owner).get("projectId").asLong();
        String blank = "\u2003\u2003";

        for (String field : List.of("projectTitle", "description")) {
            api.perform(body(patch(PROJECTS + "/{id}", project), Map.of(field, blank)))
                    .andExpect(status().isBadRequest());
        }
        for (String field : List.of("name", "bio")) {
            api.perform(body(patch(DEVELOPERS + "/{id}", owner), Map.of(field, blank)))
                    .andExpect(status().isBadRequest());
        }
        api.perform(get(PROJECTS + "/{id}", project)).andExpect(jsonPath("$.projectTitle").value("DevConnect"));
        api.perform(get(DEVELOPERS + "/{id}", owner)).andExpect(jsonPath("$.name").value("Ava Rao"));
    }

    @Test
    void returnsEmptyListsAndKeepsHealthEndpointsAvailable() throws Exception {
        api.perform(get(DEVELOPERS)).andExpect(status().isOk()).andExpect(content().json("[]"));
        api.perform(get(PROJECTS)).andExpect(status().isOk()).andExpect(content().json("[]"));
        api.perform(get(DEVELOPERS + "/search").param("skill", "Java"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        api.perform(get(PROJECTS + "/search").param("skill", "Java"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        api.perform(get("/health")).andExpect(status().isOk());
        api.perform(get("/api/v1/status")).andExpect(status().isOk());
    }

    private JsonNode createDeveloper(String name, String email, String phoneNumber, Long... skillIds) throws Exception {
        return create(DEVELOPERS, developerRequest(name, email, phoneNumber, skillIds), "id");
    }

    private JsonNode createProject(String title, long ownerId, Long... skillIds) throws Exception {
        return create(PROJECTS, projectRequest(title, ownerId, skillIds), "projectId");
    }

    private JsonNode create(String path, Map<String, Object> request, String idField) throws Exception {
        var response = api.perform(body(post(path), request)).andExpect(status().isCreated())
                .andReturn().getResponse();
        JsonNode created = json.readTree(response.getContentAsString());
        assertThat(response.getHeader("Location")).endsWith(path + "/" + created.get(idField).asLong());
        return created;
    }

    private Map<String, Object> developerRequest(String name, String email, String phoneNumber, Long... skillIds) {
        return Map.of("name", name, "email", email, "phoneNumber", phoneNumber, "bio", "Backend developer",
                "yearsOfExperience", 3.5, "skillIds", List.of(skillIds), "githubUrl", "https://github.com/example",
                "linkedInUrl", "https://www.linkedin.com/in/example");
    }

    private Map<String, Object> projectRequest(String title, long ownerId, Long... skillIds) {
        return Map.of("projectTitle", title, "description", "A community project", "ownerId", ownerId,
                "techStackIds", List.of(skillIds), "githubUrl", "https://github.com/example/devconnect");
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Map<String, Object> body) {
        return request.contentType(APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    private long insertSkill(String name) {
        return database.queryForObject("insert into skills (name, category) values (?, 'Technology') returning skill_id",
                Long.class, name);
    }

    private void addMembership(long projectId, long developerId, ProjectMemberRole role) {
        database.update("insert into project_members (project_id, developer_id, role, joined_at) values (?, ?, ?, now())",
                projectId, developerId, role.name());
    }
}
