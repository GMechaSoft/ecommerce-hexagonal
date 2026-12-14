package com.ecommerce.domain.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import org.junit.jupiter.api.Test;

class UserIdTest {

    @Test
    void parsesItsOwnTextForm() {
        var id = UserId.newId();

        assertThat(UserId.of(id.toString())).isEqualTo(id);
    }

    @Test
    void rejectsTextThatIsNotAUuid() {
        assertThatThrownBy(() -> UserId.of("42")).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void generatesVersion4Uuids() {
        assertThat(UserId.newId().value().version()).isEqualTo(4);
    }
}
