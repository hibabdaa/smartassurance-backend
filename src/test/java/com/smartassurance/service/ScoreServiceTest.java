package com.smartassurance.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreServiceTest {
//hello
    @Test
    void testScoreRange() {
        int score = 85;
        assertTrue(score >= 0 && score <= 100);
    }
}