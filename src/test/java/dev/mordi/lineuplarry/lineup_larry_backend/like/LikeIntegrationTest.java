package dev.mordi.lineuplarry.lineup_larry_backend.like;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.json.JsonCompareMode;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import dev.mordi.lineuplarry.lineup_larry_backend.shared.RestIntegrationTestSupport;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Sql("/test-data.sql")
@Testcontainers
@AutoConfigureRestTestClient
public class LikeIntegrationTest extends RestIntegrationTestSupport {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Test
    void successfullyLikeLineup() {
        Like responseBody = client.post()
                .uri("/api/likes")
                .body(new Like(2L, 5L, null))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Like.class)
                .returnResult()
                .getResponseBody();

        assertThat(responseBody.createdAt()).isNotNull();
    }

    @Test
    void likeAnAlreadyLikedLineup() {
        Like existing = getOkBody("/api/likes/user/2/lineup/2",
                new ParameterizedTypeReference<Like>() {
                });

        Like response = client.post()
                .uri("/api/likes")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Like(2L, 2L, null))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Like.class)
                .returnResult()
                .getResponseBody();

        assertThat(response.createdAt()).isNotNull();
        assertThat(response).isEqualTo(existing);
    }

    @Test
    void getNonexistentLikeById() {
        String response = getBody("/api/likes/user/2/lineup/999", HttpStatus.NOT_FOUND);

        assertThat(response).contains("Like not found");
        assertThat(response).contains("LIKE_NOT_FOUND");
    }

    @Test
    void removeLike() {
        client.method(HttpMethod.DELETE)
                .uri("/api/likes/2")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Like(2L, 2L, null))
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void removeNonexistentLike() {
        client.method(HttpMethod.DELETE)
                .uri("/api/likes/999")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Like(2L, 999L, null))
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                          "status": 404,
                          "title": "Like not found",
                          "code": "LIKE_NOT_FOUND",
                          "detail": "The like between userId: '2' and lineupId '999' does not exist",
                          "instance": "/api/likes/999",
                          "type": "https://lineup-larry.dev/problems/likes/not-found"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulGetLikesByUser() {
        List<Like> likes = getOkBody("/api/likes/user/2",
                new ParameterizedTypeReference<List<Like>>() {
                });

        assertThat(likes).hasSize(7);
        assertThat(likes).extracting(Like::userId).containsOnly(2L);
        assertThat(likes).extracting(Like::lineupId)
                .containsExactly(2L, 1L, 22L, 23L, 12L, 14L, 20L);
    }

    @Test
    void getLikesOnNonexistentUser() {
        client.get()
                .uri("/api/likes/user/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .json("""
                        {
                          "status": 404,
                          "title": "User not found",
                          "code": "USER_NOT_FOUND",
                          "detail": "User with id: '999' was not found",
                          "instance": "/api/likes/user/999",
                          "type": "https://lineup-larry.dev/problems/users/not-found"
                        }
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulGetLikesByLineup() {
        client.get()
                .uri("/api/likes/lineup/2")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .json("""
                        [
                        {"userId": 1, "lineupId": 2},
                        {"userId": 2, "lineupId": 2}
                        ]
                        """, JsonCompareMode.LENIENT);
    }

    @Test
    void getLikesByLineupOnNonexistentLineup() {
        client.get()
                .uri("/api/likes/lineup/999")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .json("""
                        {
                        "status": 404,
                        "title": "Lineup not found",
                        "code": "LINEUP_NOT_FOUND",
                        "detail": "No lineup with id: '999' exists",
                        "instance": "/api/likes/lineup/999",
                        "type": "https://lineup-larry.dev/problems/lineups/not-found"
                        }
                            """, JsonCompareMode.LENIENT);
    }

    @Test
    void successfulGetLikeCountByLineup() {
        client.get()
                .uri("/api/likes/lineup/2/count")
                .exchange()
                .expectStatus().isOk()
                .expectBody(Long.class)
                .isEqualTo(2L);
    }

    @Test
    void getLikeCountByLineupOnNonexistentLineup() {
        client.get()
                .uri("/api/likes/lineup/999/count")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .json("""
                        {
                        "status": 404,
                        "title": "Lineup not found",
                        "code": "LINEUP_NOT_FOUND",
                        "detail": "No lineup with id: '999' exists",
                        "instance": "/api/likes/lineup/999/count",
                        "type": "https://lineup-larry.dev/problems/lineups/not-found"
                        }
                            """, JsonCompareMode.LENIENT);
    }
}
