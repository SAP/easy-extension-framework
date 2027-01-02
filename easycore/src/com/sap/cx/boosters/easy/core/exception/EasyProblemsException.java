/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.exception;

import jakarta.validation.ValidationException;

import java.util.List;

/**
 * An action is refused. It has each reason on its own, so that the administration console can show them as a list.
 */
public class EasyProblemsException extends ValidationException {

    private final transient List<String> problems;

    /**
     * @param problems the reasons, each is a sentence for the user
     */
    public EasyProblemsException(final List<String> problems) {
        super(String.join(" ", problems));
        this.problems = List.copyOf(problems);
    }

    /**
     * @return the reasons
     */
    public List<String> getProblems() {
        return problems;
    }
}
