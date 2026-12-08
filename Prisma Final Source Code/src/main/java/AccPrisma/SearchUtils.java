package AccPrisma;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

//The two searching algorithms named in the proposal. Both work on any kind of
//item (student records, assessment results, competencies, ...): "keyOf" tells
//them which text of the item to look at.
//
//- Linear search: examines every item in order. Used for the live search boxes,
//  because it works on unsorted lists and matches text anywhere in the key
//  (binary search cannot do partial matches).
//- Binary search: repeatedly halves a SORTED list. Used for exact lookups such as
//  finding a student by Student ID, because it needs far fewer comparisons.
public class SearchUtils {

    //Linear search - O(n). Scans every item in order and keeps the ones whose key
    //contains the query (ignoring capital letters). An empty query matches everything.
    public static <T> List<T> linearSearch(List<T> items, Function<T, String> keyOf, String query) {
        String lowerQuery = query.toLowerCase();
        List<T> matches = new ArrayList<>();
        for (T item : items) {
            if (keyOf.apply(item).toLowerCase().contains(lowerQuery)) {
                matches.add(item);
            }
        }
        return matches;
    }

    //Binary search - O(log n). The list MUST already be sorted ascending by the same
    //key (ignoring capital letters). Compares the target with the middle item and
    //throws away the half that cannot contain it. Returns the index, or -1 if not found.
    public static <T> int binarySearch(List<T> sortedItems, Function<T, String> keyOf, String target) {
        int low = 0;
        int high = sortedItems.size() - 1;

        while (low <= high) {
            int mid = (low + high) / 2;
            int comparison = keyOf.apply(sortedItems.get(mid)).compareToIgnoreCase(target);

            if (comparison == 0) {
                return mid;
            } else if (comparison < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return -1; // not found
    }
}
