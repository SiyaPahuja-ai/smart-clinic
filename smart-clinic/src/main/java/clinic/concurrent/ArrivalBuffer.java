package clinic.concurrent;

import java.util.LinkedList;

/** Bounded buffer with guarded blocks (Lectures 15-16). Generic so it can carry any arrival type. */
public class ArrivalBuffer<T> {
    private final LinkedList<T> buf = new LinkedList<>();
    private final int capacity;
    public ArrivalBuffer(int capacity) { this.capacity = capacity; }

    public synchronized void put(T item) throws InterruptedException {
        while (buf.size() == capacity) wait();           // buffer full: producer waits (always in a while loop)
        buf.addLast(item); notifyAll();                  // wake consumers
    }
    public synchronized T take() throws InterruptedException {
        while (buf.isEmpty()) wait();                    // buffer empty: consumer waits
        T item = buf.removeFirst(); notifyAll();         // wake producers
        return item;
    }
    public synchronized int size() { return buf.size(); }
    public int capacity() { return capacity; }
}
