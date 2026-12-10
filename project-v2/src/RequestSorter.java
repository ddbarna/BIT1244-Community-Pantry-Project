// ============================================================================
// File: RequestSorter.java (New in project-v2)
// Description: Custom recursive merge sort for pending requests.
//              Orders by increasing priority (1 -> 2 -> 3), then by
//              increasing arrivalNumber. Does NOT use library sorting.
// ============================================================================
import java.util.ArrayList;
import java.util.List;

public class RequestSorter {
    private static int lastComparisonCount = 0;

    public static int getLastComparisonCount() {
        return lastComparisonCount;
    }

    public static List<Request> mergeSortByPriority(List<Request> input) {
        lastComparisonCount = 0;
        if (input == null) {
            return new ArrayList<>();
        }
        return mergeSortRecursive(new ArrayList<>(input));
    }

    private static List<Request> mergeSortRecursive(List<Request> list) {
        // Base case: empty or single-element list is already sorted
        if (list.size() <= 1) {
            return list;
        }

        // Split list into two halves
        int mid = list.size() / 2;
        List<Request> left = new ArrayList<>(list.subList(0, mid));
        List<Request> right = new ArrayList<>(list.subList(mid, list.size()));

        // Recursive calls
        List<Request> sortedLeft = mergeSortRecursive(left);
        List<Request> sortedRight = mergeSortRecursive(right);

        // Merge sorted halves
        return merge(sortedLeft, sortedRight);
    }

    private static List<Request> merge(List<Request> left, List<Request> right) {
        List<Request> merged = new ArrayList<>(left.size() + right.size());
        int i = 0;
        int j = 0;

        while (i < left.size() && j < right.size()) {
            if (comesBefore(left.get(i), right.get(j))) {
                merged.add(left.get(i));
                i++;
            } else {
                merged.add(right.get(j));
                j++;
            }
        }

        while (i < left.size()) {
            merged.add(left.get(i));
            i++;
        }

        while (j < right.size()) {
            merged.add(right.get(j));
            j++;
        }

        return merged;
    }

    // Primary key: priority ascending; Tie-breaker: arrivalNumber ascending
    private static boolean comesBefore(Request a, Request b) {
        lastComparisonCount++;
        if (a.getPriority() != b.getPriority()) {
            return a.getPriority() < b.getPriority();
        }
        return a.getArrivalNumber() <= b.getArrivalNumber();
    }
}
