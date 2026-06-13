package com.vocaflow.android;

import java.util.List;
import java.util.Random;

final class ReviewQueue {
    private ReviewQueue() {
    }

    static <T> void insertForLaterReview(List<T> queue, T item, Random random) {
        if (queue.isEmpty()) {
            queue.add(item);
            return;
        }

        queue.add(random.nextInt(queue.size()) + 1, item);
    }
}
