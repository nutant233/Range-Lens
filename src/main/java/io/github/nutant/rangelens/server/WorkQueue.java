package io.github.nutant.rangelens.server;

import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;

/** One pending job per owner, with constant-time replacement and round-robin rotation. */
final class WorkQueue<K, V> {

    private final Reference2ObjectLinkedOpenHashMap<K, V> jobs = new Reference2ObjectLinkedOpenHashMap<>();

    void replace(K owner, V job) {
        jobs.putAndMoveToLast(owner, job);
    }

    void cancel(K owner) {
        jobs.remove(owner);
    }

    void clear() {
        jobs.clear();
    }

    boolean isEmpty() {
        return jobs.isEmpty();
    }

    V next() {
        return jobs.getAndMoveToLast(jobs.firstKey());
    }
}
