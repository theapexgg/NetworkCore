package ir.naiolix.networkcore.common.network;

import ir.naiolix.networkcore.api.network.NetworkPublishResult;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.locks.ReentrantLock;

final class NetworkOutboundBuffer {

    private final Deque<PendingPublish> queue;
    private final ReentrantLock lock;
    private volatile int capacity;

    NetworkOutboundBuffer(int capacity) {
        this.queue = new ArrayDeque<>();
        this.lock = new ReentrantLock();
        this.capacity = capacity;
    }

    NetworkPublishResult offer(PendingPublish pending) {
        this.lock.lock();

        try {
            if (this.queue.size() >= this.capacity) {
                return NetworkPublishResult.REJECTED;
            }

            this.queue.addLast(pending);
            return NetworkPublishResult.QUEUED;
        } finally {
            this.lock.unlock();
        }
    }

    PendingPublish poll() {
        this.lock.lock();

        try {
            return this.queue.pollFirst();
        } finally {
            this.lock.unlock();
        }
    }

    void reconfigure(int capacity) {
        this.lock.lock();

        try {
            this.capacity = capacity;

            while (this.queue.size() > this.capacity) {
                this.queue.pollFirst();
            }
        } finally {
            this.lock.unlock();
        }
    }

    int size() {
        this.lock.lock();

        try {
            return this.queue.size();
        } finally {
            this.lock.unlock();
        }
    }

    boolean isEmpty() {
        this.lock.lock();

        try {
            return this.queue.isEmpty();
        } finally {
            this.lock.unlock();
        }
    }

    void clear() {
        this.lock.lock();

        try {
            this.queue.clear();
        } finally {
            this.lock.unlock();
        }
    }
}
