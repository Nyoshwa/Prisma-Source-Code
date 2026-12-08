package AccPrisma;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

//Merge Sort - O(n log n), the sorting algorithm named in the proposal. It divides
//the list in half recursively until each piece has 0 or 1 items (already sorted by
//definition), then merges pairs of sorted pieces back together in order.
//It works on any kind of item: the Comparator says which item comes first.
//The sort is stable (items that compare equal keep their original order).
public class SortUtils {

    //sorts the list in place
    public static <T> void mergeSort(List<T> list, Comparator<T> order) {
        List<T> sorted = mergeSortCopy(new ArrayList<>(list), order);
        list.clear();
        list.addAll(sorted);
    }

    private static <T> List<T> mergeSortCopy(List<T> list, Comparator<T> order) {
        if (list.size() <= 1) {
            return list; // base case: 0 or 1 items is already sorted
        }

        int mid = list.size() / 2;
        List<T> left = mergeSortCopy(new ArrayList<>(list.subList(0, mid)), order);
        List<T> right = mergeSortCopy(new ArrayList<>(list.subList(mid, list.size())), order);

        return merge(left, right, order);
    }

    //merges two already-sorted lists into one sorted list
    private static <T> List<T> merge(List<T> left, List<T> right, Comparator<T> order) {
        List<T> result = new ArrayList<>();
        int i = 0;
        int j = 0;

        while (i < left.size() && j < right.size()) {
            if (order.compare(left.get(i), right.get(j)) <= 0) {
                result.add(left.get(i++));
            } else {
                result.add(right.get(j++));
            }
        }
        while (i < left.size()) { result.add(left.get(i++)); }
        while (j < right.size()) { result.add(right.get(j++)); }

        return result;
    }

    //--- ready-made orders used by the screens ---

    //sort by score: highest first
    public static void mergeSortByScoreDescending(List<AttemptRecord> list) {
        mergeSort(list, (a, b) -> Integer.compare(b.scorePercent, a.scorePercent));
    }

    //sort by student: A-Z by the student's full name (attempts of one student stay in time order)
    public static void sortAttemptsByStudent(List<AttemptRecord> list) {
        mergeSort(list, (a, b) -> StudentRepository.displayName(a.studentUsername)
                .compareToIgnoreCase(StudentRepository.displayName(b.studentUsername)));
    }

    //sort by assessment title: A-Z
    public static void sortAttemptsByAssessment(List<AttemptRecord> list) {
        mergeSort(list, (a, b) -> a.assessmentTitle.compareToIgnoreCase(b.assessmentTitle));
    }

    //student records by ID - this is the order binary search on IDs needs
    public static void sortStudentsById(List<StudentRecord> list) {
        mergeSort(list, (a, b) -> a.id.compareToIgnoreCase(b.id));
    }

    public static void sortStudentsByName(List<StudentRecord> list) {
        mergeSort(list, (a, b) -> a.fullName.compareToIgnoreCase(b.fullName));
    }
}
