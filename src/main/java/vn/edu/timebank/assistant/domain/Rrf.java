package vn.edu.timebank.assistant.domain;

import java.util.*;

/** Bài toán 3: gộp nhiều bảng xếp hạng thành một (Reciprocal Rank Fusion). */
public final class Rrf {
    private Rrf() {}

    /** Mỗi bảng góp 1/(60 + hạng). Chỉ dùng thứ hạng nên không cần đưa điểm của các bảng về cùng thang đo. */
    public static <T> List<T> fuse(Collection<List<T>> rankings) {
        var score = new LinkedHashMap<T, Double>();
        for (var ranking : rankings)
            for (int i = 0; i < ranking.size(); i++) score.merge(ranking.get(i), 1.0 / (61 + i), Double::sum);
        return score.entrySet().stream().sorted(Map.Entry.<T, Double>comparingByValue().reversed()).map(Map.Entry::getKey).toList();
    }
}
