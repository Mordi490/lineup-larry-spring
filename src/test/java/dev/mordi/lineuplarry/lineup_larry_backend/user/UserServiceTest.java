package dev.mordi.lineuplarry.lineup_larry_backend.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.mordi.lineuplarry.lineup_larry_backend.user.exceptions.InvalidUserException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @InjectMocks
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Test
    void failUpdateWithMismatchedId() {
        Long id = 4L;
        User userWithMismatchedId = new User(2L, "Jane");

        assertThatThrownBy(() -> userService.updateUser(id, userWithMismatchedId))
                .isInstanceOf(InvalidUserException.IdDoesNotMatchUserException.class)
                .hasMessage("Id does not match for this user\nExpected: '" + id + "' but got: '"
                        + userWithMismatchedId.id() + "'");

        verify(userRepository, never()).updateUser(userWithMismatchedId.id(), userWithMismatchedId);
    }

    @Test
    void failCreateWithSetId() {
        User userToCreateWithSetId = new User(1L, "newUserFail");

        assertThatThrownBy(() -> userService.createUser(userToCreateWithSetId))
                .isInstanceOf(InvalidUserException.IncludedUserIdException.class)
                .hasMessage("Do not supply id when creating a user\nThe id '"
                        + userToCreateWithSetId.id() + "' is invalid");

        verify(userRepository, never()).createUser(userToCreateWithSetId);
    }
}
