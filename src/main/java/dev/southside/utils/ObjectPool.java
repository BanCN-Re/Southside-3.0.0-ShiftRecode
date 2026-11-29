package dev.southside.utils;

import java.util.ArrayDeque;
import java.util.Queue;

public class ObjectPool<T> {
   public final Queue<T> queue = new ArrayDeque<>();
   public final IObjectFactory<T> factory;

   public ObjectPool(IObjectFactory<T> iobjectfactory) {
      this.factory = iobjectfactory;
   }

   public synchronized T getT() {
      return this.queue.isEmpty() ? this.factory.getT() : this.queue.poll();
   }

   public synchronized void forEach(Iterable<T> iterable) {
      iterable.forEach(this.queue::add);
   }

   public synchronized void offer(T val) {
      this.queue.offer((T)val);
   }
}
