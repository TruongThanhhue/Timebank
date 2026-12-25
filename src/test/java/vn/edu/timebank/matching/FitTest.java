package vn.edu.timebank.matching;

import org.junit.jupiter.api.Test;
import vn.edu.timebank.matching.domain.Fit;
import static org.junit.jupiter.api.Assertions.*;

class FitTest {
    private static int score(int self, int verified, boolean free, int ratings, double stars) {
        return new Fit(self, verified, free, ratings, stars, true, false).score();
    }

    @Test void knownCase() {
        // Chứng thực cấp 3 (50) + rảnh chung (20) + chưa có đánh giá (12) + đúng hình thức (5) + đúng ưu tiên (5)
        assertEquals(92, new Fit(0, 3, true, 0, 0, true, true).score());
        // Tự khai 4/5 (20) + chưa có đánh giá (12) + đúng hình thức (5)
        assertEquals(37, score(4, 0, false, 0, 0));
    }

    @Test void claimingFiveOutOfFiveNeverBeatsARealCredential() {
        for (int self = 0; self <= 5; self++)
            assertTrue(score(5, 0, true, 4, 4.5) < score(self, 1, true, 4, 4.5), "tự khai " + self);
    }

    @Test void newcomerSitsInTheMiddleAndOneVoteIsNotEnough() {
        int fresh = score(3, 0, true, 0, 0);
        assertTrue(score(3, 0, true, 5, 1) < fresh && fresh < score(3, 0, true, 5, 5));
        assertTrue(score(3, 0, true, 1, 5) < score(3, 0, true, 40, 4.8));
    }

    @Test void staysBetweenZeroAndHundredAndBetterFactsNeverLowerIt() {
        for (int self = 0; self <= 5; self++) for (int level = 0; level <= 3; level++) for (int votes = 0; votes <= 50; votes += 10)
            for (double stars = 1; stars <= 5; stars++) {
                int now = score(self, level, false, votes, stars);
                assertTrue(now >= 0 && new Fit(self, level, true, votes, stars, true, true).score() <= 100);
                assertTrue(score(self, level, true, votes, stars) >= now);
                assertTrue(level == 3 || score(self, level + 1, false, votes, stars) >= now);
                assertTrue(stars == 5 || score(self, level, false, votes, stars + 1) >= now);
            }
    }
}
