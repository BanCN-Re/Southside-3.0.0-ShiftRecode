package dev.southside.utils;

public class MutablePair<A, B> {
   public A first;
   public B second;

   public MutablePair(A val, B val2) {
      this.first = (A)val;
      this.second = (B)val2;
   }

   public void setFirst(A val) {
      this.first = (A)val;
   }

   public void setSecond(B val) {
      this.second = (B)val;
   }

   public A getFirst() {
      return this.first;
   }

   public B getSecond() {
      return this.second;
   }
}
