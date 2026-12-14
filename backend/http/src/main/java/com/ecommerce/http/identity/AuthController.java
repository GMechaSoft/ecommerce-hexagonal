package com.ecommerce.http.identity;

import com.ecommerce.application.identity.LoginCommand;
import com.ecommerce.application.identity.LoginHandler;
import com.ecommerce.application.identity.LoginResult;
import com.ecommerce.application.identity.RegisterCustomerCommand;
import com.ecommerce.application.identity.RegisterCustomerHandler;
import com.ecommerce.application.identity.UserResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public endpoints: sign-up and login. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final RegisterCustomerHandler registerCustomer;
    private final LoginHandler login;

    AuthController(RegisterCustomerHandler registerCustomer, LoginHandler login) {
        this.registerCustomer = registerCustomer;
        this.login = login;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserResult register(@Valid @RequestBody RegisterRequest request) {
        return registerCustomer.handle(new RegisterCustomerCommand(request.email(), request.fullName(),
                request.password()));
    }

    @PostMapping("/login")
    LoginResult login(@Valid @RequestBody LoginRequest request) {
        return login.handle(new LoginCommand(request.email(), request.password()));
    }
}
