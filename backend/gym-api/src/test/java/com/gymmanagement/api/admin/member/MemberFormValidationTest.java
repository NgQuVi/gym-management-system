package com.gymmanagement.api.admin.member;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class MemberFormValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void phoneMustHaveTenDigitsStartingWithZero() {
        MemberForm form = new MemberForm();
        form.setPhone("090123456");
        assertThat(validator.validate(form)).anyMatch(violation ->
                violation.getPropertyPath().toString().equals("phone"));

        form.setPhone("0901234567");
        assertThat(validator.validate(form)).noneMatch(violation ->
                violation.getPropertyPath().toString().equals("phone"));
    }

    @Test
    void blankNameIsRejected() {
        MemberForm form = new MemberForm();
        form.setFullName(" ");
        assertThat(validator.validate(form)).anyMatch(violation ->
                violation.getPropertyPath().toString().equals("fullName"));
    }
}
