package com.noframe.ai.service;

import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class AiRunCoordinatorTest {

    @Test
    void limitsEachUserToThreeRunsAndStartsQueuedRunsInOrder() throws Exception {
        AiRunCoordinator coordinator = new AiRunCoordinator(3);

        AiRunCoordinator.Ticket first = coordinator.enqueue("user:1");
        AiRunCoordinator.Ticket second = coordinator.enqueue("user:1");
        AiRunCoordinator.Ticket third = coordinator.enqueue("user:1");
        assertThat(first.queued()).isFalse();
        assertThat(second.queued()).isFalse();
        assertThat(third.queued()).isFalse();

        AiRunCoordinator.Ticket fourth = coordinator.enqueue("user:1");
        AiRunCoordinator.Ticket fifth = coordinator.enqueue("user:1");
        assertThat(fourth.queued()).isTrue();
        assertThat(fourth.position()).isEqualTo(1);
        assertThat(fifth.queued()).isTrue();
        assertThat(fifth.position()).isEqualTo(2);
        assertThat(fourth.future().isDone()).isFalse();

        AiRunCoordinator.Lease firstLease = first.future().get(1, TimeUnit.SECONDS);
        AiRunCoordinator.Lease secondLease = second.future().get(1, TimeUnit.SECONDS);
        AiRunCoordinator.Lease thirdLease = third.future().get(1, TimeUnit.SECONDS);
        firstLease.close();

        AiRunCoordinator.Lease fourthLease = fourth.future().get(1, TimeUnit.SECONDS);
        assertThat(fourthLease).isNotNull();
        assertThat(fifth.future().isDone()).isFalse();

        secondLease.close();
        AiRunCoordinator.Lease fifthLease = fifth.future().get(1, TimeUnit.SECONDS);
        assertThat(fifthLease).isNotNull();

        thirdLease.close();
        fourthLease.close();
        fifthLease.close();
    }

    @Test
    void keepsDifferentUsersIndependentAndSkipsCancelledWaiters() throws Exception {
        AiRunCoordinator coordinator = new AiRunCoordinator(3);
        AiRunCoordinator.Ticket one = coordinator.enqueue("user:1");
        AiRunCoordinator.Ticket two = coordinator.enqueue("user:1");
        AiRunCoordinator.Ticket three = coordinator.enqueue("user:1");

        AiRunCoordinator.Ticket otherUser = coordinator.enqueue("user:2");
        assertThat(otherUser.queued()).isFalse();

        AiRunCoordinator.Ticket cancelled = coordinator.enqueue("user:1");
        cancelled.cancel();
        AiRunCoordinator.Ticket waiting = coordinator.enqueue("user:1");

        AiRunCoordinator.Lease oneLease = one.future().get(1, TimeUnit.SECONDS);
        AiRunCoordinator.Lease twoLease = two.future().get(1, TimeUnit.SECONDS);
        AiRunCoordinator.Lease threeLease = three.future().get(1, TimeUnit.SECONDS);
        AiRunCoordinator.Lease otherLease = otherUser.future().get(1, TimeUnit.SECONDS);

        oneLease.close();
        AiRunCoordinator.Lease waitingLease = waiting.future().get(1, TimeUnit.SECONDS);
        assertThat(waitingLease).isNotNull();

        twoLease.close();
        threeLease.close();
        otherLease.close();
        waitingLease.close();
    }
}
