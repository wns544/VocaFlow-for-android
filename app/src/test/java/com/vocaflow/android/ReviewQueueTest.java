package com.vocaflow.android;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class ReviewQueueTest {
    @Test
    public void insertsIntoEmptyQueue() {
        List<String> queue = new ArrayList<>();

        ReviewQueue.insertForLaterReview(queue, "again", new Random(1));

        assertEquals(Arrays.asList("again"), queue);
    }

    @Test
    public void insertsAfterCurrentPositionWhenQueueHasItems() {
        List<String> queue = new ArrayList<>(Arrays.asList("next", "later"));

        ReviewQueue.insertForLaterReview(queue, "again", new Random(1));

        assertEquals(3, queue.size());
        assertEquals("next", queue.get(0));
        assertTrue(queue.contains("again"));
    }
}
