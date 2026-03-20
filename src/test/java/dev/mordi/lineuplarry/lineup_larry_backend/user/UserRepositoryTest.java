package dev.mordi.lineuplarry.lineup_larry_backend.user;

import java.util.List;

import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import dev.mordi.lineuplarry.lineup_larry_backend.lineup.LineupIdTitleDTO;
import dev.mordi.lineuplarry.lineup_larry_backend.user.exceptions.InvalidUserException;

import static dev.mordi.lineuplarry.lineup_larry_backend.test.jooq.database.Tables.LIKES;
import static dev.mordi.lineuplarry.lineup_larry_backend.test.jooq.database.Tables.LINEUP;
import static org.jooq.impl.DSL.selectFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@JooqTest
@Import({ UserRepository.class })
@Sql("/test-data.sql")
@Testcontainers
public class UserRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    UserRepository userRepository;

    @Autowired
    DSLContext dsl;

    @Test
    void successfulGetByIdExistingUser() {
        assertThat(userRepository.getUserById(1L)).contains(new User(1L, "userOne"));
    }

    @Test
    void getByIdOnNonexistentUser() {
        assertThat(userRepository.getUserById(22L)).isEmpty();
    }

    @Test
    void successfulUserCreation() {
        User user = new User(null, "bob");

        User savedUser = userRepository.createUser(user);

        assertThat(savedUser).isNotNull();
        assertThat(savedUser.username()).isEqualTo("bob");
        assertThat(savedUser.id()).isEqualTo(101L);
    }

    @Test
    void successfulUpdate() {
        User updatedUserData = new User(1L, "billy");

        assertThat(userRepository.getUserById(1L)).contains(new User(1L, "userOne"));

        userRepository.updateUser(updatedUserData.id(), updatedUserData);

        assertThat(userRepository.getUserById(1L)).contains(updatedUserData);
    }

    @Test
    void failDeleteForNonExistingUser() {
        assertThrows(InvalidUserException.UserNotFoundException.class, () -> {
            userRepository.deleteUser(22L);
        });
    }

    // delete user with lineups, cascading, meaning lineups and dependent likes tied
    // to this user also get deleted
    @Test
    void successfulDeleteUserWithLineups() {
        long deletedUserId = 2L;
        List<Long> deletedLineupIds = List.of(2L, 3L, 9L);

        assertThat(userRepository.getUserById(deletedUserId)).isPresent();
        assertThat(totalLineupCount()).isEqualTo(26);
        assertThat(lineupCountForUser(deletedUserId)).isEqualTo(3);
        assertThat(lineupCountForIds(deletedLineupIds)).isEqualTo(3);
        assertThat(totalLikeCount()).isEqualTo(21);
        assertThat(likeCountForUser(deletedUserId)).isEqualTo(7);
        assertThat(likeCountForLineups(deletedLineupIds)).isEqualTo(5);

        userRepository.deleteUser(deletedUserId);

        assertThat(userRepository.getUserById(deletedUserId)).isEmpty();
        assertThat(totalLineupCount()).isEqualTo(23);
        assertThat(lineupCountForUser(deletedUserId)).isZero();
        assertThat(lineupCountForIds(deletedLineupIds)).isZero();
        assertThat(totalLikeCount()).isEqualTo(10);
        assertThat(likeCountForUser(deletedUserId)).isZero();
        assertThat(likeCountForLineups(deletedLineupIds)).isZero();
    }

    // getUserSummary
    @Test
    void successfulGetUserSummary() {
        UserSummaryDTO userSummary = userRepository.getUserSummary(3L);

        // expected Data:
        List<LineupIdTitleDTO> recentlyCreatedLineups = List.of(
                new LineupIdTitleDTO(22L, "titleFour"), new LineupIdTitleDTO(23L, "titleFour"),
                new LineupIdTitleDTO(24L, "titleFour"), new LineupIdTitleDTO(25L, "titleFour"),
                new LineupIdTitleDTO(26L, "titleFour"));

        List<LineupIdTitleDTO> mostLikedLineups = List.of(new LineupIdTitleDTO(22L, "titleFour"),
                new LineupIdTitleDTO(20L, "titleFour"), new LineupIdTitleDTO(14L, "titleFour"),
                new LineupIdTitleDTO(11L, "sick pop flash"),
                new LineupIdTitleDTO(4L, "lineupFour"));

        List<LineupIdTitleDTO> recentlyLikedLineups = List.of(new LineupIdTitleDTO(1L, "lineupOne"),
                new LineupIdTitleDTO(20L, "titleFour"), new LineupIdTitleDTO(9L, "teleport thingy"),
                new LineupIdTitleDTO(15L, "titleFour"), new LineupIdTitleDTO(22L, "titleFour"));

        UserSummaryDTO expectedResult = new UserSummaryDTO(3L, "userThree", recentlyCreatedLineups,
                mostLikedLineups, recentlyLikedLineups);

        assertThat(userSummary).isEqualTo(expectedResult);
    }

    @Test
    void getUserSummaryOnUserWithNoData() {
        UserSummaryDTO userSummaryDTO = userRepository.getUserSummary(5L);

        List<LineupIdTitleDTO> emptyList = List.of();

        assertThat(userSummaryDTO.userId()).isEqualTo(5L);
        assertThat(userSummaryDTO.username()).isEqualTo("userFive");
        assertThat(userSummaryDTO.recentLineups()).isEqualTo(emptyList);
        assertThat(userSummaryDTO.mostLikedLineups()).isEqualTo(emptyList);
        assertThat(userSummaryDTO.recentlyLikedLineups()).isEqualTo(emptyList);
    }

    @Test
    void getUserSummaryOnNonexistentUser() {
        assertThrows(InvalidUserException.UserNotFoundException.class, () -> {
            userRepository.getUserSummary(999L);
        });
    }

    private int totalLineupCount() {
        return dsl.fetchCount(selectFrom(LINEUP));
    }

    private int lineupCountForUser(long userId) {
        return dsl.fetchCount(selectFrom(LINEUP).where(LINEUP.USER_ID.eq(userId)));
    }

    private int lineupCountForIds(List<Long> lineupIds) {
        return dsl.fetchCount(selectFrom(LINEUP).where(LINEUP.ID.in(lineupIds)));
    }

    private int totalLikeCount() {
        return dsl.fetchCount(selectFrom(LIKES));
    }

    private int likeCountForUser(long userId) {
        return dsl.fetchCount(selectFrom(LIKES).where(LIKES.USER_ID.eq(userId)));
    }

    private int likeCountForLineups(List<Long> lineupIds) {
        return dsl.fetchCount(selectFrom(LIKES).where(LIKES.LINEUP_ID.in(lineupIds)));
    }
}
