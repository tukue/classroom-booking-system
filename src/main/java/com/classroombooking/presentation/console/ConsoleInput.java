package com.classroombooking.presentation.console;

/** A console answer or an explicit navigation action. */
record ConsoleInput<T>(Action action, T value) {
    enum Action { ANSWER, BACK, CANCEL }

    static <T> ConsoleInput<T> answer(T value) {
        return new ConsoleInput<>(Action.ANSWER, value);
    }

    static <T> ConsoleInput<T> back() {
        return new ConsoleInput<>(Action.BACK, null);
    }

    static <T> ConsoleInput<T> cancel() {
        return new ConsoleInput<>(Action.CANCEL, null);
    }
}
