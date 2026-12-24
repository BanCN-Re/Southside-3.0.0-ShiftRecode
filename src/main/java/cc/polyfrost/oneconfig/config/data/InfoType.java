package cc.polyfrost.oneconfig.config.data;

public enum InfoType {
   INFO,
   WARNING,
   ERROR,
   SUCCESS;

   private static InfoType[] getInfoTypeArray() {
      return new InfoType[]{INFO, WARNING, ERROR, SUCCESS};
   }
}
