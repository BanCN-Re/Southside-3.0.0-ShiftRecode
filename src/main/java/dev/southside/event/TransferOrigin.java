package dev.southside.event;

public enum TransferOrigin {
   SEND,
   RECEIVE;

   private static TransferOrigin[] getTransferOriginArray() {
      return new TransferOrigin[]{SEND, RECEIVE};
   }
}
