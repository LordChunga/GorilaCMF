package com.despensaisabel.pos.ui.util;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class AsyncRunner {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "pos-async-worker");
        thread.setDaemon(true);
        return thread;
    });

    private AsyncRunner() {
    }

    public static <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        EXECUTOR.submit(() -> {
            try {
                T result = task.call();
                if (onSuccess != null) {
                    Platform.runLater(() -> onSuccess.accept(result));
                }
            } catch (Throwable ex) {
                if (onError != null) {
                    Platform.runLater(() -> onError.accept(ex));
                }
            }
        });
    }

    public static void runVoid(Runnable task, Runnable onSuccess, Consumer<Throwable> onError) {
        EXECUTOR.submit(() -> {
            try {
                task.run();
                if (onSuccess != null) {
                    Platform.runLater(onSuccess);
                }
            } catch (Throwable ex) {
                if (onError != null) {
                    Platform.runLater(() -> onError.accept(ex));
                }
            }
        });
    }

    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }
}
