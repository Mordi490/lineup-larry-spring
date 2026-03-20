package dev.mordi.lineuplarry.lineup_larry_backend.lineup;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.json.JsonCompareMode;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import dev.mordi.lineuplarry.lineup_larry_backend.enums.Agent;
import dev.mordi.lineuplarry.lineup_larry_backend.enums.Map;
import dev.mordi.lineuplarry.lineup_larry_backend.shared.RestIntegrationTestSupport;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Sql("/test-data.sql")
@Testcontainers
@AutoConfigureRestTestClient
public class LineupIntegrationTest extends RestIntegrationTestSupport {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Test
    void successfulGetAll() {
        List<LineupWithAuthorDTO> response = getOkBody("/api/lineups",
                new ParameterizedTypeReference<List<LineupWithAuthorDTO>>() {
                });

        assertThat(response).hasSize(20);
        assertThat(response.getFirst())
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(new LineupWithAuthorDTO(1L, Agent.SOVA, Map.ASCENT, "lineupOne",
                        "bodyOne", 1L, null, null, "userOne"));
        assertThat(response.getLast())
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(new LineupWithAuthorDTO(20L, Agent.FADE, Map.LOTUS, "titleFour", "bodyFour", 3L,
                        null, null, "userThree"));

    }

    @Test
    void failGetByTitleOnBlankSearchTitle() {
        client.get()
                .uri("/api/lineups?title=    ")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 400,
                        "title": "Invalid search title",
                        "code": "LINEUP_TITLE_BLANK",
                        "detail": "Lineup title cannot be blank",
                        "instance": "/api/lineups",
                        "type": "https://lineup-larry.dev/problems/lineups/title-blank"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void failGetByTitleOnEmptySearchTitle() {
        client.get()
                .uri("/api/lineups?title=")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody() // TODO: fix war crime
                .json("""
                        {
                        "status": 400,
                        "title": "Bad Request",
                        "code": "REQUEST_CONSTRAINT_VIOLATION",
                        "detail": "getLineups.title: Title must be between 3 and 40 characters",
                        "instance": "/api/lineups",
                        "type": "https://lineup-larry.dev/problems/validation/constraint-violation"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulGetById() {
        LineupWithAuthorDTO response = client.get()
                .uri("/api/lineups/1")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody(new ParameterizedTypeReference<LineupWithAuthorDTO>() {
                })
                .returnResult()
                .getResponseBody();

        assertThat(response)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(new LineupWithAuthorDTO(1L, Agent.SOVA, Map.ASCENT, "lineupOne",
                        "bodyOne", 1L, null, null, "userOne"));
    }

    @Test
    void failToGetByIdOnNonexistentId() {
        client.get()
                .uri("/api/lineups/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 404,
                        "title": "Lineup not found",
                        "code": "LINEUP_NOT_FOUND",
                        "detail": "No lineup with id: '999' exists",
                        "instance": "/api/lineups/999",
                        "type": "https://lineup-larry.dev/problems/lineups/not-found"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulGetAllLineupsFromUser() {
        List<LineupWithAuthorDTO> response = getOkBody("/api/lineups/user/2",
                new ParameterizedTypeReference<List<LineupWithAuthorDTO>>() {
                });

        List<LineupWithAuthorDTO> expectedLineups = List.of(
                new LineupWithAuthorDTO(2L, Agent.SOVA, Map.ASCENT, "lineupTwo", "bodyTwo", 2L,
                        null, null, "userTwo"),
                new LineupWithAuthorDTO(3L, Agent.BRIMSTONE, Map.BIND, "lineupThree", "bodyThree",
                        2L, null, null, "userTwo"),
                new LineupWithAuthorDTO(9L, Agent.YORU, Map.HAVEN, "teleport thingy",
                        "good for post plant", 2L, null, null, "userTwo"));

        assertThat(response)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(expectedLineups);
    }

    @Test
    void failGetAlLineupsFromUserWithInvalidUserId() {
        client.get()
                .uri("/api/lineups/user/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 404,
                        "title": "User not found",
                        "code": "LINEUP_USER_NOT_FOUND",
                        "detail": "No user with id: '999' exists",
                        "instance": "/api/lineups/user/999",
                        "type": "https://lineup-larry.dev/problems/lineups/user-not-found"
                        }
                              """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulCreateLineup() {
        Lineup lineupToCreate = new Lineup(null, Agent.SOVA, Map.ASCENT, "lineup to create",
                "body to create", 2L, null, null);

        Lineup response = client.post()
                .uri("/api/lineups")
                .contentType(MediaType.APPLICATION_JSON)
                .body(lineupToCreate)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Lineup.class)
                .returnResult()
                .getResponseBody();

        assertThat(response.id()).isEqualTo(101);
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.updatedAt()).isNotNull();
    }

    @Test
    void failCreateOnNullTitle() {
        client.post()
                .uri("/api/lineups")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                        "title": null,
                        "body":"valid body",
                        "agent":"SOVA",
                        "map":"ASCENT",
                        "userId":2
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                          "status": 400,
                          "title": "Invalid data",
                          "code": "REQUEST_INVALID_BODY",
                          "instance": "/api/lineups",
                          "type": "https://lineup-larry.dev/problems/request/invalid-body"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void failCreateOnInvalidAgent() {
        client.post()
                .uri("/api/lineups")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                        "title":"valid title",
                        "body":"valid body",
                        "agent":"invalidAgent",
                        "map":"ASCENT",
                        "userId":2
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 400,
                        "title": "Invalid agent",
                        "code": "LINEUP_INVALID_AGENT",
                        "instance": "/api/lineups",
                        "type": "https://lineup-larry.dev/problems/lineups/invalid-agent"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void failCreateOnInvalidMap() {
        client.post()
                .uri("/api/lineups")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                        "title":"valid title",
                        "body":"valid body",
                        "agent":"SOVA",
                        "map":"invalidMap",
                        "userId":2
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 400,
                        "title": "Invalid map",
                        "code": "LINEUP_INVALID_MAP",
                        "instance": "/api/lineups",
                        "type": "https://lineup-larry.dev/problems/lineups/invalid-map"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulUpdate() {
        Lineup updatedLineup = new Lineup(1L, Agent.SOVA, Map.ASCENT, "updated title",
                "updated body", 1L, null, null);

        client.put()
                .uri("/api/lineups/1")
                .contentType(MediaType.APPLICATION_JSON)
                .body(updatedLineup)
                .exchange()
                .expectStatus().isOk()
                .expectBody().isEmpty();

        LineupWithAuthorDTO response = client.get()
                .uri("/api/lineups/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<LineupWithAuthorDTO>() {
                })
                .returnResult()
                .getResponseBody();

        assertThat(response)
                .usingRecursiveComparison()
                .ignoringFields("authorUsername", "createdAt", "updatedAt")
                .isEqualTo(updatedLineup);
    }

    @Test
    void failUpdateOnNullLineupId() {
        Lineup badUpdatedLineup = new Lineup(null, Agent.SOVA, Map.ASCENT, "updated title",
                "updated body", 1L, null, null);

        client.put()
                .uri("/api/lineups/1")
                .contentType(MediaType.APPLICATION_JSON)
                .body(badUpdatedLineup)
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 400,
                        "title": "Lineup id's cannot be altered",
                        "code": "LINEUP_ID_MISMATCH",
                        "detail": "Cannot change lineup id from: '1' to: 'null'",
                        "instance": "/api/lineups/1",
                        "type": "https://lineup-larry.dev/problems/lineups/id-mismatch"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void failGetAllLineupsOnInvalidAgent() {
        client.get()
                .uri("/api/lineups?agent=notARealAgent")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 400,
                        "title": "Invalid agent",
                        "code": "LINEUP_INVALID_AGENT",
                        "detail": "The agent: 'notARealAgent' is not a valid agent",
                        "instance": "/api/lineups",
                        "type": "https://lineup-larry.dev/problems/lineups/invalid-agent"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void failGetAllLineupsFromAnInvalidMap() {
        client.get()
                .uri("/api/lineups?map=thisIsNotAMap")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 400,
                        "title": "Invalid map",
                        "code": "LINEUP_INVALID_MAP",
                        "detail": "The map: 'thisIsNotAMap' is not a valid map",
                        "instance": "/api/lineups",
                        "type": "https://lineup-larry.dev/problems/lineups/invalid-map"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void getAllLineupByAgentMapAndTitle() {
        List<LineupWithAuthorDTO> response = getOkBody(
                "/api/lineups?agent=brimstone&map=bind&title=lineupThree",
                new ParameterizedTypeReference<List<LineupWithAuthorDTO>>() {
                });

        List<LineupWithAuthorDTO> expectedLineup = List.of(new LineupWithAuthorDTO(3L,
                Agent.BRIMSTONE, Map.BIND, "lineupThree", "bodyThree", 2L, null, null, "userTwo"));

        assertThat(response)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(expectedLineup);
    }

    @Test
    void findByAgentAndMapAndTitlePaginatedSeek() {
        List<LineupWithAuthorDTO> response = getOkBody(
                "/api/lineups?agent=killjoy&map=icebox&title=same+name&lastValue=5",
                new ParameterizedTypeReference<List<LineupWithAuthorDTO>>() {
                });

        List<LineupWithAuthorDTO> expectedLineup = List.of(new LineupWithAuthorDTO(6L,
                Agent.KILLJOY, Map.ICEBOX, "same name", "bodyFour", 3L, null, null,
                "userThree"));

        assertThat(response)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(expectedLineup);
    }

    @Test
    void successfulDelete() {
        client.delete()
                .uri("/api/lineups/2")
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void deleteOnNonexistentLineup() {
        client.delete()
                .uri("/api/lineups/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                        "status": 404,
                        "title": "Lineup not found",
                        "code": "LINEUP_NOT_FOUND",
                        "detail": "No lineup with id: '999' exists",
                        "instance": "/api/lineups/999",
                        "type": "https://lineup-larry.dev/problems/lineups/not-found"
                        }
                        """, JsonCompareMode.LENIENT);
    }
}
