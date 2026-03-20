package dev.mordi.lineuplarry.lineup_larry_backend.like;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import dev.mordi.lineuplarry.lineup_larry_backend.like.exceptions.InvalidLikeException;
import dev.mordi.lineuplarry.lineup_larry_backend.lineup.exceptions.InvalidLineupException;
import dev.mordi.lineuplarry.lineup_larry_backend.user.exceptions.InvalidUserException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@JooqTest
@Import({ LikeRepository.class })
@Sql("/test-data.sql")
@Testcontainers
public class LikeRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    LikeRepository likeRepository;

    @Test
    void getAllLikes() {
        List<Like> res = likeRepository.getAllLikes();

        assertThat(res).hasSize(21);
        assertThat(res.getFirst())
                .usingRecursiveComparison()
                .ignoringFields("createdAt")
                .isEqualTo(new Like(1L, 2L, null));
    }

    @Test
    void likeLineup() {
        Like res = likeRepository.likeLineup(new Like(2L, 5L, null));

        assertThat(res)
                .usingRecursiveComparison()
                .ignoringFields("createdAt")
                .isEqualTo(new Like(2L, 5L, null));
        assertThat(res.createdAt()).isNotNull();
    }

    @Test
    void likeAnAlreadyLikedLineup() {
        Like res = likeRepository.likeLineup(new Like(2L, 2L, null));

        assertThat(res)
                .usingRecursiveComparison()
                .ignoringFields("createdAt")
                .isEqualTo(new Like(2L, 2L, null));
        assertThat(res.createdAt()).isNotNull();
    }

    @Test
    void failToCreateLikeOnInvalidLineupId() {
        assertThrows(InvalidLineupException.NoSuchLineupException.class, () -> {
            likeRepository.likeLineup(new Like(2L, 999L, null));
        });
    }

    @Test
    void removeLike() {
        assertThat(likeRepository.getLikeById(2L, 2L)).isPresent();

        likeRepository.removeLike(new Like(2L, 2L, null));

        assertThat(likeRepository.getLikeById(2L, 2L)).isEmpty();
    }

    @Test
    void failToRemoveNonexistentLike() {
        assertThrows(InvalidLikeException.LikeNotFound.class, () -> {
            likeRepository.removeLike(new Like(2L, 999L, null));
        });
    }

    @Test
    void successfulLikesByUser() {
        List<Like> userTwosLikes = likeRepository.getLikesByUser(2L);

        List<Like> expectedLikesList = List.of(
                new Like(2L, 2L, null),
                new Like(2L, 1L, null),
                new Like(2L, 22L, null),
                new Like(2L, 23L, null),
                new Like(2L, 12L, null),
                new Like(2L, 14L, null),
                new Like(2L, 20L, null));

        assertThat(userTwosLikes)
                .usingRecursiveComparison()
                .ignoringFields("createdAt")
                .isEqualTo(expectedLikesList);
    }

    @Test
    void getLikesFromNonexistentUser() {
        assertThrows(InvalidUserException.UserNotFoundException.class, () -> {
            likeRepository.getLikesByUser(999L);
        });
    }

    @Test
    void successfulGetLikesByLineup() {
        List<Like> likesForLineupTwo = likeRepository.getLikesByLineup(2L);

        List<Like> expectedLikes = List.of(new Like(1L, 2L, null), new Like(2L, 2L, null));

        assertThat(likesForLineupTwo)
                .usingRecursiveComparison()
                .ignoringFields("createdAt")
                .isEqualTo(expectedLikes);
    }

    @Test
    void getLikesByLineupOnNonexistentLineup() {
        assertThrows(InvalidLineupException.NoSuchLineupException.class, () -> {
            likeRepository.getLikesByLineup(999L);
        });
    }

    @Test
    void successfulGetLikeCountByLineup() {
        assertThat(likeRepository.getLikeCountByLineup(2L)).isEqualTo(2L);
    }

    @Test
    void getLikeCountOnNonexistentLineup() {
        assertThrows(InvalidLineupException.NoSuchLineupException.class, () -> {
            likeRepository.getLikeCountByLineup(999L);
        });
    }
}
