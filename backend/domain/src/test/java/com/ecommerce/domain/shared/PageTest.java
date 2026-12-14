package com.ecommerce.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class PageTest {

    @Test
    void computesTheOffsetAndTheNumberOfPages() {
        var request = new PageRequest(2, 10);
        var page = Page.of(List.of("a"), request, 21);

        assertThat(request.offset()).isEqualTo(20);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void hasNoPagesWhenThereAreNoItems() {
        assertThat(Page.of(List.of(), new PageRequest(0, 10), 0).totalPages()).isZero();
    }

    @Test
    void mapsTheItemsAndKeepsThePosition() {
        var page = Page.of(List.of(1, 2), new PageRequest(1, 2), 4).map(String::valueOf);

        assertThat(page.items()).containsExactly("1", "2");
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.totalItems()).isEqualTo(4);
    }

    @Test
    void rejectsANegativePageOrAnOutOfRangeSize() {
        assertThatThrownBy(() -> new PageRequest(-1, 10)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new PageRequest(0, 0)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new PageRequest(0, PageRequest.MAX_SIZE + 1))
                .isInstanceOf(DomainValidationException.class);
    }
}
