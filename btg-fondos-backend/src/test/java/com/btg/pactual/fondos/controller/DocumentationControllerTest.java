package com.btg.pactual.fondos.controller;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentationControllerTest {

    private final DocumentationController documentationController = new DocumentationController();

    @Test
    void shouldRedirectRootToSwagger() {
        assertThat(documentationController.redirectToSwagger()).isEqualTo("redirect:/swagger-ui/index.html");
    }
}
