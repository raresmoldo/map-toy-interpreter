package interpreter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntConsumer;

/** Helper for the thread-safety tests. */
public final class ConcurrencyUtil {
    private ConcurrencyUtil() { }

    /**
     * Runs the task in the given number of threads that all start at the same moment (a latch
     * holds them back until every thread is ready), so that they really compete for the shared
     * structure. An exception thrown in a thread is rethrown here.
     */
    public static void runTogether(int threads, IntConsumer task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                int threadNumber = t;
                futures.add(executor.submit(() -> {
                    start.await();
                    task.accept(threadNumber);
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> f : futures) f.get();
        } finally {
            executor.shutdownNow();
        }
    }
}