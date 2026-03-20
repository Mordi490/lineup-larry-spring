package dev.mordi.lineuplarry.lineup_larry_backend.lineup;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import dev.mordi.lineuplarry.lineup_larry_backend.enums.Agent;
import dev.mordi.lineuplarry.lineup_larry_backend.enums.Map;
import dev.mordi.lineuplarry.lineup_larry_backend.lineup.exceptions.InvalidLineupException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@JooqTest
@Import({ LineupRepository.class })
@Sql("/test-data.sql")
@Testcontainers
public class LineupRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    LineupRepository lineupRepository;

    @Test
    void successfulGetById() {
        Optional<LineupWithAuthorDTO> lineup = lineupRepository.getLineupById(1L);

        assertThat(lineup).isPresent();
        assertThat(lineup.orElseThrow())
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(new LineupWithAuthorDTO(1L, Agent.SOVA, Map.ASCENT, "lineupOne",
                        "bodyOne", 1L, null, null, "userOne"));
    }

    @Test
    void failToFetchNonExistentLineup() {
        assertThat(lineupRepository.getLineupById(44L)).isEmpty();
    }

    @Test
    void successfulCreationOfLineup() {
        Lineup newLineup = new Lineup(null, Agent.SOVA, Map.ASCENT, "newly created lineup",
                "newly created lineup body", 2L, null, null);

        Lineup res = lineupRepository.createLineup(newLineup);

        assertThat(res.id()).isNotNull();
        assertThat(res.title()).isEqualTo(newLineup.title());
        assertThat(res.body()).isEqualTo(newLineup.body());
        assertThat(res.userId()).isEqualTo(newLineup.userId());
        assertThat(res.createdAt()).isNotNull();
        assertThat(res.updatedAt()).isNotNull();
    }

    @Test
    void failCreateDueToUsingNonexistentUserId() {
        Lineup lineupWithNonexistentUserId = new Lineup(null, Agent.SOVA, Map.ASCENT, "valid title",
                "valid body", 999L, null, null);

        assertThrows(InvalidLineupException.UserIdInvalidException.class, () -> {
            lineupRepository.createLineup(lineupWithNonexistentUserId);
        });
    }

    @Test
    void successfulUpdate() {
        Lineup newLineupData = new Lineup(1L, Agent.KILLJOY, Map.SUNSET, "updated title",
                "updated body", 1L, null, null);
        lineupRepository.updateLineup(newLineupData);

        assertThat(lineupRepository.getLineupById(1L)).isPresent();
        assertThat(lineupRepository.getLineupById(1L).orElseThrow()).usingRecursiveComparison()
                .ignoringFields("authorUsername", "createdAt", "updatedAt")
                .isEqualTo(newLineupData);
    }

    @Test
    void deleteNonExistentLineup() {
        assertThrows(InvalidLineupException.NoSuchLineupException.class, () -> {
            lineupRepository.deleteLineup(42L);
        });
    }

    @Test
    void successfulGetAllLineupsFromUser() {
        Optional<List<LineupWithAuthorDTO>> lineupsFromUser = lineupRepository
                .getLineupsByUserId(2L, 20L, null);

        assertThat(lineupsFromUser).isPresent();
        assertThat(lineupsFromUser.get().size()).isEqualTo(3);
        assertThat(lineupsFromUser.get().getFirst().title()).isEqualTo("lineupTwo");
        assertThat(lineupsFromUser.get().getLast().title()).isEqualTo("teleport thingy");
    }

    @Test
    void successfulGetAllLineupsFromUserWithZeroLineups() {
        Optional<List<LineupWithAuthorDTO>> lineupsFromUser = lineupRepository
                .getLineupsByUserId(4L, 20L, null);

        assertThat(lineupsFromUser).isPresent();
        assertThat(lineupsFromUser.get().size()).isZero();
    }

    @Test
    void getAllLineupsFromNonexistentUser() {
        // expects null which then gets translated into not found?
        Long nonexistentUserId = 55L;
        assertThrows(InvalidLineupException.NoUserException.class, () -> {
            lineupRepository.getLineupsByUserId(nonexistentUserId, 20L, null);
        });
    }

    @Test
    void successfulGetAllLineupsFromUserPaginated() {
        Optional<List<LineupWithAuthorDTO>> lineups = lineupRepository.getLineupsByUserId(2L, 20L,
                2L);

        List<LineupWithAuthorDTO> expectedLineups = List.of(
                new LineupWithAuthorDTO(3L, Agent.BRIMSTONE, Map.BIND, "lineupThree", "bodyThree",
                        2L, null, null, "userTwo"),
                new LineupWithAuthorDTO(9L, Agent.YORU, Map.HAVEN, "teleport thingy",
                        "good for post plant", 2L, null, null, "userTwo"));

        assertThat(lineups).isPresent();
        assertThat(lineups.get()).isNotNull();
        assertThat(lineups.get()).usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt").isEqualTo(expectedLineups);
    }

    @Test
    void successfulGetByTitle() {
        List<LineupWithAuthorDTO> lineups = lineupRepository.getLineups("same name", null, null,
                20L, null);

        List<LineupWithAuthorDTO> expectedResult = List.of(
                new LineupWithAuthorDTO(5L, Agent.KILLJOY, Map.ICEBOX, "same name", "bodyFour", 3L,
                        null, null, "userThree"),
                new LineupWithAuthorDTO(6L, Agent.KILLJOY, Map.ICEBOX, "same name", "bodyFour", 3L,
                        null, null, "userThree"));

        assertThat(lineups).isNotEmpty();
        assertThat(lineups.size()).isEqualTo(2);
        assertThat(lineups.stream().toList())
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(expectedResult);
    }

    @Test
    void successfulGetByAgentMapAndTitle() {
        List<LineupWithAuthorDTO> lineups = lineupRepository.getLineups("lineupThree",
                Agent.BRIMSTONE, Map.BIND, 20L, null);

        List<LineupWithAuthorDTO> expectedLineup = List.of(new LineupWithAuthorDTO(3L,
                Agent.BRIMSTONE, Map.BIND, "lineupThree", "bodyThree", 2L, null, null,
                "userTwo"));

        assertThat(lineups).isNotEmpty();
        assertThat(lineups)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(expectedLineup);
    }

    @Test
    void findByMapAndTitlePagination() {
        List<LineupWithAuthorDTO> query = lineupRepository
                .getLineups("same name", null, Map.ICEBOX, 20L, 5L);

        List<LineupWithAuthorDTO> expectedResult = List.of(new LineupWithAuthorDTO(6L,
                Agent.KILLJOY, Map.ICEBOX, "same name", "bodyFour", 3L, null, null, "userThree"));

        assertThat(query)
                .usingRecursiveComparison()
                .ignoringFields("createdAt", "updatedAt")
                .isEqualTo(expectedResult);
    }
}
