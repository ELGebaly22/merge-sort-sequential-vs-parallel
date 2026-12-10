import java.util.Comparator;

public interface GenericSortAlgorithm<T> {
    /*
        using comparator <T> is for type any type of object ypu will put like compute task i done for the bonus
        so it does not must to pass here parameter it will handle it
    */
    void sort(T[] arr, Comparator<? super T> comparator);
    // T is sith his super T that extend from it
}