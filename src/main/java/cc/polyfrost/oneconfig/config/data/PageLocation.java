package cc.polyfrost.oneconfig.config.data;

public enum PageLocation {
   TOP,
   BOTTOM;

   private static PageLocation[] getPageLocationArray() {
      return new PageLocation[]{TOP, BOTTOM};
   }
}
