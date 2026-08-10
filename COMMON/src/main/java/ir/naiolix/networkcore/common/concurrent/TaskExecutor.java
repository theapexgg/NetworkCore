package ir.naiolix.networkcore.common.concurrent;

import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class TaskExecutor {

    private final ThreadPoolExecutor workers;
    private final ScheduledThreadPoolExecutor scheduler;

    public TaskExecutor(
        String threadPrefix,
        int workerCount,
        int queueCapacity,
        int schedulerThreads
    ) {
        ThreadFactory workerFactory = threadFactory(threadPrefix + "-Worker-");
        ThreadFactory schedulerFactory = threadFactory(threadPrefix + "-Scheduler-");

        this.workers = new ThreadPoolExecutor(
            workerCount,
            workerCount,
            30L,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(queueCapacity),
            workerFactory,
            new ThreadPoolExecutor.AbortPolicy()
        );
        this.workers.allowCoreThreadTimeOut(false);

        this.scheduler = new ScheduledThreadPoolExecutor(
            schedulerThreads,
            schedulerFactory,
            new ThreadPoolExecutor.AbortPolicy()
        );
        this.scheduler.setRemoveOnCancelPolicy(true);
    }

    public boolean execute(Runnable task) {
        try {
            this.workers.execute(task);
            return true;
        } catch (RejectedExecutionException exception) {
            return false;
        }
    }

    public CompletableFuture<Void> run(Runnable task) {
        try {
            return CompletableFuture.runAsync(task, this.workers);
        } catch (RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    public <T> CompletableFuture<T> supply(Callable<T> task) {
        try {
            return CompletableFuture.supplyAsync(() -> call(task), this.workers);
        } catch (RejectedExecutionException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    public ScheduledFuture<?> schedule(Runnable task, Duration delay) {
        return this.scheduler.schedule(
            task,
            delay.toMillis(),
            TimeUnit.MILLISECONDS
        );
    }

    public ScheduledFuture<?> scheduleAtFixedRate(
        Runnable task,
        Duration initialDelay,
        Duration period
    ) {
        return this.scheduler.scheduleAtFixedRate(
            task,
            initialDelay.toMillis(),
            period.toMillis(),
            TimeUnit.MILLISECONDS
        );
    }

    public int queuedTasks() {
        return this.workers.getQueue().size();
    }

    public void shutdown(Duration timeout) {
        this.scheduler.shutdownNow();
        this.workers.shutdown();

        try {
            if (!this.workers.awaitTermination(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                this.workers.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            this.workers.shutdownNow();
        }
    }

    private static <T> T call(Callable<T> task) {
        try {
            return task.call();
        } catch (Exception exception) {
            throw new IllegalStateException("Asynchronous task failed.", exception);
        }
    }

    private static ThreadFactory threadFactory(String prefix) {
        AtomicInteger counter = new AtomicInteger();

        return task -> {
            Thread thread = new Thread(task, prefix + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
