package com.noframe.ai.service;

import com.noframe.config.NoframeProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 按用户 / 访客 IP 控制 AI 会话并发度，超出的请求按 FIFO 进入等待队列。
 *
 * <p>只有真正获得执行槽位的会话才会占用模型调用额度。前端断开连接或停止生成时，
 * 仍在排队的 Ticket 会被取消，避免已关闭的会话继续消耗模型调用。</p>
 */
@Component
public class AiRunCoordinator {

    private final int maxConcurrent;
    private final ConcurrentHashMap<String, UserQueue> queues = new ConcurrentHashMap<>();

    @Autowired
    public AiRunCoordinator(NoframeProperties properties) {
        this(properties.getAi().getMaxConcurrentConversations());
    }

    AiRunCoordinator(int maxConcurrent) {
        this.maxConcurrent = Math.max(1, maxConcurrent);
    }

    /**
     * 申请一个执行槽位。可用时立即返回已完成的 Ticket；否则进入当前用户的 FIFO 队列。
     */
    public Ticket enqueue(String key) {
        String queueKey = StringUtils.hasText(key) ? key : "anonymous";
        UserQueue queue = queues.computeIfAbsent(queueKey, ignored -> new UserQueue());
        synchronized (queue) {
            if (queue.active < maxConcurrent && queue.waiters.isEmpty()) {
                queue.active++;
                return new Ticket(
                        CompletableFuture.completedFuture(new Lease(this, queueKey)),
                        false,
                        0,
                        queue.active,
                        maxConcurrent
                );
            }
            Waiter waiter = new Waiter();
            queue.waiters.addLast(waiter);
            return new Ticket(waiter.future, true, queue.waiters.size(), queue.active, maxConcurrent);
        }
    }

    private void release(String key) {
        UserQueue queue = queues.get(key);
        if (queue == null) {
            return;
        }
        List<CompletableFuture<Lease>> ready = new ArrayList<>();
        synchronized (queue) {
            if (queue.active > 0) {
                queue.active--;
            }
            while (queue.active < maxConcurrent && !queue.waiters.isEmpty()) {
                Waiter waiter = queue.waiters.pollFirst();
                if (waiter == null || waiter.future.isDone()) {
                    continue;
                }
                queue.active++;
                ready.add(waiter.future);
            }
        }
        // 回调可能在持锁期间触发网络写与线程池提交，放到锁外完成避免阻塞其他申请者。
        for (CompletableFuture<Lease> future : ready) {
            Lease lease = new Lease(this, key);
            if (!future.complete(lease)) {
                // 槽位分配后、回调前被取消：归还刚占用的并发额度。
                lease.close();
            }
        }
    }

    /**
     * 一次排队申请。future 完成后调用方开始执行，并必须在结束后关闭 Lease。
     */
    public static final class Ticket {

        private final CompletableFuture<Lease> future;
        private final boolean queued;
        private final int position;
        private final int active;
        private final int limit;

        private Ticket(CompletableFuture<Lease> future, boolean queued,
                       int position, int active, int limit) {
            this.future = future;
            this.queued = queued;
            this.position = position;
            this.active = active;
            this.limit = limit;
        }

        public CompletableFuture<Lease> future() {
            return future;
        }

        public boolean queued() {
            return queued;
        }

        public int position() {
            return position;
        }

        public int active() {
            return active;
        }

        public int limit() {
            return limit;
        }

        /** 取消仍在排队的请求；已经获得槽位时由调用方负责关闭 Lease。 */
        public void cancel() {
            future.cancel(false);
        }
    }

    /**
     * 执行槽位租约，重复关闭不会重复释放并发额度。
     */
    public static final class Lease implements AutoCloseable {

        private final AiRunCoordinator coordinator;
        private final String key;
        private final AtomicBoolean closed = new AtomicBoolean(false);

        private Lease(AiRunCoordinator coordinator, String key) {
            this.coordinator = coordinator;
            this.key = key;
        }

        @Override
        public void close() {
            if (closed.compareAndSet(false, true)) {
                coordinator.release(key);
            }
        }
    }

    private static final class UserQueue {

        private int active;
        private final ArrayDeque<Waiter> waiters = new ArrayDeque<>();
    }

    private static final class Waiter {

        private final CompletableFuture<Lease> future = new CompletableFuture<>();
    }
}
