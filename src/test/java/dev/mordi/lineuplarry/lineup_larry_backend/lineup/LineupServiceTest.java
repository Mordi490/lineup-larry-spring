package dev.mordi.lineuplarry.lineup_larry_backend.lineup;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.mordi.lineuplarry.lineup_larry_backend.enums.Agent;
import dev.mordi.lineuplarry.lineup_larry_backend.enums.Map;
import dev.mordi.lineuplarry.lineup_larry_backend.lineup.exceptions.InvalidLineupException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LineupServiceTest {

    @InjectMocks
    private LineupService lineupService;

    @Mock
    private LineupRepository lineupRepository;

    @Test
    void getLineupFilterByAgentAndMapAndTitle() {
        List<LineupWithAuthorDTO> expected = List.of(new LineupWithAuthorDTO(4L, Agent.CYPHER,
                Map.SUNSET, "same name", "bodyThree", 1L, null, null, "userOne"));
        when(lineupRepository.getLineups("same name", Agent.CYPHER, Map.SUNSET, 20L, null))
                .thenReturn(expected);

        List<LineupWithAuthorDTO> result = lineupService.getLineup("same name", "cypher", "sunset",
                20L, null);

        assertThat(result).isEqualTo(expected);
        verify(lineupRepository).getLineups("same name", Agent.CYPHER, Map.SUNSET, 20L, null);
    }

    @Test
    void failGetLineupFilterByAgentInvalidAgentString() {
        assertThatThrownBy(() -> lineupService.getLineup(null, "notJett", null, 20L, null))
                .isInstanceOf(InvalidLineupException.InvalidAgentException.class)
                .hasMessage("The agent: 'notJett' is not a valid agent");

        verify(lineupRepository, never()).getLineups(null, Agent.BRIMSTONE, null, 20L, null);
    }

    @Test
    void failGetLineupFilterByMapInvalidMapString() {
        assertThatThrownBy(() -> lineupService.getLineup(null, null, "notAMap", 20L, null))
                .isInstanceOf(InvalidLineupException.InvalidMapException.class)
                .hasMessage("The map: 'notAMap' is not a valid map");

        verify(lineupRepository, never()).getLineups(null, null, Map.ASCENT, 20L, null);
    }

    @Test
    void declineLineupCreationDueToHavingId() {
        Long lineupId = 44L;
        Lineup lineupToReject = new Lineup(lineupId, Agent.SOVA, Map.ASCENT, "muh title",
                "muh body", 1L, null, null);

        assertThatThrownBy(() -> lineupService.createLineup(lineupToReject))
                .isInstanceOf(InvalidLineupException.IncludedLineupIdException.class)
                .hasMessage(
                        "Do not supply an id when creating a lineup\nCannot create lineup with id: '"
                                + lineupId + "'");
        verify(lineupRepository, never()).createLineup(lineupToReject);
    }

    @Test
    void failUpdateOnChangedLineupIdChange() {
        Lineup randomLineup = new Lineup(33L, Agent.SOVA, Map.ASCENT, "some title", "some body", 2L,
                null, null);

        assertThatThrownBy(() -> lineupService.updateLineup(2L, randomLineup))
                .isInstanceOf(InvalidLineupException.ChangedLineupIdException.class)
                .hasMessage("Cannot change lineup id from: '2' to: '33'");
    }
}
