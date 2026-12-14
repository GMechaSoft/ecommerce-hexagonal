package com.ecommerce.http.identity;

import com.ecommerce.application.identity.ChangeUserStatusCommand;
import com.ecommerce.application.identity.ChangeUserStatusHandler;
import com.ecommerce.application.identity.CreateUserCommand;
import com.ecommerce.application.identity.CreateUserHandler;
import com.ecommerce.application.identity.GetUserHandler;
import com.ecommerce.application.identity.GetUserQuery;
import com.ecommerce.application.identity.ListUsersHandler;
import com.ecommerce.application.identity.ListUsersQuery;
import com.ecommerce.application.identity.UserResult;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.http.shared.AuthenticatedUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** User management. Everything but {@code /me} is for {@code ADMIN} (see the security chain). */
@RestController
@RequestMapping("/api/users")
class UserController {

    private final ListUsersHandler listUsers;
    private final GetUserHandler getUser;
    private final CreateUserHandler createUser;
    private final ChangeUserStatusHandler changeUserStatus;

    UserController(ListUsersHandler listUsers, GetUserHandler getUser, CreateUserHandler createUser,
                   ChangeUserStatusHandler changeUserStatus) {
        this.listUsers = listUsers;
        this.getUser = getUser;
        this.createUser = createUser;
        this.changeUserStatus = changeUserStatus;
    }

    @GetMapping
    Page<UserResult> list(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "20") int size) {
        return listUsers.handle(new ListUsersQuery(new PageRequest(page, size)));
    }

    /** The caller's own account; any signed-in user. */
    @GetMapping("/me")
    UserResult me(@AuthenticationPrincipal Jwt jwt) {
        return getUser.handle(new GetUserQuery(AuthenticatedUser.id(jwt)));
    }

    @GetMapping("/{id}")
    UserResult get(@PathVariable UUID id) {
        return getUser.handle(new GetUserQuery(new UserId(id)));
    }

    @PostMapping
    ResponseEntity<UserResult> create(@Valid @RequestBody CreateUserRequest request,
                                      @AuthenticationPrincipal Jwt jwt) {
        var created = createUser.handle(new CreateUserCommand(AuthenticatedUser.id(jwt), request.email(),
                request.fullName(), request.password(), request.role()));
        return ResponseEntity.created(URI.create("/api/users/" + created.id())).body(created);
    }

    @PatchMapping("/{id}")
    UserResult changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeUserStatusRequest request,
                            @AuthenticationPrincipal Jwt jwt) {
        return changeUserStatus.handle(new ChangeUserStatusCommand(AuthenticatedUser.id(jwt), new UserId(id),
                request.enabled()));
    }
}
